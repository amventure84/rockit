package app.rockit;

import android.content.Context;
import android.os.VibrationAttributes;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.os.VibratorManager;

/** The vibration that confirms a skip. */
final class Haptics {
    private static final int TICK_MS = 12, COUNT_GAP_MS = 90;
    /** Close enough together to feel like one long vibration, without the buzz of the motor. */
    private static final int LONG_TICKS = 5, LONG_GAP_MS = 25;

    static void play(Context c, Settings settings, boolean next) {
        Vibrator v = c.getSystemService(VibratorManager.class).getDefaultVibrator();
        VibrationEffect effect = switch (settings.vibration()) {
            case Settings.VIBE_SINGLE -> VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK);
            case Settings.VIBE_LONG -> ticks(v, LONG_TICKS, LONG_GAP_MS);
            case Settings.VIBE_COUNT -> ticks(v, settings.ticks(next), COUNT_GAP_MS);
            default -> null;
        };
        if (effect == null) return;
        v.vibrate(effect, VibrationAttributes.createForUsage(VibrationAttributes.USAGE_HARDWARE_FEEDBACK));
    }

    private static VibrationEffect ticks(Vibrator v, int count, int gapMs) {
        if (v.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_CLICK)) {
            VibrationEffect.Composition clicks = VibrationEffect.startComposition();
            for (int i = 0; i < count; i++) {
                clicks.addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.8f, i == 0 ? 0 : gapMs);
            }
            return clicks.compose();
        }
        long[] timing = new long[count * 2]; // Pairs of pause and vibration.
        for (int i = 0; i < count; i++) {
            timing[i * 2] = i == 0 ? 0 : gapMs;
            timing[i * 2 + 1] = TICK_MS;
        }
        return VibrationEffect.createWaveform(timing, -1);
    }

    private Haptics() {}
}
