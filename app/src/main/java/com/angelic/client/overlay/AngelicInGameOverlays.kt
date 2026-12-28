package com.angelic.client.overlay

import android.app.Activity
import android.content.Context
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.util.DisplayMetrics
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.angelic.core.AngelicBridge
import com.angelic.core.HudElementLayout
import org.levimc.launcher.R
import java.util.Locale

/**
 * Pure Android overlay elements rendered inside MinecraftActivity by ANGELIC:
 * - Watermark crest
 * - Custom Crosshair (cross / dot / halo / diamond)
 * - Session Timer
 * - Real RAM / Device Telemetry
 *
 * Uses TYPE_APPLICATION_PANEL attached to the game Activity (no SYSTEM_ALERT_WINDOW needed).
 */
class AngelicInGameOverlays(private val activity: Activity) {

    private val wm = activity.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val handler = Handler(Looper.getMainLooper())
    private val views = mutableListOf<View>()
    private var sessionStartMs = System.currentTimeMillis()
    private var running = false
    private var sessionView: TextView? = null
    private var telemetryView: TextView? = null

    private val ticker = object : Runnable {
        override fun run() {
            if (!running || activity.isFinishing || activity.isDestroyed) return
            updateDynamicTexts()
            handler.postDelayed(this, 1000L)
        }
    }

    fun show() {
        if (running || activity.isFinishing || activity.isDestroyed) return
        val snapshot = AngelicBridge.ensureInitialized(activity)
        val cfg = snapshot.config
        if (!cfg.general.clientEnabled || !cfg.general.startOnMinecraft) return

        running = true
        sessionStartMs = System.currentTimeMillis()
        val metrics = DisplayMetrics()
        @Suppress("DEPRECATION")
        wm.defaultDisplay.getMetrics(metrics)
        val screenW = metrics.widthPixels.coerceAtLeast(1)
        val screenH = metrics.heightPixels.coerceAtLeast(1)

        val layouts = cfg.hudLayout.associateBy { it.id }
        val modEnabled = snapshot.modules.associate { it.definition.id to it.state.enabled }
        val modSettings = snapshot.modules.associate { it.definition.id to it.state.settings }

        // 1. Watermark
        if (cfg.general.showWatermark && (modEnabled["angelic_watermark"] != false)) {
            val el = layouts["angelic_watermark"] ?: HudElementLayout(id = "angelic_watermark", x = 0.03f, y = 0.04f)
            addWatermark(el, screenW, screenH)
        }

        // 2. Custom Crosshair
        if (modEnabled["custom_crosshair"] == true) {
            val el = layouts["custom_crosshair"] ?: HudElementLayout(id = "custom_crosshair", x = 0.5f, y = 0.5f)
            val s = modSettings["custom_crosshair"].orEmpty()
            val style = (s["style"]?.value as? String) ?: "cross"
            val sizeDp = (s["size"]?.value as? Number)?.toFloat() ?: 12f
            val colorHex = (s["color"]?.value as? String) ?: el.colorHex
            addCrosshair(style, sizeDp, colorHex, el.opacity)
        }

        // 3. Session Timer
        if (modEnabled["session_stats"] == true) {
            val el = layouts["session_stats"] ?: HudElementLayout(id = "session_stats", x = 0.78f, y = 0.04f)
            sessionView = addTextPill(el, "00:00", screenW, screenH)
        }

        // 4. Device RAM Telemetry
        if (modEnabled["device_telemetry"] == true) {
            val el = layouts["device_telemetry"] ?: HudElementLayout(id = "device_telemetry", x = 0.78f, y = 0.14f)
            telemetryView = addTextPill(el, "RAM —", screenW, screenH)
        }

        if (sessionView != null || telemetryView != null) {
            updateDynamicTexts()
            handler.postDelayed(ticker, 1000L)
        }
    }

    private fun updateDynamicTexts() {
        sessionView?.let { tv ->
            val secs = (System.currentTimeMillis() - sessionStartMs) / 1000L
            val m = secs / 60L
            val s = secs % 60L
            tv.text = String.format(Locale.US, "⏱ %02d:%02d", m, s)
        }
        telemetryView?.let { tv ->
            val perf = AngelicBridge.getPerformance()
            val usedPct = perf?.memUsedPercent
            val rss = perf?.processRssMb
            tv.text = when {
                usedPct != null && rss != null -> String.format(Locale.US, "RAM %.0f%% · %.0f MB", usedPct, rss)
                usedPct != null -> String.format(Locale.US, "RAM %.0f%%", usedPct)
                else -> "RAM N/A"
            }
        }
    }

    private fun addWatermark(el: HudElementLayout, screenW: Int, screenH: Int) {
        val row = LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            alpha = el.opacity.coerceIn(0.2f, 1f)
            val padH = dp(10f)
            val padV = dp(5f)
            setPadding(padH, padV, padH, padV)
            background = GradientDrawable().apply {
                cornerRadius = dp(12f).toFloat()
                setColor(parseColorInt(el.bgColorHex, 0xCC0D1120.toInt()))
                setStroke(dp(1f), 0x66C4B5FD)
            }
        }
        val icon = ImageView(activity).apply {
            setImageResource(R.drawable.angelic_emblem)
            scaleType = ImageView.ScaleType.FIT_CENTER
        }
        row.addView(icon, LinearLayout.LayoutParams(dp(20f * el.scale), dp(16f * el.scale)))
        val label = TextView(activity).apply {
            text = "  ANGELIC"
            setTextColor(parseColorInt(el.colorHex, 0xFFE9D5FF.toInt()))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, (el.textSizeSp * el.scale).coerceIn(9f, 26f))
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            letterSpacing = 0.08f
        }
        row.addView(label)
        addPanel(row, (el.x * screenW).toInt(), (el.y * screenH).toInt(), Gravity.TOP or Gravity.START)
    }

    private fun addTextPill(el: HudElementLayout, initial: String, screenW: Int, screenH: Int): TextView {
        val tv = TextView(activity).apply {
            text = initial
            alpha = el.opacity.coerceIn(0.2f, 1f)
            setTextColor(parseColorInt(el.colorHex, 0xFFF8FAFF.toInt()))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, (el.textSizeSp * el.scale).coerceIn(9f, 24f))
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            setPadding(dp(10f), dp(5f), dp(10f), dp(5f))
            background = GradientDrawable().apply {
                cornerRadius = dp(10f).toFloat()
                setColor(parseColorInt(el.bgColorHex, 0xCC0D1120.toInt()))
                setStroke(dp(1f), 0x44C9D3EB)
            }
        }
        addPanel(tv, (el.x * screenW).toInt(), (el.y * screenH).toInt(), Gravity.TOP or Gravity.START)
        return tv
    }

    private fun addCrosshair(style: String, sizeDp: Float, colorHex: String, opacity: Float) {
        val boxPx = dp((sizeDp * 2.6f).coerceIn(20f, 110f))
        val view = CustomCrosshairView(
            activity,
            style = style,
            radiusPx = dp(sizeDp).toFloat(),
            colorInt = parseColorInt(colorHex, 0xFFE9D5FF.toInt())
        ).apply {
            alpha = opacity.coerceIn(0.2f, 1f)
        }
        val params = WindowManager.LayoutParams(
            boxPx,
            boxPx,
            WindowManager.LayoutParams.TYPE_APPLICATION_PANEL,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.CENTER
            token = activity.window.decorView.windowToken
        }
        try {
            wm.addView(view, params)
            views.add(view)
        } catch (_: Throwable) {
        }
    }

    private fun addPanel(view: View, x: Int, y: Int, gravityMode: Int) {
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_PANEL,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = gravityMode
            this.x = x
            this.y = y
            token = activity.window.decorView.windowToken
        }
        try {
            wm.addView(view, params)
            views.add(view)
        } catch (_: Throwable) {
        }
    }

    fun hide() {
        running = false
        handler.removeCallbacks(ticker)
        views.forEach { v ->
            try {
                wm.removeViewImmediate(v)
            } catch (_: Throwable) {
            }
        }
        views.clear()
        sessionView = null
        telemetryView = null
    }

    private fun dp(value: Float): Int =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value, activity.resources.displayMetrics).toInt()

    private fun parseColorInt(hex: String, fallback: Int): Int {
        return try {
            Color.parseColor(if (hex.startsWith("#")) hex else "#$hex")
        } catch (_: Throwable) {
            fallback
        }
    }

    private class CustomCrosshairView(
        context: Context,
        private val style: String,
        private val radiusPx: Float,
        colorInt: Int
    ) : View(context) {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorInt
            strokeWidth = 3.2f
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
        }
        private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorInt
            style = Paint.Style.FILL
        }

        override fun onDraw(canvas: Canvas) {
            val cx = width / 2f
            val cy = height / 2f
            val gap = (radiusPx * 0.25f).coerceAtLeast(3f)
            when (style) {
                "dot" -> canvas.drawCircle(cx, cy, (radiusPx * 0.22f).coerceAtLeast(3f), fillPaint)
                "halo" -> {
                    canvas.drawCircle(cx, cy, radiusPx * 0.62f, paint)
                    canvas.drawCircle(cx, cy, 3f, fillPaint)
                }
                "diamond" -> {
                    val r = radiusPx * 0.65f
                    val path = Path().apply {
                        moveTo(cx, cy - r)
                        lineTo(cx + r, cy)
                        lineTo(cx, cy + r)
                        lineTo(cx - r, cy)
                        close()
                    }
                    canvas.drawPath(path, paint)
                }
                else -> {
                    canvas.drawLine(cx - radiusPx, cy, cx - gap, cy, paint)
                    canvas.drawLine(cx + gap, cy, cx + radiusPx, cy, paint)
                    canvas.drawLine(cx, cy - radiusPx, cx, cy - gap, paint)
                    canvas.drawLine(cx, cy + gap, cx, cy + radiusPx, paint)
                    canvas.drawCircle(cx, cy, 2.2f, fillPaint)
                }
            }
        }
    }
}
