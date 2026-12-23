package app.rockit;

import android.content.Context;
import android.media.AudioManager;
import android.media.session.MediaSessionManager;
import android.os.Handler;
import android.os.SystemClock;
import android.util.Log;
import android.view.KeyEvent;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;

/**
 * Button source for the lock screen: Android's hidden long-press listener. It needs the permission
 * that is granted over adb, and Android does not report real holds to it while the screen is off.
 */
final class LongPressHook {
    private static final String TYPE =
            "android.media.session.MediaSessionManager$OnVolumeKeyLongPressListener";

    private final Context context;
    private final Handler handler;
    private final Hold hold;
    private boolean set;

    LongPressHook(Context context, Handler handler, Hold hold) {
        this.context = context;
        this.handler = handler;
        this.hold = hold;
    }

    static boolean exists() {
        try {
            return method() != null;
        } catch (ReflectiveOperationException | RuntimeException e) {
            return false;
        }
    }

    private static Method method() throws ReflectiveOperationException {
        return MediaSessionManager.class.getMethod("setOnVolumeKeyLongPressListener",
                Class.forName(TYPE), Handler.class);
    }

    /** Returns false when Android refused. */
    boolean setRunning(boolean run) {
        if (run == set) return true;
        hold.cancel();
        try {
            method().invoke(context.getSystemService(MediaSessionManager.class),
                    run ? listener() : null, run ? handler : null);
            set = run;
            Log.i("Rockit", "lock screen hook=" + run);
            return true;
        } catch (ReflectiveOperationException | RuntimeException e) {
            set = false;
            Log.e("Rockit", "Could not change the volume key listener", e);
            return false;
        }
    }

    private Object listener() throws ClassNotFoundException {
        Class<?> type = Class.forName(TYPE);
        return Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[]{type},
                (self, m, args) -> {
                    switch (m.getName()) {
                        case "onVolumeKeyLongPress": onKey((KeyEvent) args[0]); return null;
                        case "equals": return self == args[0];
                        case "hashCode": return System.identityHashCode(self);
                        default: return "RockitListener";
                    }
                });
    }

    /** Called from the moment Android considers the key held, then for repeats and the release. */
    private void onKey(KeyEvent e) {
        int key = e.getKeyCode();
        boolean down = e.getAction() == KeyEvent.ACTION_DOWN;
        if (key == KeyEvent.KEYCODE_VOLUME_UP || key == KeyEvent.KEYCODE_VOLUME_DOWN) {
            if (down) {
                hold.pressed(key == KeyEvent.KEYCODE_VOLUME_UP ? Hold.UP : Hold.DOWN,
                        SystemClock.uptimeMillis() - e.getDownTime());
            } else {
                hold.released();
            }
        } else if (down && e.getRepeatCount() <= 1) {
            context.getSystemService(AudioManager.class).adjustVolume(
                    AudioManager.ADJUST_TOGGLE_MUTE, AudioManager.FLAG_SHOW_UI);
        }
    }
}
