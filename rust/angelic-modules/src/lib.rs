use serde::{Deserialize, Serialize};
use std::collections::BTreeMap;
use thiserror::Error;

#[derive(Debug, Error)]
pub enum ModuleError {
    #[error("Unknown module: {0}")]
    NotFound(String),
    #[error("Module '{0}' cannot be enabled: {1}")]
    Incompatible(String, String),
    #[error("Unknown setting '{1}' on module '{0}'")]
    SettingNotFound(String, String),
    #[error("Invalid value for setting '{0}'")]
    InvalidSettingValue(String),
}

#[derive(Debug, Clone, Copy, Serialize, Deserialize, PartialEq, Eq, PartialOrd, Ord)]
#[serde(rename_all = "snake_case")]
pub enum ModuleCategory {
    Combat,
    Movement,
    Player,
    Render,
    World,
    Utility,
    Hud,
    Performance,
    Miscellaneous,
}

impl ModuleCategory {
    pub fn display_name(&self) -> &'static str {
        match self {
            Self::Combat => "Combat",
            Self::Movement => "Movement",
            Self::Player => "Player",
            Self::Render => "Render",
            Self::World => "World",
            Self::Utility => "Utility",
            Self::Hud => "HUD",
            Self::Performance => "Performance",
            Self::Miscellaneous => "Misc",
        }
    }
}

#[derive(Debug, Clone, Copy, Serialize, Deserialize, PartialEq, Eq)]
#[serde(rename_all = "snake_case")]
pub enum CompatibilityStatus {
    /// Works directly via Android overlay or launcher subsystem.
    Supported,
    /// Relies on prebuilt LeviLauncher native hooks (sensitive to MC version).
    NativeHookVersionSensitive,
    /// Only meaningful with a hardware keyboard or virtual touch key overlay.
    HardwareKeyOnly,
    /// Requires an official Minecraft Resource Pack, Behavior Pack, or Script API add-on.
    PackOrScriptRequired,
    /// Not supported on legitimate Android Bedrock without unsupported modification.
    Unsupported,
}

#[derive(Debug, Clone, Serialize, Deserialize, PartialEq)]
#[serde(tag = "type", content = "value", rename_all = "snake_case")]
pub enum SettingValue {
    Bool(bool),
    Int(i64),
    Float(f64),
    Color(String),
    Choice(String),
}

#[derive(Debug, Clone, Serialize, Deserialize, PartialEq)]
pub struct ModuleSettingSpec {
    pub key: String,
    pub label: String,
    pub description: String,
    pub default_value: SettingValue,
    pub min: Option<f64>,
    pub max: Option<f64>,
    pub choices: Vec<String>,
}

#[derive(Debug, Clone, Serialize, Deserialize, PartialEq)]
pub struct ModuleDefinition {
    pub id: String,
    pub name: String,
    pub description: String,
    pub category: ModuleCategory,
    pub compatibility: CompatibilityStatus,
    pub compatibility_note: String,
    pub backend: String,
    pub default_enabled: bool,
    pub settings: Vec<ModuleSettingSpec>,
}

#[derive(Debug, Clone, Serialize, Deserialize, PartialEq)]
#[serde(default)]
pub struct ModuleState {
    pub enabled: bool,
    pub favorite: bool,
    pub settings: BTreeMap<String, SettingValue>,
}

impl Default for ModuleState {
    fn default() -> Self {
        Self {
            enabled: false,
            favorite: false,
            settings: BTreeMap::new(),
        }
    }
}

#[derive(Debug, Clone, Serialize, Deserialize, PartialEq)]
pub struct ModuleView {
    pub definition: ModuleDefinition,
    pub state: ModuleState,
}

#[derive(Debug, Clone)]
pub struct ModuleRegistry {
    definitions: Vec<ModuleDefinition>,
    states: BTreeMap<String, ModuleState>,
}

impl Default for ModuleRegistry {
    fn default() -> Self {
        Self::new()
    }
}

impl ModuleRegistry {
    pub fn new() -> Self {
        let definitions = builtin_definitions();
        let mut states = BTreeMap::new();
        for def in &definitions {
            let mut settings = BTreeMap::new();
            for spec in &def.settings {
                settings.insert(spec.key.clone(), spec.default_value.clone());
            }
            states.insert(
                def.id.clone(),
                ModuleState {
                    enabled: def.default_enabled,
                    favorite: false,
                    settings,
                },
            );
        }
        Self {
            definitions,
            states,
        }
    }

    pub fn definitions(&self) -> &[ModuleDefinition] {
        &self.definitions
    }

    pub fn states(&self) -> &BTreeMap<String, ModuleState> {
        &self.states
    }

    pub fn export_states(&self) -> BTreeMap<String, ModuleState> {
        self.states.clone()
    }

    pub fn apply_states(&mut self, incoming: &BTreeMap<String, ModuleState>) {
        for def in &self.definitions {
            if let Some(src) = incoming.get(&def.id) {
                let can_enable = !matches!(
                    def.compatibility,
                    CompatibilityStatus::Unsupported | CompatibilityStatus::PackOrScriptRequired
                );
                let target = self.states.entry(def.id.clone()).or_default();
                target.enabled = src.enabled && can_enable;
                target.favorite = src.favorite;
                for spec in &def.settings {
                    if let Some(val) = src.settings.get(&spec.key) {
                        if let Some(clamped) = clamp_setting(spec, val) {
                            target.settings.insert(spec.key.clone(), clamped);
                        }
                    }
                }
            }
        }
    }

    pub fn set_enabled(&mut self, id: &str, enabled: bool) -> Result<(), ModuleError> {
        let def = self
            .definitions
            .iter()
            .find(|d| d.id == id)
            .ok_or_else(|| ModuleError::NotFound(id.to_string()))?;
        if enabled {
            match def.compatibility {
                CompatibilityStatus::Unsupported | CompatibilityStatus::PackOrScriptRequired => {
                    return Err(ModuleError::Incompatible(
                        id.to_string(),
                        def.compatibility_note.clone(),
                    ));
                }
                _ => {}
            }
        }
        let state = self.states.entry(id.to_string()).or_default();
        state.enabled = enabled;
        Ok(())
    }

    pub fn set_favorite(&mut self, id: &str, favorite: bool) -> Result<(), ModuleError> {
        if !self.definitions.iter().any(|d| d.id == id) {
            return Err(ModuleError::NotFound(id.to_string()));
        }
        self.states.entry(id.to_string()).or_default().favorite = favorite;
        Ok(())
    }

    pub fn set_setting(
        &mut self,
        id: &str,
        key: &str,
        value: SettingValue,
    ) -> Result<SettingValue, ModuleError> {
        let def = self
            .definitions
            .iter()
            .find(|d| d.id == id)
            .ok_or_else(|| ModuleError::NotFound(id.to_string()))?;
        let spec = def
            .settings
            .iter()
            .find(|s| s.key == key)
            .ok_or_else(|| ModuleError::SettingNotFound(id.to_string(), key.to_string()))?;
        let validated = clamp_setting(spec, &value)
            .ok_or_else(|| ModuleError::InvalidSettingValue(key.to_string()))?;
        self.states
            .entry(id.to_string())
            .or_default()
            .settings
            .insert(key.to_string(), validated.clone());
        Ok(validated)
    }

    pub fn reset_module(&mut self, id: &str) -> Result<(), ModuleError> {
        let def = self
            .definitions
            .iter()
            .find(|d| d.id == id)
            .ok_or_else(|| ModuleError::NotFound(id.to_string()))?;
        let mut settings = BTreeMap::new();
        for spec in &def.settings {
            settings.insert(spec.key.clone(), spec.default_value.clone());
        }
        self.states.insert(
            id.to_string(),
            ModuleState {
                enabled: def.default_enabled,
                favorite: self.states.get(id).map(|s| s.favorite).unwrap_or(false),
                settings,
            },
        );
        Ok(())
    }

    pub fn list_views(&self) -> Vec<ModuleView> {
        self.definitions
            .iter()
            .map(|def| ModuleView {
                definition: def.clone(),
                state: self.states.get(&def.id).cloned().unwrap_or_default(),
            })
            .collect()
    }

    pub fn search(
        &self,
        query: &str,
        category: Option<ModuleCategory>,
        favorites_only: bool,
    ) -> Vec<ModuleView> {
        let q = query.trim().to_ascii_lowercase();
        self.list_views()
            .into_iter()
            .filter(|v| category.is_none_or(|c| v.definition.category == c))
            .filter(|v| !favorites_only || v.state.favorite)
            .filter(|v| {
                if q.is_empty() {
                    return true;
                }
                v.definition.name.to_ascii_lowercase().contains(&q)
                    || v.definition.description.to_ascii_lowercase().contains(&q)
                    || v.definition.id.to_ascii_lowercase().contains(&q)
            })
            .collect()
    }

    pub fn active_count(&self) -> usize {
        self.states.values().filter(|s| s.enabled).count()
    }
}

fn clamp_setting(spec: &ModuleSettingSpec, value: &SettingValue) -> Option<SettingValue> {
    match (&spec.default_value, value) {
        (SettingValue::Bool(_), SettingValue::Bool(b)) => Some(SettingValue::Bool(*b)),
        (SettingValue::Int(_), SettingValue::Int(i)) => {
            let mut v = *i;
            if let Some(min) = spec.min {
                v = v.max(min as i64);
            }
            if let Some(max) = spec.max {
                v = v.min(max as i64);
            }
            Some(SettingValue::Int(v))
        }
        (SettingValue::Float(_), SettingValue::Float(f)) => {
            let mut v = if f.is_finite() { *f } else { return None };
            if let Some(min) = spec.min {
                v = v.max(min);
            }
            if let Some(max) = spec.max {
                v = v.min(max);
            }
            Some(SettingValue::Float(v))
        }
        (SettingValue::Color(_), SettingValue::Color(hex)) => {
            let h = hex.trim().strip_prefix('#').unwrap_or(hex.trim());
            if (h.len() == 6 || h.len() == 8) && h.chars().all(|c| c.is_ascii_hexdigit()) {
                Some(SettingValue::Color(format!("#{}", h.to_ascii_uppercase())))
            } else {
                None
            }
        }
        (SettingValue::Choice(_), SettingValue::Choice(choice)) => {
            if spec.choices.is_empty() || spec.choices.iter().any(|c| c == choice) {
                Some(SettingValue::Choice(choice.clone()))
            } else {
                None
            }
        }
        _ => None,
    }
}

fn builtin_definitions() -> Vec<ModuleDefinition> {
    vec![
        ModuleDefinition {
            id: "cps_display".into(),
            name: "CPS Counter".into(),
            description: "Counts legitimate taps and clicks per second in an on-screen overlay.".into(),
            category: ModuleCategory::Combat,
            compatibility: CompatibilityStatus::Supported,
            compatibility_note: "Runs purely via touch/pointer event counting in ANGELIC overlay.".into(),
            backend: "inbuilt_overlay".into(),
            default_enabled: false,
            settings: vec![ModuleSettingSpec {
                key: "opacity".into(),
                label: "Opacity".into(),
                description: "Overlay transparency percentage.".into(),
                default_value: SettingValue::Int(90),
                min: Some(25.0),
                max: Some(100.0),
                choices: vec![],
            }],
        },
        ModuleDefinition {
            id: "auto_sprint".into(),
            name: "Auto Sprint".into(),
            description: "Toggle sprint automatically when moving forward.".into(),
            category: ModuleCategory::Movement,
            compatibility: CompatibilityStatus::NativeHookVersionSensitive,
            compatibility_note: "Uses LeviLauncher libinbuiltmods.so hook; compatibility depends on Minecraft version.".into(),
            backend: "inbuilt_native".into(),
            default_enabled: false,
            settings: vec![],
        },
        ModuleDefinition {
            id: "gyro".into(),
            name: "Gyro Aim".into(),
            description: "Optional gyroscope camera input tuning for mobile devices.".into(),
            category: ModuleCategory::Movement,
            compatibility: CompatibilityStatus::NativeHookVersionSensitive,
            compatibility_note: "Uses device gyroscope sensor + libinbuiltmods.so input bridge.".into(),
            backend: "inbuilt_native".into(),
            default_enabled: false,
            settings: vec![
                ModuleSettingSpec {
                    key: "sensitivity".into(),
                    label: "Sensitivity".into(),
                    description: "Overall gyro multiplier.".into(),
                    default_value: SettingValue::Int(100),
                    min: Some(10.0),
                    max: Some(300.0),
                    choices: vec![],
                },
                ModuleSettingSpec {
                    key: "deadzone".into(),
                    label: "Deadzone".into(),
                    description: "Ignore tiny sensor jitter.".into(),
                    default_value: SettingValue::Int(5),
                    min: Some(0.0),
                    max: Some(30.0),
                    choices: vec![],
                },
            ],
        },
        ModuleDefinition {
            id: "camera_perspective".into(),
            name: "Perspective Toggle".into(),
            description: "Quick overlay button to cycle first/third person camera.".into(),
            category: ModuleCategory::Player,
            compatibility: CompatibilityStatus::NativeHookVersionSensitive,
            compatibility_note: "Uses LeviLauncher inbuilt input button.".into(),
            backend: "inbuilt_overlay".into(),
            default_enabled: false,
            settings: vec![],
        },
        ModuleDefinition {
            id: "quick_drop".into(),
            name: "Quick Drop".into(),
            description: "Overlay button to drop held item stack quickly.".into(),
            category: ModuleCategory::Player,
            compatibility: CompatibilityStatus::NativeHookVersionSensitive,
            compatibility_note: "Uses LeviLauncher inbuilt input button.".into(),
            backend: "inbuilt_overlay".into(),
            default_enabled: false,
            settings: vec![],
        },
        ModuleDefinition {
            id: "snaplook".into(),
            name: "Snaplook".into(),
            description: "Look behind you without turning movement direction.".into(),
            category: ModuleCategory::Player,
            compatibility: CompatibilityStatus::NativeHookVersionSensitive,
            compatibility_note: "Relies on libinbuiltmods.so hook; check version compatibility.".into(),
            backend: "inbuilt_native".into(),
            default_enabled: false,
            settings: vec![],
        },
        ModuleDefinition {
            id: "zoom".into(),
            name: "Zoom".into(),
            description: "Smooth cinematic camera zoom with configurable transition.".into(),
            category: ModuleCategory::Render,
            compatibility: CompatibilityStatus::NativeHookVersionSensitive,
            compatibility_note: "Uses libinbuiltmods.so camera hook; may break after Minecraft updates.".into(),
            backend: "inbuilt_native".into(),
            default_enabled: false,
            settings: vec![
                ModuleSettingSpec {
                    key: "zoom_level".into(),
                    label: "Zoom Level".into(),
                    description: "Higher values zoom closer.".into(),
                    default_value: SettingValue::Int(10),
                    min: Some(2.0),
                    max: Some(30.0),
                    choices: vec![],
                },
                ModuleSettingSpec {
                    key: "transition_ms".into(),
                    label: "Transition (ms)".into(),
                    description: "Smooth ease duration.".into(),
                    default_value: SettingValue::Int(150),
                    min: Some(0.0),
                    max: Some(500.0),
                    choices: vec![],
                },
            ],
        },
        ModuleDefinition {
            id: "custom_crosshair".into(),
            name: "Custom Crosshair".into(),
            description: "Crisp center-screen ANGELIC crosshair overlay with style, size, and color.".into(),
            category: ModuleCategory::Render,
            compatibility: CompatibilityStatus::Supported,
            compatibility_note: "Pure Android translucent overlay; works on any Minecraft version.".into(),
            backend: "angelic_overlay".into(),
            default_enabled: false,
            settings: vec![
                ModuleSettingSpec {
                    key: "style".into(),
                    label: "Style".into(),
                    description: "Crosshair geometry.".into(),
                    default_value: SettingValue::Choice("cross".into()),
                    min: None,
                    max: None,
                    choices: vec!["cross".into(), "dot".into(), "halo".into(), "diamond".into()],
                },
                ModuleSettingSpec {
                    key: "size".into(),
                    label: "Size".into(),
                    description: "Crosshair radius in dp.".into(),
                    default_value: SettingValue::Int(12),
                    min: Some(4.0),
                    max: Some(32.0),
                    choices: vec![],
                },
                ModuleSettingSpec {
                    key: "color".into(),
                    label: "Color".into(),
                    description: "Hex tint color.".into(),
                    default_value: SettingValue::Color("#E9D5FF".into()),
                    min: None,
                    max: None,
                    choices: vec![],
                },
            ],
        },
        ModuleDefinition {
            id: "fullbright_pack".into(),
            name: "Fullbright / Night Vision".into(),
            description: "Brightness enhancement requires a compatible Resource Pack or Deferred shader.".into(),
            category: ModuleCategory::World,
            compatibility: CompatibilityStatus::PackOrScriptRequired,
            compatibility_note: "Stock Android Bedrock does not expose gamma memory hooks safely. Install a supported Resource Pack via Content Manager.".into(),
            backend: "resource_pack".into(),
            default_enabled: false,
            settings: vec![],
        },
        ModuleDefinition {
            id: "coordinates_hud".into(),
            name: "Coordinates / Biome HUD".into(),
            description: "Live X/Y/Z coordinates & biome readout via Bedrock Script API / native mod.".into(),
            category: ModuleCategory::World,
            compatibility: CompatibilityStatus::PackOrScriptRequired,
            compatibility_note: "Use Minecraft's built-in 'Show Coordinates' world option or a Script API Behavior Pack.".into(),
            backend: "script_api".into(),
            default_enabled: false,
            settings: vec![],
        },
        ModuleDefinition {
            id: "armor_status_hud".into(),
            name: "Armor & Potion HUD".into(),
            description: "Armor durability and active status effect indicators.".into(),
            category: ModuleCategory::Player,
            compatibility: CompatibilityStatus::PackOrScriptRequired,
            compatibility_note: "Requires an official Behavior/Resource Pack or compatible external native mod.".into(),
            backend: "script_api".into(),
            default_enabled: false,
            settings: vec![],
        },
        ModuleDefinition {
            id: "fps_display".into(),
            name: "FPS Counter".into(),
            description: "Displays current frame rate inside the game overlay.".into(),
            category: ModuleCategory::Hud,
            compatibility: CompatibilityStatus::NativeHookVersionSensitive,
            compatibility_note: "Reads frames from libinbuiltmods.so; displays '—' if hook is unavailable.".into(),
            backend: "inbuilt_overlay".into(),
            default_enabled: true,
            settings: vec![ModuleSettingSpec {
                key: "opacity".into(),
                label: "Opacity".into(),
                description: "Overlay transparency percentage.".into(),
                default_value: SettingValue::Int(90),
                min: Some(25.0),
                max: Some(100.0),
                choices: vec![],
            }],
        },
        ModuleDefinition {
            id: "angelic_watermark".into(),
            name: "ANGELIC Watermark".into(),
            description: "Shows subtle glowing ANGELIC crest watermark during play.".into(),
            category: ModuleCategory::Hud,
            compatibility: CompatibilityStatus::Supported,
            compatibility_note: "Pure ANGELIC overlay panel.".into(),
            backend: "angelic_overlay".into(),
            default_enabled: false,
            settings: vec![],
        },
        ModuleDefinition {
            id: "keystrokes_hud".into(),
            name: "Keystrokes".into(),
            description: "Visual WASD / space / mouse indicator for keyboards & Pojav controls.".into(),
            category: ModuleCategory::Hud,
            compatibility: CompatibilityStatus::HardwareKeyOnly,
            compatibility_note: "Active when hardware keyboard or virtual PojavControls keys are pressed.".into(),
            backend: "angelic_overlay".into(),
            default_enabled: false,
            settings: vec![],
        },
        ModuleDefinition {
            id: "hotbar_slot".into(),
            name: "Hotbar Slot Overlay".into(),
            description: "Quick touch hotbar slot buttons and item counts.".into(),
            category: ModuleCategory::Hud,
            compatibility: CompatibilityStatus::NativeHookVersionSensitive,
            compatibility_note: "Uses libinbuiltmods.so for live item count reads.".into(),
            backend: "inbuilt_native".into(),
            default_enabled: false,
            settings: vec![],
        },
        ModuleDefinition {
            id: "toggle_hud".into(),
            name: "Toggle HUD".into(),
            description: "Overlay button to hide/show Minecraft HUD for screenshots.".into(),
            category: ModuleCategory::Hud,
            compatibility: CompatibilityStatus::Supported,
            compatibility_note: "Uses LeviLauncher inbuilt overlay controller.".into(),
            backend: "inbuilt_overlay".into(),
            default_enabled: false,
            settings: vec![],
        },
        ModuleDefinition {
            id: "session_stats".into(),
            name: "Session Timer".into(),
            description: "Tracks current play session duration and launch history.".into(),
            category: ModuleCategory::Utility,
            compatibility: CompatibilityStatus::Supported,
            compatibility_note: "Calculated locally by Rust angelic-performance.".into(),
            backend: "angelic_core".into(),
            default_enabled: false,
            settings: vec![],
        },
        ModuleDefinition {
            id: "notification_toasts".into(),
            name: "Notification Toasts".into(),
            description: "Displays animated dark-glass toast alerts when modules toggle.".into(),
            category: ModuleCategory::Utility,
            compatibility: CompatibilityStatus::Supported,
            compatibility_note: "Pure ANGELIC UI/overlay notification.".into(),
            backend: "angelic_overlay".into(),
            default_enabled: true,
            settings: vec![],
        },
        ModuleDefinition {
            id: "virtual_cursor".into(),
            name: "Virtual Cursor".into(),
            description: "Touch-controlled cursor pointer for inventory and menu navigation.".into(),
            category: ModuleCategory::Utility,
            compatibility: CompatibilityStatus::Supported,
            compatibility_note: "Uses LeviLauncher VirtualCursorOverlay.".into(),
            backend: "inbuilt_overlay".into(),
            default_enabled: false,
            settings: vec![ModuleSettingSpec {
                key: "sensitivity".into(),
                label: "Cursor Sensitivity".into(),
                description: "Pointer speed multiplier.".into(),
                default_value: SettingValue::Int(120),
                min: Some(30.0),
                max: Some(300.0),
                choices: vec![],
            }],
        },
        ModuleDefinition {
            id: "pojav_controls".into(),
            name: "Custom On-Screen Controls".into(),
            description: "Customizable virtual keyboard buttons powered by :pojav_controls (LGPL-3.0).".into(),
            category: ModuleCategory::Utility,
            compatibility: CompatibilityStatus::Supported,
            compatibility_note: "Built-in :pojav_controls module with touch layout editor.".into(),
            backend: "pojav_controls".into(),
            default_enabled: false,
            settings: vec![],
        },
        ModuleDefinition {
            id: "more_buttons".into(),
            name: "More Buttons".into(),
            description: "Add extra programmable action buttons mapped to keyboard keys.".into(),
            category: ModuleCategory::Utility,
            compatibility: CompatibilityStatus::Supported,
            compatibility_note: "Uses MoreButtonsManager and SVG icons.".into(),
            backend: "inbuilt_overlay".into(),
            default_enabled: false,
            settings: vec![],
        },
        ModuleDefinition {
            id: "fps_unlocker".into(),
            name: "FPS Unlocker".into(),
            description: "Targets a higher frame-rate cap on supported devices (increases battery/heat).".into(),
            category: ModuleCategory::Performance,
            compatibility: CompatibilityStatus::NativeHookVersionSensitive,
            compatibility_note: "Uses libinbuiltmods.so hook; experimental and version dependent.".into(),
            backend: "inbuilt_native".into(),
            default_enabled: false,
            settings: vec![ModuleSettingSpec {
                key: "target_fps".into(),
                label: "Target FPS".into(),
                description: "Desired frame rate cap.".into(),
                default_value: SettingValue::Int(120),
                min: Some(30.0),
                max: Some(240.0),
                choices: vec![],
            }],
        },
        ModuleDefinition {
            id: "device_telemetry".into(),
            name: "RAM & Device Stats".into(),
            description: "Real Linux /proc/meminfo & process RSS telemetry overlay.".into(),
            category: ModuleCategory::Performance,
            compatibility: CompatibilityStatus::Supported,
            compatibility_note: "Real OS metrics from Rust angelic-performance.".into(),
            backend: "angelic_core".into(),
            default_enabled: false,
            settings: vec![],
        },
        ModuleDefinition {
            id: "clock_hud".into(),
            name: "Clock HUD".into(),
            description: "Shows the real device clock time as a lightweight overlay.".into(),
            category: ModuleCategory::Miscellaneous,
            compatibility: CompatibilityStatus::Supported,
            compatibility_note: "Uses Android system clock directly inside AngelicInGameOverlays.".into(),
            backend: "angelic_core".into(),
            default_enabled: false,
            settings: vec![
                ModuleSettingSpec {
                    key: "use_24h".into(),
                    label: "24-Hour Format".into(),
                    description: "Display time in 24-hour format instead of 12-hour AM/PM.".into(),
                    default_value: SettingValue::Bool(true),
                    min: None,
                    max: None,
                    choices: vec![],
                },
                ModuleSettingSpec {
                    key: "show_seconds".into(),
                    label: "Show Seconds".into(),
                    description: "Include seconds in the clock display.".into(),
                    default_value: SettingValue::Bool(false),
                    min: None,
                    max: None,
                    choices: vec![],
                },
            ],
        },
        ModuleDefinition {
            id: "direction_hud".into(),
            name: "Direction HUD".into(),
            description: "Device compass heading overlay (requires magnetometer/rotation sensor).".into(),
            category: ModuleCategory::Hud,
            compatibility: CompatibilityStatus::Supported,
            compatibility_note: "Uses Android SensorManager heading when hardware sensor is available.".into(),
            backend: "angelic_core".into(),
            default_enabled: false,
            settings: vec![],
        },
        ModuleDefinition {
            id: "player_info".into(),
            name: "Player Info HUD".into(),
            description: "Displays active Xbox gamertag (when signed in) and session uptime.".into(),
            category: ModuleCategory::Player,
            compatibility: CompatibilityStatus::Supported,
            compatibility_note: "Reads real MsftAccountStore session only; never fabricates account data.".into(),
            backend: "angelic_core".into(),
            default_enabled: false,
            settings: vec![],
        },
        ModuleDefinition {
            id: "screenshot_mode".into(),
            name: "Screenshot Mode".into(),
            description: "Temporarily hides ANGELIC HUD overlays for clean screenshots.".into(),
            category: ModuleCategory::Miscellaneous,
            compatibility: CompatibilityStatus::Supported,
            compatibility_note: "Pure overlay visibility toggle inside AngelicInGameOverlays.".into(),
            backend: "angelic_core".into(),
            default_enabled: false,
            settings: vec![],
        },
    ]
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn rejects_pack_required_module_enable() {
        let mut reg = ModuleRegistry::new();
        let err = reg.set_enabled("coordinates_hud", true).unwrap_err();
        assert!(matches!(err, ModuleError::Incompatible(_, _)));
    }

    #[test]
    fn validates_and_clamps_module_settings() {
        let mut reg = ModuleRegistry::new();
        let v = reg
            .set_setting("zoom", "zoom_level", SettingValue::Int(999))
            .unwrap();
        assert_eq!(v, SettingValue::Int(30));
        let c = reg
            .set_setting("custom_crosshair", "color", SettingValue::Color("#aabbcc".into()))
            .unwrap();
        assert_eq!(c, SettingValue::Color("#AABBCC".into()));
        assert!(reg
            .set_setting("custom_crosshair", "style", SettingValue::Choice("invalid".into()))
            .is_err());
    }

    #[test]
    fn search_and_filter_work() {
        let mut reg = ModuleRegistry::new();
        reg.set_favorite("zoom", true).unwrap();
        assert_eq!(reg.search("cross", None, false).len(), 1);
        assert_eq!(reg.search("", Some(ModuleCategory::Render), false).len(), 2);
        assert_eq!(reg.search("", None, true).len(), 1);
    }

    #[test]
    fn chick_pet_removed_and_v2_modules_present() {
        let reg = ModuleRegistry::new();
        assert!(!reg.definitions().iter().any(|m| m.id == "chick_pet"));
        for expected in ["clock_hud", "direction_hud", "player_info", "screenshot_mode"] {
            let found = reg.definitions().iter().find(|m| m.id == expected);
            assert!(found.is_some(), "missing v2 module {expected}");
            assert_eq!(found.unwrap().compatibility, CompatibilityStatus::Supported);
        }
    }
}
