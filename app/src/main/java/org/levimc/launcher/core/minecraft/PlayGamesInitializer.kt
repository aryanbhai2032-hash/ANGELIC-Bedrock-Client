package org.levimc.launcher.core.minecraft

import android.app.Application
import android.content.Context
import com.angelic.core.AngelicCrashLogger
import com.google.android.gms.games.PlayGamesSdk
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Safely initializes Google Play Games Services v2 before Minecraft native code
 * (libminecraftpe.so) invokes PlayGames.getAchievementsClient(activity) or related APIs.
 *
 * PlayGamesInitProvider is intentionally removed in AndroidManifest.xml so any
 * initialization failure is caught and recorded via AngelicCrashLogger instead of
 * aborting startup before LauncherApplication.onCreate().
 */
object PlayGamesInitializer {
    private val initialized = AtomicBoolean(false)
    private val lock = Any()

    @Volatile
    private var lastError: Throwable? = null

    @JvmStatic
    fun isInitialized(): Boolean = initialized.get()

    @JvmStatic
    fun lastErrorMessage(): String? = lastError?.let {
        it.message ?: it.javaClass.simpleName
    }

    @JvmStatic
    @JvmOverloads
    fun ensureInitialized(
        context: Context,
        initializer: (Application) -> Unit = { app -> PlayGamesSdk.initialize(app) },
        onError: ((Application, Throwable) -> Unit)? = null,
    ): Boolean {
        val app = (context.applicationContext as? Application)
            ?: (context as? Application)
        if (app == null) {
            synchronized(lock) {
                if (!initialized.get()) {
                    lastError = IllegalStateException("PlayGamesSdk requires an Application context")
                }
            }
            return initialized.get()
        }
        return runOnce(
            target = app,
            initializer = initializer,
            onError = onError ?: { target, throwable ->
                AngelicCrashLogger.recordNonFatal(target, "PlayGamesSdk.initialize", throwable)
            },
        )
    }

    internal fun <T : Any> runOnce(
        target: T,
        initializer: (T) -> Unit,
        onError: (T, Throwable) -> Unit = { _, _ -> },
    ): Boolean {
        if (initialized.get()) {
            return true
        }
        synchronized(lock) {
            if (initialized.get()) {
                return true
            }
            return try {
                initializer(target)
                lastError = null
                initialized.set(true)
                true
            } catch (t: Throwable) {
                lastError = t
                try {
                    onError(target, t)
                } catch (_: Throwable) {
                }
                false
            }
        }
    }

    internal fun resetForTests() {
        synchronized(lock) {
            initialized.set(false)
            lastError = null
        }
    }
}
