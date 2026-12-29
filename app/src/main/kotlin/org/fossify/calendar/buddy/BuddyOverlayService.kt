@file:Suppress("MagicNumber")

package org.fossify.calendar.buddy

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.WindowManager
import androidx.core.app.NotificationCompat
import org.fossify.calendar.R
import org.fossify.calendar.tamil.data.CityRepository
import org.fossify.calendar.tamil.data.TamilPackRepository
import org.fossify.calendar.tamil.ui.YaazhLabels
import org.fossify.calendar.tamil.ui.YaazhLiveTimeAdvisor
import org.joda.time.LocalDate

/**
 * Floating screen overlay service showing:
 * 1) Top-hanging physics Lucky Charms (interactive, draggable, flickable, gyro-responsive)
 * 2) Bottom-entering Screen Buddy stage for scheduled/manual reminders over other apps
 */
@Suppress("TooManyFunctions")
class BuddyOverlayService : Service() {
    private var wm: WindowManager? = null
    private var charmsView: PhysicsCharmsCanvasView? = null
    private var buddyStageView: ScreenBuddyStageView? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        wm = getSystemService(Context.WINDOW_SERVICE) as? WindowManager
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!Settings.canDrawOverlays(this)) {
            BuddyStorage.setOverlayCharmsEnabled(this, false)
            stopSelf()
            return START_NOT_STICKY
        }
        startForegroundSafe()
        when (intent?.action) {
            ACTION_HIDE_ALL -> {
                removeCharmsOverlay()
                removeBuddyOverlay()
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_SHOW_REMINDER -> {
                syncCharmsOverlay()
                val remId = intent.getStringExtra(EXTRA_REM_ID)
                val title = intent.getStringExtra(EXTRA_REM_TITLE).orEmpty()
                val msg = intent.getStringExtra(EXTRA_REM_MSG).orEmpty()
                showFloatingBuddy(remId, title, msg)
            }
            else -> {
                syncCharmsOverlay()
            }
        }
        return START_STICKY
    }

    private fun startForegroundSafe() {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        nm?.createNotificationChannel(
            NotificationChannel(
                CHANNEL_OVERLAY,
                YaazhLabels.pickCompact(this, "யாழ் தொங்கும் சார்ம்ஸ்", "YAAZH Floating Charms"),
                NotificationManager.IMPORTANCE_MIN
            ).apply { setShowBadge(false) }
        )
        val openPi = PendingIntent.getActivity(
            this, 41, Intent(this, PocketBuddyActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val hidePi = PendingIntent.getService(
            this, 42, Intent(this, BuddyOverlayService::class.java).apply { action = ACTION_HIDE_ALL },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notif = NotificationCompat.Builder(this, CHANNEL_OVERLAY)
            .setSmallIcon(R.drawable.ic_yaazh_charm_studio)
            .setContentTitle(YaazhLabels.pickCompact(this, "யாழ் பாக்கெட் பட்டி", "YAAZH Charms Active"))
            .setContentText(
                YaazhLabels.pickCompact(this, "திரையில் சார்ம்ஸ் இயங்குகின்றன", "Touch & customize anytime")
            )
            .setContentIntent(openPi)
            .setOngoing(true)
            .addAction(0, YaazhLabels.pickCompact(this, "மறை", "Hide"), hidePi)
            .build()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(NOTIF_ID, notif, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIF_ID, notif)
        }
    }

    private fun syncCharmsOverlay() {
        if (!BuddyStorage.isOverlayCharmsEnabled(this)) {
            removeCharmsOverlay()
            return
        }
        val windowMgr = wm ?: return
        val density = resources.displayMetrics.density
        val rahuActive = checkRahuCaution()
        val existing = charmsView
        if (existing != null) {
            existing.isRahuCaution = rahuActive
            existing.reloadFromStorage()
            return
        }
        val view = PhysicsCharmsCanvasView(this).apply {
            isOverlayMode = true
            isRahuCaution = rahuActive
            onClusterDragged = { norm -> BuddyStorage.setCharmsXNorm(this@BuddyOverlayService, norm) }
            onCharmsReordered = { ids -> BuddyStorage.setActiveCharmIds(this@BuddyOverlayService, ids) }
        }
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            (190 * density).toInt(),
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            y = 0
        }
        runCatching {
            windowMgr.addView(view, params)
            charmsView = view
        }
    }

    private fun showFloatingBuddy(reminderId: String?, title: String, message: String) {
        val windowMgr = wm ?: return
        removeBuddyOverlay()
        val density = resources.displayMetrics.density
        val stage = ScreenBuddyStageView(this).apply {
            onReminderComplete = { id ->
                if (!id.isNullOrBlank()) {
                    val updated = BuddyStorage.allReminders(this@BuddyOverlayService).map {
                        if (it.id == id) it.copy(completedCount = it.completedCount + 1) else it
                    }
                    BuddyStorage.saveReminders(this@BuddyOverlayService, updated)
                    BuddyStorage.recordHabitCompletion(this@BuddyOverlayService, LocalDate.now().toString("yyyyMMdd"))
                }
            }
            onReminderSnooze = { id ->
                BuddyReminderScheduler.scheduleSnooze(this@BuddyOverlayService, id, title, message)
            }
            onStageDismissed = {
                removeBuddyOverlay()
                if (!BuddyStorage.isOverlayCharmsEnabled(this@BuddyOverlayService)) stopSelf()
            }
        }
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            (250 * density).toInt(),
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
            y = (28 * density).toInt()
        }
        runCatching {
            windowMgr.addView(stage, params)
            buddyStageView = stage
            stage.presentReminder(reminderId, title, message, showSnooze = reminderId != null)
        }
    }

    private fun checkRahuCaution(): Boolean {
        if (!BuddyStorage.isRahuAlertEnabled(this)) return false
        return runCatching {
            val info = TamilPackRepository(this).getDayInfo(LocalDate.now(), CityRepository.getSelectedCity(this))
            val advice = YaazhLiveTimeAdvisor.evaluate(this, info.panchangam)
            advice.kind == YaazhLiveTimeAdvisor.StatusKind.CAUTION
        }.getOrDefault(false)
    }

    private fun removeCharmsOverlay() {
        charmsView?.let { v ->
            runCatching { wm?.removeView(v) }
            charmsView = null
        }
    }

    private fun removeBuddyOverlay() {
        buddyStageView?.let { v ->
            runCatching { wm?.removeView(v) }
            buddyStageView = null
        }
    }

    override fun onDestroy() {
        removeCharmsOverlay()
        removeBuddyOverlay()
        super.onDestroy()
    }

    companion object {
        const val ACTION_SYNC = "org.fossify.calendar.buddy.ACTION_SYNC_OVERLAY"
        const val ACTION_SHOW_REMINDER = "org.fossify.calendar.buddy.ACTION_SHOW_REMINDER"
        const val ACTION_HIDE_ALL = "org.fossify.calendar.buddy.ACTION_HIDE_ALL"
        private const val EXTRA_REM_ID = "rem_id"
        private const val EXTRA_REM_TITLE = "rem_title"
        private const val EXTRA_REM_MSG = "rem_msg"
        private const val CHANNEL_OVERLAY = "yaazh_buddy_overlay"
        private const val NOTIF_ID = 42019

        fun sync(ctx: Context) {
            if (!BuddyStorage.isOverlayCharmsEnabled(ctx) || !Settings.canDrawOverlays(ctx)) {
                ctx.stopService(Intent(ctx, BuddyOverlayService::class.java))
                return
            }
            val i = Intent(ctx, BuddyOverlayService::class.java).apply { action = ACTION_SYNC }
            ctx.startForegroundService(i)
        }

        fun showReminder(ctx: Context, reminderId: String?, title: String, message: String) {
            if (!Settings.canDrawOverlays(ctx)) return
            val i = Intent(ctx, BuddyOverlayService::class.java).apply {
                action = ACTION_SHOW_REMINDER
                putExtra(EXTRA_REM_ID, reminderId)
                putExtra(EXTRA_REM_TITLE, title)
                putExtra(EXTRA_REM_MSG, message)
            }
            ctx.startForegroundService(i)
        }

        fun hideAll(ctx: Context) {
            BuddyStorage.setOverlayCharmsEnabled(ctx, false)
            ctx.stopService(Intent(ctx, BuddyOverlayService::class.java))
        }
    }
}
