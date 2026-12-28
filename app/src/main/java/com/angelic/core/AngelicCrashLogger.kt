package com.angelic.core

import android.app.ActivityManager
import android.app.Application
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Environment
import android.os.Process
import android.provider.MediaStore
import android.util.Log
import com.angelic.client.AngelicEmergencyCrashActivity
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Bulletproof crash and startup breadcrumb logger for ANGELIC.
 *
 * Saves timestamped `.txt` logs to mobile storage without requiring runtime storage permissions:
 * 1. Public Downloads/ANGELIC_Logs/ (MediaStore.Downloads on API 29+, direct file on API 28)
 * 2. Android/media/<pkg>/ANGELIC_Logs/
 * 3. Android/data/<pkg>/files/ANGELIC_Logs/
 * 4. Internal <filesDir>/ANGELIC_Logs/ (guaranteed writable fallback)
 *
 * Installed first in LauncherApplication.attachBaseContext() so even early startup,
 * Compose, or native-loader crashes are captured and shown in AngelicEmergencyCrashActivity.
 */
object AngelicCrashLogger {
    private const val TAG = "AngelicCrashLogger"
    private const val LOG_FOLDER = "ANGELIC_Logs"
    private const val LATEST_CRASH_NAME = "ANGELIC_latest_crash.txt"
    private const val STARTUP_LOG_NAME = "ANGELIC_startup_latest.txt"

    private val installed = AtomicBoolean(false)
    private val handlingFatal = AtomicBoolean(false)
    private val breadcrumbs = CopyOnWriteArrayList<String>()
    private var appContext: Context? = null
    private var previousHandler: Thread.UncaughtExceptionHandler? = null

    @JvmStatic
    fun refreshContext(context: Context) {
        appContext = context.applicationContext ?: context
    }

    @JvmStatic
    fun installEarly(context: Context) {
        appContext = context.applicationContext ?: context
        if (installed.compareAndSet(false, true)) {
            previousHandler = Thread.getDefaultUncaughtExceptionHandler()
            Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
                val savedPaths = saveCrash(
                    context = appContext ?: context,
                    crashType = "JAVA_UNCAUGHT",
                    stage = "thread:${thread.name}",
                    throwable = throwable,
                    extraLogFile = null
                )
                if (handlingFatal.compareAndSet(false, true)) {
                    launchEmergencyScreen(
                        context = appContext ?: context,
                        crashType = "JAVA_UNCAUGHT",
                        summary = "${throwable.javaClass.name}: ${throwable.message ?: "(no message)"}",
                        reportText = buildCrashReport(
                            context = appContext ?: context,
                            crashType = "JAVA_UNCAUGHT",
                            stage = "thread:${thread.name}",
                            throwable = throwable,
                            extraText = null
                        ),
                        savedPath = savedPaths.firstOrNull()
                    )
                }
                try {
                    Thread.sleep(350)
                } catch (_: InterruptedException) {
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                    Process.killProcess(Process.myPid())
                }
                System.exit(10)
            }
        }
        breadcrumb("AngelicCrashLogger.installEarly")
    }

    @JvmStatic
    fun breadcrumb(step: String) {
        val ts = SimpleDateFormat("HH:mm:ss.SSS", Locale.US).format(Date())
        val line = "[$ts] $step"
        breadcrumbs.add(line)
        while (breadcrumbs.size > 120) {
            breadcrumbs.removeAt(0)
        }
        Log.i(TAG, line)
        val ctx = appContext ?: return
        try {
            val content = buildString {
                appendHeader(ctx, "STARTUP_TRACE", step)
                breadcrumbs.forEach { appendLine(it) }
            }
            writeInternalAndExternal(ctx, STARTUP_LOG_NAME, content, saveToDownloads = false)
        } catch (_: Throwable) {
        }
    }

    @JvmStatic
    fun recordNonFatal(context: Context, stage: String, error: Throwable) {
        Log.e(TAG, "Non-fatal error at $stage", error)
        breadcrumb("NON_FATAL($stage): ${error.javaClass.simpleName}: ${error.message}")
        try {
            val report = buildCrashReport(context, "NON_FATAL", stage, error, null)
            saveReportToAllLocations(context, "ANGELIC_error_${timestamp()}.txt", report, updateLatest = false)
        } catch (_: Throwable) {
        }
    }

    @JvmStatic
    fun exportNativeOrXCrashLog(context: Context, crashType: String, logPath: String?, emergency: String?): String? {
        val extra = buildString {
            if (!emergency.isNullOrBlank()) {
                appendLine("--- EMERGENCY ---")
                appendLine(emergency)
            }
            if (!logPath.isNullOrBlank()) {
                val f = File(logPath)
                if (f.exists() && f.isFile) {
                    appendLine("--- XCRASH FILE ($logPath) ---")
                    try {
                        val txt = f.readText()
                        appendLine(if (txt.length > 60_000) txt.take(60_000) + "\n...[truncated]..." else txt)
                    } catch (e: Throwable) {
                        appendLine("Failed reading xCrash file: ${e.message}")
                    }
                }
            }
        }
        val report = buildCrashReport(context, "XCRASH_$crashType", "native/xcrash", null, extra)
        val fileName = "ANGELIC_crash_${timestamp()}_${crashType.lowercase(Locale.US)}.txt"
        val saved = saveReportToAllLocations(context, fileName, report, updateLatest = true)
        return saved.firstOrNull()
    }

    @JvmStatic
    fun exportDiagnosticLogNow(context: Context): String? {
        val report = buildString {
            appendHeader(context, "DIAGNOSTIC_EXPORT", "manual_export")
            appendLine("--- STARTUP BREADCRUMBS ---")
            breadcrumbs.forEach { appendLine(it) }
            appendLine()
            appendLine("--- RUST CORE ---")
            appendLine("Available: ${AngelicBridge.isAvailable()}")
            appendLine("LastError: ${AngelicBridge.lastError ?: "none"}")
        }
        val saved = saveReportToAllLocations(
            context,
            "ANGELIC_log_${timestamp()}.txt",
            report,
            updateLatest = false
        )
        return saved.firstOrNull()
    }

    @JvmStatic
    fun handleFatalAndShow(context: Context, stage: String, error: Throwable) {
        val saved = saveCrash(context, "FATAL_CAUGHT", stage, error, null)
        val report = buildCrashReport(context, "FATAL_CAUGHT", stage, error, null)
        launchEmergencyScreen(
            context = context,
            crashType = "FATAL_CAUGHT ($stage)",
            summary = "${error.javaClass.name}: ${error.message ?: "(no message)"}",
            reportText = report,
            savedPath = saved.firstOrNull()
        )
    }

    private fun saveCrash(
        context: Context,
        crashType: String,
        stage: String,
        throwable: Throwable?,
        extraLogFile: String?
    ): List<String> {
        return try {
            val report = buildCrashReport(context, crashType, stage, throwable, extraLogFile)
            val fileName = "ANGELIC_crash_${timestamp()}.txt"
            saveReportToAllLocations(context, fileName, report, updateLatest = true)
        } catch (_: Throwable) {
            emptyList()
        }
    }

    private fun saveReportToAllLocations(
        context: Context,
        fileName: String,
        content: String,
        updateLatest: Boolean
    ): List<String> {
        val paths = mutableListOf<String>()
        paths.addAll(writeInternalAndExternal(context, fileName, content, saveToDownloads = true))
        if (updateLatest) {
            writeInternalAndExternal(context, LATEST_CRASH_NAME, content, saveToDownloads = true)
        }
        return paths
    }

    private fun writeInternalAndExternal(
        context: Context,
        fileName: String,
        content: String,
        saveToDownloads: Boolean
    ): List<String> {
        val saved = mutableListOf<String>()
        val bytes = content.toByteArray(Charsets.UTF_8)

        // 1. Public Downloads/ANGELIC_Logs/ (no permission required on API 29+ via MediaStore!)
        if (saveToDownloads) {
            saveToPublicDownloads(context, fileName, bytes)?.let { saved.add(it) }
        }

        // 2. Android/media/<pkg>/ANGELIC_Logs/
        try {
            val mediaDir = context.externalMediaDirs?.firstOrNull()
            if (mediaDir != null) {
                val dir = File(mediaDir, LOG_FOLDER)
                if (dir.exists() || dir.mkdirs()) {
                    val out = File(dir, fileName)
                    out.writeBytes(bytes)
                    saved.add(out.absolutePath)
                }
            }
        } catch (_: Throwable) {
        }

        // 3. Android/data/<pkg>/files/ANGELIC_Logs/
        try {
            val extDir = context.getExternalFilesDir(null)
            if (extDir != null) {
                val dir = File(extDir, LOG_FOLDER)
                if (dir.exists() || dir.mkdirs()) {
                    val out = File(dir, fileName)
                    out.writeBytes(bytes)
                    saved.add(out.absolutePath)
                }
            }
        } catch (_: Throwable) {
        }

        // 4. Internal app files/ANGELIC_Logs/ (guaranteed writable fallback)
        try {
            val dir = File(context.filesDir, LOG_FOLDER)
            if (dir.exists() || dir.mkdirs()) {
                val out = File(dir, fileName)
                out.writeBytes(bytes)
                saved.add(out.absolutePath)
            }
        } catch (_: Throwable) {
        }

        return saved
    }

    private fun saveToPublicDownloads(context: Context, fileName: String, bytes: ByteArray): String? {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val resolver = context.contentResolver
                val relativePath = "${Environment.DIRECTORY_DOWNLOADS}/$LOG_FOLDER/"
                if (fileName == LATEST_CRASH_NAME) {
                    try {
                        resolver.delete(
                            MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                            "${MediaStore.Downloads.DISPLAY_NAME} = ? AND ${MediaStore.Downloads.RELATIVE_PATH} = ?",
                            arrayOf(fileName, relativePath)
                        )
                    } catch (_: Throwable) {
                    }
                }
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                    put(MediaStore.Downloads.MIME_TYPE, "text/plain")
                    put(MediaStore.Downloads.RELATIVE_PATH, relativePath)
                    put(MediaStore.Downloads.IS_PENDING, 1)
                }
                val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: return null
                resolver.openOutputStream(uri)?.use { it.write(bytes) }
                values.clear()
                values.put(MediaStore.Downloads.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                "Downloads/$LOG_FOLDER/$fileName"
            } else {
                @Suppress("DEPRECATION")
                val dl = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                val dir = File(dl, LOG_FOLDER)
                if (dir.exists() || dir.mkdirs()) {
                    val out = File(dir, fileName)
                    out.writeBytes(bytes)
                    out.absolutePath
                } else null
            }
        } catch (_: Throwable) {
            null
        }
    }

    private fun buildCrashReport(
        context: Context,
        crashType: String,
        stage: String,
        throwable: Throwable?,
        extraText: String?
    ): String {
        return buildString {
            appendHeader(context, crashType, stage)
            if (throwable != null) {
                appendLine("--- EXCEPTION ---")
                val sw = StringWriter()
                throwable.printStackTrace(PrintWriter(sw))
                appendLine(sw.toString())
            }
            if (!extraText.isNullOrBlank()) {
                appendLine(extraText)
            }
            appendLine("--- RUST CORE ---")
            appendLine("Available: ${AngelicBridge.isAvailable()}")
            appendLine("LastError: ${AngelicBridge.lastError ?: "none"}")
            appendLine()
            appendLine("--- STARTUP BREADCRUMBS ---")
            if (breadcrumbs.isEmpty()) {
                appendLine("(none recorded)")
            } else {
                breadcrumbs.forEach { appendLine(it) }
            }
        }
    }

    private fun StringBuilder.appendHeader(context: Context, type: String, stage: String) {
        val now = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS Z", Locale.US).format(Date())
        val proc = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) Application.getProcessName() else "?"
        } catch (_: Throwable) { "?" }
        val pkgInfo = try {
            context.packageManager.getPackageInfo(context.packageName, 0)
        } catch (_: Throwable) { null }
        val am = try {
            context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        } catch (_: Throwable) { null }
        val mi = ActivityManager.MemoryInfo()
        try { am?.getMemoryInfo(mi) } catch (_: Throwable) {}

        appendLine("=== ANGELIC CRASH & DIAGNOSTIC LOG ===")
        appendLine("Time: $now")
        appendLine("Type: $type")
        appendLine("Stage: $stage")
        appendLine("Package: ${context.packageName}")
        appendLine("Version: ${pkgInfo?.versionName ?: "?"}")
        appendLine("Process: $proc (PID ${Process.myPid()})")
        appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL} (${Build.BRAND} / ${Build.DEVICE})")
        appendLine("Android: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
        appendLine("ABIs: ${Build.SUPPORTED_ABIS.joinToString(", ")}")
        if (mi.totalMem > 0) {
            appendLine("RAM: ${mi.availMem / (1024 * 1024)} MB free / ${mi.totalMem / (1024 * 1024)} MB total")
        }
        appendLine()
    }

    @JvmStatic
    fun launchEmergencyScreen(
        context: Context,
        crashType: String,
        summary: String,
        reportText: String,
        savedPath: String?
    ) {
        try {
            val cacheDir = File(context.filesDir, LOG_FOLDER)
            if (!cacheDir.exists()) cacheDir.mkdirs()
            val emergencyFile = File(cacheDir, "emergency_view.txt")
            emergencyFile.writeText(reportText)

            val intent = Intent(context, AngelicEmergencyCrashActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION)
                putExtra("CRASH_TYPE", crashType)
                putExtra("SUMMARY", summary)
                putExtra("SAVED_PATH", savedPath ?: emergencyFile.absolutePath)
                putExtra("REPORT_FILE", emergencyFile.absolutePath)
            }
            context.startActivity(intent)
        } catch (_: Throwable) {
        }
    }

    private fun timestamp(): String = SimpleDateFormat("yyyy-MM-dd_HH-mm-ss", Locale.US).format(Date())
}
