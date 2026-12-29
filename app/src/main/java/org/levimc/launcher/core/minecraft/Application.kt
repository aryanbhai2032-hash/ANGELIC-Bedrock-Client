package org.levimc.launcher.core.minecraft

import android.app.Application
import android.content.Context
import android.content.SharedPreferences
import androidx.preference.PreferenceManager
import org.levimc.launcher.core.crash.CrashReporter
import org.levimc.launcher.core.discord.DiscordPresence
import org.levimc.launcher.core.packages.PackageService
import org.levimc.launcher.core.news.NewsNotificationHelper
import org.levimc.launcher.settings.FeatureSettings
import org.levimc.launcher.ui.dialogs.LogcatOverlayManager

class LauncherApplication : Application() {

    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(base)
        try {
            com.angelic.core.AngelicCrashLogger.installEarly(this)
        } catch (_: Throwable) {
        }
    }

    override fun onCreate() {
        super.onCreate()
        context = applicationContext
        com.angelic.core.AngelicCrashLogger.refreshContext(applicationContext)
        com.angelic.core.AngelicCrashLogger.breadcrumb("LauncherApplication.onCreate start")

        val processName = try {
            Application.getProcessName()
        } catch (_: Throwable) {
            ""
        }
        if (processName.endsWith(":crash")) {
            com.angelic.core.AngelicCrashLogger.breadcrumb("Crash process detected; skipping subsystem init")
            return
        }

        try {
            com.angelic.core.AngelicCrashLogger.breadcrumb("FeatureSettings.init")
            FeatureSettings.init(applicationContext)
        } catch (t: Throwable) {
            com.angelic.core.AngelicCrashLogger.recordNonFatal(this, "FeatureSettings.init", t)
        }

        try {
            com.angelic.core.AngelicCrashLogger.breadcrumb("CrashReporter.init")
            CrashReporter.init(this)
        } catch (t: Throwable) {
            com.angelic.core.AngelicCrashLogger.recordNonFatal(this, "CrashReporter.init", t)
        }

        try {
            com.angelic.core.AngelicCrashLogger.breadcrumb("PackageService.init")
            PackageService.init(this)
        } catch (t: Throwable) {
            com.angelic.core.AngelicCrashLogger.recordNonFatal(this, "PackageService.init", t)
        }

        try {
            com.angelic.core.AngelicCrashLogger.breadcrumb("NewsNotificationHelper.initialize")
            NewsNotificationHelper.initialize(this)
        } catch (t: Throwable) {
            com.angelic.core.AngelicCrashLogger.recordNonFatal(this, "NewsNotificationHelper.initialize", t)
        }

        try {
            com.angelic.core.AngelicCrashLogger.breadcrumb("LogcatOverlayManager.init")
            LogcatOverlayManager.init(this)
        } catch (t: Throwable) {
            com.angelic.core.AngelicCrashLogger.recordNonFatal(this, "LogcatOverlayManager.init", t)
        }

        try {
            preferences = PreferenceManager.getDefaultSharedPreferences(this)
        } catch (t: Throwable) {
            com.angelic.core.AngelicCrashLogger.recordNonFatal(this, "PreferenceManager.init", t)
        }

        com.angelic.core.AngelicCrashLogger.breadcrumb("PlayGamesInitializer.ensureInitialized")
        PlayGamesInitializer.ensureInitialized(this)

        try {
            com.angelic.core.AngelicCrashLogger.breadcrumb("AngelicBridge.ensureInitialized")
            com.angelic.core.AngelicBridge.ensureInitialized(this)
        } catch (t: Throwable) {
            com.angelic.core.AngelicCrashLogger.recordNonFatal(this, "AngelicBridge.ensureInitialized", t)
        }

        try {
            com.angelic.core.AngelicCrashLogger.breadcrumb("DiscordPresence.initialize")
            DiscordPresence.initialize(this)
        } catch (t: Throwable) {
            com.angelic.core.AngelicCrashLogger.recordNonFatal(this, "DiscordPresence.initialize", t)
        }

        com.angelic.core.AngelicCrashLogger.breadcrumb("LauncherApplication.onCreate complete")
    }

    companion object {
        @JvmStatic
        lateinit var context: Context
            private set

        @JvmStatic
        lateinit var preferences: SharedPreferences
            private set
    }
}
