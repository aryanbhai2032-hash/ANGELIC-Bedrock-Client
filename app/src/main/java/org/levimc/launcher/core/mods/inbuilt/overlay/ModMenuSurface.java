package org.levimc.launcher.core.mods.inbuilt.overlay;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.widget.FrameLayout;

public final class ModMenuSurface extends FrameLayout {
    private final Path clip = new Path();
    private final Path waveTop = new Path();
    private final Path waveBottom = new Path();
    private final Paint glowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint wavePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF bounds = new RectF();
    private float radius;
    private int primaryColor = 0xFF803BFF;
    private int secondaryColor = 0xFF287BFF;
    private int magentaColor = 0xFFE044FF;
    private float glowStrength = 0.78f;
    private float borderStrength = 0.78f;

    public ModMenuSurface(Context context, AttributeSet attrs) {
        super(context, attrs);
        borderPaint.setStyle(Paint.Style.STROKE);
        wavePaint.setStyle(Paint.Style.STROKE);
        wavePaint.setStrokeCap(Paint.Cap.ROUND);
    }

    void setRadius(float radius) {
        this.radius = radius;
        updateGeometry();
        invalidate();
    }

    void setCosmicColors(int primary, int secondary, int magenta, float glow, float border) {
        this.primaryColor = primary;
        this.secondaryColor = secondary;
        this.magentaColor = magenta;
        this.glowStrength = Math.max(0f, Math.min(1f, glow));
        this.borderStrength = Math.max(0f, Math.min(1f, border));
        updateShaders();
        invalidate();
    }

    private void updateGeometry() {
        float w = getWidth();
        float h = getHeight();
        bounds.set(0, 0, w, h);
        clip.reset();
        clip.addRoundRect(bounds, radius, radius, Path.Direction.CW);

        waveTop.reset();
        if (w > 0 && h > 0) {
            waveTop.moveTo(w * 0.56f, h * 0.25f);
            waveTop.cubicTo(w * 0.70f, h * 0.29f, w * 0.80f, h * 0.16f, w * 1.02f, h * 0.22f);

            waveBottom.reset();
            waveBottom.moveTo(w * 0.20f, h * 0.96f);
            waveBottom.cubicTo(w * 0.42f, h * 0.84f, w * 0.62f, h * 1.02f, w * 0.98f, h * 0.88f);
        }
        updateShaders();
    }

    private void updateShaders() {
        float w = getWidth();
        float h = getHeight();
        if (w <= 0 || h <= 0) return;
        float dp = getResources().getDisplayMetrics().density;
        borderPaint.setStrokeWidth(Math.max(1.5f, 1.4f * dp));
        borderPaint.setShader(new LinearGradient(
                0, 0, w, h,
                new int[]{
                        ModMenuTheme.withAlpha(magentaColor, Math.round(90 + 135 * borderStrength)),
                        ModMenuTheme.withAlpha(primaryColor, Math.round(120 + 120 * borderStrength)),
                        ModMenuTheme.withAlpha(secondaryColor, Math.round(100 + 130 * borderStrength)),
                        ModMenuTheme.withAlpha(magentaColor, Math.round(80 + 130 * borderStrength))
                },
                new float[]{0f, 0.35f, 0.7f, 1f},
                Shader.TileMode.CLAMP
        ));
    }

    @Override protected void onSizeChanged(int width, int height, int oldWidth, int oldHeight) {
        super.onSizeChanged(width, height, oldWidth, oldHeight);
        updateGeometry();
    }

    @Override protected void dispatchDraw(Canvas canvas) {
        int save = canvas.save();
        canvas.clipPath(clip);
        super.dispatchDraw(canvas);

        // Subtle restrained Cosmic Bloom ambient glow matching Reference Image B
        if (glowStrength > 0.04f && getWidth() > 0 && getHeight() > 0) {
            float w = getWidth();
            float h = getHeight();
            float dp = getResources().getDisplayMetrics().density;

            glowPaint.setShader(new RadialGradient(
                    w * 0.04f, h * 0.50f, h * 0.55f,
                    new int[]{ModMenuTheme.withAlpha(primaryColor, Math.round(52 * glowStrength)), 0x00000000},
                    null, Shader.TileMode.CLAMP
            ));
            canvas.drawRect(0, 0, w * 0.4f, h, glowPaint);

            glowPaint.setShader(new RadialGradient(
                    w * 0.96f, h * 0.14f, h * 0.45f,
                    new int[]{ModMenuTheme.withAlpha(secondaryColor, Math.round(44 * glowStrength)), 0x00000000},
                    null, Shader.TileMode.CLAMP
            ));
            canvas.drawRect(w * 0.5f, 0, w, h * 0.6f, glowPaint);

            glowPaint.setShader(new RadialGradient(
                    w * 0.78f, h * 0.98f, h * 0.46f,
                    new int[]{ModMenuTheme.withAlpha(magentaColor, Math.round(46 * glowStrength)), 0x00000000},
                    null, Shader.TileMode.CLAMP
            ));
            canvas.drawRect(w * 0.2f, h * 0.55f, w, h, glowPaint);

            wavePaint.setShader(new LinearGradient(
                    w * 0.5f, 0, w, 0,
                    new int[]{0x00000000, ModMenuTheme.withAlpha(primaryColor, Math.round(135 * glowStrength)), ModMenuTheme.withAlpha(secondaryColor, Math.round(95 * glowStrength))},
                    null, Shader.TileMode.CLAMP
            ));
            wavePaint.setStrokeWidth(2.4f * dp);
            canvas.drawPath(waveTop, wavePaint);

            wavePaint.setShader(new LinearGradient(
                    w * 0.2f, 0, w, 0,
                    new int[]{0x00000000, ModMenuTheme.withAlpha(magentaColor, Math.round(120 * glowStrength)), ModMenuTheme.withAlpha(primaryColor, Math.round(130 * glowStrength)), 0x00000000},
                    null, Shader.TileMode.CLAMP
            ));
            wavePaint.setStrokeWidth(3.0f * dp);
            canvas.drawPath(waveBottom, wavePaint);
        }

        float inset = borderPaint.getStrokeWidth() / 2f;
        canvas.drawRoundRect(inset, inset, getWidth() - inset, getHeight() - inset, radius, radius, borderPaint);
        canvas.restoreToCount(save);
    }
}
