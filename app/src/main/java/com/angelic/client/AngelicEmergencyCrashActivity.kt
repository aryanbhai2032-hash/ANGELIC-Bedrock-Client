package com.angelic.client

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.util.TypedValue
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.FileProvider
import java.io.File

/**
 * Zero-dependency emergency crash viewer (plain android.app.Activity + framework widgets).
 * Runs in `:crash` process with NO Jetpack Compose, NO AppCompat, and NO custom font
 * so it can always display and share crash logs even if UI frameworks fail to initialize.
 */
class AngelicEmergencyCrashActivity : Activity() {

    private var fullReport: String = ""
    private var reportFilePath: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val crashType = intent.getStringExtra("CRASH_TYPE") ?: "CRASH"
        val summary = intent.getStringExtra("SUMMARY") ?: "Unexpected startup error"
        val savedPath = intent.getStringExtra("SAVED_PATH") ?: "Downloads/ANGELIC_Logs/"
        reportFilePath = intent.getStringExtra("REPORT_FILE")

        fullReport = try {
            val f = reportFilePath?.let { File(it) }
            if (f != null && f.exists()) f.readText() else "$crashType\n$summary"
        } catch (e: Throwable) {
            "$crashType\n$summary\n(Could not read log file: ${e.message})"
        }

        val pad = dp(18f)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#070914"))
            setPadding(pad, dp(42f), pad, dp(24f))
        }

        val title = TextView(this).apply {
            text = "ANGELIC Crash Log"
            setTextColor(Color.parseColor("#C4B5FD"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 22f)
            typeface = Typeface.DEFAULT_BOLD
        }
        root.addView(title)

        val pathView = TextView(this).apply {
            text = "Saved to mobile storage:\n$savedPath\n\n$summary"
            setTextColor(Color.parseColor("#F8FAFF"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
            setPadding(0, dp(8f), 0, dp(12f))
        }
        root.addView(pathView)

        val logBoxBg = GradientDrawable().apply {
            cornerRadius = dp(12f).toFloat()
            setColor(Color.parseColor("#11162A"))
            setStroke(dp(1f), Color.parseColor("#44C9D3EB"))
        }
        val scroll = ScrollView(this).apply {
            background = logBoxBg
            setPadding(dp(12f), dp(12f), dp(12f), dp(12f))
        }
        val logText = TextView(this).apply {
            text = if (fullReport.length > 40_000) fullReport.take(40_000) + "\n...[truncated]..." else fullReport
            setTextColor(Color.parseColor("#DCE3F9"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f)
            typeface = Typeface.MONOSPACE
            setTextIsSelectable(true)
        }
        scroll.addView(logText)
        root.addView(scroll, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))

        val buttons = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.END
            setPadding(0, dp(14f), 0, 0)
        }

        buttons.addView(makeBtn("Copy", "#1E2540") {
            val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            cm.setPrimaryClip(ClipData.newPlainText("ANGELIC Crash Log", fullReport))
            Toast.makeText(this, "Log copied to clipboard", Toast.LENGTH_SHORT).show()
        }, LinearLayout.LayoutParams(0, dp(44f), 1f).apply { marginEnd = dp(8f) })

        buttons.addView(makeBtn("Share", "#7C5CFF") {
            shareLog()
        }, LinearLayout.LayoutParams(0, dp(44f), 1f).apply { marginEnd = dp(8f) })

        buttons.addView(makeBtn("Classic UI", "#334155") {
            try {
                startActivity(Intent(this, org.levimc.launcher.ui.activities.MainActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                })
                finish()
            } catch (e: Throwable) {
                Toast.makeText(this, "Failed: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }, LinearLayout.LayoutParams(0, dp(44f), 1f))

        root.addView(buttons)
        setContentView(root)
    }

    private fun makeBtn(label: String, colorHex: String, onClick: () -> Unit): Button {
        return Button(this).apply {
            text = label
            isAllCaps = false
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
            background = GradientDrawable().apply {
                cornerRadius = dp(10f).toFloat()
                setColor(Color.parseColor(colorHex))
            }
            setOnClickListener { onClick() }
        }
    }

    private fun shareLog() {
        try {
            val path = reportFilePath
            if (path != null && File(path).exists()) {
                val shareDir = File(cacheDir, "crash_logs_share").apply { mkdirs() }
                val copy = File(shareDir, "ANGELIC_crash_log.txt")
                File(path).copyTo(copy, overwrite = true)
                val uri = FileProvider.getUriForFile(this, "$packageName.fileprovider", copy)
                startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    putExtra(Intent.EXTRA_TEXT, fullReport.take(8_000))
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }, "Share ANGELIC Crash Log"))
                return
            }
            startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, fullReport.take(16_000))
            }, "Share ANGELIC Crash Log"))
        } catch (e: Throwable) {
            Toast.makeText(this, "Share failed: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun dp(v: Float): Int =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, resources.displayMetrics).toInt()
}
