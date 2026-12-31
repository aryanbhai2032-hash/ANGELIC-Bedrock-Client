package com.angelic.core

import android.app.ActivityManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.view.Display
import org.levimc.launcher.core.auth.MsftAccountStore
import org.levimc.launcher.core.mods.inbuilt.manager.InbuiltModManager
import org.levimc.launcher.core.mods.inbuilt.model.ModIds
import org.levimc.launcher.core.versions.GameVersion
import org.levimc.launcher.core.versions.VersionManager
import org.levimc.launcher.settings.FeatureSettings
import org.levimc.launcher.util.PlayStoreValidator
import java.util.concurrent.Executors

data class DeviceAndGameStatus(
    val mcInstalled: Boolean,
    val mcFromPlayStore: Boolean,
    val detectedMcVersion: String,
    val selectedInstanceName: String,
    val selectedVersion: GameVersion?,
    val instanceCount: Int,
    val deviceModel: String,
    val androidVersion: String,
    val apiLevel: Int,
    val displayRefreshHz: Int,
    val systemRamTotalMb: Long,
    val systemRamAvailMb: Long,
    val accountGamertag: String?,
    val accountCount: Int
)

/**
 * Bidirectional, non-clobbering synchronization between ANGELIC's Rust engine
 * (angelic_config.json / angelic_profiles.json) and LeviLauncher-Android's
 * SharedPreferences (inbuilt_mods_prefs / mod_menu_wind_appearance / FeatureSettings).
 */
object AngelicSync {

    private const val MENU_PREFS_NAME = "mod_menu_wind_appearance"

    private val syncExecutor = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "angelic-sync-writer").apply { isDaemon = true }
    }

    private val DIRECT_INBUILT_MAP = mapOf(
        "fps_display" to ModIds.FPS_DISPLAY,
        "cps_display" to ModIds.CPS_DISPLAY,
        "fps_unlocker" to ModIds.FPS_UNLOCKER,
        "zoom" to ModIds.ZOOM,
        "auto_sprint" to ModIds.AUTO_SPRINT,
        "snaplook" to ModIds.SNAPLOOK,
        "gyro" to ModIds.GYRO,
        "virtual_cursor" to ModIds.VIRTUAL_CURSOR,
        "more_buttons" to ModIds.MORE_BUTTONS,
        "hotbar_slot" to ModIds.HOTBAR_SLOT,
        "pojav_controls" to ModIds.POJAV_CONTROLS,
        "camera_perspective" to ModIds.CAMERA_PERSPECTIVE,
        "quick_drop" to ModIds.QUICK_DROP,
        "toggle_hud" to ModIds.TOGGLE_HUD
    )

    private val REVERSE_INBUILT_MAP = DIRECT_INBUILT_MAP.entries.associate { (k, v) -> v to k }

    /**
     * Startup / pre-launch entrypoint:
     * - On a genuine fresh install (no seed flag and no existing inbuilt prefs), seeds once from Rust.
     * - On every subsequent start or upgrade from an older version, preserves launcher/in-game prefs
     *   and imports any edits back into Rust without overwriting user choices.
     */
    @JvmStatic
    fun syncOnStartupOrLaunch(context: Context, initialSnapshot: EngineSnapshot? = null): EngineSnapshot {
        val app = context.applicationContext ?: context
        val imm = InbuiltModManager.getInstance(app)
        val snap = initialSnapshot ?: AngelicBridge.ensureInitialized(app)
        val action = AngelicSyncPolicy.decideStartupAction(imm.isInitialSeedDone, imm.hasAnyUserPrefs())
        return if (action == AngelicSyncPolicy.StartupAction.SEED_FROM_ENGINE) {
            resetLauncherFromSnapshot(app, snap)
            imm.setInitialSeedDone(true)
            snap
        } else {
            if (!imm.isInitialSeedDone) {
                imm.setInitialSeedDone(true)
            }
            importLauncherStateToEngine(app, snap) ?: snap
        }
    }

    /**
     * Pulls persisted SharedPreferences / FeatureSettings values into Rust only where they
     * exist locally and differ from Rust's current snapshot. Never writes back to SharedPreferences
     * or mod_menu_wind_appearance, and never touches Rust-only settings (branding defaults,
     * launcher glass blur/bloom, profiles, non-inbuilt modules).
     */
    @JvmStatic
    fun importLauncherStateToEngine(context: Context, fallbackSnapshot: EngineSnapshot? = null): EngineSnapshot? {
        val app = context.applicationContext ?: context
        if (!AngelicBridge.isAvailable()) return fallbackSnapshot
        val current = AngelicBridge.getSnapshot() ?: fallbackSnapshot ?: return null
        val imm = InbuiltModManager.getInstance(app)
        val fs = try {
            FeatureSettings.getInstance()
        } catch (_: Throwable) {
            null
        }

        val cfg = current.config
        var nextGame = cfg.game
        var nextAccount = cfg.account
        var nextGeneral = cfg.general
        var nextFw = cfg.floatingWindow
        var configDirty = false

        if (fs != null) {
            if (nextGame.versionIsolation != fs.isVersionIsolationEnabled) {
                nextGame = nextGame.copy(versionIsolation = fs.isVersionIsolationEnabled)
                configDirty = true
            }
            if (nextGame.foregroundService != fs.isForegroundServiceEnabled) {
                nextGame = nextGame.copy(foregroundService = fs.isForegroundServiceEnabled)
                configDirty = true
            }
            if (nextGame.lowerTouchLatency != fs.isLowerTouchLatencyEnabled) {
                nextGame = nextGame.copy(lowerTouchLatency = fs.isLowerTouchLatencyEnabled)
                configDirty = true
            }
            if (nextAccount.launcherManagedMcLogin != fs.isLauncherManagedMcLoginEnabled) {
                nextAccount = nextAccount.copy(launcherManagedMcLogin = fs.isLauncherManagedMcLoginEnabled)
                configDirty = true
            }
        }

        if (imm.hasNotificationsEnabled() && nextGeneral.notificationToasts != imm.isNotificationsEnabled) {
            nextGeneral = nextGeneral.copy(notificationToasts = imm.isNotificationsEnabled)
            configDirty = true
        }
        if (nextGeneral.clientEnabled && imm.hasFloatingMasterEnabled() && nextFw.masterEnabled != imm.isFloatingMasterEnabled) {
            nextFw = nextFw.copy(masterEnabled = imm.isFloatingMasterEnabled)
            configDirty = true
        }
        if (imm.hasFloatingManualHidden() && nextFw.manualHidden != imm.isFloatingManualHidden) {
            nextFw = nextFw.copy(manualHidden = imm.isFloatingManualHidden)
            configDirty = true
        }
        if (imm.hasFloatingAutoPauseVisibility()) {
            val autoPause = imm.isFloatingAutoPauseVisibility
            if (nextFw.autoPauseVisibility != autoPause || nextGame.pauseMenuOnlyModMenu != autoPause) {
                nextFw = nextFw.copy(autoPauseVisibility = autoPause)
                nextGame = nextGame.copy(pauseMenuOnlyModMenu = autoPause)
                configDirty = true
            }
        }
        if (imm.hasFloatingButtonPos()) {
            val bx = imm.floatingButtonXNorm
            val by = imm.floatingButtonYNorm
            if (kotlin.math.abs(nextFw.buttonXNorm - bx) > 0.0005f || kotlin.math.abs(nextFw.buttonYNorm - by) > 0.0005f) {
                nextFw = nextFw.copy(buttonXNorm = bx, buttonYNorm = by)
                configDirty = true
            }
        }
        if (imm.hasFloatingButtonSizeDp()) {
            val size = imm.floatingButtonSizeDp
            if (nextFw.buttonSizeDp != size) {
                nextFw = nextFw.copy(buttonSizeDp = size)
                configDirty = true
            }
        }
        if (imm.hasLauncherHudHideEnabled() && nextGame.hideLauncherHudInMenus != imm.isLauncherHudHideEnabled) {
            nextGame = nextGame.copy(hideLauncherHudInMenus = imm.isLauncherHudHideEnabled)
            configDirty = true
        }
        if (imm.hasModMenuOpacity()) {
            val op = imm.modMenuOpacity
            if (nextFw.menuOpacity != op || nextGame.modMenuOpacity != op) {
                nextFw = nextFw.copy(menuOpacity = op)
                nextGame = nextGame.copy(modMenuOpacity = op)
                configDirty = true
            }
        }
        if (imm.hasModMenuButtonOpacity()) {
            val op = imm.modMenuButtonOpacity
            if (nextFw.buttonOpacity != op || nextGame.modMenuButtonOpacity != op) {
                nextFw = nextFw.copy(buttonOpacity = op)
                nextGame = nextGame.copy(modMenuButtonOpacity = op)
                configDirty = true
            }
        }
        if (imm.hasModMenuCompact() && nextFw.compactMenu != imm.isModMenuCompact) {
            nextFw = nextFw.copy(compactMenu = imm.isModMenuCompact)
            configDirty = true
        }

        if (configDirty) {
            AngelicBridge.saveConfig(
                cfg.copy(
                    general = nextGeneral,
                    game = nextGame,
                    floatingWindow = nextFw,
                    account = nextAccount
                )
            )
        }

        val favorites = if (imm.hasFavoritesSet()) imm.favoriteModKeys else null
        var hudDirty = false
        val updatedHud = cfg.hudLayout.map { el ->
            when (el.id) {
                "fps_display" -> {
                    val en = if (imm.hasInbuiltModEnabled(ModIds.FPS_DISPLAY)) imm.resolveInbuiltModEnabled(ModIds.FPS_DISPLAY, el.enabled) else el.enabled
                    val op = if (imm.hasOverlayOpacity(ModIds.FPS_DISPLAY)) (imm.getOverlayOpacity(ModIds.FPS_DISPLAY) / 100f).coerceIn(0.2f, 1f) else el.opacity
                    if (en != el.enabled || kotlin.math.abs(op - el.opacity) > 0.005f) {
                        hudDirty = true
                        el.copy(enabled = en, opacity = op)
                    } else el
                }
                "cps_display" -> {
                    val en = if (imm.hasInbuiltModEnabled(ModIds.CPS_DISPLAY)) imm.resolveInbuiltModEnabled(ModIds.CPS_DISPLAY, el.enabled) else el.enabled
                    val op = if (imm.hasOverlayOpacity(ModIds.CPS_DISPLAY)) (imm.getOverlayOpacity(ModIds.CPS_DISPLAY) / 100f).coerceIn(0.2f, 1f) else el.opacity
                    if (en != el.enabled || kotlin.math.abs(op - el.opacity) > 0.005f) {
                        hudDirty = true
                        el.copy(enabled = en, opacity = op)
                    } else el
                }
                else -> el
            }
        }
        if (hudDirty) {
            AngelicBridge.saveHudLayout(updatedHud, null)
        }

        for (mod in current.modules) {
            val engineId = mod.definition.id
            val nativeId = DIRECT_INBUILT_MAP[engineId] ?: continue

            if (imm.hasInbuiltModEnabled(nativeId)) {
                val localEnabled = imm.resolveInbuiltModEnabled(nativeId, mod.state.enabled)
                if (localEnabled != mod.state.enabled) {
                    AngelicBridge.toggleModule(engineId, localEnabled)
                }
            }

            if (favorites != null) {
                val prefixedKey = AngelicSyncPolicy.inbuiltFavoriteKey(nativeId)
                val localFav = favorites.contains(prefixedKey)
                if (localFav != mod.state.favorite) {
                    AngelicBridge.setModuleFavorite(engineId, localFav)
                }
            }

            importSingleModuleSettings(engineId, nativeId, mod, imm)
        }

        return AngelicBridge.getSnapshot() ?: current
    }

    private fun importSingleModuleSettings(
        engineId: String,
        nativeId: String,
        mod: ModuleView,
        imm: InbuiltModManager
    ) {
        fun syncIntIfPresent(key: String, present: Boolean, localVal: Int) {
            if (!present) return
            val existing = (mod.state.settings[key]?.value as? Number)?.toInt()
            if (existing != null && existing != localVal) {
                AngelicBridge.setModuleSetting(engineId, key, "int", localVal)
            }
        }
        when (engineId) {
            "zoom" -> {
                syncIntIfPresent("zoom_level", imm.hasZoomLevel(), imm.zoomLevel)
                syncIntIfPresent("transition_ms", imm.hasZoomTransitionDuration(), imm.zoomTransitionDuration)
            }
            "fps_unlocker" -> syncIntIfPresent("target_fps", imm.hasFpsUnlockerTarget(), imm.fpsUnlockerTarget)
            "gyro" -> {
                syncIntIfPresent("sensitivity", imm.hasGyroSensitivityMultiplier(), imm.gyroSensitivityMultiplier)
                syncIntIfPresent("deadzone", imm.hasGyroDeadzone(), imm.gyroDeadzone)
            }
            "virtual_cursor" -> syncIntIfPresent("sensitivity", imm.hasCursorSensitivity(), imm.cursorSensitivity)
            "fps_display", "cps_display" -> syncIntIfPresent("opacity", imm.hasOverlayOpacity(nativeId), imm.getOverlayOpacity(nativeId))
        }
    }

    /**
     * Explicit full overwrite used ONLY for genuine fresh installs or user-triggered Reset All.
     */
    @JvmStatic
    fun resetLauncherFromSnapshot(context: Context, snapshot: EngineSnapshot) {
        val app = context.applicationContext ?: context
        val cfg = snapshot.config
        val imm = InbuiltModManager.getInstance(app)
        syncConfigDeltaToLauncher(app, cfg, cfg, forceOverwrite = true)
        for (mod in snapshot.modules) {
            syncSingleModuleToLauncher(app, mod.definition.id, mod)
        }
        imm.clearOverlayPosition(ModIds.FPS_DISPLAY)
        imm.clearOverlayPosition(ModIds.CPS_DISPLAY)
        imm.setInitialSeedDone(true)
        com.angelic.client.overlay.AngelicInGameOverlays.notifyConfigChanged()
    }

    /**
     * Pushes only the fields that actually changed between `prev` and `next` to FeatureSettings,
     * InbuiltModManager, and mod_menu_wind_appearance. Never wipes unrelated in-game customizations.
     */
    @JvmStatic
    fun syncConfigDeltaToLauncher(
        context: Context,
        prev: AngelicConfig,
        next: AngelicConfig,
        forceOverwrite: Boolean = false
    ) {
        val app = context.applicationContext ?: context

        // 1. FeatureSettings
        val fs = FeatureSettings.getInstance()
        if (AngelicSyncPolicy.shouldSyncConfigToInbuilt(forceOverwrite, prev.game.versionIsolation != next.game.versionIsolation)) {
            if (fs.isVersionIsolationEnabled != next.game.versionIsolation) fs.isVersionIsolationEnabled = next.game.versionIsolation
        }
        if (AngelicSyncPolicy.shouldSyncConfigToInbuilt(forceOverwrite, prev.game.foregroundService != next.game.foregroundService)) {
            if (fs.isForegroundServiceEnabled != next.game.foregroundService) fs.isForegroundServiceEnabled = next.game.foregroundService
        }
        if (AngelicSyncPolicy.shouldSyncConfigToInbuilt(forceOverwrite, prev.game.lowerTouchLatency != next.game.lowerTouchLatency)) {
            if (fs.isLowerTouchLatencyEnabled != next.game.lowerTouchLatency) fs.isLowerTouchLatencyEnabled = next.game.lowerTouchLatency
        }
        if (AngelicSyncPolicy.shouldSyncConfigToInbuilt(forceOverwrite, prev.account.launcherManagedMcLogin != next.account.launcherManagedMcLogin)) {
            if (fs.isLauncherManagedMcLoginEnabled != next.account.launcherManagedMcLogin) {
                fs.isLauncherManagedMcLoginEnabled = next.account.launcherManagedMcLogin
            }
        }

        // 2. InbuiltModManager (only changed fields — toggling Enable Client never wipes module states!)
        val imm = InbuiltModManager.getInstance(app)
        val masterOn = next.general.clientEnabled
        val prevFw = prev.floatingWindow
        val nextFw = next.floatingWindow

        if (AngelicSyncPolicy.shouldSyncConfigToInbuilt(forceOverwrite, prev.general.notificationToasts != next.general.notificationToasts)) {
            imm.setNotificationsEnabled(next.general.notificationToasts)
        }
        if (AngelicSyncPolicy.shouldSyncConfigToInbuilt(
                forceOverwrite,
                prev.general.clientEnabled != next.general.clientEnabled || prevFw.masterEnabled != nextFw.masterEnabled
            )
        ) {
            imm.setFloatingMasterEnabled(masterOn && nextFw.masterEnabled)
        }
        if (AngelicSyncPolicy.shouldSyncConfigToInbuilt(forceOverwrite, prevFw.manualHidden != nextFw.manualHidden)) {
            imm.setFloatingManualHidden(nextFw.manualHidden)
        }
        if (AngelicSyncPolicy.shouldSyncConfigToInbuilt(
                forceOverwrite,
                prevFw.autoPauseVisibility != nextFw.autoPauseVisibility || prev.game.pauseMenuOnlyModMenu != next.game.pauseMenuOnlyModMenu
            )
        ) {
            val autoPause = if (prevFw.autoPauseVisibility != nextFw.autoPauseVisibility) {
                nextFw.autoPauseVisibility
            } else {
                next.game.pauseMenuOnlyModMenu
            }
            imm.setFloatingAutoPauseVisibility(autoPause)
        }
        if (AngelicSyncPolicy.shouldSyncConfigToInbuilt(forceOverwrite, prevFw.showEditHudPill != nextFw.showEditHudPill)) {
            imm.setFloatingShowEditHudPill(nextFw.showEditHudPill)
        }
        if (AngelicSyncPolicy.shouldSyncConfigToInbuilt(
                forceOverwrite,
                prevFw.buttonXNorm != nextFw.buttonXNorm || prevFw.buttonYNorm != nextFw.buttonYNorm
            )
        ) {
            imm.setFloatingButtonNormalizedPos(nextFw.buttonXNorm, nextFw.buttonYNorm)
        }
        if (AngelicSyncPolicy.shouldSyncConfigToInbuilt(forceOverwrite, prevFw.buttonSizeDp != nextFw.buttonSizeDp)) {
            imm.setFloatingButtonSizeDp(nextFw.buttonSizeDp)
        }
        if (AngelicSyncPolicy.shouldSyncConfigToInbuilt(forceOverwrite, prev.game.hideLauncherHudInMenus != next.game.hideLauncherHudInMenus)) {
            imm.setLauncherHudHideEnabled(next.game.hideLauncherHudInMenus)
        }
        if (AngelicSyncPolicy.shouldSyncConfigToInbuilt(forceOverwrite, prevFw.menuOpacity != nextFw.menuOpacity)) {
            imm.commitModMenuOpacity(nextFw.menuOpacity)
        }
        if (AngelicSyncPolicy.shouldSyncConfigToInbuilt(forceOverwrite, prevFw.buttonOpacity != nextFw.buttonOpacity)) {
            imm.commitModMenuButtonOpacity(nextFw.buttonOpacity)
        }
        if (AngelicSyncPolicy.shouldSyncConfigToInbuilt(forceOverwrite, prevFw.compactMenu != nextFw.compactMenu)) {
            imm.setModMenuCompact(nextFw.compactMenu)
        }

        // 2b. Per-key delta updates to mod_menu_wind_appearance (never wipes unrelated in-game customizations)
        val menuPrefs = app.getSharedPreferences(MENU_PREFS_NAME, Context.MODE_PRIVATE)
        val editor = menuPrefs.edit()
        var menuDirty = false

        if (AngelicSyncPolicy.shouldPushMenuPaletteOrMode(forceOverwrite, prev.theme.mode, next.theme.mode)) {
            val paletteId = when (next.theme.mode) {
                "midnight_purple", "electric_blue", "magenta_eclipse", "original_angelic" -> next.theme.mode
                else -> "cosmic_bloom"
            }
            editor.putString("palette_id", paletteId)
            editor.putInt("theme", if (next.theme.mode == "light_glass") 2 else 1)
            menuDirty = true
        }
        if (AngelicSyncPolicy.shouldPushMenuGlow(
                forceOverwrite,
                prev.theme.bloomEnabled, next.theme.bloomEnabled,
                prev.theme.bloomIntensity, next.theme.bloomIntensity
            )
        ) {
            val glow = ((if (next.theme.bloomEnabled) next.theme.bloomIntensity else 0f) * 100f).toInt().coerceIn(0, 100)
            editor.putInt("glow_intensity", glow)
            menuDirty = true
        }
        if (AngelicSyncPolicy.shouldPushMenuBorder(forceOverwrite, prev.theme.borderIntensity, next.theme.borderIntensity)) {
            editor.putInt("border_intensity", (next.theme.borderIntensity * 100f).toInt().coerceIn(0, 100))
            menuDirty = true
        }
        if (AngelicSyncPolicy.shouldPushMenuAnimSpeed(
                forceOverwrite,
                prev.performance.uiAnimationsEnabled, next.performance.uiAnimationsEnabled,
                prev.theme.reducedMotion, next.theme.reducedMotion,
                prev.theme.animationIntensity, next.theme.animationIntensity
            )
        ) {
            val speed = if (next.performance.uiAnimationsEnabled && !next.theme.reducedMotion) {
                (next.theme.animationIntensity * 100f).toInt().coerceIn(0, 100)
            } else 0
            editor.putInt("animation_speed", speed)
            menuDirty = true
        }
        if (AngelicSyncPolicy.shouldPushMenuButtonSize(forceOverwrite, prevFw.buttonSizeDp, nextFw.buttonSizeDp)) {
            editor.putInt("button_size", nextFw.buttonSizeDp.coerceIn(40, 72))
            menuDirty = true
        }
        if (AngelicSyncPolicy.shouldPushMenuOrbGlow(
                forceOverwrite,
                prev.theme.bloomEnabled, next.theme.bloomEnabled,
                prev.theme.orbGlow, next.theme.orbGlow
            )
        ) {
            editor.putBoolean("orb_glow", next.theme.bloomEnabled && next.theme.orbGlow)
            menuDirty = true
        }
        if (menuDirty) {
            editor.commit()
        }

        com.angelic.client.overlay.AngelicInGameOverlays.notifyConfigChanged()
    }

    @JvmStatic
    fun syncModuleToggleToLauncher(context: Context, engineModId: String, enabled: Boolean) {
        val nativeId = DIRECT_INBUILT_MAP[engineModId] ?: return
        InbuiltModManager.getInstance(context.applicationContext ?: context).setInbuiltModEnabled(nativeId, enabled)
    }

    @JvmStatic
    fun syncModuleFavoriteToLauncher(context: Context, engineModId: String, favorite: Boolean) {
        val nativeId = DIRECT_INBUILT_MAP[engineModId] ?: return
        val favKey = AngelicSyncPolicy.inbuiltFavoriteKey(nativeId)
        InbuiltModManager.getInstance(context.applicationContext ?: context).setModFavorite(favKey, favorite)
    }

    @JvmStatic
    fun syncModuleSettingToLauncher(context: Context, engineModId: String, key: String, value: Any?) {
        val nativeId = DIRECT_INBUILT_MAP[engineModId] ?: return
        val num = (value as? Number)?.toInt() ?: return
        val imm = InbuiltModManager.getInstance(context.applicationContext ?: context)
        when (engineModId to key) {
            "zoom" to "zoom_level" -> imm.setZoomLevel(num)
            "zoom" to "transition_duration" -> imm.setZoomTransitionDuration(num)
            "zoom" to "transition_ms" -> imm.setZoomTransitionDuration(num)
            "fps_unlocker" to "target_fps" -> imm.setFpsUnlockerTarget(num)
            "gyro" to "sensitivity" -> imm.setGyroSensitivityMultiplier(num)
            "gyro" to "deadzone" -> imm.setGyroDeadzone(num)
            "virtual_cursor" to "sensitivity" -> imm.setCursorSensitivity(num)
            "fps_display" to "opacity" -> imm.setOverlayOpacity(nativeId, num)
            "cps_display" to "opacity" -> imm.setOverlayOpacity(nativeId, num)
        }
    }

    @JvmStatic
    fun syncSingleModuleToLauncher(context: Context, engineModId: String, moduleView: ModuleView?) {
        if (moduleView == null) return
        val nativeId = DIRECT_INBUILT_MAP[engineModId] ?: return
        val imm = InbuiltModManager.getInstance(context.applicationContext ?: context)
        imm.setInbuiltModEnabled(nativeId, moduleView.state.enabled)
        imm.setModFavorite(AngelicSyncPolicy.inbuiltFavoriteKey(nativeId), moduleView.state.favorite)
        moduleView.state.settings.forEach { (key, sv) ->
            syncModuleSettingToLauncher(context, engineModId, key, sv.value)
        }
    }

    @JvmStatic
    fun syncProfileModulesAndHudToLauncher(context: Context, snapshot: EngineSnapshot) {
        val app = context.applicationContext ?: context
        for (mod in snapshot.modules) {
            syncSingleModuleToLauncher(app, mod.definition.id, mod)
        }
        syncHudDeltaToLauncher(app, emptyList(), snapshot.config.hudLayout, forcePositions = true)
        com.angelic.client.overlay.AngelicInGameOverlays.notifyConfigChanged()
    }

    @JvmStatic
    fun syncHudDeltaToLauncher(
        context: Context,
        prev: List<HudElementLayout>,
        next: List<HudElementLayout>,
        forcePositions: Boolean
    ) {
        val app = context.applicationContext ?: context
        val imm = InbuiltModManager.getInstance(app)
        val prevById = prev.associateBy { it.id }
        val metrics = app.resources.displayMetrics
        val sw = metrics.widthPixels.coerceAtLeast(1)
        val sh = metrics.heightPixels.coerceAtLeast(1)
        next.forEach { el ->
            val nativeId = when (el.id) {
                "fps_display" -> ModIds.FPS_DISPLAY
                "cps_display" -> ModIds.CPS_DISPLAY
                else -> return@forEach
            }
            val old = prevById[el.id]
            if (old == null || old.enabled != el.enabled || forcePositions) {
                imm.setInbuiltModEnabled(nativeId, el.enabled)
            }
            if (old == null || kotlin.math.abs(old.opacity - el.opacity) > 0.005f || forcePositions) {
                imm.setOverlayOpacity(nativeId, (el.opacity * 100f).toInt().coerceIn(20, 100))
            }
            if (forcePositions || (old != null && (kotlin.math.abs(old.x - el.x) > 0.005f || kotlin.math.abs(old.y - el.y) > 0.005f))) {
                imm.setOverlayPosition(nativeId, (el.x * sw).toInt(), (el.y * sh).toInt())
            }
        }
        com.angelic.client.overlay.AngelicInGameOverlays.notifyConfigChanged()
    }

    @JvmStatic
    fun clearAndResetHudDisplays(context: Context, resetLayout: List<HudElementLayout>) {
        val app = context.applicationContext ?: context
        val imm = InbuiltModManager.getInstance(app)
        imm.clearOverlayPosition(ModIds.FPS_DISPLAY)
        imm.clearOverlayPosition(ModIds.CPS_DISPLAY)
        resetLayout.forEach { el ->
            when (el.id) {
                "fps_display" -> {
                    imm.setInbuiltModEnabled(ModIds.FPS_DISPLAY, el.enabled)
                    imm.setOverlayOpacity(ModIds.FPS_DISPLAY, (el.opacity * 100f).toInt().coerceIn(20, 100))
                }
                "cps_display" -> {
                    imm.setInbuiltModEnabled(ModIds.CPS_DISPLAY, el.enabled)
                    imm.setOverlayOpacity(ModIds.CPS_DISPLAY, (el.opacity * 100f).toInt().coerceIn(20, 100))
                }
            }
        }
        com.angelic.client.overlay.AngelicInGameOverlays.notifyConfigChanged()
    }

    @JvmStatic
    fun persistFloatingFromManager(context: Context) {
        val app = context.applicationContext ?: context
        if (!AngelicBridge.isAvailable()) return
        syncExecutor.execute {
            try {
                val imm = InbuiltModManager.getInstance(app)
                val snapshot = AngelicBridge.getSnapshot() ?: return@execute
                val autoPause = imm.isFloatingAutoPauseVisibility
                val updatedFw = snapshot.config.floatingWindow.copy(
                    masterEnabled = if (snapshot.config.general.clientEnabled) imm.isFloatingMasterEnabled else snapshot.config.floatingWindow.masterEnabled,
                    autoPauseVisibility = autoPause,
                    manualHidden = imm.isFloatingManualHidden,
                    showEditHudPill = imm.isFloatingShowEditHudPill,
                    buttonXNorm = imm.floatingButtonXNorm,
                    buttonYNorm = imm.floatingButtonYNorm,
                    buttonSizeDp = imm.floatingButtonSizeDp,
                    buttonOpacity = imm.modMenuButtonOpacity,
                    menuOpacity = imm.modMenuOpacity,
                    compactMenu = imm.isModMenuCompact
                )
                val updatedCfg = snapshot.config.copy(
                    general = snapshot.config.general.copy(notificationToasts = imm.isNotificationsEnabled),
                    floatingWindow = updatedFw,
                    game = snapshot.config.game.copy(
                        pauseMenuOnlyModMenu = autoPause,
                        hideLauncherHudInMenus = imm.isLauncherHudHideEnabled,
                        modMenuOpacity = imm.modMenuOpacity,
                        modMenuButtonOpacity = imm.modMenuButtonOpacity
                    )
                )
                AngelicBridge.saveConfig(updatedCfg)
            } catch (_: Throwable) {
            }
        }
    }

    @JvmStatic
    fun persistModuleToggleToEngine(context: Context, nativeModId: String, enabled: Boolean) {
        val engineId = REVERSE_INBUILT_MAP[nativeModId] ?: return
        if (!AngelicBridge.isAvailable()) return
        syncExecutor.execute {
            try {
                AngelicBridge.toggleModule(engineId, enabled)
            } catch (_: Throwable) {
            }
        }
    }

    @JvmStatic
    fun persistModuleFavoriteToEngine(context: Context, nativeModId: String, isInbuilt: Boolean, favorite: Boolean) {
        if (!isInbuilt) return
        val engineId = REVERSE_INBUILT_MAP[nativeModId] ?: return
        if (!AngelicBridge.isAvailable()) return
        syncExecutor.execute {
            try {
                AngelicBridge.setModuleFavorite(engineId, favorite)
            } catch (_: Throwable) {
            }
        }
    }

    @JvmStatic
    fun persistModuleSettingToEngine(context: Context, nativeModId: String, inbuiltConfigKey: String, rawValue: String?) {
        val engineId = REVERSE_INBUILT_MAP[nativeModId] ?: return
        val engineKey = AngelicSyncPolicy.mapInbuiltSettingKeyToEngine(nativeModId, inbuiltConfigKey) ?: return
        val intVal = rawValue?.toIntOrNull() ?: return
        if (!AngelicBridge.isAvailable()) return
        syncExecutor.execute {
            try {
                AngelicBridge.setModuleSetting(engineId, engineKey, "int", intVal)
            } catch (_: Throwable) {
            }
        }
    }

    @JvmStatic
    fun persistHudDisplaysToEngine(context: Context, screenW: Int, screenH: Int) {
        val app = context.applicationContext ?: context
        if (!AngelicBridge.isAvailable()) return
        val sw = screenW.coerceAtLeast(1).toFloat()
        val sh = screenH.coerceAtLeast(1).toFloat()
        syncExecutor.execute {
            try {
                val imm = InbuiltModManager.getInstance(app)
                val snapshot = AngelicBridge.getSnapshot() ?: return@execute
                var changed = false
                val updated = snapshot.config.hudLayout.map { el ->
                    val nativeId = when (el.id) {
                        "fps_display" -> ModIds.FPS_DISPLAY
                        "cps_display" -> ModIds.CPS_DISPLAY
                        else -> return@map el
                    }
                    val nextX = if (imm.hasOverlayPosition(nativeId)) (imm.getOverlayPositionX(nativeId, (el.x * sw).toInt()) / sw).coerceIn(0f, 0.96f) else el.x
                    val nextY = if (imm.hasOverlayPosition(nativeId)) (imm.getOverlayPositionY(nativeId, (el.y * sh).toInt()) / sh).coerceIn(0f, 0.94f) else el.y
                    val nextOp = if (imm.hasOverlayOpacity(nativeId)) (imm.getOverlayOpacity(nativeId) / 100f).coerceIn(0.2f, 1f) else el.opacity
                    val nextEn = if (imm.hasInbuiltModEnabled(nativeId)) imm.resolveInbuiltModEnabled(nativeId, el.enabled) else el.enabled
                    if (nextEn != el.enabled || kotlin.math.abs(nextX - el.x) > 0.002f || kotlin.math.abs(nextY - el.y) > 0.002f || kotlin.math.abs(nextOp - el.opacity) > 0.005f) {
                        changed = true
                        el.copy(enabled = nextEn, x = nextX, y = nextY, opacity = nextOp)
                    } else el
                }
                if (changed) {
                    AngelicBridge.saveHudLayout(updated, null)
                }
            } catch (_: Throwable) {
            }
        }
    }

    fun readDeviceAndGameStatus(context: Context): DeviceAndGameStatus {
        val app = context.applicationContext
        val mcInstalled = PlayStoreValidator.isMinecraftInstalled(app)
        val mcPlayStore = PlayStoreValidator.isMinecraftFromPlayStore(app)
        var detectedVersion = "Not installed"
        if (mcInstalled) {
            try {
                val info = app.packageManager.getPackageInfo("com.mojang.minecraftpe", 0)
                detectedVersion = info.versionName ?: "Unknown"
            } catch (_: PackageManager.NameNotFoundException) {
            }
        }

        val vm = try {
            VersionManager.get(app)
        } catch (_: Throwable) {
            null
        }
        val selected = vm?.selectedVersion
        val count = (vm?.installedVersions?.size ?: 0) + (vm?.customVersions?.size ?: 0)
        val instanceName = selected?.displayName?.takeIf { it.isNotBlank() }
            ?: selected?.versionCode
            ?: if (mcInstalled) "Minecraft $detectedVersion" else "No version selected"

        val am = app.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val mi = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(mi)
        val totalMb = mi.totalMem / (1024L * 1024L)
        val availMb = mi.availMem / (1024L * 1024L)

        var refreshHz = 60
        try {
            @Suppress("DEPRECATION")
            val wm = app.getSystemService(Context.WINDOW_SERVICE) as? android.view.WindowManager
            val display: Display? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                (context as? android.app.Activity)?.display ?: wm?.defaultDisplay
            } else {
                wm?.defaultDisplay
            }
            if (display != null) {
                refreshHz = display.refreshRate.toInt().coerceAtLeast(30)
            }
        } catch (_: Throwable) {
        }

        var gamertag: String? = null
        var accountCount = 0
        try {
            val accounts = MsftAccountStore.list(app)
            accountCount = accounts.size
            val active = accounts.firstOrNull { it.active } ?: accounts.firstOrNull()
            gamertag = active?.xboxGamertag?.takeIf { it.isNotBlank() }
                ?: active?.minecraftUsername?.takeIf { it.isNotBlank() }
        } catch (_: Throwable) {
        }

        return DeviceAndGameStatus(
            mcInstalled = mcInstalled,
            mcFromPlayStore = mcPlayStore,
            detectedMcVersion = detectedVersion,
            selectedInstanceName = instanceName,
            selectedVersion = selected,
            instanceCount = count,
            deviceModel = "${Build.MANUFACTURER} ${Build.MODEL}",
            androidVersion = Build.VERSION.RELEASE ?: "?",
            apiLevel = Build.VERSION.SDK_INT,
            displayRefreshHz = refreshHz,
            systemRamTotalMb = totalMb,
            systemRamAvailMb = availMb,
            accountGamertag = gamertag,
            accountCount = accountCount
        )
    }
}
