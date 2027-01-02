package org.fossify.calendar.tamil.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import org.fossify.commons.extensions.toast
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Non-destructive uncaught crash & handled-error logger stored locally in SharedPreferences
 * so physical-device issues (such as OEM-specific crashes) can be inspected and copied in 1 tap.
 */
internal object YaazhCrashLogger {
    private const val PREFS = "yaazh_diag_logs"
    private const val KEY_LAST_LOG = "last_crash_log"
    private const val KEY_HISTORY = "diag_history"
    private const val KEY_LOG_VER = "diag_app_version_code"
    private const val MAX_LEN = 3200
    private const val MAX_HISTORY_LEN = 6000

    @Volatile
    private var installed = false

    fun install(ctx: Context) {
        if (installed) return
        installed = true
        val appCtx = ctx.applicationContext
        val p = appCtx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (p.getInt(KEY_LOG_VER, 0) < org.fossify.calendar.BuildConfig.VERSION_CODE) {
            p.edit().clear().putInt(KEY_LOG_VER, org.fossify.calendar.BuildConfig.VERSION_CODE).apply()
        }
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            runCatching { record(appCtx, "UNCAUGHT[${thread.name}]", throwable) }
            previous?.uncaughtException(thread, throwable)
        }
    }

    fun record(ctx: Context, tag: String, err: Throwable) {
        val sw = StringWriter()
        err.printStackTrace(PrintWriter(sw))
        val stamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
        val entry = "[v${org.fossify.calendar.BuildConfig.VERSION_NAME} $stamp] $tag\n${sw.toString().take(MAX_LEN)}"
        val p = ctx.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val prev = p.getString(KEY_HISTORY, "").orEmpty()
        val combined = (entry + "\n---\n" + prev).take(MAX_HISTORY_LEN)
        p.edit().putString(KEY_LAST_LOG, entry).putString(KEY_HISTORY, combined).apply()
    }

    fun readLogs(ctx: Context): String {
        val p = ctx.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return p.getString(KEY_HISTORY, "").orEmpty()
    }

    fun clearLogs(ctx: Context) {
        ctx.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().clear().apply()
    }

    fun showDialog(ctx: Context) {
        val logs = readLogs(ctx).ifBlank {
            YaazhLabels.pickCompact(ctx, "இதுவரை பிழை எதுவும் பதிவாகவில்லை ✓", "No crashes recorded yet ✓")
        }
        val dlg = YaazhDialogHelper.builder(ctx)
            .setTitle(YaazhLabels.pickUi(ctx, "பிழைப் பதிவு", "Crash Log", "Diagnostic & Crash Log"))
            .setMessage(logs)
            .setPositiveButton(YaazhLabels.pickUi(ctx, "நகலெடு", "Copy Log", "Copy Log")) { _, _ ->
                val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                cm?.setPrimaryClip(ClipData.newPlainText("yaazh_crash_log", logs))
                ctx.toast(YaazhLabels.pickCompact(ctx, "நகலெடுக்கப்பட்டது", "Copied to clipboard"))
            }
            .setNeutralButton(YaazhLabels.pickUi(ctx, "அழி", "Clear", "Clear")) { _, _ ->
                clearLogs(ctx)
            }
            .setNegativeButton(android.R.string.ok, null)
            .create()
        YaazhDialogHelper.showStyled(dlg, ctx)
    }
}
