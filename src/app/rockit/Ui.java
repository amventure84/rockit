package app.rockit;

import android.app.Activity;
import android.content.res.ColorStateList;
import android.graphics.Insets;
import android.graphics.Typeface;
import android.graphics.drawable.ClipDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.graphics.drawable.RippleDrawable;
import android.graphics.drawable.StateListDrawable;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.RelativeSizeSpan;
import android.text.style.StyleSpan;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;
import java.util.function.IntConsumer;

/** One page of the app and the pieces it is built from: cards, options, switches and sliders. */
final class Ui {
    private static final int[] CHECKED = {android.R.attr.state_checked}, ANY = {};
    private static final int BIG = 28, SMALL = 6;

    final LinearLayout page;
    private final Activity activity;

    Ui(Activity activity) {
        this.activity = activity;
        page = new LinearLayout(activity);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(16), dp(16), dp(16), dp(24));
        ScrollView scroll = new ScrollView(activity);
        scroll.setId(R.id.scroll); // Lets Android remember the scroll position.
        scroll.setVerticalScrollBarEnabled(false);
        scroll.addView(page);
        // The scrolling area ends at the system bars, so nothing ever slides underneath them.
        FrameLayout frame = new FrameLayout(activity);
        frame.addView(scroll);
        frame.setOnApplyWindowInsetsListener((v, in) -> {
            Insets s = in.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
            v.setPadding(s.left, s.top, s.right, s.bottom);
            return WindowInsets.CONSUMED;
        });
        activity.setContentView(frame);
    }

    TextView title(String text) {
        TextView t = text(text, 40, 700, R.color.on_surface);
        t.setPadding(dp(8), dp(16), dp(8), dp(24));
        t.setAccessibilityHeading(true);
        page.addView(t);
        return t;
    }

    void section(String text) {
        TextView t = text(text, 14, 600, R.color.primary);
        t.setPadding(dp(8), dp(24), dp(8), dp(10));
        t.setAccessibilityHeading(true);
        page.addView(t);
    }

    /** A small caption for the control under it. */
    View label(String text) {
        TextView t = text(text, 14, 400, R.color.on_surface_dim);
        t.setPadding(dp(8), dp(14), dp(8), dp(8));
        page.addView(t);
        return t;
    }

    LinearLayout card(boolean horizontal, Drawable background) {
        LinearLayout c = new LinearLayout(activity);
        c.setOrientation(horizontal ? LinearLayout.HORIZONTAL : LinearLayout.VERTICAL);
        if (horizontal) c.setGravity(Gravity.CENTER_VERTICAL);
        c.setPadding(dp(20), dp(18), dp(20), dp(18));
        c.setBackground(background);
        page.addView(c, new LinearLayout.LayoutParams(-1, -2));
        return c;
    }

    TextView text(CharSequence s, int sp, int weight, int color) {
        TextView t = new TextView(activity);
        t.setText(s);
        t.setTextSize(sp);
        t.setTypeface(Typeface.create(t.getTypeface(), weight, false));
        t.setTextColor(activity.getColor(color));
        return t;
    }

    ImageView icon(int drawable, int sizeDp, int color) {
        ImageView i = new ImageView(activity);
        i.setImageResource(drawable);
        i.setImageTintList(ColorStateList.valueOf(activity.getColor(color)));
        i.setLayoutParams(new LinearLayout.LayoutParams(dp(sizeDp), dp(sizeDp)));
        return i;
    }

    /** A title with a smaller description under it. */
    static CharSequence twoLines(String title, String detail) {
        SpannableString s = new SpannableString(title + "\n" + detail);
        s.setSpan(new StyleSpan(Typeface.BOLD), 0, title.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        s.setSpan(new RelativeSizeSpan(0.85f), title.length(), s.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        return s;
    }

    /** A connected list where the chosen row is filled and fully rounded. */
    void options(int current, IntConsumer picked, CharSequence... labels) {
        choices(false, current, picked, labels);
    }

    /** The same as {@link #options}, side by side. */
    View segments(int current, IntConsumer picked, CharSequence... labels) {
        return choices(true, current, picked, labels);
    }

    private View choices(boolean row, int current, IntConsumer picked, CharSequence... labels) {
        RadioGroup g = new RadioGroup(activity);
        g.setOrientation(row ? LinearLayout.HORIZONTAL : LinearLayout.VERTICAL);
        ColorStateList color = new ColorStateList(new int[][]{CHECKED, ANY},
                new int[]{activity.getColor(R.color.on_primary), activity.getColor(R.color.on_surface)});
        for (int i = 0; i < labels.length; i++) {
            boolean first = i == 0, last = i == labels.length - 1;
            RadioButton r = new RadioButton(activity);
            r.setId(i + 1);
            r.setSaveEnabled(false); // Settings holds the choice. These IDs repeat on the page.
            r.setText(labels[i]);
            r.setTextSize(16);
            r.setTextColor(color);
            r.setButtonDrawable(null);
            r.setPadding(dp(20), dp(14), dp(20), dp(14));
            r.setMinHeight(dp(row ? 56 : 64));
            StateListDrawable bg = new StateListDrawable();
            bg.addState(CHECKED, shape(R.color.primary, BIG, BIG, BIG, BIG));
            bg.addState(ANY, row
                    ? shape(R.color.card, first ? BIG : SMALL, last ? BIG : SMALL, last ? BIG : SMALL, first ? BIG : SMALL)
                    : shape(R.color.card, first ? BIG : SMALL, first ? BIG : SMALL, last ? BIG : SMALL, last ? BIG : SMALL));
            r.setBackground(ripple(bg));
            RadioGroup.LayoutParams lp = new RadioGroup.LayoutParams(row ? 0 : -1, row ? -1 : -2, row ? 1 : 0);
            if (row) {
                r.setGravity(Gravity.CENTER);
                if (!first) lp.setMarginStart(dp(4));
            } else {
                r.setGravity(Gravity.CENTER_VERTICAL);
                r.setCompoundDrawablesRelativeWithIntrinsicBounds(null, null, checkMark(), null);
                if (!first) lp.topMargin = dp(4);
            }
            g.addView(r, lp);
        }
        g.check(current + 1);
        g.setOnCheckedChangeListener((group, id) -> picked.accept(id - 1));
        page.addView(g);
        return g;
    }

    private Drawable checkMark() {
        StateListDrawable d = new StateListDrawable();
        Drawable check = activity.getDrawable(R.drawable.ic_check).mutate();
        check.setTint(activity.getColor(R.color.on_primary));
        d.addState(CHECKED, check);
        GradientDrawable empty = new GradientDrawable();
        empty.setSize(dp(24), dp(24));
        d.addState(ANY, empty);
        return d;
    }

    /** A Material switch. The caller adds it to a card. */
    Switch toggle(boolean on, String description) {
        Switch s = new Switch(activity);
        StateListDrawable track = new StateListDrawable();
        track.addState(CHECKED, sized(shape(R.color.primary, 16, 16, 16, 16), 52, 32));
        GradientDrawable off = sized(shape(R.color.track, 16, 16, 16, 16), 52, 32);
        off.setStroke(dp(2), activity.getColor(R.color.outline));
        track.addState(ANY, off);
        StateListDrawable thumb = new StateListDrawable();
        thumb.addState(CHECKED, thumb(R.color.on_primary, 24));
        thumb.addState(ANY, thumb(R.color.outline, 16));
        s.setTrackDrawable(track);
        s.setThumbDrawable(thumb);
        s.setTrackTintList(null);
        s.setThumbTintList(null);
        s.setSwitchMinWidth(dp(52));
        s.setBackground(null);
        s.setChecked(on);
        s.setContentDescription(description);
        return s;
    }

    /** A circle centered in a 32 dp square, the height of the switch. */
    private Drawable thumb(int color, int size) {
        int r = size / 2, gap = dp((32 - size) / 2);
        LayerDrawable d = new LayerDrawable(new Drawable[]{sized(shape(color, r, r, r, r), size, size)});
        d.setLayerInset(0, gap, gap, gap, gap);
        return d;
    }

    /** A thick slider with a bar as its handle. */
    SeekBar slider(int max, int value) {
        SeekBar b = new SeekBar(activity);
        ClipDrawable filled = new ClipDrawable(shape(R.color.primary, 8, 8, 8, 8), Gravity.START, ClipDrawable.HORIZONTAL);
        LayerDrawable d = new LayerDrawable(new Drawable[]{shape(R.color.slider_track, 8, 8, 8, 8), filled});
        d.setId(0, android.R.id.background);
        d.setId(1, android.R.id.progress);
        b.setProgressDrawable(d);
        b.setProgressTintList(null);
        b.setProgressBackgroundTintList(null);
        b.setMinHeight(dp(16));
        b.setMaxHeight(dp(16));
        b.setThumb(sized(shape(R.color.primary, 3, 3, 3, 3), 6, 40));
        b.setThumbTintList(null);
        b.setThumbOffset(0);
        b.setSplitTrack(false);
        b.setBackground(null);
        b.setPadding(0, 0, 0, 0);
        b.setMax(max);
        b.setProgress(value);
        return b;
    }

    Drawable rounded(int color) { return shape(color, BIG, BIG, BIG, BIG); }

    Drawable ripple(Drawable content) {
        return new RippleDrawable(ColorStateList.valueOf(activity.getColor(R.color.on_surface) & 0x1FFFFFFF),
                content, rounded(R.color.card));
    }

    /** Corner sizes run clockwise from the top left. */
    private GradientDrawable shape(int color, int a, int b, int c, int d) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(activity.getColor(color));
        g.setCornerRadii(new float[]{dp(a), dp(a), dp(b), dp(b), dp(c), dp(c), dp(d), dp(d)});
        return g;
    }

    private GradientDrawable sized(GradientDrawable g, int w, int h) {
        g.setSize(dp(w), dp(h));
        return g;
    }

    void space(int dp) { page.addView(new View(activity), new LinearLayout.LayoutParams(-1, dp(dp))); }

    int dp(int v) { return Math.round(v * activity.getResources().getDisplayMetrics().density); }
}
