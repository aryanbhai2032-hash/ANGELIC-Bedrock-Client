package org.levimc.launcher.core.mods.inbuilt.overlay;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.CompoundButton;

public final class ModMenuToggle extends CompoundButton {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF track = new RectF();
    private ModMenuTheme palette;
    private float position;
    private int offTrack;
    private int offThumb;
    private ValueAnimator animator;

    public ModMenuToggle(Context context) { this(context, null); }

    public ModMenuToggle(Context context, AttributeSet attrs) {
        super(context, attrs);
        setButtonDrawable(null);
        setBackground(null);
        setBackgroundTintList(null);
        setPadding(0, 0, 0, 0);
        setMinWidth(dp(44));
        setMinHeight(dp(40));
        setFocusable(true);
        setClickable(true);
        setPalette(new ModMenuTheme(context));
        position = isChecked() ? 1 : 0;
    }

    void setPalette(ModMenuTheme palette) {
        this.palette = palette;
        offTrack = ModMenuTheme.mix(palette.raised, palette.outline, 0.55f);
        offThumb = ModMenuTheme.mix(palette.secondary, 0xFFF7F2FF, 0.25f);
        invalidate();
    }

    @Override public void setChecked(boolean checked) {
        boolean changed = checked != isChecked();
        super.setChecked(checked);
        if (!changed) return;
        if (animator != null) animator.cancel();
        float target = checked ? 1 : 0;
        if (!isAttachedToWindow()) { position = target; invalidate(); return; }
        animator = ValueAnimator.ofFloat(position, target);
        animator.setDuration(150);
        animator.addUpdateListener(value -> { position = (float) value.getAnimatedValue(); invalidate(); });
        animator.start();
    }

    @Override protected void onDraw(Canvas canvas) {
        if (palette == null) return;
        float width = dp(38), height = dp(22);
        float left = (getWidth() - width) / 2f;
        float top = (getHeight() - height) / 2f;
        track.set(left, top, left + width, top + height);

        // Soft purple bloom halo behind active toggle
        if (position > 0.02f && palette.glowIntensity > 0.05f) {
            RectF halo = new RectF(track);
            halo.inset(-dp(2.5f), -dp(2.5f));
            glowPaint.setStyle(Paint.Style.FILL);
            glowPaint.setColor(ModMenuTheme.withAlpha(palette.primary, Math.round(78f * position * palette.glowIntensity)));
            canvas.drawRoundRect(halo, (height + dp(5f)) / 2f, (height + dp(5f)) / 2f, glowPaint);
        }

        // Base inactive track
        paint.setShader(null);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(offTrack);
        paint.setAlpha(isEnabled() ? 255 : 130);
        canvas.drawRoundRect(track, height / 2f, height / 2f, paint);

        // Active purple -> lavender/magenta gradient track
        if (position > 0.01f) {
            paint.setShader(new LinearGradient(
                    left, top, left + width, top + height,
                    palette.primary,
                    ModMenuTheme.mix(palette.lavender, palette.accentMagenta, 0.35f),
                    Shader.TileMode.CLAMP
            ));
            paint.setAlpha(Math.round((isEnabled() ? 255 : 140) * position));
            canvas.drawRoundRect(track, height / 2f, height / 2f, paint);
            paint.setShader(null);
        }

        // Subtle illuminated border
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(Math.max(1f, getResources().getDisplayMetrics().density));
        paint.setColor(ModMenuTheme.mix(palette.outline, palette.lavender, position));
        paint.setAlpha(Math.round(145 + 110 * position));
        canvas.drawRoundRect(track, height / 2f, height / 2f, paint);

        // Glowing thumb
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(ModMenuTheme.mix(offThumb, 0xFFFFFFFF, position));
        paint.setAlpha(isEnabled() ? 255 : 160);
        float travel = width - height;
        if (getLayoutDirection() == LAYOUT_DIRECTION_RTL) travel *= -1;
        float start = getLayoutDirection() == LAYOUT_DIRECTION_RTL ? left + width - height / 2f : left + height / 2f;
        canvas.drawCircle(start + travel * position, top + height / 2f, dp(7.6f), paint);

        if (isFocused()) {
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(dp(1));
            paint.setColor(palette.lavender);
            track.inset(-dp(2), -dp(2));
            canvas.drawRoundRect(track, dp(13), dp(13), paint);
        }
        paint.setAlpha(255);
    }

    @Override protected void onDetachedFromWindow() {
        if (animator != null) animator.cancel();
        position = isChecked() ? 1 : 0;
        super.onDetachedFromWindow();
    }

    @Override public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info) {
        super.onInitializeAccessibilityNodeInfo(info);
        info.setClassName("android.widget.Switch");
        info.setCheckable(true);
        info.setChecked(isChecked());
    }

    private int dp(float value) { return Math.round(value * getResources().getDisplayMetrics().density); }
}
