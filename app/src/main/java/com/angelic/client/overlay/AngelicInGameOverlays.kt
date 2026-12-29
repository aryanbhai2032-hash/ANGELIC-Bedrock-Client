package com.angelic.client.overlay

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Handler
import android.os.Looper
import android.util.DisplayMetrics
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.angelic.core.AngelicBridge
import com.angelic.core.HudElementLayout
import org.levimc.launcher.R
import org.levimc.launcher.core.auth.MsftAccountStore
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Pure Android overlay elements + Flarial-style in-world interactive HUD editor
 * rendered directly over MinecraftActivity via TYPE_APPLICATION_PANEL.
 *
 * - Normal play: Watermark, Custom Crosshair, Session Timer, RAM Telemetry,
 *   Clock HUD, Direction HUD (hardware compass sensor), Player Info HUD (real account only),
 *   and Screenshot Mode toggle, plus a compact "EDIT HUD" pill.
 * - Edit mode: Live alignment grid, drag-and-drop touch repositioning directly over
 *   the Minecraft world, scale/opacity/color/visibility toolbar, Reset, and Done
 *   (persists directly to the Rust core via AngelicBridge.saveHudLayout).
 */
class AngelicInGameOverlays(private val activity: Activity) : SensorEventListener {

    private val wm = activity.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val sensorManager = activity.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val handler = Handler(Looper.getMainLooper())
    private val liveViews = mutableListOf<View>()
    private var editPillView: View? = null
    private var editorOverlayView: View? = null
    private var sessionStartMs = System.currentTimeMillis()
    private var running = false
    private var editMode = false
    private var sessionView: TextView? = null
    private var telemetryView: TextView? = null
    private var clockView: TextView? = null
    private var directionView: TextView? = null
    private var playerInfoView: TextView? = null
    private var lastHeadingDeg: Float? = null
    private var sensorRegistered = false

    private var currentLayouts = mutableListOf<HudElementLayout>()
    private var selectedId: String = "angelic_watermark"
    private var crosshairStyle: String = "cross"
    private var crosshairSizeDp: Float = 12f
    private var crosshairEnabled: Boolean = false
    private var sessionEnabled: Boolean = false
    private var telemetryEnabled: Boolean = false
    private var clockEnabled: Boolean = false
    private var clockUse24h: Boolean = true
    private var clockShowSeconds: Boolean = false
    private var directionEnabled: Boolean = false
    private var playerInfoEnabled: Boolean = false
    private var screenshotMode: Boolean = false
    private var watermarkAllowed: Boolean = true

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
        reloadFromSnapshot()
        registerCompassIfNeeded()
        renderLiveOverlays()
        if (!screenshotMode) {
            attachEditPill()
        }

        if (sessionView != null || telemetryView != null || clockView != null || directionView != null || playerInfoView != null) {
            updateDynamicTexts()
            handler.postDelayed(ticker, 1000L)
        }
    }

    private fun registerCompassIfNeeded() {
        if (directionEnabled && !sensorRegistered && sensorManager != null) {
            val rotSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
            if (rotSensor != null) {
                try {
                    sensorManager.registerListener(this, rotSensor, SensorManager.SENSOR_DELAY_UI)
                    sensorRegistered = true
                } catch (_: Throwable) {}
            }
        } else if (!directionEnabled && sensorRegistered) {
            unregisterCompass()
        }
    }

    private fun unregisterCompass() {
        if (sensorRegistered && sensorManager != null) {
            try { sensorManager.unregisterListener(this) } catch (_: Throwable) {}
            sensorRegistered = false
        }
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event?.sensor?.type != Sensor.TYPE_ROTATION_VECTOR) return
        val rotationMatrix = FloatArray(9)
        val orientation = FloatArray(3)
        try {
            SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
            SensorManager.getOrientation(rotationMatrix, orientation)
            val deg = ((Math.toDegrees(orientation[0].toDouble()).toFloat() + 360f) % 360f)
            lastHeadingDeg = deg
        } catch (_: Throwable) {}
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    private fun reloadFromSnapshot() {
        val snapshot = AngelicBridge.ensureInitialized(activity)
        val cfg = snapshot.config
        val modEnabled = snapshot.modules.associate { it.definition.id to it.state.enabled }
        val modSettings = snapshot.modules.associate { it.definition.id to it.state.settings }
        watermarkAllowed = cfg.general.showWatermark && (modEnabled["angelic_watermark"] != false)
        crosshairEnabled = modEnabled["custom_crosshair"] == true
        sessionEnabled = modEnabled["session_stats"] == true
        telemetryEnabled = modEnabled["device_telemetry"] == true
        clockEnabled = modEnabled["clock_hud"] == true
        directionEnabled = modEnabled["direction_hud"] == true
        playerInfoEnabled = modEnabled["player_info"] == true
        screenshotMode = modEnabled["screenshot_mode"] == true

        val cs = modSettings["clock_hud"].orEmpty()
        clockUse24h = (cs["use_24h"]?.value as? Boolean) ?: true
        clockShowSeconds = (cs["show_seconds"]?.value as? Boolean) ?: false

        val s = modSettings["custom_crosshair"].orEmpty()
        crosshairStyle = (s["style"]?.value as? String) ?: "cross"
        crosshairSizeDp = (s["size"]?.value as? Number)?.toFloat() ?: 12f

        val base = cfg.hudLayout.toMutableList()
        if (base.none { it.id == "angelic_watermark" }) {
            base.add(HudElementLayout(id = "angelic_watermark", label = "ANGELIC Watermark", x = 0.03f, y = 0.04f))
        }
        if (base.none { it.id == "custom_crosshair" }) {
            base.add(HudElementLayout(id = "custom_crosshair", label = "Custom Crosshair", x = 0.5f, y = 0.5f, enabled = crosshairEnabled))
        }
        if (base.none { it.id == "session_stats" }) {
            base.add(HudElementLayout(id = "session_stats", label = "Session Timer", x = 0.80f, y = 0.04f, enabled = sessionEnabled))
        }
        if (base.none { it.id == "device_telemetry" }) {
            base.add(HudElementLayout(id = "device_telemetry", label = "Device RAM Telemetry", x = 0.80f, y = 0.14f, enabled = telemetryEnabled))
        }
        if (base.none { it.id == "clock_hud" }) {
            base.add(HudElementLayout(id = "clock_hud", label = "Clock", x = 0.80f, y = 0.24f, enabled = clockEnabled))
        }
        if (base.none { it.id == "direction_hud" }) {
            base.add(HudElementLayout(id = "direction_hud", label = "Direction", x = 0.44f, y = 0.04f, enabled = directionEnabled))
        }
        if (base.none { it.id == "player_info" }) {
            base.add(HudElementLayout(id = "player_info", label = "Player Info", x = 0.03f, y = 0.34f, enabled = playerInfoEnabled))
        }
        currentLayouts = base
        if (currentLayouts.none { it.id == selectedId }) {
            selectedId = currentLayouts.firstOrNull()?.id ?: "angelic_watermark"
        }
    }

    private fun screenSize(): Pair<Int, Int> {
        val metrics = DisplayMetrics()
        @Suppress("DEPRECATION")
        wm.defaultDisplay.getMetrics(metrics)
        return metrics.widthPixels.coerceAtLeast(1) to metrics.heightPixels.coerceAtLeast(1)
    }

    private fun renderLiveOverlays() {
        clearLiveViews()
        if (editMode || screenshotMode || activity.isFinishing || activity.isDestroyed) return

        val (screenW, screenH) = screenSize()
        val byId = currentLayouts.associateBy { it.id }

        // 1. Watermark
        val wmEl = byId["angelic_watermark"]
        if (watermarkAllowed && (wmEl?.enabled != false)) {
            val el = wmEl ?: HudElementLayout(id = "angelic_watermark", x = 0.03f, y = 0.04f)
            addWatermark(el, screenW, screenH)
        }

        // 2. Custom Crosshair
        val chEl = byId["custom_crosshair"]
        if (crosshairEnabled && (chEl?.enabled != false)) {
            val el = chEl ?: HudElementLayout(id = "custom_crosshair", x = 0.5f, y = 0.5f)
            addCrosshair(crosshairStyle, crosshairSizeDp * el.scale, el.colorHex, el.opacity)
        }

        // 3. Session Timer
        val sessEl = byId["session_stats"]
        if (sessionEnabled && (sessEl?.enabled != false)) {
            val el = sessEl ?: HudElementLayout(id = "session_stats", x = 0.80f, y = 0.04f)
            sessionView = addTextPill(el, "00:00", screenW, screenH)
        }

        // 4. Device RAM Telemetry
        val ramEl = byId["device_telemetry"]
        if (telemetryEnabled && (ramEl?.enabled != false)) {
            val el = ramEl ?: HudElementLayout(id = "device_telemetry", x = 0.80f, y = 0.14f)
            telemetryView = addTextPill(el, "RAM —", screenW, screenH)
        }

        // 5. Clock HUD
        val clkEl = byId["clock_hud"]
        if (clockEnabled && (clkEl?.enabled != false)) {
            val el = clkEl ?: HudElementLayout(id = "clock_hud", x = 0.80f, y = 0.24f)
            clockView = addTextPill(el, "--:--", screenW, screenH)
        }

        // 6. Direction HUD (hardware compass sensor)
        val dirEl = byId["direction_hud"]
        if (directionEnabled && (dirEl?.enabled != false)) {
            val el = dirEl ?: HudElementLayout(id = "direction_hud", x = 0.44f, y = 0.04f)
            directionView = addTextPill(el, "DIR —", screenW, screenH)
        }

        // 7. Player Info HUD (real account only)
        val piEl = byId["player_info"]
        if (playerInfoEnabled && (piEl?.enabled != false)) {
            val el = piEl ?: HudElementLayout(id = "player_info", x = 0.03f, y = 0.34f)
            playerInfoView = addTextPill(el, "Offline", screenW, screenH)
        }

        updateDynamicTexts()
    }

    private fun attachEditPill() {
        removeViewSafe(editPillView)
        editPillView = null
        if (editMode || activity.isFinishing || activity.isDestroyed) return

        val pill = TextView(activity).apply {
            text = "✦ EDIT HUD"
            textSize = 10.5f
            alpha = 0.62f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            setTextColor(0xFFE9D5FF.toInt())
            letterSpacing = 0.06f
            setPadding(dp(11f), dp(5f), dp(11f), dp(5f))
            background = GradientDrawable().apply {
                cornerRadius = dp(16f).toFloat()
                setColor(0xAA0B0F1E.toInt())
                setStroke(dp(1f), 0x88C4B5FD.toInt())
            }
            setOnClickListener { setEditMode(true) }
        }
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_PANEL,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            y = dp(8f)
            token = activity.window.decorView.windowToken
        }
        try {
            wm.addView(pill, params)
            editPillView = pill
        } catch (_: Throwable) {
        }
    }

    fun setEditMode(active: Boolean) {
        activity.runOnUiThread {
            if (!running || activity.isFinishing || activity.isDestroyed) return@runOnUiThread
            if (editMode == active) return@runOnUiThread
            editMode = active
            if (active) {
                reloadFromSnapshot()
                clearLiveViews()
                removeViewSafe(editPillView)
                editPillView = null
                showInteractiveEditor()
            } else {
                removeViewSafe(editorOverlayView)
                editorOverlayView = null
                renderLiveOverlays()
                attachEditPill()
            }
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun showInteractiveEditor() {
        removeViewSafe(editorOverlayView)
        val (screenW, screenH) = screenSize()

        val root = FrameLayout(activity).apply {
            setBackgroundColor(0x4404060E)
        }

        // Subtle alignment grid over live Minecraft world
        val grid = object : View(activity) {
            private val p = Paint().apply {
                color = 0x26C4B5FD
                strokeWidth = 1f
            }
            private val centerP = Paint().apply {
                color = 0x44C4B5FD
                strokeWidth = 1.6f
            }
            override fun onDraw(c: Canvas) {
                val step = dp(48f).toFloat()
                var x = step
                while (x < width) {
                    c.drawLine(x, 0f, x, height.toFloat(), p)
                    x += step
                }
                var y = step
                while (y < height) {
                    c.drawLine(0f, y, width.toFloat(), y, p)
                    y += step
                }
                c.drawLine(width / 2f, 0f, width / 2f, height.toFloat(), centerP)
                c.drawLine(0f, height / 2f, width.toFloat(), height / 2f, centerP)
            }
        }
        root.addView(grid, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))

        val editableIds = listOf("angelic_watermark", "session_stats", "device_telemetry", "clock_hud", "direction_hud", "player_info", "custom_crosshair")
        val editableItems = currentLayouts.filter { it.id in editableIds }
        val nodeViews = mutableMapOf<String, View>()

        lateinit var refreshToolbar: () -> Unit
        lateinit var refreshSelectionBorders: () -> Unit

        val toolbar = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            val pad = dp(10f)
            setPadding(dp(14f), pad, dp(14f), pad)
            background = GradientDrawable().apply {
                cornerRadius = dp(18f).toFloat()
                setColor(0xE80D1120.toInt())
                setStroke(dp(1.2f), 0xAAC4B5FD.toInt())
            }
        }

        val topRow = LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val titleView = TextView(activity).apply {
            setTextColor(0xFFF8FAFF.toInt())
            textSize = 12.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        topRow.addView(titleView, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))

        fun smallChip(label: String, bg: Int, stroke: Int, textColor: Int, onClick: () -> Unit): TextView {
            return TextView(activity).apply {
                text = label
                textSize = 11f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                setTextColor(textColor)
                setPadding(dp(10f), dp(5f), dp(10f), dp(5f))
                background = GradientDrawable().apply {
                    cornerRadius = dp(12f).toFloat()
                    setColor(bg)
                    setStroke(dp(1f), stroke)
                }
                setOnClickListener { onClick() }
            }
        }

        val toggleBtn = smallChip("ON", 0xFF282E46.toInt(), 0x88C4B5FD.toInt(), 0xFFF8FAFF.toInt()) {
            mutateSelected { it.copy(enabled = !it.enabled) }
            refreshToolbar()
            refreshSelectionBorders()
        }
        topRow.addView(toggleBtn, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { marginEnd = dp(6f) })

        val resetBtn = smallChip("Reset", 0xFF1A2036.toInt(), 0x55C9D3EB.toInt(), 0xFFC4B5FD.toInt()) {
            AngelicBridge.resetHudLayout()
            reloadFromSnapshot()
            showInteractiveEditor()
        }
        topRow.addView(resetBtn, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { marginEnd = dp(6f) })

        val doneBtn = smallChip("Done", 0xFFA78BFA.toInt(), 0xFFE9D5FF.toInt(), 0xFF0A0B14.toInt()) {
            AngelicBridge.saveHudLayout(currentLayouts, null)
            setEditMode(false)
        }
        topRow.addView(doneBtn)
        toolbar.addView(topRow)

        val controlsRow = LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(8f), 0, 0)
        }

        val scaleLabel = TextView(activity).apply {
            setTextColor(0xFFAEB7D0.toInt())
            textSize = 11f
        }
        val scaleMinus = smallChip("−", 0xFF1A2036.toInt(), 0x55C9D3EB.toInt(), 0xFFF8FAFF.toInt()) {
            mutateSelected { it.copy(scale = (it.scale - 0.1f).coerceIn(0.6f, 2.0f)) }
            refreshToolbar()
            refreshSelectionBorders()
        }
        val scalePlus = smallChip("+", 0xFF1A2036.toInt(), 0x55C9D3EB.toInt(), 0xFFF8FAFF.toInt()) {
            mutateSelected { it.copy(scale = (it.scale + 0.1f).coerceIn(0.6f, 2.0f)) }
            refreshToolbar()
            refreshSelectionBorders()
        }
        controlsRow.addView(scaleMinus)
        controlsRow.addView(scaleLabel, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
            marginStart = dp(6f); marginEnd = dp(6f)
        })
        controlsRow.addView(scalePlus, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
            marginEnd = dp(12f)
        })

        val opLabel = TextView(activity).apply {
            setTextColor(0xFFAEB7D0.toInt())
            textSize = 11f
        }
        val opMinus = smallChip("−", 0xFF1A2036.toInt(), 0x55C9D3EB.toInt(), 0xFFF8FAFF.toInt()) {
            mutateSelected { it.copy(opacity = (it.opacity - 0.1f).coerceIn(0.2f, 1.0f)) }
            refreshToolbar()
            refreshSelectionBorders()
        }
        val opPlus = smallChip("+", 0xFF1A2036.toInt(), 0x55C9D3EB.toInt(), 0xFFF8FAFF.toInt()) {
            mutateSelected { it.copy(opacity = (it.opacity + 0.1f).coerceIn(0.2f, 1.0f)) }
            refreshToolbar()
            refreshSelectionBorders()
        }
        controlsRow.addView(opMinus)
        controlsRow.addView(opLabel, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
            marginStart = dp(6f); marginEnd = dp(6f)
        })
        controlsRow.addView(opPlus, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
            marginEnd = dp(12f)
        })

        val swatches = listOf("#F8FAFF", "#E9D5FF", "#C4B5FD", "#6EE7B7", "#7DD3FC", "#FCD34D", "#FCA5A5")
        val swatchViews = mutableListOf<Pair<String, View>>()
        swatches.forEach { hex ->
            val dot = View(activity).apply {
                setOnClickListener {
                    mutateSelected { it.copy(colorHex = hex) }
                    refreshToolbar()
                    refreshSelectionBorders()
                }
            }
            swatchViews.add(hex to dot)
            controlsRow.addView(dot, LinearLayout.LayoutParams(dp(20f), dp(20f)).apply { marginEnd = dp(6f) })
        }
        toolbar.addView(controlsRow)

        editableItems.forEach { el ->
            val preview = when (el.id) {
                "angelic_watermark" -> buildWatermarkView(el)
                "custom_crosshair" -> CustomCrosshairView(
                    activity,
                    style = crosshairStyle,
                    radiusPx = dp(crosshairSizeDp * el.scale).toFloat(),
                    colorInt = parseColorInt(el.colorHex, 0xFFE9D5FF.toInt())
                )
                "session_stats" -> buildTextPillView(el, "⏱ 00:00")
                "clock_hud" -> buildTextPillView(el, "12:00")
                "direction_hud" -> buildTextPillView(el, "N 0°")
                "player_info" -> buildTextPillView(el, "Player")
                else -> buildTextPillView(el, "RAM 42%")
            }
            val lp = if (el.id == "custom_crosshair") {
                val boxPx = dp((crosshairSizeDp * 2.8f * el.scale).coerceIn(34f, 120f))
                FrameLayout.LayoutParams(boxPx, boxPx, Gravity.CENTER)
            } else {
                FrameLayout.LayoutParams(FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT).apply {
                    leftMargin = (el.x * screenW).toInt().coerceIn(0, (screenW - dp(80f)).coerceAtLeast(0))
                    topMargin = (el.y * screenH).toInt().coerceIn(0, (screenH - dp(40f)).coerceAtLeast(0))
                }
            }

            var downRawX = 0f
            var downRawY = 0f
            var startMarginX = 0
            var startMarginY = 0
            preview.setOnTouchListener { v, event ->
                selectedId = el.id
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        downRawX = event.rawX
                        downRawY = event.rawY
                        val p = v.layoutParams as FrameLayout.LayoutParams
                        startMarginX = p.leftMargin
                        startMarginY = p.topMargin
                        refreshToolbar()
                        refreshSelectionBorders()
                        true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        if (el.id != "custom_crosshair") {
                            val p = v.layoutParams as FrameLayout.LayoutParams
                            val nx = (startMarginX + (event.rawX - downRawX)).toInt()
                                .coerceIn(0, (screenW - v.width.coerceAtLeast(dp(40f))).coerceAtLeast(0))
                            val ny = (startMarginY + (event.rawY - downRawY)).toInt()
                                .coerceIn(0, (screenH - v.height.coerceAtLeast(dp(24f))).coerceAtLeast(0))
                            p.leftMargin = nx
                            p.topMargin = ny
                            v.layoutParams = p
                            updateLayoutById(el.id) { cur ->
                                cur.copy(
                                    x = (nx.toFloat() / screenW.toFloat()).coerceIn(0f, 0.92f),
                                    y = (ny.toFloat() / screenH.toFloat()).coerceIn(0f, 0.90f)
                                )
                            }
                        }
                        true
                    }
                    else -> true
                }
            }
            nodeViews[el.id] = preview
            root.addView(preview, lp)
        }

        val hint = TextView(activity).apply {
            text = "IN-WORLD HUD EDITOR  •  Drag elements directly on screen"
            textSize = 11f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            setTextColor(0xFFE9D5FF.toInt())
            letterSpacing = 0.06f
            setPadding(dp(14f), dp(6f), dp(14f), dp(6f))
            background = GradientDrawable().apply {
                cornerRadius = dp(14f).toFloat()
                setColor(0xCC0D1120.toInt())
                setStroke(dp(1f), 0x88C4B5FD.toInt())
            }
        }
        root.addView(hint, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.WRAP_CONTENT,
            FrameLayout.LayoutParams.WRAP_CONTENT,
            Gravity.TOP or Gravity.CENTER_HORIZONTAL
        ).apply { topMargin = dp(10f) })

        root.addView(toolbar, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.WRAP_CONTENT,
            FrameLayout.LayoutParams.WRAP_CONTENT,
            Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
        ).apply { bottomMargin = dp(14f) })

        refreshSelectionBorders = {
            currentLayouts.forEach { el ->
                val v = nodeViews[el.id] ?: return@forEach
                val sel = el.id == selectedId
                v.alpha = if (el.enabled) el.opacity.coerceIn(0.2f, 1f) else 0.28f
                val strokeColor = if (sel) 0xFFE9D5FF.toInt() else 0x55C9D3EB
                val strokeWidth = if (sel) dp(2f) else dp(1f)
                if (v is CustomCrosshairView) {
                    v.updateStyle(dp(crosshairSizeDp * el.scale).toFloat(), parseColorInt(el.colorHex, 0xFFE9D5FF.toInt()))
                    v.background = GradientDrawable().apply {
                        cornerRadius = dp(12f).toFloat()
                        setColor(if (sel) 0x227C5CFF else 0x00000000)
                        setStroke(strokeWidth, strokeColor)
                    }
                } else {
                    v.background = GradientDrawable().apply {
                        cornerRadius = dp(10f).toFloat()
                        setColor(parseColorInt(el.bgColorHex, 0xCC0D1120.toInt()))
                        setStroke(strokeWidth, strokeColor)
                    }
                    if (v is TextView) {
                        v.setTextColor(parseColorInt(el.colorHex, 0xFFF8FAFF.toInt()))
                        v.setTextSize(TypedValue.COMPLEX_UNIT_SP, (el.textSizeSp * el.scale).coerceIn(9f, 24f))
                    } else if (v is LinearLayout) {
                        for (i in 0 until v.childCount) {
                            val child = v.getChildAt(i)
                            if (child is TextView) {
                                child.setTextColor(parseColorInt(el.colorHex, 0xFFE9D5FF.toInt()))
                                child.setTextSize(TypedValue.COMPLEX_UNIT_SP, (el.textSizeSp * el.scale).coerceIn(9f, 26f))
                            } else if (child is ImageView) {
                                child.layoutParams = LinearLayout.LayoutParams(dp(20f * el.scale), dp(16f * el.scale))
                            }
                        }
                    }
                }
            }
        }

        refreshToolbar = {
            val sel = currentLayouts.firstOrNull { it.id == selectedId }
            titleView.text = sel?.label ?: "Select element"
            toggleBtn.text = if (sel?.enabled == true) "ON" else "OFF"
            toggleBtn.background = GradientDrawable().apply {
                cornerRadius = dp(12f).toFloat()
                setColor(if (sel?.enabled == true) 0xFF7C5CFF.toInt() else 0xFF282E46.toInt())
                setStroke(dp(1f), 0x88C4B5FD.toInt())
            }
            scaleLabel.text = "Size ${"%.1f".format(Locale.US, sel?.scale ?: 1f)}x"
            opLabel.text = "Alpha ${((sel?.opacity ?: 1f) * 100).toInt()}%"
            swatchViews.forEach { (hex, dot) ->
                val active = sel?.colorHex.equals(hex, ignoreCase = true)
                dot.background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(parseColorInt(hex, Color.WHITE))
                    setStroke(if (active) dp(2.2f) else dp(1f), if (active) Color.WHITE else 0x66C9D3EB)
                }
            }
        }

        refreshToolbar()
        refreshSelectionBorders()

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_PANEL,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            token = activity.window.decorView.windowToken
        }
        try {
            wm.addView(root, params)
            editorOverlayView = root
        } catch (_: Throwable) {
        }
    }

    private fun updateLayoutById(id: String, transform: (HudElementLayout) -> HudElementLayout) {
        currentLayouts = currentLayouts.map { if (it.id == id) transform(it) else it }.toMutableList()
    }

    private fun mutateSelected(transform: (HudElementLayout) -> HudElementLayout) {
        updateLayoutById(selectedId, transform)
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
        clockView?.let { tv ->
            val pattern = when {
                clockUse24h && clockShowSeconds -> "HH:mm:ss"
                clockUse24h -> "HH:mm"
                clockShowSeconds -> "h:mm:ss a"
                else -> "h:mm a"
            }
            tv.text = SimpleDateFormat(pattern, Locale.getDefault()).format(Date())
        }
        directionView?.let { tv ->
            val deg = lastHeadingDeg
            if (deg == null) {
                tv.text = "DIR N/A"
            } else {
                val dirs = arrayOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")
                val cardinal = dirs[((deg + 22.5f) / 45f).toInt() % 8]
                tv.text = String.format(Locale.US, "%s %.0f°", cardinal, deg)
            }
        }
        playerInfoView?.let { tv ->
            val secs = (System.currentTimeMillis() - sessionStartMs) / 1000L
            val name = try {
                val accounts = MsftAccountStore.list(activity)
                val active = accounts.firstOrNull { it.active } ?: accounts.firstOrNull()
                active?.xboxGamertag?.takeIf { it.isNotBlank() }
                    ?: active?.minecraftUsername?.takeIf { it.isNotBlank() }
                    ?: "Offline"
            } catch (_: Throwable) {
                "Offline"
            }
            tv.text = String.format(Locale.US, "● %s · %dm", name, secs / 60L)
        }
    }

    private fun buildWatermarkView(el: HudElementLayout): LinearLayout {
        val row = LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            alpha = el.opacity.coerceIn(0.2f, 1f)
            setPadding(dp(10f), dp(5f), dp(10f), dp(5f))
            background = GradientDrawable().apply {
                cornerRadius = dp(12f).toFloat()
                setColor(parseColorInt(el.bgColorHex, 0xCC100B1C.toInt()))
                setStroke(dp(1f), 0x88B58AFF.toInt())
            }
        }
        val icon = ImageView(activity).apply {
            setImageResource(R.drawable.angelic_cosmic_orb_tight)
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
        return row
    }

    private fun buildTextPillView(el: HudElementLayout, initial: String): TextView {
        return TextView(activity).apply {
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
    }

    private fun addWatermark(el: HudElementLayout, screenW: Int, screenH: Int) {
        addPanel(buildWatermarkView(el), (el.x * screenW).toInt(), (el.y * screenH).toInt(), Gravity.TOP or Gravity.START)
    }

    private fun addTextPill(el: HudElementLayout, initial: String, screenW: Int, screenH: Int): TextView {
        val tv = buildTextPillView(el, initial)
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
            liveViews.add(view)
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
            liveViews.add(view)
        } catch (_: Throwable) {
        }
    }

    private fun clearLiveViews() {
        liveViews.forEach { removeViewSafe(it) }
        liveViews.clear()
        sessionView = null
        telemetryView = null
        clockView = null
        directionView = null
        playerInfoView = null
    }

    private fun removeViewSafe(v: View?) {
        if (v == null) return
        try {
            wm.removeViewImmediate(v)
        } catch (_: Throwable) {
        }
    }

    fun hide() {
        running = false
        editMode = false
        unregisterCompass()
        handler.removeCallbacks(ticker)
        clearLiveViews()
        removeViewSafe(editPillView)
        editPillView = null
        removeViewSafe(editorOverlayView)
        editorOverlayView = null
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
        private var radiusPx: Float,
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

        fun updateStyle(newRadiusPx: Float, newColorInt: Int) {
            radiusPx = newRadiusPx
            paint.color = newColorInt
            fillPaint.color = newColorInt
            invalidate()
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
