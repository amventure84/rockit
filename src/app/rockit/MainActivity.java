package app.rockit;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.os.Bundle;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;

/** The first page: on or off, and when it works. */
public final class MainActivity extends Activity {
    private Ui ui;
    private Settings settings;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        settings = Settings.of(this);
        MoreActivity.applyTheme(this, settings.theme());
        ui = new Ui(this);
    }

    @Override protected void onResume() {
        super.onResume();
        SkipService.sync(this);
        build();
    }

    private void build() {
        ui.page.removeAllViews();
        ui.title("Rockit");
        power();
        ui.section("Works when");
        ui.options(settings.mode(), mode -> {
            settings.setMode(mode);
            build();
        }, Ui.twoLines("Phone is locked", "Screen on or off"),
                Ui.twoLines("Screen is off", "Only while the display is dark"));
        note();
        more();
    }

    private void power() {
        boolean on = settings.enabled();
        int color = on ? R.color.on_hero : R.color.on_surface;
        LinearLayout card = ui.card(true, ui.ripple(ui.rounded(on ? R.color.hero : R.color.card)));
        card.setMinimumHeight(ui.dp(136));
        ImageView rocket = ui.icon(R.drawable.ic_rocket, 48, color);
        card.addView(rocket);
        LinearLayout words = new LinearLayout(this);
        words.setOrientation(LinearLayout.VERTICAL);
        words.addView(ui.text(on ? "On" : "Off", 32, 700, color));
        words.addView(ui.text("Hold volume buttons to change tracks", 14, 400, color));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
        lp.setMarginStart(ui.dp(16));
        lp.setMarginEnd(ui.dp(12));
        card.addView(words, lp);
        Switch s = ui.toggle(on, "Hold volume buttons to change tracks");
        s.setOnCheckedChangeListener((v, now) -> {
            settings.setEnabled(now);
            SkipService.sync(this);
            v.postDelayed(this::build, 200); // Let the switch finish sliding.
        });
        card.addView(s);
        card.setOnClickListener(v -> s.toggle());
    }

    /** Explains what is missing, but only when it affects the chosen setting. */
    private void note() {
        Status status = Status.of(this);
        boolean lockScreenOnly = status == Status.NO_PERMISSION || status == Status.HOOK_BROKEN;
        if (status.detail.isEmpty() || (lockScreenOnly && settings.mode() != Settings.MODE_LOCKED)) return;
        ui.space(12);
        LinearLayout card = ui.card(false, ui.rounded(R.color.card));
        card.addView(ui.text(status.title, 16, 600, R.color.on_surface));
        TextView detail = ui.text(status.detail, 14, 400, R.color.on_surface_dim);
        detail.setPadding(0, ui.dp(4), 0, 0);
        card.addView(detail);
        if (status != Status.NO_PERMISSION) return;
        String command = "adb shell pm grant " + getPackageName() + " " + Status.PERMISSION;
        TextView code = ui.text(command, 13, 400, R.color.on_surface);
        code.setTypeface(android.graphics.Typeface.MONOSPACE);
        code.setPadding(0, ui.dp(12), 0, ui.dp(12));
        code.setTextIsSelectable(true);
        card.addView(code);
        TextView copy = ui.text("Copy command", 14, 600, R.color.on_primary);
        copy.setBackground(ui.ripple(ui.rounded(R.color.primary)));
        copy.setPadding(ui.dp(20), ui.dp(14), ui.dp(20), ui.dp(14));
        copy.setOnClickListener(v -> getSystemService(ClipboardManager.class)
                .setPrimaryClip(ClipData.newPlainText("adb command", command)));
        card.addView(copy, new LinearLayout.LayoutParams(-2, -2));
    }

    private void more() {
        ui.space(24);
        LinearLayout card = ui.card(true, ui.ripple(ui.rounded(R.color.card)));
        card.addView(ui.text(Ui.twoLines("Other settings", "Hold time, vibration, buttons and theme"), 16, 400,
                R.color.on_surface), new LinearLayout.LayoutParams(0, -2, 1));
        card.addView(ui.icon(R.drawable.ic_forward, 24, R.color.on_surface_dim));
        card.setOnClickListener(v -> startActivity(new Intent(this, MoreActivity.class)));
    }
}
