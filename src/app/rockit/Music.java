package app.rockit;

import android.content.Context;
import android.media.AudioManager;
import android.media.AudioPlaybackConfiguration;
import android.os.Handler;
import android.os.SystemClock;
import android.view.KeyEvent;
import java.util.List;

/** The music that is playing. The short silence between two tracks still counts as playing. */
final class Music {
    static final long GAP_MS = 3000;

    private final AudioManager audio;
    private final Handler handler;
    private boolean active;
    private long gapStart = -GAP_MS;
    private Runnable changed;

    private final AudioManager.AudioPlaybackCallback playback =
            new AudioManager.AudioPlaybackCallback() {
        @Override public void onPlaybackConfigChanged(List<AudioPlaybackConfiguration> c) {
            boolean now = audio.isMusicActive();
            if (active && !now) gapStart = SystemClock.uptimeMillis();
            active = now;
            if (changed != null) changed.run();
        }
    };

    Music(Context context, Handler handler) {
        this.handler = handler;
        audio = context.getSystemService(AudioManager.class);
    }

    boolean playing() {
        return audio.getMode() == AudioManager.MODE_NORMAL
                && (audio.isMusicActive() || gapLeft() > 0);
    }

    /** Time until silence stops counting as a gap between tracks. */
    long gapLeft() { return gapLeft(SystemClock.uptimeMillis(), gapStart); }

    static long gapLeft(long now, long gapStart) { return Math.max(0, gapStart + GAP_MS - now); }

    void skip(boolean next) {
        int code = next ? KeyEvent.KEYCODE_MEDIA_NEXT : KeyEvent.KEYCODE_MEDIA_PREVIOUS;
        audio.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, code));
        audio.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, code));
        gapStart = SystemClock.uptimeMillis();
        if (changed != null) changed.run();
    }

    /** Calls back when playback starts, stops or skips. Pass null to stop watching. */
    void watch(Runnable listener) {
        if (changed != null) audio.unregisterAudioPlaybackCallback(playback);
        changed = listener;
        if (listener != null) {
            active = audio.isMusicActive();
            audio.registerAudioPlaybackCallback(playback, handler);
        }
    }
}
