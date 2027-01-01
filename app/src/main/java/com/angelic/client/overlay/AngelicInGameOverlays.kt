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
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.DisplayMetrics
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.angelic.core.AngelicBridge
import com.angelic.core.HudElementLayout
import org.levimc.launcher.R
import org.levimc.launcher.core.auth.MsftAccountStore
import org.levimc.launcher.core.mods.inbuilt.manager.InbuiltModManager
import org.levimc.launcher.core.mods.inbuilt.model.ModIds
import java.lang.ref.WeakReference
import java.text.SimpleDateFormat
import java.util.ArrayDeque
import java.util.Date
import java.util.Locale

/**
 * Unified obsidian-violet dark-glass overlay engine & Flarial-style in-world HUD editor
 * rendered over MinecraftActivity via TYPE_APPLICATION_PANEL.
 *
 * v2.1.1 updates:
 * - Automatic top-center EDIT HUD pill completely removed at source level.
 * - All decorative in-game ANGELIC branding overlays (watermark, circular logo, branding badge)
 *   default to OFF and are controlled independently from Settings -> General -> In-Game Appearance.
 * - Explicit EditorState machine (IDLE <-> EDITING) with synchronous teardown and zero stale views.
 */
class AngelicInGameOverlays(private val activity: Activity) : SensorEventListener {

    companion object {
        @Volatile
        private var activeInstance: WeakReference<AngelicInGameOverlays>? = null

        @JvmStatic
        fun notifyConfigChanged() {
            activeInstance?.get()?.refreshBrandingFromConfig()
        }
    }

    private enum class EditorState { IDLE, EDITING }

    private val wm = activity.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val sensorManager = activity.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val handler = Handler(Looper.getMainLooper())
    private val liveViews = mutableListOf<View>()
    private var editorOverlayView: View? = null
    private var sessionStartMs = System.currentTimeMillis()
    private var running = false
    private var state: EditorState = EditorState.IDLE
    private var exitingEditor = false
    private var compassRegistered = false
    private var lastHeadingDeg: Float? = null

    private var sessionView: TextView? = null
    private var telemetryView: TextView? = null
    private var clockView: TextView? = null
    private var directionView: TextView? = null
    private var playerInfoView: TextView? = null

    private var currentLayouts = mutableListOf<HudElementLayout>()
    private var layoutBeforeEdit: List<HudElementLayout> = emptyList()
    private val undoStack = ArrayDeque<List<HudElementLayout>>()
    private val redoStack = ArrayDeque<List<HudElementLayout>>()
    private var selectedId: String = "fps_display"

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
    private var showWatermark: Boolean = false
    private var showLogoOverlay: Boolean = false
    private var showBrandingBadge: Boolean = false
    private var lastBrandingSig: Int = 0

    var onRequestEnterEditor: (() -> Unit)? = null
    var onRequestExitEditor: (() -> Unit)? = null
    var onHudSaved: ((List<HudElementLayout>) -> Unit)? = null

    private val editableIds = listOf(
        "angelic_watermark",
        "fps_display",
        "cps_display",
        "session_stats",
        "device_telemetry",
        "clock_hud",
        "direction_hud",
        "player_info",
        "custom_crosshair"
    )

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
        state = EditorState.IDLE
        activeInstance = WeakReference(this)
        sessionStartMs = System.currentTimeMillis()
        reloadFromSnapshot()
        renderLiveOverlays()
        syncCompassRegistration()
        updateDynamicTexts()
        handler.postDelayed(ticker, 1000L)
    }

    private fun syncCompassRegistration() {
        val want = running && directionEnabled && !screenshotMode && state == EditorState.IDLE
        if (want && !compassRegistered) {
            val sensor = sensorManager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
                ?: sensorManager?.getDefaultSensor(Sensor.TYPE_ORIENTATION)
            if (sensor != null) {
                sensorManager?.registerListener(this, sensor, SensorManager.SENSOR_DELAY_UI)
                compassRegistered = true
            }
        } else if (!want && compassRegistered) {
            unregisterCompass()
        }
    }

    private fun unregisterCompass() {
        if (compassRegistered) {
            try { sensorManager?.unregisterListener(this) } catch (_: Throwable) {}
            compassRegistered = false
        }
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event == null) return
        try {
            val deg = when (event.sensor.type) {
                Sensor.TYPE_ROTATION_VECTOR -> {
                    val rot = FloatArray(9)
                    val orient = FloatArray(3)
                    SensorManager.getRotationMatrixFromVector(rot, event.values)
                    SensorManager.getOrientation(rot, orient)
                    ((Math.toDegrees(orient[0].toDouble()).toFloat()) + 360f) % 360f
                }
                else -> (event.values[0] + 360f) % 360f
            }
            lastHeadingDeg = deg
        } catch (_: Throwable) {
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    fun refreshBrandingFromConfig() {
        runOnMain {
            if (!running || state == EditorState.EDITING || activity.isFinishing || activity.isDestroyed) return@runOnMain
            val general = AngelicBridge.ensureInitialized(activity).config.general
            val sig = (if (general.showWatermark) 1 else 0) or
                (if (general.showLogoOverlay) 2 else 0) or
                (if (general.showBrandingBadge) 4 else 0)
            if (sig != lastBrandingSig) {
                reloadFromSnapshot()
                renderLiveOverlays()
            }
        }
    }

    fun updateFloatingVisibility(
        masterEnabled: Boolean,
        manualHidden: Boolean,
        autoPause: Boolean,
        isPaused: Boolean,
        inWorldGameplay: Boolean,
        showEditPill: Boolean,
        hideLauncherOverlays: Boolean
    ) {
        // v2.1.1: Automatic top-center Edit HUD pill is completely removed at source level.
        // Only check if branding visibility toggles in GeneralConfig changed so toggles update live.
        if (running && state == EditorState.IDLE) {
            refreshBrandingFromConfig()
        }
    }

    fun onConfigurationChanged() {
        runOnMain {
            if (!running || activity.isFinishing || activity.isDestroyed) return@runOnMain
            if (state == EditorState.EDITING) {
                showInteractiveEditor()
            } else {
                renderLiveOverlays()
            }
        }
    }

    private fun defaultForId(id: String): HudElementLayout {
        val imm = InbuiltModManager.getInstance(activity)
        val (sw, sh) = screenSize()
        return when (id) {
            "fps_display" -> {
                val px = imm.getOverlayPositionX(ModIds.FPS_DISPLAY, (sw * 0.03f).toInt())
                val py = imm.getOverlayPositionY(ModIds.FPS_DISPLAY, (sh * 0.14f).toInt())
                HudElementLayout(
                    id = "fps_display", label = "FPS",
                    x = (px / sw.toFloat()).coerceIn(0f, 0.90f),
                    y = (py / sh.toFloat()).coerceIn(0f, 0.88f),
                    scale = 1.0f,
                    opacity = (imm.getOverlayOpacity(ModIds.FPS_DISPLAY) / 100f).coerceIn(0.25f, 1f),
                    colorHex = "#E2D4FF", bgColorHex = "#CC0C0818",
                    enabled = imm.resolveInbuiltModEnabled(ModIds.FPS_DISPLAY, false)
                )
            }
            "cps_display" -> {
                val px = imm.getOverlayPositionX(ModIds.CPS_DISPLAY, (sw * 0.03f).toInt())
                val py = imm.getOverlayPositionY(ModIds.CPS_DISPLAY, (sh * 0.24f).toInt())
                HudElementLayout(
                    id = "cps_display", label = "CPS",
                    x = (px / sw.toFloat()).coerceIn(0f, 0.90f),
                    y = (py / sh.toFloat()).coerceIn(0f, 0.88f),
                    scale = 1.0f,
                    opacity = (imm.getOverlayOpacity(ModIds.CPS_DISPLAY) / 100f).coerceIn(0.25f, 1f),
                    colorHex = "#E2D4FF", bgColorHex = "#CC0C0818",
                    enabled = imm.resolveInbuiltModEnabled(ModIds.CPS_DISPLAY, false)
                )
            }
            "clock_hud" -> HudElementLayout(
                id = "clock_hud", label = "Clock",
                x = 0.80f, y = 0.24f, scale = 0.95f, opacity = 0.88f,
                colorHex = "#F8F7FF", bgColorHex = "#CC0C0818", enabled = clockEnabled
            )
            "direction_hud" -> HudElementLayout(
                id = "direction_hud", label = "Compass",
                x = 0.44f, y = 0.04f, scale = 0.95f, opacity = 0.88f,
                colorHex = "#C4B5FD", bgColorHex = "#CC0C0818", enabled = directionEnabled
            )
            "player_info" -> HudElementLayout(
                id = "player_info", label = "Player Info",
                x = 0.03f, y = 0.34f, scale = 0.92f, opacity = 0.88f,
                colorHex = "#F8F7FF", bgColorHex = "#CC0C0818", enabled = playerInfoEnabled
            )
            "custom_crosshair" -> HudElementLayout(
                id = "custom_crosshair", label = "Crosshair",
                x = 0.5f, y = 0.5f, scale = 1.0f, opacity = 0.9f,
                colorHex = "#E2D4FF", enabled = crosshairEnabled
            )
            "session_stats" -> HudElementLayout(
                id = "session_stats", label = "Session",
                x = 0.78f, y = 0.04f, colorHex = "#F8F7FF", bgColorHex = "#CC0C0818", enabled = sessionEnabled
            )
            "device_telemetry" -> HudElementLayout(
                id = "device_telemetry", label = "RAM",
                x = 0.78f, y = 0.14f, colorHex = "#C4B5FD", bgColorHex = "#CC0C0818", enabled = telemetryEnabled
            )
            "angelic_logo_overlay" -> HudElementLayout(
                id = "angelic_logo_overlay", label = "Logo",
                x = 0.03f, y = 0.11f, scale = 1.0f, opacity = 0.92f,
                colorHex = "#E2D4FF", bgColorHex = "#00000000", enabled = showLogoOverlay
            )
            "angelic_branding_badge" -> HudElementLayout(
                id = "angelic_branding_badge", label = "Badge",
                x = 0.03f, y = 0.21f, scale = 1.0f, opacity = 0.92f,
                colorHex = "#E2D4FF", bgColorHex = "#CC0C0818", enabled = showBrandingBadge
            )
            else -> HudElementLayout(
                id = "angelic_watermark", label = "Watermark",
                x = 0.03f, y = 0.04f, colorHex = "#E2D4FF", bgColorHex = "#CC0C0818", enabled = showWatermark
            )
        }
    }

    private fun reloadFromSnapshot() {
        val snapshot = AngelicBridge.ensureInitialized(activity)
        val cfg = snapshot.config
        val modEnabled = snapshot.modules.associate { it.definition.id to it.state.enabled }
        val modSettings = snapshot.modules.associate { it.definition.id to it.state.settings }
        // Single source of truth for decorative in-game branding (all default OFF in v2.1.1)
        showWatermark = cfg.general.showWatermark
        showLogoOverlay = cfg.general.showLogoOverlay
        showBrandingBadge = cfg.general.showBrandingBadge
        lastBrandingSig = (if (showWatermark) 1 else 0) or
            (if (showLogoOverlay) 2 else 0) or
            (if (showBrandingBadge) 4 else 0)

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
        editableIds.forEach { id ->
            if (base.none { it.id == id }) {
                base.add(defaultForId(id))
            }
        }
        val imm = InbuiltModManager.getInstance(activity)
        val (sw, sh) = screenSize()
        for (i in base.indices) {
            val el = base[i]
            val nativeId = when (el.id) {
                "fps_display" -> ModIds.FPS_DISPLAY
                "cps_display" -> ModIds.CPS_DISPLAY
                else -> continue
            }
            val nextX = if (imm.hasOverlayPosition(nativeId)) {
                (imm.getOverlayPositionX(nativeId, (el.x * sw).toInt()) / sw.toFloat()).coerceIn(0f, 0.96f)
            } else el.x
            val nextY = if (imm.hasOverlayPosition(nativeId)) {
                (imm.getOverlayPositionY(nativeId, (el.y * sh).toInt()) / sh.toFloat()).coerceIn(0f, 0.94f)
            } else el.y
            val nextOp = if (imm.hasOverlayOpacity(nativeId)) {
                (imm.getOverlayOpacity(nativeId) / 100f).coerceIn(0.2f, 1f)
            } else el.opacity
            val nextEn = if (imm.hasInbuiltModEnabled(nativeId)) {
                imm.resolveInbuiltModEnabled(nativeId, el.enabled)
            } else el.enabled
            base[i] = el.copy(x = nextX, y = nextY, opacity = nextOp, enabled = nextEn)
        }
        if (showLogoOverlay && base.none { it.id == "angelic_logo_overlay" }) {
            base.add(defaultForId("angelic_logo_overlay"))
        }
        if (showBrandingBadge && base.none { it.id == "angelic_branding_badge" }) {
            base.add(defaultForId("angelic_branding_badge"))
        }
        currentLayouts = base
        if (currentLayouts.none { it.id == selectedId }) {
            selectedId = editableIds.first()
        }
    }

    private fun screenSize(): Pair<Int, Int> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val bounds = wm.currentWindowMetrics.bounds
            bounds.width().coerceAtLeast(1) to bounds.height().coerceAtLeast(1)
        } else {
            val metrics = DisplayMetrics()
            @Suppress("DEPRECATION")
            wm.defaultDisplay.getMetrics(metrics)
            metrics.widthPixels.coerceAtLeast(1) to metrics.heightPixels.coerceAtLeast(1)
        }
    }

    private fun renderLiveOverlays() {
        clearLiveViews()
        if (state == EditorState.EDITING || screenshotMode || activity.isFinishing || activity.isDestroyed) return

        val (screenW, screenH) = screenSize()
        val byId = currentLayouts.associateBy { it.id }

        if (showWatermark) {
            val wmEl = byId["angelic_watermark"] ?: defaultForId("angelic_watermark")
            addWatermarkText(wmEl, screenW, screenH)
        }

        if (showLogoOverlay) {
            val logoEl = byId["angelic_logo_overlay"] ?: defaultForId("angelic_logo_overlay")
            addLogoOverlay(logoEl, screenW, screenH)
        }

        if (showBrandingBadge) {
            val badgeEl = byId["angelic_branding_badge"] ?: defaultForId("angelic_branding_badge")
            addBrandingBadge(badgeEl, screenW, screenH)
        }

        val chEl = byId["custom_crosshair"]
        if (crosshairEnabled && (chEl?.enabled != false)) {
            addCrosshair(chEl ?: defaultForId("custom_crosshair"), screenW, screenH)
        }

        val sessEl = byId["session_stats"]
        if (sessionEnabled && (sessEl?.enabled != false)) {
            sessionView = addTextPill(sessEl ?: defaultForId("session_stats"), "⏱ 00:00", screenW, screenH)
        }

        val ramEl = byId["device_telemetry"]
        if (telemetryEnabled && (ramEl?.enabled != false)) {
            telemetryView = addTextPill(ramEl ?: defaultForId("device_telemetry"), "RAM —", screenW, screenH)
        }

        val clkEl = byId["clock_hud"]
        if (clockEnabled && (clkEl?.enabled != false)) {
            clockView = addTextPill(clkEl ?: defaultForId("clock_hud"), "--:--", screenW, screenH)
        }

        val dirEl = byId["direction_hud"]
        if (directionEnabled && (dirEl?.enabled != false)) {
            directionView = addTextPill(dirEl ?: defaultForId("direction_hud"), "DIR —", screenW, screenH)
        }

        val piEl = byId["player_info"]
        if (playerInfoEnabled && (piEl?.enabled != false)) {
            playerInfoView = addTextPill(piEl ?: defaultForId("player_info"), "Offline", screenW, screenH)
        }

        updateDynamicTexts()
    }

    fun isEditing(): Boolean = state == EditorState.EDITING

    fun setEditMode(active: Boolean) {
        runOnMain {
            if (activity.isFinishing || activity.isDestroyed) return@runOnMain
            if (!active) {
                if (state == EditorState.IDLE && editorOverlayView == null) return@runOnMain
                teardownEditorToIdle(notifyManager = false)
                return@runOnMain
            }
            val inWorld = org.levimc.launcher.preloader.PreloaderInput.isHudScreenOpen()
                || org.levimc.launcher.preloader.PreloaderInput.isPauseMenuOpen()
            if (!inWorld) {
                return@runOnMain
            }
            if (!running) {
                show()
            }
            if (state == EditorState.EDITING && editorOverlayView != null) return@runOnMain
            state = EditorState.EDITING
            syncCompassRegistration()
            reloadFromSnapshot()
            layoutBeforeEdit = currentLayouts.map { it.copy() }
            undoStack.clear()
            redoStack.clear()
            clearLiveViews()
            showInteractiveEditor()
        }
    }

    private fun teardownEditorToIdle(notifyManager: Boolean) {
        if (exitingEditor) return
        exitingEditor = true
        try {
            state = EditorState.IDLE
            undoStack.clear()
            redoStack.clear()
            removeViewSafe(editorOverlayView)
            editorOverlayView = null
            if (running && !activity.isFinishing && !activity.isDestroyed) {
                reloadFromSnapshot()
                renderLiveOverlays()
                syncCompassRegistration()
            }
            if (notifyManager) {
                onRequestExitEditor?.invoke()
            }
        } finally {
            exitingEditor = false
        }
    }

    private fun pushUndoSnapshot() {
        undoStack.addLast(currentLayouts.map { it.copy() })
        while (undoStack.size > 24) {
            undoStack.removeFirst()
        }
        redoStack.clear()
    }

    private fun persistCurrentLayout() {
        val toSave = currentLayouts.map { it.copy() }
        val beforeById = layoutBeforeEdit.associateBy { it.id }
        val (sw, sh) = screenSize()
        val imm = InbuiltModManager.getInstance(activity)
        toSave.forEach { el ->
            val nativeId = when (el.id) {
                "fps_display" -> ModIds.FPS_DISPLAY
                "cps_display" -> ModIds.CPS_DISPLAY
                else -> return@forEach
            }
            val before = beforeById[el.id]
            val shouldSync = com.angelic.core.AngelicSyncPolicy.shouldSyncWidgetToInbuiltManager(
                before != null,
                before?.enabled ?: el.enabled,
                el.enabled,
                before?.x ?: el.x,
                el.x,
                before?.y ?: el.y,
                el.y,
                before?.opacity ?: el.opacity,
                el.opacity
            )
            if (shouldSync) {
                imm.setOverlayPosition(nativeId, (el.x * sw).toInt(), (el.y * sh).toInt())
                imm.setOverlayOpacity(nativeId, (el.opacity * 100f).toInt().coerceIn(20, 100))
                imm.setInbuiltModEnabled(nativeId, el.enabled)
            }
        }
        AngelicBridge.saveHudLayout(toSave, null)
        toSave.forEach { el ->
            if (el.id in listOf("custom_crosshair", "session_stats", "device_telemetry", "clock_hud", "direction_hud", "player_info")) {
                AngelicBridge.toggleModule(el.id, el.enabled)
            }
        }
        onHudSaved?.invoke(toSave)
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun showInteractiveEditor() {
        removeViewSafe(editorOverlayView)
        editorOverlayView = null
        if (state != EditorState.EDITING || activity.isFinishing || activity.isDestroyed) return

        val (screenW, screenH) = screenSize()
        val root = FrameLayout(activity).apply {
            setBackgroundColor(0x5A05030D)
        }

        val grid = object : View(activity) {
            private val p = Paint().apply {
                color = 0x269B5CFF
                strokeWidth = 1f
            }
            private val centerP = Paint().apply {
                color = 0x55C4B5FD
                strokeWidth = 1.6f
            }
            override fun onDraw(c: Canvas) {
                val step = dp(44f).toFloat()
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

        val activeEditableIds = buildList {
            addAll(editableIds)
            if (showLogoOverlay) add("angelic_logo_overlay")
            if (showBrandingBadge) add("angelic_branding_badge")
        }
        val editableItems = currentLayouts.filter { it.id in activeEditableIds }
        val nodeViews = mutableMapOf<String, View>()

        lateinit var refreshAll: () -> Unit

        fun smallChip(label: String, bg: Int, stroke: Int, textColor: Int, onClick: () -> Unit): TextView {
            return TextView(activity).apply {
                text = label
                textSize = 10.5f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                setTextColor(textColor)
                setPadding(dp(9f), dp(5f), dp(9f), dp(5f))
                background = GradientDrawable().apply {
                    cornerRadius = dp(10f).toFloat()
                    setColor(bg)
                    setStroke(dp(1f), stroke)
                }
                setOnClickListener { onClick() }
            }
        }

        val statusBadge = TextView(activity).apply {
            text = "ANGELIC HUD EDITOR  •  Drag elements anywhere"
            textSize = 10.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            setTextColor(0xFFE2D4FF.toInt())
            letterSpacing = 0.06f
            setPadding(dp(13f), dp(5f), dp(13f), dp(5f))
            background = GradientDrawable().apply {
                cornerRadius = dp(14f).toFloat()
                setColor(0xE00C0818.toInt())
                setStroke(dp(1f), 0x999B5CFF.toInt())
            }
        }
        root.addView(
            statusBadge,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.TOP or Gravity.CENTER_HORIZONTAL
            ).apply { topMargin = dp(8f) }
        )

        fun flashStatus(msg: String) {
            statusBadge.text = msg
            handler.postDelayed({
                if (state == EditorState.EDITING) {
                    statusBadge.text = "ANGELIC HUD EDITOR  •  Drag elements anywhere"
                }
            }, 1400L)
        }

        val maxToolbarW = (screenW - dp(16f)).coerceAtLeast(dp(280f))
        val toolbar = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(10f), dp(8f), dp(10f), dp(8f))
            background = GradientDrawable().apply {
                cornerRadius = dp(16f).toFloat()
                setColor(0xEB0B0716.toInt())
                setStroke(dp(1.2f), 0xBB9B5CFF.toInt())
            }
        }

        val selectorScroll = HorizontalScrollView(activity).apply { isHorizontalScrollBarEnabled = false }
        val selectorRow = LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val selectorChips = mutableMapOf<String, TextView>()
        editableItems.forEach { el ->
            val chip = smallChip(el.label.ifBlank { el.id }, 0xFF16102A.toInt(), 0x559B5CFF.toInt(), 0xFFBDB5D6.toInt()) {
                selectedId = el.id
                refreshAll()
            }
            selectorChips[el.id] = chip
            selectorRow.addView(chip, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                marginEnd = dp(5f)
            })
        }
        selectorScroll.addView(selectorRow)
        toolbar.addView(selectorScroll, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT))

        val actionsScroll = HorizontalScrollView(activity).apply {
            isHorizontalScrollBarEnabled = false
            setPadding(0, dp(6f), 0, 0)
        }
        val actionsRow = LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val toggleBtn = smallChip("ON", 0xFF7C3AED.toInt(), 0xAAC4B5FD.toInt(), 0xFFFFFFFF.toInt()) {
            pushUndoSnapshot()
            mutateSelected { it.copy(enabled = !it.enabled) }
            refreshAll()
        }
        val undoBtn = smallChip("Undo", 0xFF191230.toInt(), 0x55BDB5D6.toInt(), 0xFFE2D4FF.toInt()) {
            if (undoStack.isNotEmpty()) {
                redoStack.addLast(currentLayouts.map { it.copy() })
                currentLayouts = undoStack.removeLast().toMutableList()
                syncNodePositions(nodeViews, screenW, screenH)
                refreshAll()
            }
        }
        val redoBtn = smallChip("Redo", 0xFF191230.toInt(), 0x55BDB5D6.toInt(), 0xFFE2D4FF.toInt()) {
            if (redoStack.isNotEmpty()) {
                undoStack.addLast(currentLayouts.map { it.copy() })
                currentLayouts = redoStack.removeLast().toMutableList()
                syncNodePositions(nodeViews, screenW, screenH)
                refreshAll()
            }
        }
        val resetOneBtn = smallChip("Reset", 0xFF191230.toInt(), 0x55BDB5D6.toInt(), 0xFFC4B5FD.toInt()) {
            pushUndoSnapshot()
            val def = defaultForId(selectedId)
            updateLayoutById(selectedId) { def }
            syncNodePositions(nodeViews, screenW, screenH)
            refreshAll()
        }
        val resetAllBtn = smallChip("Reset All", 0xFF281326.toInt(), 0x66F87171.toInt(), 0xFFFCA5A5.toInt()) {
            pushUndoSnapshot()
            AngelicBridge.resetHudLayout()
            reloadFromSnapshot()
            showInteractiveEditor()
        }
        val cancelBtn = smallChip("Cancel", 0xFF1D182F.toInt(), 0x66BDB5D6.toInt(), 0xFFD8D0EC.toInt()) {
            currentLayouts = layoutBeforeEdit.map { it.copy() }.toMutableList()
            teardownEditorToIdle(notifyManager = true)
        }
        val saveBtn = smallChip("Save", 0xFF2A1952.toInt(), 0xAA9B5CFF.toInt(), 0xFFE2D4FF.toInt()) {
            persistCurrentLayout()
            layoutBeforeEdit = currentLayouts.map { it.copy() }
            flashStatus("✦ Layout Saved")
        }
        val doneBtn = smallChip("Done", 0xFF9B5CFF.toInt(), 0xFFE2D4FF.toInt(), 0xFF0A0614.toInt()) {
            persistCurrentLayout()
            teardownEditorToIdle(notifyManager = true)
        }
        listOf(toggleBtn, undoBtn, redoBtn, resetOneBtn, resetAllBtn, cancelBtn, saveBtn, doneBtn).forEachIndexed { idx, btn ->
            actionsRow.addView(btn, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                if (idx < 7) marginEnd = dp(5f)
            })
        }
        actionsScroll.addView(actionsRow)
        toolbar.addView(actionsScroll, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT))

        val controlsScroll = HorizontalScrollView(activity).apply {
            isHorizontalScrollBarEnabled = false
            setPadding(0, dp(6f), 0, 0)
        }
        val controlsRow = LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val scaleLabel = TextView(activity).apply { setTextColor(0xFFBDB5D6.toInt()); textSize = 10.5f }
        val scaleMinus = smallChip("−", 0xFF191230.toInt(), 0x559B5CFF.toInt(), 0xFFF8F7FF.toInt()) {
            pushUndoSnapshot()
            mutateSelected { it.copy(scale = (it.scale - 0.1f).coerceIn(0.6f, 2.0f)) }
            refreshAll()
        }
        val scalePlus = smallChip("+", 0xFF191230.toInt(), 0x559B5CFF.toInt(), 0xFFF8F7FF.toInt()) {
            pushUndoSnapshot()
            mutateSelected { it.copy(scale = (it.scale + 0.1f).coerceIn(0.6f, 2.0f)) }
            refreshAll()
        }
        val opLabel = TextView(activity).apply { setTextColor(0xFFBDB5D6.toInt()); textSize = 10.5f }
        val opMinus = smallChip("−", 0xFF191230.toInt(), 0x559B5CFF.toInt(), 0xFFF8F7FF.toInt()) {
            pushUndoSnapshot()
            mutateSelected { it.copy(opacity = (it.opacity - 0.1f).coerceIn(0.2f, 1.0f)) }
            refreshAll()
        }
        val opPlus = smallChip("+", 0xFF191230.toInt(), 0x559B5CFF.toInt(), 0xFFF8F7FF.toInt()) {
            pushUndoSnapshot()
            mutateSelected { it.copy(opacity = (it.opacity + 0.1f).coerceIn(0.2f, 1.0f)) }
            refreshAll()
        }
        val centerBtn = smallChip("Center", 0xFF191230.toInt(), 0x559B5CFF.toInt(), 0xFFE2D4FF.toInt()) {
            pushUndoSnapshot()
            mutateSelected { it.copy(x = 0.5f, y = 0.5f) }
            syncNodePositions(nodeViews, screenW, screenH)
            refreshAll()
        }
        controlsRow.addView(scaleMinus)
        controlsRow.addView(scaleLabel, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
            marginStart = dp(5f); marginEnd = dp(5f)
        })
        controlsRow.addView(scalePlus, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { marginEnd = dp(10f) })
        controlsRow.addView(opMinus)
        controlsRow.addView(opLabel, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
            marginStart = dp(5f); marginEnd = dp(5f)
        })
        controlsRow.addView(opPlus, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { marginEnd = dp(10f) })
        controlsRow.addView(centerBtn, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { marginEnd = dp(10f) })

        val swatches = listOf("#F8F7FF", "#E2D4FF", "#9B5CFF", "#34D399", "#7DD3FC", "#FCD34D", "#F87171")
        val swatchViews = mutableListOf<Pair<String, View>>()
        swatches.forEach { hex ->
            val dot = View(activity).apply {
                setOnClickListener {
                    pushUndoSnapshot()
                    mutateSelected { it.copy(colorHex = hex) }
                    refreshAll()
                }
            }
            swatchViews.add(hex to dot)
            controlsRow.addView(dot, LinearLayout.LayoutParams(dp(20f), dp(20f)).apply { marginEnd = dp(6f) })
        }
        controlsScroll.addView(controlsRow)
        toolbar.addView(controlsScroll, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT))

        editableItems.forEach { el ->
            val preview = when (el.id) {
                "angelic_watermark" -> buildWatermarkTextView(el)
                "angelic_logo_overlay" -> buildLogoOverlayView(el)
                "angelic_branding_badge" -> buildBrandingBadgeView(el)
                "custom_crosshair" -> CustomCrosshairView(
                    activity,
                    style = crosshairStyle,
                    radiusPx = dp(crosshairSizeDp * el.scale).toFloat(),
                    colorInt = parseColorInt(el.colorHex, 0xFFE2D4FF.toInt())
                )
                "fps_display" -> buildTextPillView(el, "FPS 60")
                "cps_display" -> buildTextPillView(el, "CPS 0 | 0")
                "clock_hud" -> buildTextPillView(el, "12:00")
                "direction_hud" -> buildTextPillView(el, "N 0°")
                "player_info" -> buildTextPillView(el, "● Player")
                "session_stats" -> buildTextPillView(el, "⏱ 00:00")
                else -> buildTextPillView(el, "RAM 42%")
            }
            val lp = if (el.id == "custom_crosshair") {
                val boxPx = dp((crosshairSizeDp * 2.8f * el.scale).coerceIn(38f, 124f))
                FrameLayout.LayoutParams(boxPx, boxPx).apply {
                    leftMargin = ((el.x * screenW) - boxPx / 2f).toInt().coerceIn(0, (screenW - boxPx).coerceAtLeast(0))
                    topMargin = ((el.y * screenH) - boxPx / 2f).toInt().coerceIn(0, (screenH - boxPx).coerceAtLeast(0))
                }
            } else if (el.id == "angelic_logo_overlay") {
                val iconPx = dp(42f * el.scale)
                FrameLayout.LayoutParams(iconPx, iconPx).apply {
                    leftMargin = (el.x * screenW).toInt().coerceIn(0, (screenW - iconPx).coerceAtLeast(0))
                    topMargin = (el.y * screenH).toInt().coerceIn(0, (screenH - iconPx).coerceAtLeast(0))
                }
            } else {
                FrameLayout.LayoutParams(FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT).apply {
                    leftMargin = (el.x * screenW).toInt().coerceIn(0, (screenW - dp(80f)).coerceAtLeast(0))
                    topMargin = (el.y * screenH).toInt().coerceIn(0, (screenH - dp(36f)).coerceAtLeast(0))
                }
            }

            var downRawX = 0f
            var downRawY = 0f
            var startMarginX = 0
            var startMarginY = 0
            var dragMoved = false
            preview.setOnTouchListener { v, event ->
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        selectedId = el.id
                        downRawX = event.rawX
                        downRawY = event.rawY
                        val p = v.layoutParams as FrameLayout.LayoutParams
                        startMarginX = p.leftMargin
                        startMarginY = p.topMargin
                        dragMoved = false
                        v.bringToFront()
                        statusBadge.bringToFront()
                        toolbar.bringToFront()
                        refreshAll()
                        true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        val dx = event.rawX - downRawX
                        val dy = event.rawY - downRawY
                        if (!dragMoved && (Math.abs(dx) > dp(4f) || Math.abs(dy) > dp(4f))) {
                            pushUndoSnapshot()
                            dragMoved = true
                        }
                        val p = v.layoutParams as FrameLayout.LayoutParams
                        val vw = v.width.coerceAtLeast(dp(40f))
                        val vh = v.height.coerceAtLeast(dp(26f))
                        val nx = (startMarginX + dx).toInt().coerceIn(0, (screenW - vw).coerceAtLeast(0))
                        val ny = (startMarginY + dy).toInt().coerceIn(0, (screenH - vh).coerceAtLeast(0))
                        p.leftMargin = nx
                        p.topMargin = ny
                        v.layoutParams = p
                        if (el.id == "custom_crosshair") {
                            updateLayoutById(el.id) { cur ->
                                cur.copy(
                                    x = ((nx + vw / 2f) / screenW.toFloat()).coerceIn(0f, 1f),
                                    y = ((ny + vh / 2f) / screenH.toFloat()).coerceIn(0f, 1f)
                                )
                            }
                        } else {
                            updateLayoutById(el.id) { cur ->
                                cur.copy(
                                    x = (nx.toFloat() / screenW.toFloat()).coerceIn(0f, 0.99f),
                                    y = (ny.toFloat() / screenH.toFloat()).coerceIn(0f, 0.99f)
                                )
                            }
                        }
                        true
                    }
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                        refreshAll()
                        true
                    }
                    else -> true
                }
            }
            nodeViews[el.id] = preview
            root.addView(preview, lp)
        }

        root.addView(
            toolbar,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT.takeIf { screenW > dp(740f) } ?: maxToolbarW,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
            ).apply { bottomMargin = dp(10f) }
        )

        refreshAll = {
            val sel = currentLayouts.firstOrNull { it.id == selectedId }
            selectorChips.forEach { (id, chip) ->
                val active = id == selectedId
                val el = currentLayouts.firstOrNull { it.id == id }
                chip.setTextColor(if (active) 0xFFFFFFFF.toInt() else if (el?.enabled == true) 0xFFDCD4F2.toInt() else 0xFF7B7394.toInt())
                chip.background = GradientDrawable().apply {
                    cornerRadius = dp(10f).toFloat()
                    setColor(if (active) 0xFF6D28D9.toInt() else 0xFF16102A.toInt())
                    setStroke(dp(1f), if (active) 0xFFE2D4FF.toInt() else 0x449B5CFF.toInt())
                }
            }
            toggleBtn.text = if (sel?.enabled == true) "ON" else "OFF"
            toggleBtn.background = GradientDrawable().apply {
                cornerRadius = dp(10f).toFloat()
                setColor(if (sel?.enabled == true) 0xFF7C3AED.toInt() else 0xFF211A36.toInt())
                setStroke(dp(1f), if (sel?.enabled == true) 0xFFE2D4FF.toInt() else 0x55BDB5D6.toInt())
            }
            undoBtn.alpha = if (undoStack.isNotEmpty()) 1f else 0.42f
            redoBtn.alpha = if (redoStack.isNotEmpty()) 1f else 0.42f
            scaleLabel.text = "Size ${"%.1f".format(Locale.US, sel?.scale ?: 1f)}x"
            opLabel.text = "Alpha ${((sel?.opacity ?: 1f) * 100).toInt()}%"
            swatchViews.forEach { (hex, dot) ->
                val active = sel?.colorHex.equals(hex, ignoreCase = true)
                dot.background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(parseColorInt(hex, Color.WHITE))
                    setStroke(if (active) dp(2.2f) else dp(1f), if (active) Color.WHITE else 0x66BDB5D6)
                }
            }
            currentLayouts.forEach { el ->
                val v = nodeViews[el.id] ?: return@forEach
                val isSel = el.id == selectedId
                v.alpha = if (el.enabled) el.opacity.coerceIn(0.2f, 1f) else 0.30f
                val strokeColor = if (isSel) 0xFFE2D4FF.toInt() else 0x669B5CFF
                val strokeWidth = if (isSel) dp(2f) else dp(1f)
                if (v is CustomCrosshairView) {
                    val boxPx = dp((crosshairSizeDp * 2.8f * el.scale).coerceIn(38f, 124f))
                    val p = v.layoutParams as FrameLayout.LayoutParams
                    if (p.width != boxPx || p.height != boxPx) {
                        p.width = boxPx
                        p.height = boxPx
                        p.leftMargin = ((el.x * screenW) - boxPx / 2f).toInt().coerceIn(0, (screenW - boxPx).coerceAtLeast(0))
                        p.topMargin = ((el.y * screenH) - boxPx / 2f).toInt().coerceIn(0, (screenH - boxPx).coerceAtLeast(0))
                        v.layoutParams = p
                    }
                    v.updateStyle(dp(crosshairSizeDp * el.scale).toFloat(), parseColorInt(el.colorHex, 0xFFE2D4FF.toInt()))
                    v.background = GradientDrawable().apply {
                        cornerRadius = dp(12f).toFloat()
                        setColor(if (isSel) 0x269B5CFF else 0x00000000)
                        setStroke(strokeWidth, strokeColor)
                    }
                } else if (v is ImageView) {
                    val iconPx = dp(42f * el.scale)
                    val p = v.layoutParams as FrameLayout.LayoutParams
                    p.width = iconPx
                    p.height = iconPx
                    v.layoutParams = p
                    v.background = GradientDrawable().apply {
                        shape = GradientDrawable.OVAL
                        setColor(if (isSel) 0x269B5CFF else 0x00000000)
                        setStroke(strokeWidth, strokeColor)
                    }
                } else {
                    v.background = GradientDrawable().apply {
                        cornerRadius = dp(10f).toFloat()
                        setColor(parseColorInt(el.bgColorHex, 0xCC0C0818.toInt()))
                        setStroke(strokeWidth, strokeColor)
                    }
                    if (v is TextView) {
                        v.setTextColor(parseColorInt(el.colorHex, 0xFFF8F7FF.toInt()))
                        v.setTextSize(TypedValue.COMPLEX_UNIT_SP, (el.textSizeSp * el.scale).coerceIn(9f, 24f))
                    } else if (v is LinearLayout) {
                        for (i in 0 until v.childCount) {
                            val child = v.getChildAt(i)
                            if (child is TextView) {
                                child.setTextColor(parseColorInt(el.colorHex, 0xFFE2D4FF.toInt()))
                                child.setTextSize(TypedValue.COMPLEX_UNIT_SP, (el.textSizeSp * el.scale).coerceIn(9f, 26f))
                            } else if (child is ImageView) {
                                child.layoutParams = LinearLayout.LayoutParams(dp(20f * el.scale), dp(20f * el.scale))
                            }
                        }
                    }
                }
            }
        }

        refreshAll()

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_PANEL,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            token = activity.window.decorView.windowToken
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        try {
            wm.addView(root, params)
            editorOverlayView = root
        } catch (_: Throwable) {
            state = EditorState.IDLE
        }
    }

    private fun syncNodePositions(nodeViews: Map<String, View>, screenW: Int, screenH: Int) {
        currentLayouts.forEach { el ->
            val v = nodeViews[el.id] ?: return@forEach
            val p = v.layoutParams as? FrameLayout.LayoutParams ?: return@forEach
            if (el.id == "custom_crosshair") {
                val boxPx = p.width.coerceAtLeast(dp(38f))
                p.leftMargin = ((el.x * screenW) - boxPx / 2f).toInt().coerceIn(0, (screenW - boxPx).coerceAtLeast(0))
                p.topMargin = ((el.y * screenH) - boxPx / 2f).toInt().coerceIn(0, (screenH - boxPx).coerceAtLeast(0))
            } else {
                p.leftMargin = (el.x * screenW).toInt().coerceIn(0, (screenW - dp(80f)).coerceAtLeast(0))
                p.topMargin = (el.y * screenH).toInt().coerceIn(0, (screenH - dp(36f)).coerceAtLeast(0))
            }
            v.layoutParams = p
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
            tv.text = String.format(Locale.US, "⏱ %02d:%02d", secs / 60L, secs % 60L)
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

    private fun buildWatermarkTextView(el: HudElementLayout): TextView {
        return TextView(activity).apply {
            text = "ANGELIC"
            alpha = el.opacity.coerceIn(0.2f, 1f)
            setTextColor(parseColorInt(el.colorHex, 0xFFE2D4FF.toInt()))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, (el.textSizeSp * el.scale).coerceIn(9f, 26f))
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            letterSpacing = 0.12f
            setPadding(dp(10f), dp(5f), dp(10f), dp(5f))
            background = GradientDrawable().apply {
                cornerRadius = dp(12f).toFloat()
                setColor(parseColorInt(el.bgColorHex, 0xCC0C0818.toInt()))
                setStroke(dp(1f), 0x889B5CFF.toInt())
            }
        }
    }

    private fun buildLogoOverlayView(el: HudElementLayout): ImageView {
        return ImageView(activity).apply {
            setImageResource(R.drawable.angelic_client_floating_icon)
            scaleType = ImageView.ScaleType.FIT_CENTER
            alpha = el.opacity.coerceIn(0.2f, 1f)
        }
    }

    private fun buildBrandingBadgeView(el: HudElementLayout): LinearLayout {
        val row = LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            alpha = el.opacity.coerceIn(0.2f, 1f)
            setPadding(dp(9f), dp(5f), dp(10f), dp(5f))
            background = GradientDrawable().apply {
                cornerRadius = dp(14f).toFloat()
                setColor(parseColorInt(el.bgColorHex, 0xCC0C0818.toInt()))
                setStroke(dp(1f), 0x999B5CFF.toInt())
            }
        }
        val icon = ImageView(activity).apply {
            setImageResource(R.drawable.angelic_client_floating_icon)
            scaleType = ImageView.ScaleType.FIT_CENTER
        }
        row.addView(icon, LinearLayout.LayoutParams(dp(20f * el.scale), dp(20f * el.scale)))
        val label = TextView(activity).apply {
            text = "  ANGELIC CLIENT"
            setTextColor(parseColorInt(el.colorHex, 0xFFE2D4FF.toInt()))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, (el.textSizeSp * el.scale).coerceIn(9f, 24f))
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
            setTextColor(parseColorInt(el.colorHex, 0xFFF8F7FF.toInt()))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, (el.textSizeSp * el.scale).coerceIn(9f, 24f))
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            setPadding(dp(10f), dp(5f), dp(10f), dp(5f))
            background = GradientDrawable().apply {
                cornerRadius = dp(10f).toFloat()
                setColor(parseColorInt(el.bgColorHex, 0xCC0C0818.toInt()))
                setStroke(dp(1f), 0x559B5CFF.toInt())
            }
        }
    }

    private fun addWatermarkText(el: HudElementLayout, screenW: Int, screenH: Int) {
        addPanel(buildWatermarkTextView(el), (el.x * screenW).toInt(), (el.y * screenH).toInt(), Gravity.TOP or Gravity.START)
    }

    private fun applyEdgeCutout(params: WindowManager.LayoutParams) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            params.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            params.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }
    }

    private fun addLogoOverlay(el: HudElementLayout, screenW: Int, screenH: Int) {
        val iconPx = dp(42f * el.scale)
        val params = WindowManager.LayoutParams(
            iconPx, iconPx,
            WindowManager.LayoutParams.TYPE_APPLICATION_PANEL,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = (el.x * screenW).toInt().coerceIn(0, (screenW - iconPx).coerceAtLeast(0))
            y = (el.y * screenH).toInt().coerceIn(0, (screenH - iconPx).coerceAtLeast(0))
            token = activity.window.decorView.windowToken
            applyEdgeCutout(this)
        }
        val view = buildLogoOverlayView(el)
        try {
            wm.addView(view, params)
            liveViews.add(view)
        } catch (_: Throwable) {
        }
    }

    private fun addBrandingBadge(el: HudElementLayout, screenW: Int, screenH: Int) {
        addPanel(buildBrandingBadgeView(el), (el.x * screenW).toInt(), (el.y * screenH).toInt(), Gravity.TOP or Gravity.START)
    }

    private fun addTextPill(el: HudElementLayout, initial: String, screenW: Int, screenH: Int): TextView {
        val tv = buildTextPillView(el, initial)
        addPanel(tv, (el.x * screenW).toInt(), (el.y * screenH).toInt(), Gravity.TOP or Gravity.START)
        return tv
    }

    private fun addCrosshair(el: HudElementLayout, screenW: Int, screenH: Int) {
        val sizeDp = crosshairSizeDp * el.scale
        val boxPx = dp((sizeDp * 2.6f).coerceIn(22f, 112f))
        val view = CustomCrosshairView(
            activity,
            style = crosshairStyle,
            radiusPx = dp(sizeDp).toFloat(),
            colorInt = parseColorInt(el.colorHex, 0xFFE2D4FF.toInt())
        ).apply {
            alpha = el.opacity.coerceIn(0.2f, 1f)
        }
        val params = WindowManager.LayoutParams(
            boxPx, boxPx,
            WindowManager.LayoutParams.TYPE_APPLICATION_PANEL,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = ((el.x * screenW) - boxPx / 2f).toInt().coerceIn(0, (screenW - boxPx).coerceAtLeast(0))
            y = ((el.y * screenH) - boxPx / 2f).toInt().coerceIn(0, (screenH - boxPx).coerceAtLeast(0))
            token = activity.window.decorView.windowToken
            applyEdgeCutout(this)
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
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = gravityMode
            this.x = x
            this.y = y
            token = activity.window.decorView.windowToken
            applyEdgeCutout(this)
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
        try { wm.removeViewImmediate(v) } catch (_: Throwable) {}
    }

    fun hide() {
        running = false
        state = EditorState.IDLE
        exitingEditor = false
        if (activeInstance?.get() === this) {
            activeInstance = null
        }
        unregisterCompass()
        undoStack.clear()
        redoStack.clear()
        handler.removeCallbacksAndMessages(null)
        clearLiveViews()
        removeViewSafe(editorOverlayView)
        editorOverlayView = null
    }

    private fun runOnMain(block: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) block()
        else handler.post(block)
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
