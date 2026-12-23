package app.rockit;

import android.content.Context;
import android.content.SharedPreferences;
import android.view.ViewConfiguration;

/** Every setting with its default and limits. Callers only see usable values. */
final class Settings {
    static final int MODE_LOCKED = 0, MODE_SCREEN_OFF = 1;
    static final int VIBE_OFF = 0, VIBE_SINGLE = 1, VIBE_LONG = 2, VIBE_COUNT = 3;
    static final int TICKS_MAX = 5;
    static final int THEME_SYSTEM = 0, THEME_LIGHT = 1, THEME_DARK = 2;
    static final int HOLD_MAX = 1500, HOLD_STEP = 50;

    private final SharedPreferences store;
    private final int holdMin;
    /** Kept here because Android itself only holds listeners weakly. */
    private SharedPreferences.OnSharedPreferenceChangeListener listener;

    static Settings of(Context c) {
        return new Settings(c.getSharedPreferences("settings", Context.MODE_PRIVATE),
                ViewConfiguration.getLongPressTimeout());
    }

    Settings(SharedPreferences store, int systemLongPressMs) {
        this.store = store;
        // Android reports a held key only after its own long-press time, so that is the minimum.
        holdMin = Math.min(HOLD_MAX, (systemLongPressMs + HOLD_STEP - 1) / HOLD_STEP * HOLD_STEP);
    }

    boolean enabled() { return store.getBoolean("enabled", true); }
    void setEnabled(boolean on) { store.edit().putBoolean("enabled", on).apply(); }

    boolean swapped() { return store.getBoolean("swap", false); }
    void setSwapped(boolean on) { store.edit().putBoolean("swap", on).apply(); }

    int mode() { return choice("mode", MODE_LOCKED, MODE_SCREEN_OFF); }
    void setMode(int mode) { store.edit().putInt("mode", mode).apply(); }

    int vibration() { return choice("vibe", VIBE_SINGLE, VIBE_COUNT); }
    void setVibration(int style) { store.edit().putInt("vibe", style).apply(); }

    /** How many ticks {@link #VIBE_COUNT} plays for each direction. */
    int ticks(boolean next) {
        return Math.min(TICKS_MAX, Math.max(1, store.getInt(ticksKey(next), next ? 2 : 3)));
    }
    void setTicks(boolean next, int count) { store.edit().putInt(ticksKey(next), count).apply(); }
    private static String ticksKey(boolean next) { return next ? "ticksNext" : "ticksPrevious"; }

    int theme() { return choice("theme", THEME_SYSTEM, THEME_DARK); }
    void setTheme(int theme) { store.edit().putInt("theme", theme).apply(); }

    int holdMin() { return holdMin; }
    int holdMs() { return Math.min(HOLD_MAX, Math.max(holdMin, store.getInt("hold", 500))); }
    void setHoldMs(int ms) { store.edit().putInt("hold", ms).apply(); }

    void listen(Runnable changed) {
        stopListening();
        listener = (s, key) -> changed.run();
        store.registerOnSharedPreferenceChangeListener(listener);
    }

    void stopListening() {
        if (listener != null) store.unregisterOnSharedPreferenceChangeListener(listener);
        listener = null;
    }

    private int choice(String key, int def, int max) {
        int v = store.getInt(key, def);
        return v < 0 || v > max ? def : v;
    }
}
