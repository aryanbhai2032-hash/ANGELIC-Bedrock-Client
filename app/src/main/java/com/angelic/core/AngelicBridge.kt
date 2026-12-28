package com.angelic.core

import android.content.Context
import android.util.Log
import com.google.gson.Gson
import com.google.gson.JsonObject
import java.io.File

/**
 * Thin, safe JNI facade over the Rust `angelic-android-bridge` (`libangelic_core.so`).
 * All state mutations flow through a batched JSON dispatch call to minimize JNI overhead.
 */
object AngelicBridge {
    private const val TAG = "AngelicBridge"
    private val gson = Gson()

    @Volatile
    private var libraryLoaded = false

    @Volatile
    private var initialized = false

    @Volatile
    var lastError: String? = null
        private set

    @JvmStatic
    private external fun nativeInit(storageDir: String): String

    @JvmStatic
    private external fun nativeGetSnapshot(): String

    @JvmStatic
    private external fun nativeDispatch(actionJson: String): String

    @JvmStatic
    private external fun nativeGetPerformanceJson(): String

    @JvmStatic
    private external fun nativeShutdown()

    @Synchronized
    fun ensureInitialized(context: Context): EngineSnapshot {
        val appCtx = context.applicationContext ?: context
        if (!libraryLoaded) {
            try {
                AngelicCrashLogger.breadcrumb("AngelicBridge: loading libangelic_core.so")
                System.loadLibrary("angelic_core")
                libraryLoaded = true
                AngelicCrashLogger.breadcrumb("AngelicBridge: libangelic_core.so loaded")
            } catch (err: Throwable) {
                lastError = "Rust core library unavailable: ${err.javaClass.simpleName}: ${err.message}"
                Log.e(TAG, lastError!!, err)
                AngelicCrashLogger.recordNonFatal(appCtx, "AngelicBridge.loadLibrary", err)
                return EngineSnapshot(notices = listOf(lastError!!))
            }
        }
        val storageDir = File(appCtx.filesDir, "angelic_core")
        if (!storageDir.exists()) storageDir.mkdirs()

        return try {
            val raw = if (!initialized) {
                AngelicCrashLogger.breadcrumb("AngelicBridge: calling nativeInit")
                val res = nativeInit(storageDir.absolutePath)
                initialized = true
                AngelicCrashLogger.breadcrumb("AngelicBridge: nativeInit ok")
                res
            } else {
                nativeGetSnapshot()
            }
            if (raw.isNullOrBlank()) {
                EngineSnapshot(notices = listOf("Empty response from Rust core"))
            } else {
                gson.fromJson(raw, EngineSnapshot::class.java) ?: EngineSnapshot()
            }
        } catch (err: Throwable) {
            lastError = "Failed to initialize Rust engine: ${err.javaClass.simpleName}: ${err.message}"
            Log.e(TAG, lastError!!, err)
            AngelicCrashLogger.recordNonFatal(appCtx, "AngelicBridge.nativeInit", err)
            EngineSnapshot(notices = listOf(lastError!!))
        }
    }

    fun isAvailable(): Boolean = libraryLoaded && initialized

    fun getSnapshot(): EngineSnapshot? {
        if (!isAvailable()) return null
        return try {
            val raw = nativeGetSnapshot()
            if (raw.isNullOrBlank()) null else gson.fromJson(raw, EngineSnapshot::class.java)
        } catch (err: Throwable) {
            Log.e(TAG, "getSnapshot failed", err)
            null
        }
    }

    fun getPerformance(): PerformanceSnapshot? {
        if (!isAvailable()) return null
        return try {
            val raw = nativeGetPerformanceJson()
            if (raw.isNullOrBlank()) null else gson.fromJson(raw, PerformanceSnapshot::class.java)
        } catch (err: Throwable) {
            Log.e(TAG, "getPerformance failed", err)
            null
        }
    }

    fun dispatchRaw(action: Map<String, Any?>): DispatchResult {
        if (!isAvailable()) {
            return DispatchResult(ok = false, error = lastError ?: "Rust core is not initialized")
        }
        return try {
            val json = gson.toJson(action)
            val raw = nativeDispatch(json)
            if (raw.isNullOrBlank()) {
                DispatchResult(ok = false, error = "Empty response from Rust core")
            } else {
                gson.fromJson(raw, DispatchResult::class.java)
                    ?: DispatchResult(ok = false, error = "Empty response from Rust core")
            }
        } catch (err: Throwable) {
            Log.e(TAG, "dispatch failed", err)
            DispatchResult(ok = false, error = err.message ?: "Unknown engine error")
        }
    }

    fun saveConfig(config: AngelicConfig): DispatchResult =
        dispatchRaw(mapOf("action" to "set_config", "config" to config))

    fun toggleModule(id: String, enabled: Boolean): DispatchResult =
        dispatchRaw(mapOf("action" to "toggle_module", "id" to id, "enabled" to enabled))

    fun setModuleFavorite(id: String, favorite: Boolean): DispatchResult =
        dispatchRaw(mapOf("action" to "set_module_favorite", "id" to id, "favorite" to favorite))

    fun setModuleSetting(id: String, key: String, type: String, value: Any): DispatchResult =
        dispatchRaw(
            mapOf(
                "action" to "set_module_setting",
                "id" to id,
                "key" to key,
                "value" to mapOf("type" to type, "value" to value)
            )
        )

    fun resetModule(id: String): DispatchResult =
        dispatchRaw(mapOf("action" to "reset_module", "id" to id))

    fun saveHudLayout(layout: List<HudElementLayout>, profileName: String? = null): DispatchResult =
        dispatchRaw(
            mapOf(
                "action" to "save_hud_layout",
                "layout" to layout,
                "profile_name" to profileName
            )
        )

    fun resetHudLayout(): DispatchResult =
        dispatchRaw(mapOf("action" to "reset_hud_layout"))

    fun createProfile(name: String, description: String = ""): DispatchResult =
        dispatchRaw(mapOf("action" to "create_profile", "name" to name, "description" to description))

    fun renameProfile(id: String, name: String): DispatchResult =
        dispatchRaw(mapOf("action" to "rename_profile", "id" to id, "name" to name))

    fun duplicateProfile(id: String): DispatchResult =
        dispatchRaw(mapOf("action" to "duplicate_profile", "id" to id))

    fun deleteProfile(id: String): DispatchResult =
        dispatchRaw(mapOf("action" to "delete_profile", "id" to id))

    fun activateProfile(id: String): DispatchResult =
        dispatchRaw(mapOf("action" to "activate_profile", "id" to id))

    fun setDefaultProfile(id: String): DispatchResult =
        dispatchRaw(mapOf("action" to "set_default_profile", "id" to id))

    fun exportProfile(id: String): DispatchResult =
        dispatchRaw(mapOf("action" to "export_profile", "id" to id))

    fun importProfile(json: String): DispatchResult =
        dispatchRaw(mapOf("action" to "import_profile", "json" to json))

    fun exportConfig(): DispatchResult =
        dispatchRaw(mapOf("action" to "export_config"))

    fun importConfig(json: String): DispatchResult =
        dispatchRaw(mapOf("action" to "import_config", "json" to json))

    fun restoreBackup(): DispatchResult =
        dispatchRaw(mapOf("action" to "restore_backup"))

    fun recordFpsSample(fps: Float): DispatchResult =
        dispatchRaw(mapOf("action" to "record_fps_sample", "fps" to fps))

    fun resetAll(): DispatchResult =
        dispatchRaw(mapOf("action" to "reset_all"))

    fun extractExportJson(result: DispatchResult): String? {
        val raw = result.payload?.get("json") ?: return null
        return raw.toString()
    }

    fun shutdown() {
        if (isAvailable()) {
            try {
                nativeShutdown()
            } catch (_: Throwable) {
            }
            initialized = false
        }
    }
}
