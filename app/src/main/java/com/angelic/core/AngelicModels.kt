package com.angelic.core

import com.google.gson.annotations.SerializedName

data class EngineSnapshot(
    @SerializedName("core_version") val coreVersion: String = "0.1.0",
    @SerializedName("min_mc_version") val minMcVersion: String = "1.21.80",
    val config: AngelicConfig = AngelicConfig(),
    val modules: List<ModuleView> = emptyList(),
    @SerializedName("active_modules_count") val activeModulesCount: Int = 0,
    @SerializedName("total_modules_count") val totalModulesCount: Int = 0,
    val profiles: List<ClientProfile> = emptyList(),
    @SerializedName("active_profile_id") val activeProfileId: String = "default",
    val performance: PerformanceSnapshot = PerformanceSnapshot(),
    val notices: List<String> = emptyList()
)

data class DispatchResult(
    val ok: Boolean = false,
    val message: String? = null,
    val error: String? = null,
    val payload: Map<String, Any>? = null,
    val snapshot: EngineSnapshot? = null
)

data class AngelicConfig(
    @SerializedName("schema_version") val schemaVersion: Int = 1,
    @SerializedName("active_profile_id") val activeProfileId: String = "default",
    val general: GeneralConfig = GeneralConfig(),
    val performance: PerformanceConfig = PerformanceConfig(),
    val game: GameConfig = GameConfig(),
    @SerializedName("floating_window") val floatingWindow: FloatingWindowConfig = FloatingWindowConfig(),
    val theme: ThemeConfig = ThemeConfig(),
    val account: AccountConfig = AccountConfig(),
    @SerializedName("hud_layout") val hudLayout: List<HudElementLayout> = emptyList(),
    @SerializedName("hud_profiles") val hudProfiles: Map<String, List<HudElementLayout>> = emptyMap(),
    @SerializedName("active_hud_profile") val activeHudProfile: String = "Default"
)

data class GeneralConfig(
    @SerializedName("client_enabled") val clientEnabled: Boolean = true,
    @SerializedName("show_watermark") val showWatermark: Boolean = false,
    @SerializedName("show_logo_overlay") val showLogoOverlay: Boolean = false,
    @SerializedName("show_branding_badge") val showBrandingBadge: Boolean = false,
    @SerializedName("branding_migrated_v211") val brandingMigratedV211: Boolean = true,
    @SerializedName("notification_toasts") val notificationToasts: Boolean = true,
    @SerializedName("start_on_minecraft") val startOnMinecraft: Boolean = true,
    val language: String = "en",
    @SerializedName("startup_behavior") val startupBehavior: String = "home",
    @SerializedName("opening_animation_enabled") val openingAnimationEnabled: Boolean = true
)

data class PerformanceConfig(
    val mode: String = "balanced",
    @SerializedName("low_performance_mode") val lowPerformanceMode: Boolean = false,
    @SerializedName("ui_animations_enabled") val uiAnimationsEnabled: Boolean = true,
    @SerializedName("background_particles") val backgroundParticles: Boolean = true,
    @SerializedName("background_blur") val backgroundBlur: Boolean = true,
    @SerializedName("diagnostics_overlay") val diagnosticsOverlay: Boolean = false,
    @SerializedName("max_particle_count") val maxParticleCount: Int = 24
)

data class GameConfig(
    @SerializedName("version_isolation") val versionIsolation: Boolean = false,
    @SerializedName("foreground_service") val foregroundService: Boolean = false,
    @SerializedName("lower_touch_latency") val lowerTouchLatency: Boolean = true,
    @SerializedName("pause_menu_only_mod_menu") val pauseMenuOnlyModMenu: Boolean = false,
    @SerializedName("hide_launcher_hud_in_menus") val hideLauncherHudInMenus: Boolean = true,
    @SerializedName("mod_menu_opacity") val modMenuOpacity: Int = 92,
    @SerializedName("mod_menu_button_opacity") val modMenuButtonOpacity: Int = 88,
    @SerializedName("auto_backup_worlds_notice") val autoBackupWorldsNotice: Boolean = true
)

data class FloatingWindowConfig(
    @SerializedName("master_enabled") val masterEnabled: Boolean = true,
    @SerializedName("auto_pause_visibility") val autoPauseVisibility: Boolean = false,
    @SerializedName("manual_hidden") val manualHidden: Boolean = false,
    @SerializedName("show_edit_hud_pill") val showEditHudPill: Boolean = false,
    @SerializedName("button_x_norm") val buttonXNorm: Float = 0.025f,
    @SerializedName("button_y_norm") val buttonYNorm: Float = 0.24f,
    @SerializedName("button_opacity") val buttonOpacity: Int = 88,
    @SerializedName("menu_opacity") val menuOpacity: Int = 92,
    @SerializedName("button_size_dp") val buttonSizeDp: Int = 50,
    @SerializedName("compact_menu") val compactMenu: Boolean = false
)

data class ThemeConfig(
    val mode: String = "heavenly_dark_glass",
    @SerializedName("accent_hex") val accentHex: String = "#9B5CFF",
    @SerializedName("blur_enabled") val blurEnabled: Boolean = true,
    @SerializedName("blur_intensity") val blurIntensity: Float = 0.62f,
    @SerializedName("bloom_enabled") val bloomEnabled: Boolean = true,
    @SerializedName("bloom_intensity") val bloomIntensity: Float = 0.72f,
    @SerializedName("glow_intensity") val glowIntensity: Float = 0.78f,
    @SerializedName("panel_opacity") val panelOpacity: Float = 0.68f,
    @SerializedName("animation_intensity") val animationIntensity: Float = 0.85f,
    @SerializedName("reduced_motion") val reducedMotion: Boolean = false,
    @SerializedName("border_intensity") val borderIntensity: Float = 0.78f,
    @SerializedName("orb_size_dp") val orbSizeDp: Int = 50,
    @SerializedName("orb_opacity") val orbOpacity: Int = 88,
    @SerializedName("orb_glow") val orbGlow: Boolean = true,
    @SerializedName("background_style") val backgroundStyle: String = "angelic_waves"
)

data class AccountConfig(
    @SerializedName("launcher_managed_mc_login") val launcherManagedMcLogin: Boolean = false,
    @SerializedName("auto_sync_local_backups") val autoSyncLocalBackups: Boolean = true
)

data class HudElementLayout(
    val id: String = "",
    val label: String = "",
    val enabled: Boolean = true,
    val x: Float = 0.05f,
    val y: Float = 0.05f,
    val scale: Float = 1.0f,
    val opacity: Float = 0.9f,
    @SerializedName("text_size_sp") val textSizeSp: Float = 13f,
    @SerializedName("color_hex") val colorHex: String = "#F8FAFF",
    @SerializedName("bg_color_hex") val bgColorHex: String = "#0F1426",
    val locked: Boolean = false
)

data class ModuleView(
    val definition: ModuleDefinition = ModuleDefinition(),
    val state: ModuleState = ModuleState()
)

data class ModuleDefinition(
    val id: String = "",
    val name: String = "",
    val description: String = "",
    val category: String = "utility",
    val compatibility: String = "supported",
    @SerializedName("compatibility_note") val compatibilityNote: String = "",
    val backend: String = "",
    @SerializedName("default_enabled") val defaultEnabled: Boolean = false,
    val settings: List<ModuleSettingSpec> = emptyList()
)

data class ModuleSettingSpec(
    val key: String = "",
    val label: String = "",
    val description: String = "",
    @SerializedName("default_value") val defaultValue: SettingValue = SettingValue(),
    val min: Double? = null,
    val max: Double? = null,
    val choices: List<String> = emptyList()
)

data class SettingValue(
    val type: String = "bool",
    val value: Any? = null
)

data class ModuleState(
    val enabled: Boolean = false,
    val favorite: Boolean = false,
    val settings: Map<String, SettingValue> = emptyMap()
)

data class ClientProfile(
    @SerializedName("schema_version") val schemaVersion: Int = 1,
    val id: String = "default",
    val name: String = "Default",
    val description: String = "",
    @SerializedName("is_default") val isDefault: Boolean = false,
    @SerializedName("updated_at_ms") val updatedAtMs: Long = 0L,
    val modules: Map<String, ModuleState> = emptyMap(),
    @SerializedName("hud_layout") val hudLayout: List<HudElementLayout> = emptyList()
)

data class PerformanceSnapshot(
    @SerializedName("session_uptime_secs") val sessionUptimeSecs: Long = 0L,
    @SerializedName("mem_total_mb") val memTotalMb: Long? = null,
    @SerializedName("mem_available_mb") val memAvailableMb: Long? = null,
    @SerializedName("mem_used_percent") val memUsedPercent: Float? = null,
    @SerializedName("process_rss_mb") val processRssMb: Float? = null,
    @SerializedName("load_avg_1m") val loadAvg1m: Float? = null,
    @SerializedName("fps_sample_count") val fpsSampleCount: Int = 0,
    @SerializedName("fps_current") val fpsCurrent: Float? = null,
    @SerializedName("fps_avg") val fpsAvg: Float? = null,
    @SerializedName("fps_min") val fpsMin: Float? = null,
    @SerializedName("fps_max") val fpsMax: Float? = null
)

object ModuleCategoryLabels {
    val all = listOf(
        "combat" to "Combat",
        "movement" to "Movement",
        "player" to "Player",
        "render" to "Render",
        "world" to "World",
        "utility" to "Utility",
        "hud" to "HUD",
        "performance" to "Performance",
        "miscellaneous" to "Misc"
    )

    fun display(id: String): String = all.firstOrNull { it.first == id }?.second ?: id.replaceFirstChar { it.uppercase() }
}
