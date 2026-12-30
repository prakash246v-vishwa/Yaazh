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
import android.graphics.RectF
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import kotlin.math.abs
import androidx.core.app.NotificationCompat
import org.fossify.calendar.R
import org.fossify.calendar.tamil.data.CityRepository
import org.fossify.calendar.tamil.data.TamilPackRepository
import org.fossify.calendar.tamil.ui.YaazhLabels
import org.fossify.calendar.tamil.ui.YaazhLiveTimeAdvisor
import org.joda.time.LocalDate

/**
 * Floating screen overlay service managing:
 * 1) Tight top-hanging physics Lucky Charms (leaves rest of screen clickable + Touch-Through toggle)
 * 2) Bottom Screen Buddy stage for scheduled/calendar/habit reminders over other apps
 */
@Suppress("TooManyFunctions")
class BuddyOverlayService : Service() {
    private var wm: WindowManager? = null
    private var charmsView: PhysicsCharmsCanvasView? = null
    private var charmsParams: WindowManager.LayoutParams? = null
    private val touchHandles = mutableListOf<Pair<View, WindowManager.LayoutParams>>()
    private var lastHitRects: List<RectF> = emptyList()
    private var buddyStageView: ScreenBuddyStageView? = null
    private var previewBarView: android.view.View? = null
    private var tempCharmsPreview = false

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
        when (intent?.action) {
            ACTION_HIDE_ALL -> {
                BuddyStorage.setOverlayCharmsEnabled(this, false)
                tempCharmsPreview = false
                removePreviewBar()
                removeCharmsOverlay()
                removeBuddyOverlay()
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_PREVIEW_CHARMS_ONLY -> {
                tempCharmsPreview = !BuddyStorage.isOverlayCharmsEnabled(this)
                removeBuddyOverlay()
                startForegroundSafe()
                addOrUpdateCharmsOverlay(forceShow = true)
                showPreviewBar(isBuddyMode = false)
            }
            ACTION_PREVIEW_BUDDY_ONLY -> {
                tempCharmsPreview = false
                if (!BuddyStorage.isOverlayCharmsEnabled(this)) removeCharmsOverlay()
                startForegroundSafe()
                val b = BuddyStorage.activeBuddy(this)
                showFloatingBuddy(
                    reminderId = null,
                    title = YaazhLabels.pickCompact(this, b.nameTa, b.nameEn),
                    message = YaazhLabels.pickCompact(this, b.defaultGreetTa, b.defaultGreetEn),
                    stayOnTap = true
                )
                showPreviewBar(isBuddyMode = true)
            }
            ACTION_END_PREVIEW -> {
                removePreviewBar()
                if (tempCharmsPreview) {
                    tempCharmsPreview = false
                    removeCharmsOverlay()
                }
                removeBuddyOverlay()
                if (!BuddyStorage.isOverlayCharmsEnabled(this)) {
                    stopSelf()
                    return START_NOT_STICKY
                }
            }
            ACTION_TOGGLE_TOUCH -> {
                val next = !BuddyStorage.isCharmsTouchThrough(this)
                BuddyStorage.setCharmsTouchThrough(this, next)
                startForegroundSafe()
                syncCharmsOverlay()
            }
            ACTION_SHOW_REMINDER -> {
                startForegroundSafe()
                syncCharmsOverlay()
                val remId = intent.getStringExtra(EXTRA_REM_ID)
                val title = intent.getStringExtra(EXTRA_REM_TITLE).orEmpty()
                val msg = intent.getStringExtra(EXTRA_REM_MSG).orEmpty()
                showFloatingBuddy(remId, title, msg)
            }
            else -> {
                startForegroundSafe()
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
                YaazhLabels.pickSettings(this, "யாழ் தொங்கும் சார்ம்ஸ்", "YAAZH Floating Charms"),
                NotificationManager.IMPORTANCE_MIN
            ).apply { setShowBadge(false) }
        )
        val openPi = PendingIntent.getActivity(
            this, 41, Intent(this, PocketBuddyActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val touchPi = PendingIntent.getService(
            this, 43, Intent(this, BuddyOverlayService::class.java).apply { action = ACTION_TOGGLE_TOUCH },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val hidePi = PendingIntent.getService(
            this, 42, Intent(this, BuddyOverlayService::class.java).apply { action = ACTION_HIDE_ALL },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val touchThrough = BuddyStorage.isCharmsTouchThrough(this)
        val touchLabel = if (touchThrough) {
            YaazhLabels.pickCompact(this, "சார்ம்ஸ் தொடுதல் ON", "Enable Charm Touch")
        } else {
            YaazhLabels.pickCompact(this, "பின் திரை தொடுதல்", "Touch-Through Mode")
        }
        val notif = NotificationCompat.Builder(this, CHANNEL_OVERLAY)
            .setSmallIcon(R.drawable.ic_yaazh_charm_studio)
            .setContentTitle(YaazhLabels.pickSettings(this, "யாழ் ஆரா (Aura)", "Aura Active"))
            .setContentText(
                if (touchThrough) {
                    YaazhLabels.pickCompact(this, "Touch-Through இயக்கம் — பின் திரை தொடலாம்", "Pass-through active")
                } else {
                    YaazhLabels.pickCompact(this, "சார்ம்ஸ் திரையில் தொங்குகின்றன", "Touch & customize anytime")
                }
            )
            .setContentIntent(openPi)
            .setOngoing(true)
            .addAction(0, touchLabel, touchPi)
            .addAction(0, YaazhLabels.pickCompact(this, "மறை", "Hide"), hidePi)
            .build()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(NOTIF_ID, notif, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIF_ID, notif)
        }
    }

    private fun syncCharmsOverlay() {
        if (!BuddyStorage.isOverlayCharmsEnabled(this) && !tempCharmsPreview) {
            removeCharmsOverlay()
            return
        }
        addOrUpdateCharmsOverlay(forceShow = false)
    }

    private fun addOrUpdateCharmsOverlay(forceShow: Boolean) {
        if (!forceShow && !BuddyStorage.isOverlayCharmsEnabled(this) && !tempCharmsPreview) return
        val windowMgr = wm ?: return
        val rahuActive = checkRahuCaution()
        val existing = charmsView
        if (existing != null && charmsParams != null) {
            existing.isRahuCaution = rahuActive
            existing.reloadFromStorage()
            updateCharmsWindowLayout(existing, charmsParams!!, windowMgr)
            return
        }
        val view = PhysicsCharmsCanvasView(this).apply {
            isOverlayMode = true
            isRahuCaution = rahuActive
            onCharmsReordered = { ids -> BuddyStorage.setActiveCharmIds(this@BuddyOverlayService, ids) }
            onHitRectsUpdated = { rects ->
                lastHitRects = rects
                syncTouchHandles(windowMgr, rects)
            }
        }
        view.reloadFromStorage()
        val params = buildCompactCharmsParams(view)
        runCatching {
            windowMgr.addView(view, params)
            charmsView = view
            charmsParams = params
            syncTouchHandles(windowMgr, lastHitRects)
        }
    }

    private fun buildCompactCharmsParams(view: PhysicsCharmsCanvasView): WindowManager.LayoutParams {
        val screenW = resources.displayMetrics.widthPixels
        val (boxW, boxH) = view.desiredOverlayBoxPx()
        val w = boxW.coerceAtMost(screenW)
        val norm = ((BuddyStorage.charmsXNorm(this) - 0.04f) / 0.92f).coerceIn(0f, 1f)
        val xPos = ((screenW - w).coerceAtLeast(0) * norm).toInt()
        return WindowManager.LayoutParams(
            w, boxH,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            visualPassThroughFlags(),
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = xPos
            y = 0
        }
    }

    private fun updateCharmsWindowLayout(
        view: PhysicsCharmsCanvasView,
        params: WindowManager.LayoutParams,
        windowMgr: WindowManager,
    ) {
        val screenW = resources.displayMetrics.widthPixels
        val (boxW, boxH) = view.desiredOverlayBoxPx()
        params.width = boxW.coerceAtMost(screenW)
        params.height = boxH
        val maxX = (screenW - params.width).coerceAtLeast(0)
        val norm = ((BuddyStorage.charmsXNorm(this) - 0.04f) / 0.92f).coerceIn(0f, 1f)
        params.x = (maxX * norm).toInt()
        params.flags = visualPassThroughFlags()
        runCatching { windowMgr.updateViewLayout(view, params) }
        syncTouchHandles(windowMgr, lastHitRects)
    }

    private fun visualPassThroughFlags(): Int {
        return WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
    }

    private fun syncTouchHandles(windowMgr: WindowManager, rects: List<RectF>) {
        val visibleCharms = BuddyStorage.isOverlayCharmsEnabled(this) || tempCharmsPreview
        if (!visibleCharms || BuddyStorage.isCharmsTouchThrough(this)) {
            removeTouchHandles()
            return
        }
        val baseParams = charmsParams ?: return
        if (touchHandles.size != rects.size) {
            removeTouchHandles()
            rects.forEachIndexed { idx, r -> addSingleTouchHandle(windowMgr, baseParams, idx, r) }
            return
        }
        rects.forEachIndexed { idx, r ->
            val (handleView, hp) = touchHandles[idx]
            val targetSize = r.width().toInt().coerceIn(64, 176)
            val targetX = baseParams.x + r.centerX().toInt() - targetSize / 2
            val targetY = baseParams.y + r.centerY().toInt() - targetSize / 2
            if (abs(hp.x - targetX) > 3 || abs(hp.y - targetY) > 3 || abs(hp.width - targetSize) > 4) {
                hp.width = targetSize
                hp.height = targetSize
                hp.x = targetX
                hp.y = targetY
                runCatching { windowMgr.updateViewLayout(handleView, hp) }
            }
        }
    }

    private fun addSingleTouchHandle(
        windowMgr: WindowManager,
        baseParams: WindowManager.LayoutParams,
        index: Int,
        rect: RectF,
    ) {
        val size = rect.width().toInt().coerceIn(64, 176)
        val hp = WindowManager.LayoutParams(
            size, size,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = baseParams.x + rect.centerX().toInt() - size / 2
            y = baseParams.y + rect.centerY().toInt() - size / 2
        }
        val handle = CharmMicroTouchView(index, windowMgr)
        runCatching {
            windowMgr.addView(handle, hp)
            touchHandles.add(handle to hp)
        }
    }

    private inner class CharmMicroTouchView(
        private val index: Int,
        private val windowMgr: WindowManager,
    ) : View(this@BuddyOverlayService) {
        private var downRawX = 0f
        private var lastRawX = 0f
        private var moved = false

        override fun onTouchEvent(event: MotionEvent): Boolean {
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downRawX = event.rawX
                    lastRawX = event.rawX
                    moved = false
                    return true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = event.rawX - lastRawX
                    if (abs(event.rawX - downRawX) > 12f) moved = true
                    if (moved) handleHorizontalClusterMove(dx, windowMgr, index)
                    lastRawX = event.rawX
                    return true
                }
                MotionEvent.ACTION_UP -> {
                    if (!moved) performClick()
                    return true
                }
            }
            return super.onTouchEvent(event)
        }

        override fun performClick(): Boolean {
            super.performClick()
            charmsView?.triggerNodeTap(index)
            return true
        }
    }

    private fun handleHorizontalClusterMove(dx: Float, windowMgr: WindowManager, index: Int) {
        val p = charmsParams ?: return
        val v = charmsView ?: return
        if (!BuddyStorage.isCharmsLocked(this)) {
            val screenW = resources.displayMetrics.widthPixels
            val maxX = (screenW - p.width).coerceAtLeast(0)
            p.x = (p.x + dx.toInt()).coerceIn(0, maxX)
            val norm = if (maxX > 0) p.x.toFloat() / maxX else 0.5f
            BuddyStorage.setCharmsXNorm(this, 0.04f + norm * 0.92f)
            runCatching { windowMgr.updateViewLayout(v, p) }
            syncTouchHandles(windowMgr, lastHitRects)
        }
        v.nudgeNodeDrag(index, dx)
    }

    private fun removeTouchHandles() {
        touchHandles.forEach { (view, _) -> runCatching { wm?.removeView(view) } }
        touchHandles.clear()
    }

    private fun showFloatingBuddy(
        reminderId: String?,
        title: String,
        message: String,
        stayOnTap: Boolean = false,
    ) {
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
                val keepingService = previewBarView != null ||
                    BuddyStorage.isOverlayCharmsEnabled(this@BuddyOverlayService)
                if (!keepingService) stopSelf()
            }
        }
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            (278 * density).toInt(),
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
            y = if (stayOnTap) (72 * density).toInt() else (28 * density).toInt()
        }
        runCatching {
            windowMgr.addView(stage, params)
            buddyStageView = stage
            stage.presentReminder(reminderId, title, message, showSnooze = reminderId != null)
        }
    }

    private fun showPreviewBar(isBuddyMode: Boolean) {
        val windowMgr = wm ?: return
        removePreviewBar()
        val (bar, lp) = AuraHomePreviewPillHelper.createPreviewBar(
            ctx = this,
            isBuddyMode = isBuddyMode,
            onBackToAura = {
                removePreviewBar()
                if (tempCharmsPreview) {
                    tempCharmsPreview = false
                    removeCharmsOverlay()
                }
                removeBuddyOverlay()
                AuraHomePreviewPillHelper.returnToAuraStudio(this, if (isBuddyMode) 1 else 0)
                if (!BuddyStorage.isOverlayCharmsEnabled(this)) stopSelf()
            },
            onSecondaryAction = {
                if (isBuddyMode) {
                    val b = BuddyStorage.activeBuddy(this)
                    showFloatingBuddy(
                        reminderId = null,
                        title = YaazhLabels.pickCompact(this, b.nameTa, b.nameEn),
                        message = YaazhLabels.pickCompact(this, b.defaultGreetTa, b.defaultGreetEn),
                        stayOnTap = true
                    )
                } else {
                    tempCharmsPreview = false
                    BuddyStorage.setOverlayCharmsEnabled(this, true)
                    removePreviewBar()
                    AuraHomePreviewPillHelper.returnToAuraStudio(this, 0)
                }
            }
        )
        runCatching {
            windowMgr.addView(bar, lp)
            previewBarView = bar
        }
    }

    private fun removePreviewBar() {
        previewBarView?.let { v ->
            runCatching { wm?.removeView(v) }
            previewBarView = null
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
        removeTouchHandles()
        charmsView?.let { v ->
            runCatching { wm?.removeView(v) }
            charmsView = null
            charmsParams = null
        }
    }

    private fun removeBuddyOverlay() {
        buddyStageView?.let { v ->
            runCatching { wm?.removeView(v) }
            buddyStageView = null
        }
    }

    override fun onDestroy() {
        removePreviewBar()
        removeCharmsOverlay()
        removeBuddyOverlay()
        super.onDestroy()
    }

    companion object {
        const val ACTION_SYNC = "org.fossify.calendar.buddy.ACTION_SYNC_OVERLAY"
        const val ACTION_SHOW_REMINDER = "org.fossify.calendar.buddy.ACTION_SHOW_REMINDER"
        const val ACTION_HIDE_ALL = "org.fossify.calendar.buddy.ACTION_HIDE_ALL"
        const val ACTION_TOGGLE_TOUCH = "org.fossify.calendar.buddy.ACTION_TOGGLE_TOUCH"
        const val ACTION_PREVIEW_CHARMS_ONLY = "org.fossify.calendar.buddy.ACTION_PREVIEW_CHARMS_ONLY"
        const val ACTION_PREVIEW_BUDDY_ONLY = "org.fossify.calendar.buddy.ACTION_PREVIEW_BUDDY_ONLY"
        const val ACTION_END_PREVIEW = "org.fossify.calendar.buddy.ACTION_END_PREVIEW"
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

        internal fun startRealHomePreview(ctx: Context, target: BuddyHomeScreenPreviewDialog.PreviewTarget) {
            if (!Settings.canDrawOverlays(ctx)) return
            val act = if (target == BuddyHomeScreenPreviewDialog.PreviewTarget.BUDDY_ONLY) {
                ACTION_PREVIEW_BUDDY_ONLY
            } else {
                ACTION_PREVIEW_CHARMS_ONLY
            }
            ctx.startForegroundService(Intent(ctx, BuddyOverlayService::class.java).apply { action = act })
            AuraHomePreviewPillHelper.launchRealPhoneHomeScreen(ctx)
        }

        fun endPreviewIfRunning(ctx: Context) {
            ctx.startService(Intent(ctx, BuddyOverlayService::class.java).apply { action = ACTION_END_PREVIEW })
        }

        fun hideAll(ctx: Context) {
            BuddyStorage.setOverlayCharmsEnabled(ctx, false)
            ctx.stopService(Intent(ctx, BuddyOverlayService::class.java))
        }
    }
}
