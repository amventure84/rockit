package app.rockit;

/**
 * Decides whether a volume button press is a skip or a volume step. Every button source feeds this
 * one class, so the rules are the same with the screen on or off. It uses no Android classes.
 */
final class Hold {
    static final int UP = 1, DOWN = -1;

    interface Timer {
        void start(long delayMs, Runnable done);
        void cancel();
    }

    interface Actions {
        /** Whether a new press may become a skip: allowed right now, and music is playing. */
        boolean canStart();
        /** Whether skipping is still allowed (for example, not unlocked in the meantime). */
        boolean allowed();
        long holdMs();
        void skip(int direction);
        void stepVolume(int direction);
    }

    private final Timer timer;
    private final Actions actions;
    /** Button being timed, or already used for a skip. 0 when none. */
    private int button;
    private boolean timing;

    Hold(Timer timer, Actions actions) {
        this.timer = timer;
        this.actions = actions;
    }

    /** A button is down. Repeats are fine. heldMs is how long it has been down already. */
    void pressed(int direction, long heldMs) {
        if (direction == button) return;
        cancel();
        if (!actions.canStart()) {
            actions.stepVolume(direction);
            return;
        }
        button = direction;
        timing = true;
        timer.start(Math.max(0, actions.holdMs() - heldMs), this::timeReached);
    }

    void released() {
        int step = timing ? button : 0;
        cancel();
        if (step != 0) actions.stepVolume(step);
    }

    /** Forgets the current press without doing anything. */
    void cancel() {
        timer.cancel();
        button = 0;
        timing = false;
    }

    private void timeReached() {
        int direction = button;
        timing = false;
        if (actions.allowed()) {
            actions.skip(direction);
        } else {
            button = 0;
            actions.stepVolume(direction);
        }
    }
}
