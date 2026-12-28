use angelic_config::{default_hud_layout, HudElementLayout};
use angelic_modules::ModuleState;
use serde::{Deserialize, Serialize};
use std::collections::BTreeMap;
use std::fs;
use std::path::Path;
use std::time::{SystemTime, UNIX_EPOCH};
use thiserror::Error;
use uuid::Uuid;

pub const PROFILE_SCHEMA_VERSION: u32 = 1;

#[derive(Debug, Error)]
pub enum ProfileError {
    #[error("Profile not found: {0}")]
    NotFound(String),
    #[error("Invalid profile name")]
    InvalidName,
    #[error("Cannot delete the last remaining profile")]
    CannotDeleteLast,
    #[error("Invalid profile JSON: {0}")]
    InvalidJson(#[from] serde_json::Error),
    #[error("I/O error: {0}")]
    Io(#[from] std::io::Error),
}

#[derive(Debug, Clone, Serialize, Deserialize, PartialEq)]
#[serde(default)]
pub struct ClientProfile {
    pub schema_version: u32,
    pub id: String,
    pub name: String,
    pub description: String,
    pub is_default: bool,
    pub updated_at_ms: u64,
    pub modules: BTreeMap<String, ModuleState>,
    pub hud_layout: Vec<HudElementLayout>,
}

impl Default for ClientProfile {
    fn default() -> Self {
        Self {
            schema_version: PROFILE_SCHEMA_VERSION,
            id: "default".to_string(),
            name: "Default".to_string(),
            description: "Balanced ANGELIC profile".to_string(),
            is_default: true,
            updated_at_ms: now_ms(),
            modules: BTreeMap::new(),
            hud_layout: default_hud_layout(),
        }
    }
}

#[derive(Debug, Clone, Serialize, Deserialize, PartialEq)]
#[serde(default)]
pub struct ProfileStore {
    pub schema_version: u32,
    pub active_id: String,
    pub profiles: Vec<ClientProfile>,
}

impl Default for ProfileStore {
    fn default() -> Self {
        Self {
            schema_version: PROFILE_SCHEMA_VERSION,
            active_id: "default".to_string(),
            profiles: vec![ClientProfile::default()],
        }
    }
}

fn now_ms() -> u64 {
    SystemTime::now()
        .duration_since(UNIX_EPOCH)
        .map(|d| d.as_millis() as u64)
        .unwrap_or(0)
}

fn sanitize_name(name: &str) -> Result<String, ProfileError> {
    let trimmed = name.trim();
    if trimmed.is_empty() || trimmed.chars().count() > 48 {
        return Err(ProfileError::InvalidName);
    }
    Ok(trimmed.to_string())
}

impl ProfileStore {
    pub fn load_or_recover(path: &Path) -> (Self, Option<String>) {
        if !path.exists() {
            return (Self::default(), None);
        }
        match fs::read_to_string(path) {
            Ok(raw) => match serde_json::from_str::<Self>(&raw) {
                Ok(mut store) => {
                    store.normalize();
                    (store, None)
                }
                Err(err) => {
                    let bak = path.with_extension("json.bak");
                    if let Ok(bak_raw) = fs::read_to_string(&bak) {
                        if let Ok(mut store) = serde_json::from_str::<Self>(&bak_raw) {
                            store.normalize();
                            return (
                                store,
                                Some(format!("Recovered profiles from backup: {err}")),
                            );
                        }
                    }
                    let _ = fs::write(path.with_extension("json.corrupt"), raw);
                    (
                        Self::default(),
                        Some(format!("Reset corrupted profiles file to default: {err}")),
                    )
                }
            },
            Err(err) => (
                Self::default(),
                Some(format!("Unable to read profiles; using default: {err}")),
            ),
        }
    }

    pub fn save_atomic(&self, path: &Path) -> Result<(), ProfileError> {
        if let Some(parent) = path.parent() {
            fs::create_dir_all(parent)?;
        }
        let json = serde_json::to_string_pretty(self)?;
        let tmp = path.with_extension("json.tmp");
        let bak = path.with_extension("json.bak");
        fs::write(&tmp, json)?;
        if path.exists() {
            let _ = fs::copy(path, &bak);
        }
        fs::rename(&tmp, path)?;
        Ok(())
    }

    pub fn normalize(&mut self) {
        if self.profiles.is_empty() {
            self.profiles.push(ClientProfile::default());
        }
        if !self.profiles.iter().any(|p| p.id == self.active_id) {
            self.active_id = self.profiles[0].id.clone();
        }
        if !self.profiles.iter().any(|p| p.is_default) {
            self.profiles[0].is_default = true;
        }
        for p in &mut self.profiles {
            if p.hud_layout.is_empty() {
                p.hud_layout = default_hud_layout();
            }
        }
    }

    pub fn active(&self) -> &ClientProfile {
        self.profiles
            .iter()
            .find(|p| p.id == self.active_id)
            .unwrap_or(&self.profiles[0])
    }

    pub fn active_mut(&mut self) -> &mut ClientProfile {
        let active_id = self.active_id.clone();
        if let Some(idx) = self.profiles.iter().position(|p| p.id == active_id) {
            &mut self.profiles[idx]
        } else {
            &mut self.profiles[0]
        }
    }

    pub fn create(
        &mut self,
        name: &str,
        description: &str,
        modules: BTreeMap<String, ModuleState>,
        hud_layout: Vec<HudElementLayout>,
    ) -> Result<ClientProfile, ProfileError> {
        let clean_name = sanitize_name(name)?;
        let profile = ClientProfile {
            schema_version: PROFILE_SCHEMA_VERSION,
            id: Uuid::new_v4().to_string(),
            name: clean_name,
            description: description.trim().chars().take(120).collect(),
            is_default: false,
            updated_at_ms: now_ms(),
            modules,
            hud_layout: if hud_layout.is_empty() {
                default_hud_layout()
            } else {
                hud_layout
            },
        };
        self.profiles.push(profile.clone());
        self.active_id = profile.id.clone();
        Ok(profile)
    }

    pub fn rename(&mut self, id: &str, new_name: &str) -> Result<(), ProfileError> {
        let clean = sanitize_name(new_name)?;
        let profile = self
            .profiles
            .iter_mut()
            .find(|p| p.id == id)
            .ok_or_else(|| ProfileError::NotFound(id.to_string()))?;
        profile.name = clean;
        profile.updated_at_ms = now_ms();
        Ok(())
    }

    pub fn duplicate(&mut self, id: &str) -> Result<ClientProfile, ProfileError> {
        let src = self
            .profiles
            .iter()
            .find(|p| p.id == id)
            .cloned()
            .ok_or_else(|| ProfileError::NotFound(id.to_string()))?;
        let copy = ClientProfile {
            schema_version: PROFILE_SCHEMA_VERSION,
            id: Uuid::new_v4().to_string(),
            name: format!("{} Copy", src.name).chars().take(48).collect(),
            description: src.description,
            is_default: false,
            updated_at_ms: now_ms(),
            modules: src.modules,
            hud_layout: src.hud_layout,
        };
        self.profiles.push(copy.clone());
        Ok(copy)
    }

    pub fn delete(&mut self, id: &str) -> Result<(), ProfileError> {
        if self.profiles.len() <= 1 {
            return Err(ProfileError::CannotDeleteLast);
        }
        let idx = self
            .profiles
            .iter()
            .position(|p| p.id == id)
            .ok_or_else(|| ProfileError::NotFound(id.to_string()))?;
        let removed = self.profiles.remove(idx);
        if self.active_id == removed.id {
            self.active_id = self.profiles[0].id.clone();
        }
        if removed.is_default {
            self.profiles[0].is_default = true;
        }
        Ok(())
    }

    pub fn set_default(&mut self, id: &str) -> Result<(), ProfileError> {
        if !self.profiles.iter().any(|p| p.id == id) {
            return Err(ProfileError::NotFound(id.to_string()));
        }
        for p in &mut self.profiles {
            p.is_default = p.id == id;
        }
        Ok(())
    }

    pub fn activate(&mut self, id: &str) -> Result<&ClientProfile, ProfileError> {
        if !self.profiles.iter().any(|p| p.id == id) {
            return Err(ProfileError::NotFound(id.to_string()));
        }
        self.active_id = id.to_string();
        Ok(self.active())
    }

    pub fn export_json(&self, id: &str) -> Result<String, ProfileError> {
        let p = self
            .profiles
            .iter()
            .find(|p| p.id == id)
            .ok_or_else(|| ProfileError::NotFound(id.to_string()))?;
        Ok(serde_json::to_string_pretty(p)?)
    }

    pub fn import_json(&mut self, raw: &str) -> Result<ClientProfile, ProfileError> {
        let mut incoming: ClientProfile = serde_json::from_str(raw)?;
        incoming.name = sanitize_name(&incoming.name)?;
        incoming.id = Uuid::new_v4().to_string();
        incoming.schema_version = PROFILE_SCHEMA_VERSION;
        incoming.is_default = false;
        incoming.updated_at_ms = now_ms();
        if incoming.hud_layout.is_empty() {
            incoming.hud_layout = default_hud_layout();
        }
        for el in &mut incoming.hud_layout {
            el.x = el.x.clamp(0.0, 0.98);
            el.y = el.y.clamp(0.0, 0.96);
            el.scale = el.scale.clamp(0.5, 2.2);
            el.opacity = el.opacity.clamp(0.15, 1.0);
            el.text_size_sp = el.text_size_sp.clamp(8.0, 28.0);
        }
        self.profiles.push(incoming.clone());
        Ok(incoming)
    }

    pub fn touch_active(&mut self, modules: BTreeMap<String, ModuleState>, hud: Vec<HudElementLayout>) {
        let active = self.active_mut();
        active.modules = modules;
        active.hud_layout = hud;
        active.updated_at_ms = now_ms();
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn full_crud_and_import_export() {
        let mut store = ProfileStore::default();
        let pvp = store
            .create("PvP Clean", "Minimal HUD", BTreeMap::new(), default_hud_layout())
            .unwrap();
        store.rename(&pvp.id, "Arena PvP").unwrap();
        let dup = store.duplicate(&pvp.id).unwrap();
        assert_eq!(store.profiles.len(), 3);
        let json = store.export_json(&pvp.id).unwrap();
        let imported = store.import_json(&json).unwrap();
        assert_eq!(imported.name, "Arena PvP");
        assert_ne!(imported.id, pvp.id);
        store.set_default(&dup.id).unwrap();
        store.delete(&pvp.id).unwrap();
        assert_eq!(store.profiles.len(), 3);
        assert!(store.profiles.iter().any(|p| p.id == dup.id && p.is_default));
    }

    #[test]
    fn prevents_deleting_last_profile() {
        let mut store = ProfileStore::default();
        assert!(matches!(
            store.delete("default"),
            Err(ProfileError::CannotDeleteLast)
        ));
    }
}
