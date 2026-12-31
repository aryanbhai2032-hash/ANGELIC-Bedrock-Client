use angelic_config::{default_hud_layout, AngelicConfig, HudElementLayout, MIN_SUPPORTED_MC_VERSION};
use angelic_modules::{ModuleRegistry, ModuleView, SettingValue};
use angelic_performance::{PerformanceMonitor, PerformanceSnapshot};
use angelic_profiles::{ClientProfile, ProfileStore};
use serde::{Deserialize, Serialize};
use std::collections::VecDeque;
use std::fs;
use std::path::{Path, PathBuf};

pub const CORE_VERSION: &str = env!("CARGO_PKG_VERSION");

#[derive(Debug, Clone, Serialize, Deserialize)]
pub struct EngineEvent {
    pub kind: String,
    pub message: String,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
pub struct EngineSnapshot {
    pub core_version: String,
    pub min_mc_version: String,
    pub config: AngelicConfig,
    pub modules: Vec<ModuleView>,
    pub active_modules_count: usize,
    pub total_modules_count: usize,
    pub profiles: Vec<ClientProfile>,
    pub active_profile_id: String,
    pub performance: PerformanceSnapshot,
    pub notices: Vec<String>,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
pub struct DispatchResult {
    pub ok: bool,
    pub message: Option<String>,
    pub error: Option<String>,
    pub payload: Option<serde_json::Value>,
    pub snapshot: EngineSnapshot,
}

#[derive(Debug, Clone, Deserialize)]
#[serde(tag = "action", rename_all = "snake_case")]
pub enum EngineAction {
    SetConfig { config: AngelicConfig },
    ToggleModule { id: String, enabled: bool },
    SetModuleFavorite { id: String, favorite: bool },
    SetModuleSetting { id: String, key: String, value: SettingValue },
    ResetModule { id: String },
    SaveHudLayout { layout: Vec<HudElementLayout>, profile_name: Option<String> },
    ResetHudLayout,
    CreateProfile { name: String, description: Option<String> },
    RenameProfile { id: String, name: String },
    DuplicateProfile { id: String },
    DeleteProfile { id: String },
    ActivateProfile { id: String },
    SetDefaultProfile { id: String },
    ExportProfile { id: String },
    ImportProfile { json: String },
    ExportConfig,
    ImportConfig { json: String },
    RestoreBackup,
    RecordFpsSample { fps: f32 },
    ResetAll,
}

pub struct AngelicEngine {
    storage_dir: PathBuf,
    config: AngelicConfig,
    modules: ModuleRegistry,
    profiles: ProfileStore,
    performance: PerformanceMonitor,
    events: VecDeque<EngineEvent>,
    notices: Vec<String>,
}

impl AngelicEngine {
    pub fn init(storage_dir: &Path) -> Self {
        let _ = fs::create_dir_all(storage_dir);
        let config_path = storage_dir.join("angelic_config.json");
        let profiles_path = storage_dir.join("angelic_profiles.json");

        let mut notices = Vec::new();
        let (mut config, cfg_warn) = AngelicConfig::load_or_recover(&config_path);
        if let Some(w) = cfg_warn {
            notices.push(w);
        }
        let (profiles, prof_warn) = ProfileStore::load_or_recover(&profiles_path);
        if let Some(w) = prof_warn {
            notices.push(w);
        }

        let mut modules = ModuleRegistry::new();
        modules.apply_states(&profiles.active().modules);
        config.active_profile_id = profiles.active_id.clone();
        if !profiles.active().hud_layout.is_empty() {
            config.hud_layout = profiles.active().hud_layout.clone();
        }
        config.validate_and_clamp();

        let engine = Self {
            storage_dir: storage_dir.to_path_buf(),
            config,
            modules,
            profiles,
            performance: PerformanceMonitor::new(),
            events: VecDeque::with_capacity(64),
            notices,
        };
        engine.persist();
        engine
    }

    fn config_path(&self) -> PathBuf {
        self.storage_dir.join("angelic_config.json")
    }

    fn profiles_path(&self) -> PathBuf {
        self.storage_dir.join("angelic_profiles.json")
    }

    fn persist(&self) {
        let _ = self.config.save_atomic(&self.config_path());
        let _ = self.profiles.save_atomic(&self.profiles_path());
    }

    fn push_event(&mut self, kind: &str, message: impl Into<String>) {
        if self.events.len() >= 64 {
            self.events.pop_front();
        }
        self.events.push_back(EngineEvent {
            kind: kind.to_string(),
            message: message.into(),
        });
    }

    pub fn performance_snapshot(&self) -> PerformanceSnapshot {
        self.performance.snapshot()
    }

    pub fn snapshot(&self) -> EngineSnapshot {
        let modules = self.modules.list_views();
        let active_modules_count = self.modules.active_count();
        let total_modules_count = modules.len();
        EngineSnapshot {
            core_version: CORE_VERSION.to_string(),
            min_mc_version: MIN_SUPPORTED_MC_VERSION.to_string(),
            config: self.config.clone(),
            modules,
            active_modules_count,
            total_modules_count,
            profiles: self.profiles.profiles.clone(),
            active_profile_id: self.profiles.active_id.clone(),
            performance: self.performance.snapshot(),
            notices: self.notices.clone(),
        }
    }

    pub fn dispatch_json(&mut self, action_json: &str) -> DispatchResult {
        match serde_json::from_str::<EngineAction>(action_json) {
            Ok(action) => self.dispatch(action),
            Err(err) => DispatchResult {
                ok: false,
                message: None,
                error: Some(format!("Invalid action payload: {err}")),
                payload: None,
                snapshot: self.snapshot(),
            },
        }
    }

    pub fn dispatch(&mut self, action: EngineAction) -> DispatchResult {
        let mut msg: Option<String> = None;
        let mut payload: Option<serde_json::Value> = None;
        let res: Result<(), String> = match action {
            EngineAction::SetConfig { mut config } => {
                config.validate_and_clamp();
                self.config = config;
                self.push_event("config_updated", "Configuration updated");
                msg = Some("Settings saved".into());
                Ok(())
            }
            EngineAction::ToggleModule { id, enabled } => {
                match self.modules.set_enabled(&id, enabled) {
                    Ok(()) => {
                        self.sync_active_profile();
                        self.push_event(
                            "module_toggled",
                            format!("{id} {}", if enabled { "enabled" } else { "disabled" }),
                        );
                        msg = Some(format!(
                            "{id} {}",
                            if enabled { "enabled" } else { "disabled" }
                        ));
                        Ok(())
                    }
                    Err(e) => Err(e.to_string()),
                }
            }
            EngineAction::SetModuleFavorite { id, favorite } => {
                match self.modules.set_favorite(&id, favorite) {
                    Ok(()) => {
                        self.sync_active_profile();
                        Ok(())
                    }
                    Err(e) => Err(e.to_string()),
                }
            }
            EngineAction::SetModuleSetting { id, key, value } => {
                match self.modules.set_setting(&id, &key, value) {
                    Ok(_) => {
                        self.sync_active_profile();
                        Ok(())
                    }
                    Err(e) => Err(e.to_string()),
                }
            }
            EngineAction::ResetModule { id } => match self.modules.reset_module(&id) {
                Ok(()) => {
                    self.sync_active_profile();
                    msg = Some("Module reset to defaults".into());
                    Ok(())
                }
                Err(e) => Err(e.to_string()),
            },
            EngineAction::SaveHudLayout {
                layout,
                profile_name,
            } => {
                self.config.hud_layout = layout;
                self.config.validate_and_clamp();
                if let Some(name) = profile_name.filter(|s| !s.trim().is_empty()) {
                    let clean = name.trim().to_string();
                    self.config
                        .hud_profiles
                        .insert(clean.clone(), self.config.hud_layout.clone());
                    self.config.active_hud_profile = clean;
                } else {
                    self.config.hud_profiles.insert(
                        self.config.active_hud_profile.clone(),
                        self.config.hud_layout.clone(),
                    );
                }
                self.sync_active_profile();
                msg = Some("HUD layout saved".into());
                Ok(())
            }
            EngineAction::ResetHudLayout => {
                self.config.hud_layout = default_hud_layout();
                self.config.hud_profiles.insert(
                    self.config.active_hud_profile.clone(),
                    self.config.hud_layout.clone(),
                );
                self.sync_active_profile();
                msg = Some("HUD layout reset".into());
                Ok(())
            }
            EngineAction::CreateProfile { name, description } => {
                match self.profiles.create(
                    &name,
                    description.as_deref().unwrap_or(""),
                    self.modules.export_states(),
                    self.config.hud_layout.clone(),
                ) {
                    Ok(p) => {
                        self.config.active_profile_id = p.id.clone();
                        msg = Some(format!("Created profile '{}'", p.name));
                        payload = serde_json::to_value(p).ok();
                        Ok(())
                    }
                    Err(e) => Err(e.to_string()),
                }
            }
            EngineAction::RenameProfile { id, name } => match self.profiles.rename(&id, &name) {
                Ok(()) => {
                    msg = Some("Profile renamed".into());
                    Ok(())
                }
                Err(e) => Err(e.to_string()),
            },
            EngineAction::DuplicateProfile { id } => match self.profiles.duplicate(&id) {
                Ok(p) => {
                    msg = Some(format!("Duplicated as '{}'", p.name));
                    payload = serde_json::to_value(p).ok();
                    Ok(())
                }
                Err(e) => Err(e.to_string()),
            },
            EngineAction::DeleteProfile { id } => match self.profiles.delete(&id) {
                Ok(()) => {
                    self.apply_active_profile();
                    msg = Some("Profile deleted".into());
                    Ok(())
                }
                Err(e) => Err(e.to_string()),
            },
            EngineAction::ActivateProfile { id } => match self.profiles.activate(&id) {
                Ok(_) => {
                    self.apply_active_profile();
                    msg = Some("Profile activated".into());
                    Ok(())
                }
                Err(e) => Err(e.to_string()),
            },
            EngineAction::SetDefaultProfile { id } => match self.profiles.set_default(&id) {
                Ok(()) => {
                    msg = Some("Default profile updated".into());
                    Ok(())
                }
                Err(e) => Err(e.to_string()),
            },
            EngineAction::ExportProfile { id } => match self.profiles.export_json(&id) {
                Ok(json) => {
                    payload = Some(serde_json::json!({ "json": json }));
                    Ok(())
                }
                Err(e) => Err(e.to_string()),
            },
            EngineAction::ImportProfile { json } => match self.profiles.import_json(&json) {
                Ok(p) => {
                    msg = Some(format!("Imported profile '{}'", p.name));
                    payload = serde_json::to_value(p).ok();
                    Ok(())
                }
                Err(e) => Err(e.to_string()),
            },
            EngineAction::ExportConfig => match serde_json::to_string_pretty(&self.config) {
                Ok(json) => {
                    payload = Some(serde_json::json!({ "json": json }));
                    Ok(())
                }
                Err(e) => Err(e.to_string()),
            },
            EngineAction::ImportConfig { json } => {
                match serde_json::from_str::<AngelicConfig>(&json) {
                    Ok(mut cfg) => {
                        cfg.validate_and_clamp();
                        self.config = cfg;
                        msg = Some("Configuration imported".into());
                        Ok(())
                    }
                    Err(e) => Err(format!("Invalid config JSON: {e}")),
                }
            }
            EngineAction::RestoreBackup => {
                let cfg_bak = self.config_path().with_extension("json.bak");
                if cfg_bak.exists() {
                    match fs::read_to_string(&cfg_bak)
                        .ok()
                        .and_then(|s| serde_json::from_str::<AngelicConfig>(&s).ok())
                    {
                        Some(mut cfg) => {
                            cfg.validate_and_clamp();
                            self.config = cfg;
                            msg = Some("Restored previous configuration backup".into());
                            Ok(())
                        }
                        None => Err("Backup file is unreadable or corrupt".into()),
                    }
                } else {
                    Err("No backup file available yet".into())
                }
            }
            EngineAction::RecordFpsSample { fps } => {
                self.performance.record_fps(fps);
                return DispatchResult {
                    ok: true,
                    message: None,
                    error: None,
                    payload: None,
                    snapshot: self.snapshot(),
                };
            }
            EngineAction::ResetAll => {
                self.config = AngelicConfig::default();
                self.modules = ModuleRegistry::new();
                self.profiles = ProfileStore::default();
                self.sync_active_profile();
                msg = Some("All ANGELIC settings reset to defaults".into());
                Ok(())
            }
        };

        self.persist();
        match res {
            Ok(()) => DispatchResult {
                ok: true,
                message: msg,
                error: None,
                payload,
                snapshot: self.snapshot(),
            },
            Err(err) => DispatchResult {
                ok: false,
                message: None,
                error: Some(err),
                payload: None,
                snapshot: self.snapshot(),
            },
        }
    }

    fn sync_active_profile(&mut self) {
        self.profiles
            .touch_active(self.modules.export_states(), self.config.hud_layout.clone());
    }

    fn apply_active_profile(&mut self) {
        let active = self.profiles.active().clone();
        self.config.active_profile_id = active.id;
        if !active.hud_layout.is_empty() {
            self.config.hud_layout = active.hud_layout;
        }
        self.modules = ModuleRegistry::new();
        self.modules.apply_states(&active.modules);
        self.config.validate_and_clamp();
    }
}

#[cfg(test)]
mod tests {
    use super::*;
    use std::time::{SystemTime, UNIX_EPOCH};

    fn temp_dir(label: &str) -> PathBuf {
        let nanos = SystemTime::now()
            .duration_since(UNIX_EPOCH)
            .unwrap()
            .as_nanos();
        std::env::temp_dir().join(format!("angelic_core_{label}_{nanos}"))
    }

    #[test]
    fn engine_persists_modules_and_profiles() {
        let dir = temp_dir("persist");
        {
            let mut engine = AngelicEngine::init(&dir);
            let res = engine.dispatch(EngineAction::ToggleModule {
                id: "custom_crosshair".into(),
                enabled: true,
            });
            assert!(res.ok);
            let created = engine.dispatch(EngineAction::CreateProfile {
                name: "Sky".into(),
                description: Some("Sky preset".into()),
            });
            assert!(created.ok);
        }
        {
            let engine = AngelicEngine::init(&dir);
            let snap = engine.snapshot();
            assert_eq!(snap.profiles.len(), 2);
            let crosshair = snap
                .modules
                .iter()
                .find(|m| m.definition.id == "custom_crosshair")
                .unwrap();
            assert!(crosshair.state.enabled);
        }
        let _ = fs::remove_dir_all(&dir);
    }

    #[test]
    fn dispatch_rejects_bad_json_gracefully() {
        let dir = temp_dir("badjson");
        let mut engine = AngelicEngine::init(&dir);
        let res = engine.dispatch_json("not json");
        assert!(!res.ok);
        assert!(res.error.is_some());
        let _ = fs::remove_dir_all(&dir);
    }

    #[test]
    fn engine_persists_settings_modules_favorites_and_hud_across_restart() {
        let dir = temp_dir("full_persist");
        {
            let mut engine = AngelicEngine::init(&dir);
            let mut cfg = engine.snapshot().config;
            cfg.floating_window.auto_pause_visibility = true;
            cfg.floating_window.compact_menu = true;
            cfg.floating_window.button_size_dp = 62;
            cfg.general.notification_toasts = false;
            cfg.general.show_watermark = true;
            assert!(engine.dispatch(EngineAction::SetConfig { config: cfg }).ok);
            assert!(engine
                .dispatch(EngineAction::ToggleModule {
                    id: "fps_display".into(),
                    enabled: true,
                })
                .ok);
            assert!(engine
                .dispatch(EngineAction::SetModuleFavorite {
                    id: "fps_display".into(),
                    favorite: true,
                })
                .ok);
            assert!(engine
                .dispatch(EngineAction::SetModuleSetting {
                    id: "zoom".into(),
                    key: "zoom_level".into(),
                    value: angelic_modules::SettingValue::Int(28),
                })
                .ok);
            let mut hud = engine.snapshot().config.hud_layout;
            if let Some(fps) = hud.iter_mut().find(|e| e.id == "fps_display") {
                fps.x = 0.64;
                fps.y = 0.37;
                fps.opacity = 0.55;
            }
            assert!(engine
                .dispatch(EngineAction::SaveHudLayout {
                    layout: hud,
                    profile_name: None,
                })
                .ok);
        }
        {
            let engine = AngelicEngine::init(&dir);
            let snap = engine.snapshot();
            assert!(snap.config.floating_window.auto_pause_visibility);
            assert!(snap.config.floating_window.compact_menu);
            assert_eq!(snap.config.floating_window.button_size_dp, 62);
            assert!(!snap.config.general.notification_toasts);
            assert!(snap.config.general.show_watermark);
            let fps_mod = snap.modules.iter().find(|m| m.definition.id == "fps_display").unwrap();
            assert!(fps_mod.state.enabled);
            assert!(fps_mod.state.favorite);
            let zoom_mod = snap.modules.iter().find(|m| m.definition.id == "zoom").unwrap();
            assert_eq!(
                zoom_mod.state.settings.get("zoom_level"),
                Some(&angelic_modules::SettingValue::Int(28))
            );
            let fps_hud = snap.config.hud_layout.iter().find(|e| e.id == "fps_display").unwrap();
            assert!((fps_hud.x - 0.64).abs() < 0.001);
            assert!((fps_hud.y - 0.37).abs() < 0.001);
            assert!((fps_hud.opacity - 0.55).abs() < 0.001);
        }
        let _ = fs::remove_dir_all(&dir);
    }
}
