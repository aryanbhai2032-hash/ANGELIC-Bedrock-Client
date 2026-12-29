package org.levimc.launcher.core.mods.inbuilt.overlay;

import android.content.Context;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ClipDrawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Build;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.SeekBar;
import android.widget.TextView;

import androidx.appcompat.view.ContextThemeWrapper;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import org.levimc.launcher.R;

final class ModMenuTheme {
    // Cosmic Bloom v2.0.0 presets first (index 0 = Cosmic Bloom default)
    static final String[] PRESETS = {
            "Cosmic Bloom", "Midnight Purple", "Electric Blue", "Magenta Eclipse", "Original ANGELIC",
            "Graphite", "Ocean", "Forest", "Rose"
    };
    static final String[] PRESET_IDS = {
            "cosmic_bloom", "midnight_purple", "electric_blue", "magenta_eclipse", "original_angelic",
            "graphite", "ocean", "forest", "rose"
    };
    // Tuple: { surface, sidebar, raised/card, selected/elevated, border, text, secondary, accent }
    private static final int[][] DARK_COLORS = {
            // 0: Cosmic Bloom (strict spec palette)
            {0xFF09070F, 0xFF100B1C, 0xFF171126, 0xFF211638, 0xFF40305C, 0xFFF7F2FF, 0xFFAAA0BE, 0xFF803BFF},
            // 1: Midnight Purple
            {0xFF070511, 0xFF0D0820, 0xFF140E2E, 0xFF1F1644, 0xFF3E2E6E, 0xFFF3EEFF, 0xFFA296C6, 0xFF9E5CFF},
            // 2: Electric Blue
            {0xFF060912, 0xFF0B1120, 0xFF111A30, 0xFF1A2848, 0xFF2F4774, 0xFFF0F6FF, 0xFF99AFCB, 0xFF287BFF},
            // 3: Magenta Eclipse
            {0xFF0E0510, 0xFF17091B, 0xFF210F27, 0xFF301739, 0xFF5B2F68, 0xFFFFF0FA, 0xFFC19EC2, 0xFFE044FF},
            // 4: Original ANGELIC
            {0xFF05060C, 0xFF0C1020, 0xFF13182B, 0xFF1D2340, 0xFF3A4266, 0xFFF8FAFF, 0xFFAEB7D0, 0xFFA78BFA},
            // Legacy presets preserved
            {0xFF101010, 0xFF121215, 0xFF18181B, 0xFF222226, 0xFF39393E, 0xFFFFFFFF, 0xFFA1A1AA, 0xFF52525B},
            {0xFF071E23, 0xFF06171C, 0xFF10303A, 0xFF184450, 0xFF2E626D, 0xFFE3FAFF, 0xFF9CBFC7, 0xFF45D4D2},
            {0xFF112017, 0xFF0C1810, 0xFF1C3222, 0xFF2B4630, 0xFF49654B, 0xFFF0F5E8, 0xFFAFBEA6, 0xFF62C990},
            {0xFF28131D, 0xFF1D0D16, 0xFF3C202E, 0xFF542B3F, 0xFF794559, 0xFFFFEFF5, 0xFFD3ACBC, 0xFFF391B2}
    };
    private static final int[][] LIGHT_COLORS = {
            {0xFFF5F1FF, 0xFFECE6FB, 0xFFFFFFFF, 0xFFE5DBFA, 0xFFC6B2EB, 0xFF1C1330, 0xFF5C4E78, 0xFF803BFF},
            {0xFFF3EEFF, 0xFFE8E0FA, 0xFFFFFFFF, 0xFFDED2F5, 0xFFBCA8E0, 0xFF19112B, 0xFF5A4E75, 0xFF7A42E8},
            {0xFFEEF4FF, 0xFFE2ECFF, 0xFFFFFFFF, 0xFFD4E4FF, 0xFFAAC4ED, 0xFF102240, 0xFF4B6287, 0xFF287BFF},
            {0xFFFDF0FC, 0xFFF5E3F4, 0xFFFFFFFF, 0xFFEDD1EC, 0xFFD6A8D5, 0xFF2E1230, 0xFF6F4B72, 0xFFC828E6},
            {0xFFEDEFF8, 0xFFE3E7F5, 0xFFFFFFFF, 0xFFD9DFF2, 0xFFB8C2DF, 0xFF121629, 0xFF47506E, 0xFF7C5CFF},
            {0xFFEDEDEE, 0xFFF1F2F5, 0xFFFFFFFF, 0xFFF2F2F4, 0xFFD1D1D5, 0xFF18181B, 0xFF62626B, 0xFF52525B},
            {0xFFEAF9F8, 0xFFD5EEED, 0xFFF8FEFD, 0xFFCBEBE8, 0xFF92BEBE, 0xFF123A40, 0xFF49737A, 0xFF117D87},
            {0xFFEFF6E9, 0xFFDFEBD3, 0xFFFCFEF8, 0xFFDCEACA, 0xFFADC19D, 0xFF253C28, 0xFF5C7459, 0xFF217B4C},
            {0xFFFFF0F4, 0xFFF9E0E9, 0xFFFFFAFC, 0xFFF8D6E2, 0xFFD8A4B8, 0xFF552438, 0xFF8F5D72, 0xFFB94873}
    };

    final boolean dark;
    final int accent;
    final int accentSecondary;
    final int accentMagenta;
    final int lavender;
    final int primary;
    final int surface;
    final int sidebar;
    final int raised;
    final int selected;
    final int buttonColor;
    final int text;
    final int secondary;
    final int outline;
    final int radius;
    final int corner;
    final float glowIntensity;
    final float borderIntensity;
    private final Context context;

    ModMenuTheme(Context context) {
        this.context = context;
        ModMenuPreferences prefs = new ModMenuPreferences(context);
        int night = (prefs.mode() == 0 ? android.content.res.Resources.getSystem().getConfiguration()
                : context.getResources().getConfiguration()).uiMode & Configuration.UI_MODE_NIGHT_MASK;
        dark = prefs.mode() == 1 || prefs.mode() == 0 && night == Configuration.UI_MODE_NIGHT_YES;
        int index = prefs.palette();
        int[] palette = colors(index, dark);
        surface = palette[0];
        sidebar = palette[1];
        raised = palette[2];
        selected = palette[3];
        buttonColor = palette[3];
        outline = palette[4];
        text = palette[5];
        secondary = palette[6];
        int seed = prefs.accentSource() == 1 ? prefs.customAccent() : palette[7];
        primary = seed;
        accent = readable(seed, raised, 2.8, Color.WHITE);
        accentSecondary = index == 2 ? 0xFF38BDF8 : 0xFF287BFF;
        accentMagenta = index == 2 ? 0xFF803BFF : 0xFFE044FF;
        lavender = mix(seed, Color.WHITE, 0.36f);
        radius = prefs.radius();
        corner = prefs.elementRadius();
        glowIntensity = prefs.glowIntensity() / 100f;
        borderIntensity = prefs.borderIntensity() / 100f;
    }

    static Context wrap(Context source) {
        if (source instanceof MenuContext) return source;
        ModMenuPreferences prefs = new ModMenuPreferences(source);
        Configuration config = new Configuration(source.getResources().getConfiguration());
        int night = prefs.mode() == 0
                ? android.content.res.Resources.getSystem().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK
                : prefs.mode() == 1 ? Configuration.UI_MODE_NIGHT_YES : Configuration.UI_MODE_NIGHT_NO;
        config.uiMode = (config.uiMode & ~Configuration.UI_MODE_NIGHT_MASK) | night;
        config.fontScale *= prefs.textScale() / 100f;
        return new MenuContext(source, config, prefs.textScale());
    }

    private static final class MenuContext extends ContextThemeWrapper {
        final int scale;
        MenuContext(Context source, Configuration configuration, int scale) {
            super(source, R.style.Theme_Levi_ModMenu);
            this.scale = scale;
            applyOverrideConfiguration(configuration);
        }
    }

    static float textRatio(Context context) {
        return new ModMenuPreferences(context).textScale() / (float) (context instanceof MenuContext ? ((MenuContext) context).scale : 100);
    }

    static void round(android.graphics.drawable.Drawable drawable, int radius) {
        if (drawable instanceof GradientDrawable) ((GradientDrawable) drawable).setCornerRadius(radius);
        else if (drawable instanceof LayerDrawable) {
            LayerDrawable layers = (LayerDrawable) drawable;
            for (int i = 0; i < layers.getNumberOfLayers(); i++) round(layers.getDrawable(i), radius);
        }
    }

    static int withAlpha(int color, int alpha) {
        return (color & 0x00FFFFFF) | (Math.max(0, Math.min(255, alpha)) << 24);
    }

    static int mix(int from, int to, float amount) {
        return Color.rgb(Math.round(Color.red(from) * (1 - amount) + Color.red(to) * amount),
                Math.round(Color.green(from) * (1 - amount) + Color.green(to) * amount),
                Math.round(Color.blue(from) * (1 - amount) + Color.blue(to) * amount));
    }

    private static double luminance(int color) {
        double result = 0;
        double[] weights = {0.2126, 0.7152, 0.0722};
        int[] channels = {Color.red(color), Color.green(color), Color.blue(color)};
        for (int i = 0; i < 3; i++) {
            double value = channels[i] / 255.0;
            result += weights[i] * (value <= 0.04045 ? value / 12.92 : Math.pow((value + 0.055) / 1.055, 2.4));
        }
        return result;
    }

    static int readable(int color, int against, double minimum, int toward) {
        int result = color;
        double base = luminance(against);
        for (int i = 0; i <= 100; i++) {
            double current = luminance(result);
            if ((Math.max(base, current) + 0.05) / (Math.min(base, current) + 0.05) >= minimum) break;
            result = mix(color, toward, i / 100f);
        }
        return result;
    }

    int dp(float value) { return Math.round(value * context.getResources().getDisplayMetrics().density); }

    GradientDrawable shape(int color, float radiusDp, boolean border) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(radiusDp));
        if (border) drawable.setStroke(dp(1), withAlpha(outline, Math.round(110 + 135 * borderIntensity)));
        return drawable;
    }

    GradientDrawable panel(int opacity) {
        int alpha = Math.round(Math.max(40, Math.min(100, opacity)) * 2.55f);
        GradientDrawable drawable = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                new int[]{withAlpha(mix(surface, selected, 0.18f), alpha), withAlpha(surface, alpha)}
        );
        drawable.setCornerRadius(dp(radius));
        drawable.setStroke(Math.max(2, dp(1.2f)), withAlpha(lavender, Math.round(90 + 120 * borderIntensity)));
        return drawable;
    }

    GradientDrawable glowPill(float radiusDp) {
        GradientDrawable drawable = new GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{primary, mix(primary, accentMagenta, 0.42f)}
        );
        drawable.setCornerRadius(dp(radiusDp));
        drawable.setStroke(dp(1), withAlpha(lavender, Math.round(130 + 100 * glowIntensity)));
        return drawable;
    }

    RippleDrawable modCard(boolean active, float radiusDp) {
        int fillStart = active ? withAlpha(mix(raised, primary, 0.22f), 232) : withAlpha(raised, 215);
        int fillEnd = active ? withAlpha(selected, 232) : withAlpha(mix(surface, raised, 0.72f), 215);
        GradientDrawable bg = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{fillStart, fillEnd});
        bg.setCornerRadius(dp(radiusDp));
        int strokeColor = active
                ? withAlpha(lavender, Math.round(150 + 95 * Math.max(glowIntensity, borderIntensity)))
                : withAlpha(outline, Math.round(100 + 115 * borderIntensity));
        bg.setStroke(dp(active ? 1.25f : 0.9f), strokeColor);
        return new RippleDrawable(ColorStateList.valueOf(withAlpha(lavender, 42)), bg, shape(Color.WHITE, radiusDp, false));
    }

    GradientDrawable iconBadge(boolean active) {
        GradientDrawable bg = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                active
                        ? new int[]{withAlpha(primary, 92), withAlpha(accentSecondary, 56)}
                        : new int[]{withAlpha(selected, 220), withAlpha(raised, 220)}
        );
        bg.setCornerRadius(dp(9));
        bg.setStroke(dp(0.8f), active ? withAlpha(lavender, 170) : withAlpha(outline, 130));
        return bg;
    }

    static int[] colors(int index, boolean dark) {
        return (dark ? DARK_COLORS : LIGHT_COLORS)[ModMenuGeometry.clamp(index, 0, PRESET_IDS.length - 1)];
    }

    static String presetName(Context context, int index) {
        return PRESETS[ModMenuGeometry.clamp(index, 0, PRESETS.length - 1)];
    }

    RippleDrawable touch(int color, float radiusDp, boolean border) {
        return new RippleDrawable(ColorStateList.valueOf(dark ? 0x22B58AFF : 0x15803BFF),
                shape(color, radiusDp, border), shape(Color.WHITE, radiusDp, false));
    }

    TextView label(CharSequence value, float size, boolean bold) {
        TextView view = new TextView(context);
        view.setText(value);
        view.setTextSize(size * textRatio(context));
        view.setTextColor(bold ? text : secondary);
        view.setIncludeFontPadding(false);
        view.setTypeface(Typeface.create(bold ? "sans-serif-medium" : "sans-serif", Typeface.NORMAL));
        return view;
    }

    void button(TextView view, boolean filled) {
        view.setTextColor(filled ? Color.WHITE : text);
        view.setBackgroundTintList(null);
        view.setBackground(filled
                ? new RippleDrawable(ColorStateList.valueOf(0x33FFFFFF), glowPill(corner), shape(Color.WHITE, corner, false))
                : touch(buttonColor, corner, true));
        view.setPadding(dp(10), dp(5), dp(10), dp(5));
        view.setMinHeight(dp(36));
        view.setMinimumHeight(dp(36));
        view.setTextSize(12 * textRatio(context));
        view.setIncludeFontPadding(false);
        if (view instanceof Button) {
            ((Button) view).setAllCaps(false);
            ((Button) view).setStateListAnimator(null);
            ((Button) view).setMinWidth(0);
            ((Button) view).setMinimumWidth(0);
        }
    }

    void input(EditText input) {
        input.setTextColor(text);
        input.setHintTextColor(secondary);
        input.setBackgroundTintList(null);
        input.setBackground(shape(buttonColor, corner, true));
        input.setPadding(dp(9), dp(5), dp(9), dp(5));
        input.setMinHeight(dp(38));
        input.setMinimumHeight(dp(38));
        input.setTextSize(12 * textRatio(context));
        input.setIncludeFontPadding(false);
    }

    void seek(SeekBar view) {
        view.setProgressTintList(null);
        view.setProgressBackgroundTintList(null);
        view.setThumbTintList(null);
        GradientDrawable track = shape(buttonColor, 3, false);
        GradientDrawable fill = new GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{primary, lavender}
        );
        fill.setCornerRadius(dp(3));
        LayerDrawable layers = new LayerDrawable(new android.graphics.drawable.Drawable[]{track,
                new ClipDrawable(fill, Gravity.LEFT, ClipDrawable.HORIZONTAL)});
        layers.setId(0, android.R.id.background);
        layers.setId(1, android.R.id.progress);
        layers.setLayerHeight(0, dp(4));
        layers.setLayerHeight(1, dp(4));
        layers.setLayerGravity(0, Gravity.CENTER_VERTICAL);
        layers.setLayerGravity(1, Gravity.CENTER_VERTICAL);
        view.setProgressDrawable(layers);
        int range = view.getMax() - view.getMin();
        layers.findDrawableByLayerId(android.R.id.progress).setLevel(range > 0
                ? Math.round((view.getProgress() - view.getMin()) * 10000f / range) : 0);
        GradientDrawable thumb = shape(dark ? 0xFFF7F2FF : 0xFF803BFF, 8, false);
        thumb.setStroke(dp(1.5f), primary);
        thumb.setSize(dp(16), dp(16));
        view.setThumb(thumb);
        view.setThumbOffset(dp(8));
        view.setSplitTrack(false);
        int minimumHeight = dp(36);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            view.setMinHeight(minimumHeight);
        }
        view.setMinimumHeight(minimumHeight);
        view.setPadding(dp(12), 0, dp(12), 0);
    }

    ColorStateList checked(int on, int off) {
        return new ColorStateList(new int[][]{{android.R.attr.state_checked}, {}}, new int[]{on, off});
    }

    void toggle(CompoundButton view) {
        view.setTextColor(text);
        view.setTextSize(12 * textRatio(context));
        view.setMinHeight(dp(40));
        view.setMinimumHeight(dp(40));
        if (view instanceof ModMenuToggle) ((ModMenuToggle) view).setPalette(this);
        else view.setButtonTintList(checked(accent, secondary));
    }

    void controls(View view) {
        if (view instanceof EditText) input((EditText) view);
        else if (view instanceof Button && !(view instanceof CompoundButton)) button((TextView) view, false);
        else if (view instanceof CompoundButton) toggle((CompoundButton) view);
        else if (view instanceof SeekBar) seek((SeekBar) view);
        else if (view instanceof TextView) ((TextView) view).setTextColor(text);
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) controls(group.getChildAt(i));
        }
    }

    static MaterialAlertDialogBuilder dialog(Context context) {
        return new MaterialAlertDialogBuilder(wrap(context));
    }
}
