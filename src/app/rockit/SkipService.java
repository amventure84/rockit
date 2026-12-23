package app.rockit;

import android.app.KeyguardManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ServiceInfo;
import android.media.AudioManager;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.PowerManager;
import android.util.Log;

/**
 * Connects the parts: picks the button source for the current phone state and carries out what
 * {@link Hold} decides. It is idle the rest of the time, with no polling and no wake locks.
 */
public final class SkipService extends Service implements Hold.Actions {
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable recheck = this::update;
    private Settings settings;
    private AudioManager audio;
    private PowerManager power;
    private KeyguardManager keyguard;
    private Music music;
    private Hold hold;
    private LongPressHook hook;
    private SessionKeys sessionKeys;
    private Status shown;

    private final BroadcastReceiver screenReceiver = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) {
            update();
            // The lock state can still be changing when this arrives, so check once more.
            handler.removeCallbacks(recheck);
            handler.postDelayed(recheck, 1500);
        }
    };

    /** Starts the service when it is turned on, and removes it completely when it is not. */
    static void sync(Context c) {
        Intent i = new Intent(c, SkipService.class);
        Status.startFailed = false;
        if (!Settings.of(c).enabled()) {
            c.stopService(i);
            return;
        }
        try {
            c.startForegroundService(i);
        } catch (IllegalStateException e) {
            Status.startFailed = true;
            Log.e("Rockit", "Android refused to start the service", e);
        }
    }

    @Override public void onCreate() {
        super.onCreate();
        settings = Settings.of(this);
        audio = getSystemService(AudioManager.class);
        power = getSystemService(PowerManager.class);
        keyguard = getSystemService(KeyguardManager.class);
        music = new Music(this, handler);
        hold = new Hold(new HandlerTimer(handler), this);
        hook = new LongPressHook(this, handler, hold);
        sessionKeys = new SessionKeys(this, handler, music, hold);
        getSystemService(NotificationManager.class).createNotificationChannel(new NotificationChannel(
                "service", "Background service", NotificationManager.IMPORTANCE_MIN));
        shown = Status.of(this);
        startForeground(1, notification(shown), ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
        IntentFilter f = new IntentFilter(Intent.ACTION_SCREEN_OFF);
        f.addAction(Intent.ACTION_SCREEN_ON);
        f.addAction(Intent.ACTION_USER_PRESENT);
        registerReceiver(screenReceiver, f, RECEIVER_NOT_EXPORTED);
        settings.listen(this::update);
        update();
    }

    @Override public int onStartCommand(Intent i, int flags, int id) {
        if (!settings.enabled()) {
            stopSelf();
            return START_NOT_STICKY;
        }
        update();
        return START_STICKY;
    }

    @Override public void onDestroy() {
        settings.stopListening();
        unregisterReceiver(screenReceiver);
        handler.removeCallbacks(recheck);
        sessionKeys.setRunning(false);
        hook.setRunning(false);
        hold.cancel();
        super.onDestroy();
    }

    @Override public IBinder onBind(Intent i) { return null; }

    private void update() {
        boolean allowed = allowed();
        boolean screenOn = power.isInteractive();
        // Android shows a second volume slider for a session, so use it only with the screen off.
        sessionKeys.setRunning(allowed && !screenOn);
        boolean useHook = allowed && screenOn && Status.of(this) == Status.ON;
        if (!hook.setRunning(useHook)) Status.hookFailed = true;
        Status now = Status.of(this);
        if (now != shown && now != Status.OFF) {
            shown = now;
            getSystemService(NotificationManager.class).notify(1, notification(now));
        }
    }

    private Notification notification(Status s) {
        return new Notification.Builder(this, "service").setSmallIcon(R.drawable.ic_rocket)
                .setContentTitle("Rockit: " + s.title).build();
    }

    // What Hold asks and decides.

    @Override public boolean allowed() {
        return settings.enabled() && (!power.isInteractive()
                || (settings.mode() == Settings.MODE_LOCKED && keyguard.isKeyguardLocked()));
    }

    @Override public boolean canStart() {
        if (allowed()) return music.playing();
        handler.post(recheck); // A button still reached us, so the unlock was noticed late.
        return false;
    }

    @Override public long holdMs() { return settings.holdMs(); }

    @Override public void skip(int direction) {
        boolean next = (direction == Hold.UP) != settings.swapped();
        music.skip(next);
        Haptics.play(this, settings, next);
        Log.i("Rockit", next ? "next" : "previous");
    }

    @Override public void stepVolume(int direction) {
        int step = direction == Hold.UP ? AudioManager.ADJUST_RAISE : AudioManager.ADJUST_LOWER;
        int flags = power.isInteractive() ? AudioManager.FLAG_SHOW_UI : 0;
        // While our session is on top, a general volume change would come straight back to it.
        if (sessionKeys.active()) audio.adjustStreamVolume(AudioManager.STREAM_MUSIC, step, flags);
        else audio.adjustVolume(step, flags);
    }

    private static final class HandlerTimer implements Hold.Timer {
        private final Handler handler;
        private Runnable pending;

        HandlerTimer(Handler handler) { this.handler = handler; }

        @Override public void start(long delayMs, Runnable done) {
            cancel();
            pending = done;
            handler.postDelayed(done, delayMs);
        }

        @Override public void cancel() {
            if (pending != null) handler.removeCallbacks(pending);
            pending = null;
        }
    }
}
