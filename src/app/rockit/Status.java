package app.rockit;

import android.content.Context;
import android.content.pm.PackageManager;

/** What the app can really do right now. The screen, tile and notification all read it here. */
enum Status {
    OFF("Off", ""),
    ON("On", ""),
    /** The adb permission is optional. Without it, holds skip only while the screen is off. */
    NO_PERMISSION("On, screen off only", "Holding skips tracks while the screen is off. To also skip on "
            + "the lock screen with the screen on, run this once from a PC:"),
    /** An Android update removed or blocked the hidden hook. */
    HOOK_BROKEN("On, screen off only", "This Android version does not allow skipping on the lock screen "
            + "with the screen on. Holding still skips while the screen is off."),
    NOT_STARTED("Not running", "Android did not let the app start. Open the app to start it.");

    static final String PERMISSION = "android.permission.SET_VOLUME_KEY_LONG_PRESS_LISTENER";

    /** Set when something failed while running. Cleared when the app's process restarts. */
    static volatile boolean hookFailed, startFailed;

    final String title, detail;

    Status(String title, String detail) {
        this.title = title;
        this.detail = detail;
    }

    static Status of(Context c) {
        return decide(Settings.of(c).enabled(), startFailed, granted(c),
                LongPressHook.exists() && !hookFailed);
    }

    static Status decide(boolean enabled, boolean startFailed, boolean granted, boolean hookWorks) {
        if (!enabled) return OFF;
        if (startFailed) return NOT_STARTED;
        if (!hookWorks) return HOOK_BROKEN;
        return granted ? ON : NO_PERMISSION;
    }

    private static boolean granted(Context c) {
        return c.checkSelfPermission(PERMISSION) == PackageManager.PERMISSION_GRANTED;
    }
}
