package app.rockit;

import android.app.Activity;
import android.app.UiModeManager;
import android.content.Context;
import android.os.Bundle;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;

/** The second page: everything that already has a sensible default. */
public final class MoreActivity extends Activity {
    private Ui ui;
    private Settings settings;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        settings = Settings.of(this);
        ui = new Ui(this);
        ImageView back = ui.icon(R.drawable.ic_back, 48, R.color.on_surface);
        back.setPadding(ui.dp(12), ui.dp(12), ui.dp(12), ui.dp(12));
        back.setBackground(ui.ripple(ui.rounded(R.color.card)));
        back.setContentDescription("Back");
        back.setOnClickListener(v -> finish());
        ui.page.addView(back);
        ui.title("Other settings").setTextSize(32);
        holdTime();
        vibration();
        buttons();
        ui.section("Theme");
        ui.segments(settings.theme(), this::pickTheme, "System", "Light", "Dark");
    }

    private void holdTime() {
        int min = settings.holdMin(), step = Settings.HOLD_STEP;
        LinearLayout card = ui.card(false, ui.rounded(R.color.card));
        card.addView(ui.text("Hold time", 14, 600, R.color.primary));
        LinearLayout number = new LinearLayout(this);
        number.setGravity(Gravity.BOTTOM);
        TextView value = ui.text(String.valueOf(settings.holdMs()), 48, 700, R.color.on_surface);
        number.addView(value);
        TextView unit = ui.text("ms", 18, 600, R.color.on_surface_dim);
        unit.setPadding(ui.dp(6), 0, 0, ui.dp(10));
        number.addView(unit);
        card.addView(number);
        SeekBar bar = ui.slider((Settings.HOLD_MAX - min) / step, (settings.holdMs() - min) / step);
        bar.setContentDescription("Hold time");
        bar.setStateDescription(settings.holdMs() + " milliseconds");
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar s, int p, boolean user) {
                int ms = min + p * step;
                value.setText(String.valueOf(ms));
                s.setStateDescription(ms + " milliseconds");
                if (!user) return;
                settings.setHoldMs(ms);
                s.performHapticFeedback(HapticFeedbackConstants.SEGMENT_TICK);
            }
            @Override public void onStartTrackingTouch(SeekBar s) {}
            @Override public void onStopTrackingTouch(SeekBar s) {}
        });
        card.addView(bar, new LinearLayout.LayoutParams(-1, ui.dp(56)));
    }

    private void vibration() {
        ui.section("Vibration");
        View[] ticks = new View[4];
        ui.options(settings.vibration(), style -> {
            settings.setVibration(style);
            show(ticks, style == Settings.VIBE_COUNT);
            Haptics.play(this, settings, true);
        }, Ui.twoLines("Off", "Skip silently"), Ui.twoLines("Single", "One short tick"),
                Ui.twoLines("Long", "Five fast ticks"), Ui.twoLines("Count", "Pick 1 to 5 ticks for each direction"));
        ticks[0] = ui.label("Ticks for next track");
        ticks[1] = tickPicker(true);
        ticks[2] = ui.label("Ticks for previous track");
        ticks[3] = tickPicker(false);
        show(ticks, settings.vibration() == Settings.VIBE_COUNT);
    }

    private View tickPicker(boolean next) {
        String[] numbers = new String[Settings.TICKS_MAX];
        for (int i = 0; i < numbers.length; i++) numbers[i] = String.valueOf(i + 1);
        return ui.segments(settings.ticks(next) - 1, i -> {
            settings.setTicks(next, i + 1);
            Haptics.play(this, settings, next);
        }, numbers);
    }

    private static void show(View[] views, boolean visible) {
        for (View v : views) v.setVisibility(visible ? View.VISIBLE : View.GONE);
    }

    private void buttons() {
        ui.section("Buttons");
        LinearLayout card = ui.card(true, ui.ripple(ui.rounded(R.color.card)));
        card.addView(ui.text(Ui.twoLines("Swap buttons", "Volume down skips forward"), 16, 400,
                R.color.on_surface), new LinearLayout.LayoutParams(0, -2, 1));
        Switch s = ui.toggle(settings.swapped(), "Swap buttons");
        s.setOnCheckedChangeListener((v, on) -> settings.setSwapped(on));
        card.addView(s);
        card.setOnClickListener(v -> s.toggle());
    }

    private void pickTheme(int theme) {
        settings.setTheme(theme);
        applyTheme(this, theme);
    }

    /** Android remembers this too. Also called when the app opens, so the two can't disagree. */
    static void applyTheme(Context c, int theme) {
        c.getSystemService(UiModeManager.class).setApplicationNightMode(
                theme == Settings.THEME_LIGHT ? UiModeManager.MODE_NIGHT_NO
                : theme == Settings.THEME_DARK ? UiModeManager.MODE_NIGHT_YES
                : UiModeManager.MODE_NIGHT_AUTO);
    }
}
