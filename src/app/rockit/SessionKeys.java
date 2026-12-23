package app.rockit;

import android.content.Context;
import android.media.VolumeProvider;
import android.media.session.MediaSession;
import android.media.session.PlaybackState;
import android.os.Handler;
import android.util.Log;

/**
 * Button source for when the screen is off and Android does not report held volume buttons.
 * Android passes each press and release to the media session on top, so this keeps an empty session
 * there while music is playing. It needs no special permission.
 */
final class SessionKeys {
    private final Context context;
    private final Handler handler;
    private final Music music;
    private final Hold hold;
    private boolean running;
    private MediaSession session;

    private final Runnable refresh = this::refresh;

    SessionKeys(Context context, Handler handler, Music music, Hold hold) {
        this.context = context;
        this.handler = handler;
        this.music = music;
        this.hold = hold;
    }

    /** Whether volume buttons currently come here instead of changing the volume. */
    boolean active() { return session != null; }

    void setRunning(boolean run) {
        if (run == running) return;
        running = run;
        music.watch(run ? this::musicChanged : null);
        refresh();
    }

    /** A new track can put the music app back on top, so claim the top again a moment later. */
    private void musicChanged() {
        refresh();
        if (session != null) {
            handler.removeCallbacks(refresh);
            handler.postDelayed(refresh, 1000);
        }
    }

    private void refresh() {
        handler.removeCallbacks(refresh);
        if (!running || !music.playing()) {
            if (session != null) {
                hold.cancel();
                session.release();
                session = null;
                Log.i("Rockit", "session=false");
            }
            return;
        }
        if (session == null) {
            hold.cancel();
            session = new MediaSession(context, "Rockit");
            session.setCallback(new MediaSession.Callback() {}, handler);
            session.setPlaybackToRemote(new VolumeProvider(VolumeProvider.VOLUME_CONTROL_RELATIVE, 100, 50) {
                // 1 or -1 when a button goes down, and 0 when it is released.
                @Override public void onAdjustVolume(int direction) {
                    if (direction == 0) hold.released();
                    else hold.pressed(direction > 0 ? Hold.UP : Hold.DOWN, 0);
                }
            });
            session.setActive(true);
            Log.i("Rockit", "session=true");
        }
        // Unlike "playing", this state moves the session to the top every time it is set.
        session.setPlaybackState(new PlaybackState.Builder()
                .setState(PlaybackState.STATE_FAST_FORWARDING, 0, 1f).build());
        // If this is only a gap between tracks, look again when it should be over.
        long gap = music.gapLeft();
        if (gap > 0) handler.postDelayed(refresh, gap + 50);
    }
}
