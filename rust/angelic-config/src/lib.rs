use serde::{Deserialize, Serialize};
use std::collections::BTreeMap;
use std::fs;
use std::path::Path;
use thiserror::Error;

pub const CONFIG_SCHEMA_VERSION: u32 = 1;
pub const MIN_SUPPORTED_MC_VERSION: &str = "1.21.80";

#[derive(Debug, Error)]
pub enum ConfigError {
    #[error("I/O error: {0}")]
    Io(#[from] std::io::Error),
    #[error("JSON error: {0}")]
    Json(#[from] serde_json::Error),
    #[error("Validation error: {0}")]
    Validation(String),
}

#[derive(Debug, Clone, Serialize, Deserialize, PartialEq, Eq)]
#[serde(rename_all = "snake_case")]
pub enum ThemeMode {
    CosmicBloom,
    MidnightPurple,
    ElectricBlue,
    MagentaEclipse,
    OriginalAngelic,
    HeavenlyDarkGlass,
    LightGlass,
}

impl Default for ThemeMode {
    fn default() -> Self {
        Self::HeavenlyDarkGlass
    }
}

#[derive(Debug, Clone, Serialize, Deserialize, PartialEq, Eq)]
#[serde(rename_all = "snake_case")]
pub enum PerformanceMode {
    Quality,
    Balanced,
    Lightweight,
}

impl Default for PerformanceMode {
    fn default() -> Self {
        Self::Balanced
    }
}

#[derive(Debug, Clone, Serialize, Deserialize, PartialEq, Eq)]
#[serde(rename_all = "snake_case")]
pub enum StartupBehavior {
    Home,
    LastTab,
    QuickLaunch,
}

impl Default for StartupBehavior {
    fn default() -> Self {
        Self::Home
    }
}

fn serde_default_false() -> bool {
    false
}

#[derive(Debug, Clone, Serialize, Deserialize, PartialEq)]
#[serde(default)]
pub struct GeneralConfig {
    pub client_enabled: bool,
    pub show_watermark: bool,
    pub show_logo_overlay: bool,
    pub show_branding_badge: bool,
    #[serde(default = "serde_default_false")]
    pub branding_migrated_v211: bool,
    pub notification_toasts: bool,
    pub start_on_minecraft: bool,
    pub language: String,
    pub startup_behavior: StartupBehavior,
    pub opening_animation_enabled: bool,
}

impl Default for GeneralConfig {
    fn default() -> Self {
        Self {
            client_enabled: true,
            show_watermark: false,
            show_logo_overlay: false,
            show_branding_badge: false,
            branding_migrated_v211: true,
            notification_toasts: true,
            start_on_minecraft: true,
            language: "en".to_string(),
            startup_behavior: StartupBehavior::Home,
            opening_animation_enabled: true,
        }
    }
}

#[derive(Debug, Clone, Serialize, Deserialize, PartialEq)]
#[serde(default)]
pub struct PerformanceConfig {
    pub mode: PerformanceMode,
    pub low_performance_mode: bool,
    pub ui_animations_enabled: bool,
    pub background_particles: bool,
    pub background_blur: bool,
    pub diagnostics_overlay: bool,
    pub max_particle_count: u32,
}

impl Default for PerformanceConfig {
    fn default() -> Self {
        Self {
            mode: PerformanceMode::Balanced,
            low_performance_mode: false,
            ui_animations_enabled: true,
            background_particles: true,
            background_blur: true,
            diagnostics_overlay: false,
            max_particle_count: 24,
        }
    }
}

#[derive(Debug, Clone, Serialize, Deserialize, PartialEq)]
#[serde(default)]
pub struct GameConfig {
    pub version_isolation: bool,
    pub foreground_service: bool,
    pub lower_touch_latency: bool,
    pub pause_menu_only_mod_menu: bool,
    pub hide_launcher_hud_in_menus: bool,
    pub mod_menu_opacity: u32,
    pub mod_menu_button_opacity: u32,
    pub auto_backup_worlds_notice: bool,
}

impl Default for GameConfig {
    fn default() -> Self {
        Self {
            version_isolation: false,
            foreground_service: false,
            lower_touch_latency: true,
            pause_menu_only_mod_menu: false,
            hide_launcher_hud_in_menus: true,
            mod_menu_opacity: 92,
            mod_menu_button_opacity: 88,
            auto_backup_worlds_notice: true,
        }
    }
}

#[derive(Debug, Clone, Serialize, Deserialize, PartialEq)]
#[serde(default)]
pub struct FloatingWindowConfig {
    pub master_enabled: bool,
    pub auto_pause_visibility: bool,
    pub manual_hidden: bool,
    pub show_edit_hud_pill: bool,
    pub button_x_norm: f32,
    pub button_y_norm: f32,
    pub button_opacity: u32,
    pub menu_opacity: u32,
    pub button_size_dp: u32,
    pub compact_menu: bool,
}

impl Default for FloatingWindowConfig {
    fn default() -> Self {
        Self {
            master_enabled: true,
            auto_pause_visibility: false,
            manual_hidden: false,
            show_edit_hud_pill: false,
            button_x_norm: 0.025,
            button_y_norm: 0.24,
            button_opacity: 88,
            menu_opacity: 92,
            button_size_dp: 50,
            compact_menu: false,
        }
    }
}

#[derive(Debug, Clone, Serialize, Deserialize, PartialEq)]
#[serde(default)]
pub struct ThemeConfig {
    pub mode: ThemeMode,
    pub accent_hex: String,
    pub blur_enabled: bool,
    pub blur_intensity: f32,
    pub bloom_enabled: bool,
    pub bloom_intensity: f32,
    pub glow_intensity: f32,
    pub panel_opacity: f32,
    pub animation_intensity: f32,
    pub reduced_motion: bool,
    pub border_intensity: f32,
    pub orb_size_dp: u32,
    pub orb_opacity: u32,
    pub orb_glow: bool,
    pub background_style: String,
}

impl Default for ThemeConfig {
    fn default() -> Self {
        Self {
            mode: ThemeMode::HeavenlyDarkGlass,
            accent_hex: "#9B5CFF".to_string(),
            blur_enabled: true,
            blur_intensity: 0.62,
            bloom_enabled: true,
            bloom_intensity: 0.72,
            glow_intensity: 0.78,
            panel_opacity: 0.68,
            animation_intensity: 0.85,
            reduced_motion: false,
            border_intensity: 0.78,
            orb_size_dp: 50,
            orb_opacity: 88,
            orb_glow: true,
            background_style: "angelic_waves".to_string(),
        }
    }
}

#[derive(Debug, Clone, Serialize, Deserialize, PartialEq)]
#[serde(default)]
pub struct AccountConfig {
    pub launcher_managed_mc_login: bool,
    pub auto_sync_local_backups: bool,
}

impl Default for AccountConfig {
    fn default() -> Self {
        Self {
            launcher_managed_mc_login: false,
            auto_sync_local_backups: true,
        }
    }
}

#[derive(Debug, Clone, Serialize, Deserialize, PartialEq)]
#[serde(default)]
pub struct HudElementLayout {
    pub id: String,
    pub label: String,
    pub enabled: bool,
    /// Normalized screen coordinate (0.0..=1.0)
    pub x: f32,
    /// Normalized screen coordinate (0.0..=1.0)
    pub y: f32,
    pub scale: f32,
    pub opacity: f32,
    pub text_size_sp: f32,
    pub color_hex: String,
    pub bg_color_hex: String,
    pub locked: bool,
}

impl Default for HudElementLayout {
    fn default() -> Self {
        Self {
            id: String::new(),
            label: String::new(),
            enabled: true,
            x: 0.05,
            y: 0.05,
            scale: 1.0,
            opacity: 0.9,
            text_size_sp: 13.0,
            color_hex: "#F8FAFF".to_string(),
            bg_color_hex: "#0F1426".to_string(),
            locked: false,
        }
    }
}

pub fn default_hud_layout() -> Vec<HudElementLayout> {
    vec![
        HudElementLayout {
            id: "angelic_watermark".into(),
            label: "ANGELIC Watermark".into(),
            enabled: false,
            x: 0.03,
            y: 0.04,
            scale: 1.0,
            opacity: 0.92,
            text_size_sp: 13.0,
            color_hex: "#C4B5FD".into(),
            bg_color_hex: "#0F1426".into(),
            locked: false,
        },
        HudElementLayout {
            id: "fps_display".into(),
            label: "FPS Counter".into(),
            enabled: true,
            x: 0.03,
            y: 0.14,
            scale: 1.0,
            opacity: 0.9,
            text_size_sp: 13.0,
            color_hex: "#F8FAFF".into(),
            bg_color_hex: "#0F1426".into(),
            locked: false,
        },
        HudElementLayout {
            id: "cps_display".into(),
            label: "CPS Counter".into(),
            enabled: false,
            x: 0.03,
            y: 0.24,
            scale: 1.0,
            opacity: 0.9,
            text_size_sp: 13.0,
            color_hex: "#F8FAFF".into(),
            bg_color_hex: "#0F1426".into(),
            locked: false,
        },
        HudElementLayout {
            id: "custom_crosshair".into(),
            label: "Custom Crosshair".into(),
            enabled: false,
            x: 0.50,
            y: 0.50,
            scale: 1.0,
            opacity: 0.95,
            text_size_sp: 14.0,
            color_hex: "#E9D5FF".into(),
            bg_color_hex: "#000000".into(),
            locked: true,
        },
        HudElementLayout {
            id: "session_stats".into(),
            label: "Session Timer".into(),
            enabled: false,
            x: 0.78,
            y: 0.04,
            scale: 0.95,
            opacity: 0.85,
            text_size_sp: 12.0,
            color_hex: "#CBD5F5".into(),
            bg_color_hex: "#0F1426".into(),
            locked: false,
        },
        HudElementLayout {
            id: "device_telemetry".into(),
            label: "RAM / Device".into(),
            enabled: false,
            x: 0.78,
            y: 0.14,
            scale: 0.9,
            opacity: 0.85,
            text_size_sp: 11.0,
            color_hex: "#9AA3BD".into(),
            bg_color_hex: "#0F1426".into(),
            locked: false,
        },
        HudElementLayout {
            id: "clock_hud".into(),
            label: "Clock".into(),
            enabled: false,
            x: 0.80,
            y: 0.24,
            scale: 0.95,
            opacity: 0.88,
            text_size_sp: 12.0,
            color_hex: "#F7F2FF".into(),
            bg_color_hex: "#171126".into(),
            locked: false,
        },
        HudElementLayout {
            id: "direction_hud".into(),
            label: "Direction".into(),
            enabled: false,
            x: 0.44,
            y: 0.04,
            scale: 0.95,
            opacity: 0.88,
            text_size_sp: 12.0,
            color_hex: "#B58AFF".into(),
            bg_color_hex: "#171126".into(),
            locked: false,
        },
        HudElementLayout {
            id: "player_info".into(),
            label: "Player Info".into(),
            enabled: false,
            x: 0.03,
            y: 0.34,
            scale: 0.92,
            opacity: 0.88,
            text_size_sp: 11.0,
            color_hex: "#F7F2FF".into(),
            bg_color_hex: "#171126".into(),
            locked: false,
        },
        HudElementLayout {
            id: "keystrokes_hud".into(),
            label: "Keystrokes".into(),
            enabled: false,
            x: 0.03,
            y: 0.58,
            scale: 1.0,
            opacity: 0.82,
            text_size_sp: 12.0,
            color_hex: "#F8FAFF".into(),
            bg_color_hex: "#0F1426".into(),
            locked: false,
        },
    ]
}

#[derive(Debug, Clone, Serialize, Deserialize, PartialEq)]
#[serde(default)]
pub struct AngelicConfig {
    pub schema_version: u32,
    pub active_profile_id: String,
    pub general: GeneralConfig,
    pub performance: PerformanceConfig,
    pub game: GameConfig,
    pub floating_window: FloatingWindowConfig,
    pub theme: ThemeConfig,
    pub account: AccountConfig,
    pub hud_layout: Vec<HudElementLayout>,
    pub hud_profiles: BTreeMap<String, Vec<HudElementLayout>>,
    pub active_hud_profile: String,
}

impl Default for AngelicConfig {
    fn default() -> Self {
        let layout = default_hud_layout();
        let mut hud_profiles = BTreeMap::new();
        hud_profiles.insert("Default".to_string(), layout.clone());
        Self {
            schema_version: CONFIG_SCHEMA_VERSION,
            active_profile_id: "default".to_string(),
            general: GeneralConfig::default(),
            performance: PerformanceConfig::default(),
            game: GameConfig::default(),
            floating_window: FloatingWindowConfig::default(),
            theme: ThemeConfig::default(),
            account: AccountConfig::default(),
            hud_layout: layout,
            hud_profiles,
            active_hud_profile: "Default".to_string(),
        }
    }
}

pub fn normalize_hex_color(input: &str, fallback: &str) -> String {
    let trimmed = input.trim();
    let hex = trimmed.strip_prefix('#').unwrap_or(trimmed);
    let valid_len = hex.len() == 6 || hex.len() == 8;
    if valid_len && hex.chars().all(|c| c.is_ascii_hexdigit()) {
        format!("#{}", hex.to_ascii_uppercase())
    } else {
        fallback.to_string()
    }
}

impl AngelicConfig {
    pub fn validate_and_clamp(&mut self) {
        if self.schema_version == 0 || self.schema_version > CONFIG_SCHEMA_VERSION {
            self.schema_version = CONFIG_SCHEMA_VERSION;
        }
        if self.general.language.trim().is_empty() {
            self.general.language = "en".to_string();
        }
        self.performance.max_particle_count = self.performance.max_particle_count.clamp(0, 80);
        self.game.mod_menu_opacity = self.game.mod_menu_opacity.clamp(50, 100);
        self.game.mod_menu_button_opacity = self.game.mod_menu_button_opacity.clamp(25, 100);

        self.floating_window.button_x_norm = self.floating_window.button_x_norm.clamp(0.0, 0.95);
        self.floating_window.button_y_norm = self.floating_window.button_y_norm.clamp(0.0, 0.92);
        self.floating_window.button_opacity = self.floating_window.button_opacity.clamp(25, 100);
        self.floating_window.menu_opacity = self.floating_window.menu_opacity.clamp(60, 100);
        self.floating_window.button_size_dp = self.floating_window.button_size_dp.clamp(40, 72);

        self.theme.accent_hex = normalize_hex_color(&self.theme.accent_hex, "#9B5CFF");
        self.theme.blur_intensity = self.theme.blur_intensity.clamp(0.0, 1.0);
        self.theme.bloom_intensity = self.theme.bloom_intensity.clamp(0.0, 1.0);
        self.theme.glow_intensity = self.theme.glow_intensity.clamp(0.0, 1.0);
        self.theme.panel_opacity = self.theme.panel_opacity.clamp(0.35, 0.98);
        self.theme.animation_intensity = self.theme.animation_intensity.clamp(0.0, 1.0);
        self.theme.border_intensity = self.theme.border_intensity.clamp(0.0, 1.0);
        self.theme.orb_size_dp = self.theme.orb_size_dp.clamp(32, 84);
        self.theme.orb_opacity = self.theme.orb_opacity.clamp(25, 100);

        if self.hud_layout.is_empty() {
            self.hud_layout = default_hud_layout();
        }
        for el in &mut self.hud_layout {
            el.x = el.x.clamp(0.0, 0.98);
            el.y = el.y.clamp(0.0, 0.96);
            el.scale = el.scale.clamp(0.5, 2.2);
            el.opacity = el.opacity.clamp(0.15, 1.0);
            el.text_size_sp = el.text_size_sp.clamp(8.0, 28.0);
            el.color_hex = normalize_hex_color(&el.color_hex, "#F8FAFF");
            el.bg_color_hex = normalize_hex_color(&el.bg_color_hex, "#0F1426");
        }
        if self.hud_profiles.is_empty() {
            self.hud_profiles
                .insert("Default".to_string(), self.hud_layout.clone());
        }
        if !self.hud_profiles.contains_key(&self.active_hud_profile) {
            self.active_hud_profile = self
                .hud_profiles
                .keys()
                .next()
                .cloned()
                .unwrap_or_else(|| "Default".to_string());
        }
        if self.active_profile_id.trim().is_empty() {
            self.active_profile_id = "default".to_string();
        }
    }

    /// One-time v2.1.1 migration: disables automatic Edit HUD pill and all in-game
    /// ANGELIC branding overlays on configs created before `branding_migrated_v211` existed,
    /// without resetting HUD layouts, profiles, modules, or unrelated preferences.
    pub fn apply_v211_migration_if_needed(&mut self) -> bool {
        if self.general.branding_migrated_v211 {
            return false;
        }
        self.general.show_watermark = false;
        self.general.show_logo_overlay = false;
        self.general.show_branding_badge = false;
        self.floating_window.show_edit_hud_pill = false;
        self.general.branding_migrated_v211 = true;
        true
    }

    pub fn load_or_recover(path: &Path) -> (Self, Option<String>) {
        if !path.exists() {
            return (Self::default(), None);
        }
        match fs::read_to_string(path) {
            Ok(raw) => match serde_json::from_str::<Self>(&raw) {
                Ok(mut cfg) => {
                    cfg.validate_and_clamp();
                    if cfg.apply_v211_migration_if_needed() {
                        let _ = cfg.save_atomic(path);
                    }
                    (cfg, None)
                }
                Err(err) => {
                    let backup = path.with_extension("json.bak");
                    if backup.exists() {
                        if let Ok(bak_raw) = fs::read_to_string(&backup) {
                            if let Ok(mut cfg) = serde_json::from_str::<Self>(&bak_raw) {
                                cfg.validate_and_clamp();
                                if cfg.apply_v211_migration_if_needed() {
                                    let _ = cfg.save_atomic(path);
                                }
                                return (
                                    cfg,
                                    Some(format!(
                                        "Recovered config from backup after parse error: {err}"
                                    )),
                                );
                            }
                        }
                    }
                    let _ = fs::write(path.with_extension("json.corrupt"), raw);
                    (
                        Self::default(),
                        Some(format!(
                            "Reset corrupted config to defaults (backup saved): {err}"
                        )),
                    )
                }
            },
            Err(err) => (
                Self::default(),
                Some(format!("Unable to read config; using defaults: {err}")),
            ),
        }
    }

    pub fn save_atomic(&self, path: &Path) -> Result<(), ConfigError> {
        if let Some(parent) = path.parent() {
            fs::create_dir_all(parent)?;
        }
        let mut clean = self.clone();
        clean.validate_and_clamp();
        let json = serde_json::to_string_pretty(&clean)?;
        let tmp = path.with_extension("json.tmp");
        let bak = path.with_extension("json.bak");
        fs::write(&tmp, &json)?;
        if path.exists() {
            let _ = fs::copy(path, &bak);
        }
        fs::rename(&tmp, path)?;
        Ok(())
    }
}

#[cfg(test)]
mod tests {
    use super::*;
    use std::time::{SystemTime, UNIX_EPOCH};

    fn temp_path(name: &str) -> std::path::PathBuf {
        let nanos = SystemTime::now()
            .duration_since(UNIX_EPOCH)
            .unwrap()
            .as_nanos();
        std::env::temp_dir().join(format!("angelic_cfg_{name}_{nanos}.json"))
    }

    #[test]
    fn clamps_invalid_values_and_colors() {
        let mut cfg = AngelicConfig::default();
        cfg.theme.accent_hex = "not-a-hex".into();
        cfg.theme.glow_intensity = 9.0;
        cfg.theme.blur_intensity = 4.0;
        cfg.theme.bloom_intensity = -1.0;
        cfg.theme.panel_opacity = 0.01;
        cfg.theme.border_intensity = -1.0;
        cfg.theme.orb_size_dp = 200;
        cfg.theme.orb_opacity = 5;
        cfg.game.mod_menu_opacity = 5;
        cfg.floating_window.button_x_norm = 2.0;
        cfg.floating_window.button_size_dp = 10;
        cfg.hud_layout[0].scale = 99.0;
        cfg.validate_and_clamp();
        assert_eq!(cfg.theme.accent_hex, "#9B5CFF");
        assert_eq!(cfg.theme.mode, ThemeMode::HeavenlyDarkGlass);
        assert!((cfg.theme.glow_intensity - 1.0).abs() < f32::EPSILON);
        assert!((cfg.theme.blur_intensity - 1.0).abs() < f32::EPSILON);
        assert!((cfg.theme.bloom_intensity - 0.0).abs() < f32::EPSILON);
        assert!((cfg.theme.panel_opacity - 0.35).abs() < f32::EPSILON);
        assert!((cfg.theme.border_intensity - 0.0).abs() < f32::EPSILON);
        assert_eq!(cfg.theme.orb_size_dp, 84);
        assert_eq!(cfg.theme.orb_opacity, 25);
        assert_eq!(cfg.game.mod_menu_opacity, 50);
        assert!((cfg.floating_window.button_x_norm - 0.95).abs() < f32::EPSILON);
        assert_eq!(cfg.floating_window.button_size_dp, 40);
        assert!((cfg.hud_layout[0].scale - 2.2).abs() < f32::EPSILON);
    }

    #[test]
    fn deserializes_v1_config_with_v21_defaults() {
        let legacy = r##"{"schema_version":1,"general":{"language":"en"},"theme":{"accent_hex":"#C4B5FD"}}"##;
        let mut cfg: AngelicConfig = serde_json::from_str(legacy).unwrap();
        cfg.validate_and_clamp();
        assert_eq!(cfg.theme.accent_hex, "#C4B5FD");
        assert!(cfg.theme.blur_enabled);
        assert!(cfg.theme.bloom_enabled);
        assert!(cfg.floating_window.master_enabled);
        assert!(!cfg.floating_window.manual_hidden);
        assert!(!cfg.performance.low_performance_mode);
        assert!(!cfg.general.branding_migrated_v211);
    }

    #[test]
    fn defaults_disable_all_branding_overlays_and_edit_pill() {
        let cfg = AngelicConfig::default();
        assert!(!cfg.general.show_watermark);
        assert!(!cfg.general.show_logo_overlay);
        assert!(!cfg.general.show_branding_badge);
        assert!(cfg.general.branding_migrated_v211);
        assert!(!cfg.floating_window.show_edit_hud_pill);
        let wm = cfg.hud_layout.iter().find(|e| e.id == "angelic_watermark").unwrap();
        assert!(!wm.enabled);
    }

    #[test]
    fn migrates_v211_branding_defaults_once_preserving_user_data() {
        let path = temp_path("v211_migrate");
        let legacy = r##"{
          "schema_version": 1,
          "active_profile_id": "pvp",
          "general": {
            "client_enabled": true,
            "show_watermark": true,
            "language": "fr"
          },
          "floating_window": {
            "master_enabled": true,
            "auto_pause_visibility": true,
            "manual_hidden": false,
            "show_edit_hud_pill": true,
            "button_opacity": 77
          },
          "hud_layout": [
            {
              "id": "fps_display",
              "label": "FPS Counter",
              "enabled": true,
              "x": 0.42,
              "y": 0.18,
              "scale": 1.3,
              "opacity": 0.85,
              "text_size_sp": 13.0,
              "color_hex": "#FFFFFF",
              "bg_color_hex": "#0F1426",
              "locked": false
            }
          ]
        }"##;
        fs::write(&path, legacy).unwrap();

        // First load migrates once and persists flag
        let (migrated, warn) = AngelicConfig::load_or_recover(&path);
        assert!(warn.is_none());
        assert!(!migrated.general.show_watermark);
        assert!(!migrated.general.show_logo_overlay);
        assert!(!migrated.general.show_branding_badge);
        assert!(!migrated.floating_window.show_edit_hud_pill);
        assert!(migrated.general.branding_migrated_v211);
        // Unrelated user settings & HUD layout preserved
        assert_eq!(migrated.active_profile_id, "pvp");
        assert_eq!(migrated.general.language, "fr");
        assert!(migrated.floating_window.master_enabled);
        assert!(migrated.floating_window.auto_pause_visibility);
        assert_eq!(migrated.floating_window.button_opacity, 77);
        assert_eq!(migrated.hud_layout.len(), 1);
        assert!((migrated.hud_layout[0].x - 0.42).abs() < f32::EPSILON);

        // User manually enables logo overlay & watermark after migration
        let mut custom = migrated.clone();
        custom.general.show_logo_overlay = true;
        custom.general.show_watermark = true;
        custom.save_atomic(&path).unwrap();

        // Subsequent loads respect manual choices
        let (reloaded, warn2) = AngelicConfig::load_or_recover(&path);
        assert!(warn2.is_none());
        assert!(reloaded.general.show_logo_overlay);
        assert!(reloaded.general.show_watermark);
        assert!(!reloaded.general.show_branding_badge);
        assert!(reloaded.general.branding_migrated_v211);

        let _ = fs::remove_file(&path);
        let _ = fs::remove_file(path.with_extension("json.bak"));
    }

    #[test]
    fn atomic_save_and_corrupt_recovery() {
        let path = temp_path("recover");
        let mut cfg = AngelicConfig::default();
        cfg.general.language = "ja".into();
        cfg.save_atomic(&path).unwrap();
        // Save a second time so .bak exists
        cfg.general.language = "de".into();
        cfg.save_atomic(&path).unwrap();
        // Corrupt primary file
        fs::write(&path, "{broken json").unwrap();
        let (loaded, warning) = AngelicConfig::load_or_recover(&path);
        assert!(warning.is_some());
        assert_eq!(loaded.general.language, "ja");
        let _ = fs::remove_file(&path);
        let _ = fs::remove_file(path.with_extension("json.bak"));
    }
}
