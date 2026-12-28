use angelic_core::AngelicEngine;
use jni::objects::{JClass, JString};
use jni::sys::jstring;
use jni::JNIEnv;
use std::path::Path;
use std::sync::{Mutex, OnceLock};

static ENGINE: OnceLock<Mutex<Option<AngelicEngine>>> = OnceLock::new();

fn engine_slot() -> &'static Mutex<Option<AngelicEngine>> {
    ENGINE.get_or_init(|| Mutex::new(None))
}

fn to_jstring(env: &JNIEnv, text: &str) -> jstring {
    env.new_string(text)
        .map(|s| s.into_raw())
        .unwrap_or(std::ptr::null_mut())
}

fn error_json(message: &str) -> String {
    serde_json::json!({
        "ok": false,
        "error": message
    })
    .to_string()
}

/// Initializes the global Rust `AngelicEngine` backed by `storage_dir`.
///
/// Safety: Called exclusively by the JVM through JNI for `com.angelic.core.AngelicBridge`.
/// `env` and string arguments are managed by the ART runtime.
#[no_mangle]
pub extern "system" fn Java_com_angelic_core_AngelicBridge_nativeInit(
    mut env: JNIEnv,
    _class: JClass,
    storage_dir: JString,
) -> jstring {
    let dir_str: String = match env.get_string(&storage_dir) {
        Ok(s) => s.into(),
        Err(err) => return to_jstring(&env, &error_json(&format!("Invalid storage path: {err}"))),
    };
    let engine = AngelicEngine::init(Path::new(&dir_str));
    let snapshot_json = serde_json::to_string(&engine.snapshot())
        .unwrap_or_else(|e| error_json(&format!("Serialization error: {e}")));
    if let Ok(mut guard) = engine_slot().lock() {
        *guard = Some(engine);
    }
    to_jstring(&env, &snapshot_json)
}

/// Returns a complete batched snapshot of config, modules, profiles, and real metrics.
#[no_mangle]
pub extern "system" fn Java_com_angelic_core_AngelicBridge_nativeGetSnapshot(
    env: JNIEnv,
    _class: JClass,
) -> jstring {
    let json = match engine_slot().lock() {
        Ok(guard) => match guard.as_ref() {
            Some(engine) => serde_json::to_string(&engine.snapshot())
                .unwrap_or_else(|e| error_json(&format!("Serialization error: {e}"))),
            None => error_json("Engine not initialized"),
        },
        Err(_) => error_json("Engine mutex poisoned"),
    };
    to_jstring(&env, &json)
}

/// Dispatches a JSON `EngineAction` and returns the updated `DispatchResult` JSON.
#[no_mangle]
pub extern "system" fn Java_com_angelic_core_AngelicBridge_nativeDispatch(
    mut env: JNIEnv,
    _class: JClass,
    action_json: JString,
) -> jstring {
    let input: String = match env.get_string(&action_json) {
        Ok(s) => s.into(),
        Err(err) => return to_jstring(&env, &error_json(&format!("Invalid action string: {err}"))),
    };
    let out = match engine_slot().lock() {
        Ok(mut guard) => match guard.as_mut() {
            Some(engine) => {
                let result = engine.dispatch_json(&input);
                serde_json::to_string(&result)
                    .unwrap_or_else(|e| error_json(&format!("Serialization error: {e}")))
            }
            None => error_json("Engine not initialized"),
        },
        Err(_) => error_json("Engine mutex poisoned"),
    };
    to_jstring(&env, &out)
}

/// Returns real system/session performance telemetry JSON.
#[no_mangle]
pub extern "system" fn Java_com_angelic_core_AngelicBridge_nativeGetPerformanceJson(
    env: JNIEnv,
    _class: JClass,
) -> jstring {
    let out = match engine_slot().lock() {
        Ok(guard) => match guard.as_ref() {
            Some(engine) => serde_json::to_string(&engine.performance_snapshot())
                .unwrap_or_else(|e| error_json(&format!("Serialization error: {e}"))),
            None => error_json("Engine not initialized"),
        },
        Err(_) => error_json("Engine mutex poisoned"),
    };
    to_jstring(&env, &out)
}

/// Releases the global Rust engine cleanly.
#[no_mangle]
pub extern "system" fn Java_com_angelic_core_AngelicBridge_nativeShutdown(
    _env: JNIEnv,
    _class: JClass,
) {
    if let Ok(mut guard) = engine_slot().lock() {
        *guard = None;
    }
}
