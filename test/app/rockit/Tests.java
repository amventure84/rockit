package app.rockit;

import android.content.SharedPreferences;
import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.Map;

/** Runs on the PC as part of build.sh. No phone and no test library needed. */
public final class Tests {
    /** Records what Hold does, with a clock that moves only when told to. */
    private static final class Phone implements Hold.Timer, Hold.Actions {
        final Hold hold = new Hold(this, this);
        final StringBuilder log = new StringBuilder();
        boolean allowed = true, music = true;
        long now, due = -1;
        Runnable pending;

        @Override public void start(long delay, Runnable done) { due = now + delay; pending = done; }
        @Override public void cancel() { due = -1; pending = null; }
        @Override public boolean canStart() { return allowed && music; }
        @Override public boolean allowed() { return allowed; }
        @Override public long holdMs() { return 600; }
        @Override public void skip(int d) { log.append(d > 0 ? "NEXT " : "PREV "); }
        @Override public void stepVolume(int d) { log.append(d > 0 ? "+ " : "- "); }

        Phone press(int d) { hold.pressed(d, 0); return this; }
        Phone release() { hold.released(); return this; }
        Phone wait(int ms) {
            now += ms;
            if (pending != null && now >= due) { Runnable r = pending; pending = null; r.run(); }
            return this;
        }
        void did(String expected) { check(expected, log.toString().trim()); }
    }

    private static int count;

    static void check(Object expected, Object actual) {
        count++;
        if (!expected.equals(actual)) {
            throw new AssertionError("expected <" + expected + "> but was <" + actual + ">");
        }
    }

    public static void main(String[] a) {
        hold();
        settings();
        status();
        check(3000L, Music.gapLeft(1000, 1000));
        check(1L, Music.gapLeft(3999, 1000));
        check(0L, Music.gapLeft(9000, 1000));
        System.out.println(count + " checks passed");
    }

    private static void hold() {
        int up = Hold.UP, down = Hold.DOWN;
        new Phone().press(up).wait(100).release().did("+");
        new Phone().press(down).wait(599).release().did("-");
        new Phone().press(up).wait(600).wait(500).release().did("NEXT");
        new Phone().press(down).wait(700).press(down).press(down).wait(900).release().did("PREV");
        new Phone().press(up).wait(300).press(up).wait(300).release().did("NEXT");
        new Phone().press(up).wait(600).release().press(up).wait(600).release().did("NEXT NEXT");
        new Phone().press(up).wait(200).press(down).wait(600).release().did("PREV");
        new Phone().press(up).wait(600).release().press(up).wait(600).release().did("NEXT NEXT");
        new Phone().release().did("");

        Phone held = new Phone();
        held.hold.pressed(up, 500); // Android reports the hold only after 500 ms.
        held.wait(100).release().did("NEXT");

        Phone unlocked = new Phone();
        unlocked.allowed = false;
        unlocked.press(up).press(up).press(up).wait(900).release().did("+ + +");

        Phone unlockedMidHold = new Phone().press(up).wait(300);
        unlockedMidHold.allowed = false;
        unlockedMidHold.wait(300).press(up).release().did("+ +");

        Phone silent = new Phone();
        silent.music = false;
        silent.press(down).wait(900).release().did("-");

        Phone cancelled = new Phone().press(up).wait(100);
        cancelled.hold.cancel();
        cancelled.wait(900).release().did("");
    }

    private static void settings() {
        Map<String, Object> m = new HashMap<>();
        Settings s = new Settings(store(m), 500);
        check(true, s.enabled());
        check(false, s.swapped());
        check(Settings.MODE_LOCKED, s.mode());
        check(Settings.VIBE_SINGLE, s.vibration());
        check(500, s.holdMs());
        m.put("mode", 2);
        check(Settings.MODE_LOCKED, s.mode()); // Unknown values fall back to the default.
        m.put("mode", 1);
        check(Settings.MODE_SCREEN_OFF, s.mode());
        m.put("vibe", 99);
        check(Settings.VIBE_SINGLE, s.vibration());
        check(2, s.ticks(true));
        check(3, s.ticks(false));
        m.put("ticksNext", 5);
        m.put("ticksPrevious", 1);
        check(5, s.ticks(true));
        check(1, s.ticks(false));
        m.put("ticksNext", 99);
        m.put("ticksPrevious", 0);
        check(Settings.TICKS_MAX, s.ticks(true));
        check(1, s.ticks(false));
        m.put("hold", 9999);
        check(Settings.HOLD_MAX, s.holdMs());
        m.put("hold", 100);
        check(500, s.holdMs());
        check(450, new Settings(store(m), 401).holdMin());
    }

    private static void status() {
        check(Status.OFF, Status.decide(false, true, true, false));
        check(Status.NOT_STARTED, Status.decide(true, true, true, true));
        check(Status.HOOK_BROKEN, Status.decide(true, false, true, false));
        check(Status.NO_PERMISSION, Status.decide(true, false, false, true));
        check(Status.ON, Status.decide(true, false, true, true));
    }

    private static SharedPreferences store(Map<String, Object> m) {
        return (SharedPreferences) Proxy.newProxyInstance(Tests.class.getClassLoader(),
                new Class<?>[]{SharedPreferences.class},
                (self, method, args) -> m.getOrDefault((String) args[0], args[1]));
    }
}
