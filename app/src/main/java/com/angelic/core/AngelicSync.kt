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
 * Synchronizes ANGELIC Rust engine configuration/modules with the preserved LeviLauncher-Android
 * core managers (FeatureSettings, InbuiltModManager, VersionManager, MsftAccountStore).
 */
object AngelicSync {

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

    fun syncSnapshotToLauncher(context: Context, snapshot: EngineSnapshot) {
        val app = context.applicationContext
        val cfg = snapshot.config

        // 1. FeatureSettings
        val fs = FeatureSettings.getInstance()
        if (fs.isVersionIsolationEnabled != cfg.game.versionIsolation) {
            fs.isVersionIsolationEnabled = cfg.game.versionIsolation
        }
        if (fs.isForegroundServiceEnabled != cfg.game.foregroundService) {
            fs.isForegroundServiceEnabled = cfg.game.foregroundService
        }
        if (fs.isLowerTouchLatencyEnabled != cfg.game.lowerTouchLatency) {
            fs.isLowerTouchLatencyEnabled = cfg.game.lowerTouchLatency
        }
        if (fs.isLauncherManagedMcLoginEnabled != cfg.account.launcherManagedMcLogin) {
            fs.isLauncherManagedMcLoginEnabled = cfg.account.launcherManagedMcLogin
        }

        // 2. InbuiltModManager
        val imm = InbuiltModManager.getInstance(app)
        val masterOn = cfg.general.clientEnabled
        imm.setNotificationsEnabled(cfg.general.notificationToasts)
        imm.setPauseMenuOnly(cfg.game.pauseMenuOnlyModMenu)
        imm.setLauncherHudHideEnabled(cfg.game.hideLauncherHudInMenus)
        imm.setModMenuOpacity(cfg.game.modMenuOpacity)
        imm.setModMenuButtonOpacity(cfg.theme.orbOpacity.coerceIn(25, 100))

        // 2b. Sync Cosmic Bloom theme & orb appearance to in-game Mods Menu prefs
        val menuPrefs = app.getSharedPreferences("mod_menu_wind_appearance", Context.MODE_PRIVATE)
        val paletteId = when (cfg.theme.mode) {
            "midnight_purple", "electric_blue", "magenta_eclipse", "original_angelic" -> cfg.theme.mode
            "heavenly_dark_glass" -> "original_angelic"
            else -> "cosmic_bloom"
        }
        menuPrefs.edit()
            .putString("palette_id", paletteId)
            .putInt("theme", if (cfg.theme.mode == "light_glass") 2 else 1)
            .putInt("glow_intensity", (cfg.theme.glowIntensity * 100f).toInt().coerceIn(0, 100))
            .putInt("border_intensity", (cfg.theme.borderIntensity * 100f).toInt().coerceIn(0, 100))
            .putInt("animation_speed", if (cfg.performance.uiAnimationsEnabled) (cfg.theme.animationIntensity * 100f).toInt().coerceIn(0, 100) else 0)
            .putInt("button_size", cfg.theme.orbSizeDp.coerceIn(32, 84))
            .putBoolean("orb_glow", cfg.theme.orbGlow)
            .apply()

        for (mod in snapshot.modules) {
            val nativeId = DIRECT_INBUILT_MAP[mod.definition.id] ?: continue
            val shouldEnable = masterOn && mod.state.enabled
            imm.setInbuiltModEnabled(nativeId, shouldEnable)
            imm.setModFavorite(nativeId, mod.state.favorite)
            mod.state.settings.forEach { (key, sv) ->
                val num = (sv.value as? Number)?.toInt()
                if (num != null) {
                    when (mod.definition.id to key) {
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
