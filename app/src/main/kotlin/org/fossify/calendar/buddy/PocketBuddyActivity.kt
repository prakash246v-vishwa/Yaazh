@file:Suppress("MagicNumber", "TooManyFunctions")

package org.fossify.calendar.buddy

import android.content.Intent
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import org.fossify.calendar.activities.SimpleActivity
import org.fossify.calendar.tamil.data.CityRepository
import org.fossify.calendar.tamil.data.TamilPackRepository
import org.fossify.calendar.tamil.ui.YaazhLabels
import org.fossify.calendar.tamil.ui.YaazhLiveTimeAdvisor
import org.fossify.calendar.tamil.ui.YaazhThemeHelper
import org.fossify.commons.extensions.toast
import org.fossify.commons.helpers.ensureBackgroundThread
import org.joda.time.LocalDate

/**
 * Clean 4-Tab Pocket Buddy & Lucky Charms Studio Activity:
 * 0: Charms (Interactive hanging physics charms + Layout Modes + Hang on Screen + Inline Collection)
 * 1: Buddy (3D Animated Screen Buddy Preview, Speed, Outfits & Colors + Smart Habit Reminders)
 * 2: Unwind (Calm breathing with your active charm)
 * 3: Settings (Studio Language, Charms & Buddy Sliders, Transparency, Touch-Through & Panchangam Sync)
 */
class PocketBuddyActivity : SimpleActivity() {
    private var activeTab = 0
    private var selectedCollectionTheme = CharmTheme.ALL
    private var selectedCharmId: String? = null
    private var pendingImageCallback: ((String) -> Unit)? = null
    private var lastPickedPath: String? = null
    private var pendingEnableOverlayAfterGrant = false

    private lateinit var rootLayout: LinearLayout
    private lateinit var topBarTitleView: TextView
    private lateinit var tabContainer: FrameLayout
    private lateinit var bottomNavRow: LinearLayout
    private var charmsCanvas: PhysicsCharmsCanvasView? = null
    private var charmsScroll: ScrollView? = null
    private var collectionAnchor: View? = null

    private val pickImageLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        val cb = pendingImageCallback ?: return@registerForActivityResult
        pendingImageCallback = null
        if (uri == null) return@registerForActivityResult
        ensureBackgroundThread {
            val mime = contentResolver.getType(uri).orEmpty().lowercase()
            val saved = if (mime.startsWith("video/") || mime.contains("gif")) {
                BuddyVideoFrameExtractor.extractMediaToFramesDir(
                    this, uri, "vid_${System.currentTimeMillis()}"
                )?.let { "VID::$it" }
            } else {
                BuddyArtworkEngine.importUserUri(this, uri, "user_buddy_charm")
            }
            runOnUiThread {
                if (saved != null && !isFinishing && !isDestroyed) {
                    lastPickedPath = saved
                    cb(saved)
                }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        useDynamicTheme = false
        super.onCreate(savedInstanceState)
        val palette = YaazhThemeHelper.getPalette(this)
        val d = resources.displayMetrics.density

        rootLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(palette.backgroundColor)
        }
        rootLayout.addView(buildTopBar(palette, d))
        tabContainer = FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
            )
        }
        rootLayout.addView(tabContainer)
        bottomNavRow = buildBottomNav(palette, d)
        rootLayout.addView(bottomNavRow)

        setContentView(rootLayout)
        supportActionBar?.hide()
        setupEdgeToEdge(
            padTopSystem = listOf(rootLayout.getChildAt(0)),
            padBottomImeAndSystem = listOf(bottomNavRow)
        )
        activeTab = intent.getIntExtra(EXTRA_OPEN_TAB, activeTab).coerceIn(0, 3)
        renderActiveTab()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.hasExtra(EXTRA_OPEN_TAB)) {
            activeTab = intent.getIntExtra(EXTRA_OPEN_TAB, activeTab).coerceIn(0, 3)
            renderActiveTab()
        }
    }

    override fun onResume() {
        super.onResume()
        BuddyOverlayService.endPreviewIfRunning(this)
        if (pendingEnableOverlayAfterGrant && Settings.canDrawOverlays(this)) {
            pendingEnableOverlayAfterGrant = false
            activateOverlayCharmsConfirmed()
        }
    }

    private fun buildTopBar(palette: YaazhThemeHelper.HeritagePalette, d: Float): LinearLayout {
        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(palette.chromeBarColor)
            setPadding((10 * d).toInt(), (8 * d).toInt(), (10 * d).toInt(), (8 * d).toInt())
        }
        bar.addView(ImageButton(this).apply {
            setImageResource(org.fossify.commons.R.drawable.ic_chevron_left_vector)
            setColorFilter(YaazhThemeHelper.HERO_GOLD_TEXT)
            background = null
            val s = (40 * d).toInt()
            layoutParams = LinearLayout.LayoutParams(s, s)
            setOnClickListener { finish() }
        })
        topBarTitleView = TextView(this).apply {
            text = YaazhLabels.pickSettings(this@PocketBuddyActivity, "ஆரா • Aura", "Aura")
            textSize = 16.5f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(YaazhThemeHelper.HERO_GOLD_TEXT)
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        bar.addView(topBarTitleView)
        bar.addView(View(this).apply {
            layoutParams = LinearLayout.LayoutParams((40 * d).toInt(), (40 * d).toInt())
        })
        return bar
    }

    private fun buildBottomNav(palette: YaazhThemeHelper.HeritagePalette, d: Float): LinearLayout {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setBackgroundColor(palette.chromeBarColor)
            setPadding((6 * d).toInt(), (6 * d).toInt(), (6 * d).toInt(), (8 * d).toInt())
        }
        val tabs = listOf(
            "சார்ம்ஸ்" to "Charms",
            "பட்டி" to "Buddy",
            "அமைதி" to "Unwind",
            "அமைப்பு" to "Settings"
        )
        tabs.forEachIndexed { idx, (ta, en) ->
            row.addView(TextView(this).apply {
                text = YaazhLabels.pickSettings(this@PocketBuddyActivity, ta, en)
                textSize = 12f
                gravity = Gravity.CENTER
                maxLines = 1
                setPadding((4 * d).toInt(), (10 * d).toInt(), (4 * d).toInt(), (10 * d).toInt())
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                setOnClickListener {
                    activeTab = idx
                    refreshBottomNavStyles(palette, d)
                    renderActiveTab()
                }
            })
        }
        return row
    }

    private fun refreshChromeLabels() {
        val tabPairs = listOf(
            "சார்ம்ஸ்" to "Charms",
            "பட்டி" to "Buddy",
            "அமைதி" to "Unwind",
            "அமைப்பு" to "Settings"
        )
        topBarTitleView.text = YaazhLabels.pickSettings(this, "ஆரா • Aura", "Aura")
        for (i in 0 until bottomNavRow.childCount.coerceAtMost(tabPairs.size)) {
            val tv = bottomNavRow.getChildAt(i) as? TextView ?: continue
            val (ta, en) = tabPairs[i]
            tv.text = YaazhLabels.pickSettings(this, ta, en)
        }
    }

    private fun refreshBottomNavStyles(palette: YaazhThemeHelper.HeritagePalette, d: Float) {
        for (i in 0 until bottomNavRow.childCount) {
            val tv = bottomNavRow.getChildAt(i) as? TextView ?: continue
            val sel = i == activeTab
            tv.setTypeface(Typeface.DEFAULT, if (sel) Typeface.BOLD else Typeface.NORMAL)
            tv.setTextColor(if (sel) YaazhThemeHelper.HERO_GOLD_TEXT else YaazhThemeHelper.HERO_LIGHT_TEXT)
            tv.background = if (sel) {
                GradientDrawable().apply {
                    setColor(0x2EE6B84D)
                    cornerRadius = 12 * d
                    setStroke((1 * d).toInt().coerceAtLeast(1), palette.accentColor)
                }
            } else {
                null
            }
        }
    }

    fun openTab(tabIndex: Int) {
        activeTab = tabIndex.coerceIn(0, 3)
        renderActiveTab()
    }

    private fun renderActiveTab() {
        val palette = YaazhThemeHelper.getPalette(this)
        refreshChromeLabels()
        refreshBottomNavStyles(palette, resources.displayMetrics.density)
        tabContainer.removeAllViews()
        charmsCanvas = null
        charmsScroll = null
        collectionAnchor = null
        val view = when (activeTab) {
            0 -> buildCharmsTab(palette)
            1 -> PocketBuddyStudioTabs.buildBuddyTab(
                ctx = this,
                palette = palette,
                onCreateCustomBuddy = { openCustomBuddyCreator(palette) },
                onPreviewBuddyHome = {
                    openHomePreview(BuddyHomeScreenPreviewDialog.PreviewTarget.BUDDY_ONLY, palette)
                },
                onAddReminder = { openReminderEditor(palette, null) },
                onEditReminder = { existing -> openReminderEditor(palette, existing) },
                onDataChanged = { renderActiveTab() }
            )
            2 -> PocketBuddyStudioTabs.buildUnwindTab(this, palette)
            else -> PocketBuddyCustomizeBuilder.build(
                ctx = this,
                palette = palette,
                onOverlaySettingsChanged = { syncOverlaysAndStage() },
                onDataChanged = { renderActiveTab() }
            )
        }
        tabContainer.addView(view)
    }

    private fun buildCharmsTab(palette: YaazhThemeHelper.HeritagePalette): View {
        val d = resources.displayMetrics.density
        val contentCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding((14 * d).toInt(), (8 * d).toInt(), (14 * d).toInt(), (24 * d).toInt())
        }
        val activeCharms = BuddyStorage.activeCharms(this)
        val selectedCharm = activeCharms.firstOrNull { it.id == selectedCharmId } ?: activeCharms.first()
        selectedCharmId = selectedCharm.id

        contentCol.addView(PocketBuddyCharmsPanelHelper.buildHomeTopStage(
            ctx = this,
            palette = palette,
            d = d,
            cb = PocketBuddyCharmsPanelHelper.TopStageCallbacks(
                checkRahuCaution = { checkRahuCaution() },
                onCanvasReady = { charmsCanvas = it },
                onCharmSelected = { id ->
                    selectedCharmId = id
                    renderActiveTab()
                },
                onReordered = { BuddyOverlayService.sync(this) },
                onOpenCustomCharm = { openCustomCharmCreator(palette) }
            )
        ))
        contentCol.addView(PocketBuddyCharmsPanelHelper.buildDragHintView(this, palette, d))
        contentCol.addView(PocketBuddyCharmsPanelHelper.buildHomeStudioPanel(
            ctx = this,
            palette = palette,
            d = d,
            cb = PocketBuddyCharmsPanelHelper.StudioPanelCallbacks(
                selectedCharm = selectedCharm,
                activeCharms = activeCharms,
                onSelectCharm = { id ->
                    selectedCharmId = id
                    renderActiveTab()
                },
                onScrollToCollection = { charmsScroll?.smoothScrollTo(0, collectionAnchor?.top ?: 0) },
                onGiveFlick = { charmsCanvas?.giveFlick() },
                onRemoveCharm = { removeActiveCharm(it) },
                onOpenPreview = {
                    openHomePreview(BuddyHomeScreenPreviewDialog.PreviewTarget.CHARMS_ONLY, palette)
                },
                onToggleHang = { toggleHangOnScreen(it) },
                onModeChanged = {
                    charmsCanvas?.reloadFromStorage()
                    BuddyOverlayService.sync(this)
                    renderActiveTab()
                }
            )
        ))
        val colAnchor = View(this).apply {
            layoutParams = LinearLayout.LayoutParams(1, (14 * d).toInt())
        }
        collectionAnchor = colAnchor
        contentCol.addView(colAnchor)
        PocketBuddyStudioTabs.appendCollectionSection(
            root = contentCol,
            ctx = this,
            palette = palette,
            selectedTheme = selectedCollectionTheme,
            onFilterChanged = { t ->
                selectedCollectionTheme = t
                renderActiveTab()
            },
            onCreateCustomCharm = { openCustomCharmCreator(palette) },
            onDataChanged = { renderActiveTab() }
        )
        val scroll = ScrollView(this).apply { addView(contentCol) }
        charmsScroll = scroll
        return scroll
    }

    private fun removeActiveCharm(id: String) {
        val next = BuddyStorage.activeCharmIds(this).filterNot { it == id }
        if (next.isEmpty()) return
        BuddyStorage.setActiveCharmIds(this, next)
        selectedCharmId = next.first()
        BuddyOverlayService.sync(this)
        renderActiveTab()
    }

    private fun toggleHangOnScreen(currentlyActive: Boolean) {
        if (currentlyActive) {
            BuddyOverlayService.hideAll(this)
            toast(YaazhLabels.pickCompact(this, "திரை சார்ம்ஸ் மறைக்கப்பட்டன", "Charms hidden from screen"))
            renderActiveTab()
            return
        }
        if (!Settings.canDrawOverlays(this)) {
            pendingEnableOverlayAfterGrant = true
            toast(YaazhLabels.pickCompact(
                this,
                "முதலில் 'Display over other apps' அனுமதி கொடுக்கவும்",
                "Grant 'Display over other apps' permission to hang charms"
            ))
            val i = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName"))
            startActivity(i)
            return
        }
        activateOverlayCharmsConfirmed()
    }

    private fun activateOverlayCharmsConfirmed() {
        BuddyStorage.setOverlayCharmsEnabled(this, true)
        BuddyOverlayService.sync(this)
        toast(
            YaazhLabels.pickCompact(
                this,
                "அதிர்ஷ்ட சார்ம்ஸ் திரையில் தொங்கவிடப்பட்டன ✨",
                "Charms are now hanging on your screen ✨"
            )
        )
        renderActiveTab()
    }

    private fun syncOverlaysAndStage() {
        charmsCanvas?.reloadFromStorage()
        BuddyOverlayService.sync(this)
    }

    private fun checkRahuCaution(): Boolean {
        if (!BuddyStorage.isRahuAlertEnabled(this)) return false
        return runCatching {
            val info = TamilPackRepository(this).getDayInfo(LocalDate.now(), CityRepository.getSelectedCity(this))
            YaazhLiveTimeAdvisor.evaluate(this, info.panchangam).kind == YaazhLiveTimeAdvisor.StatusKind.CAUTION
        }.getOrDefault(false)
    }

    private fun openCustomCharmCreator(palette: YaazhThemeHelper.HeritagePalette) {
        BuddyCustomCreatorDialogs.showCustomCharmDialog(
            ctx = this,
            palette = palette,
            pickedImagePath = { lastPickedPath },
            onPickImage = { cb ->
                pendingImageCallback = cb
                pickImageLauncher.launch(arrayOf("image/*"))
            },
            onSaved = { created ->
                val cur = BuddyStorage.activeCharmIds(this).toMutableList()
                if (cur.size >= 4) cur.removeAt(0)
                cur.add(created.id)
                BuddyStorage.setActiveCharmIds(this, cur)
                selectedCharmId = created.id
                BuddyOverlayService.sync(this)
                renderActiveTab()
            }
        )
    }

    private fun openCustomBuddyCreator(palette: YaazhThemeHelper.HeritagePalette) {
        BuddyCustomAiCreatorHelper.showCustomBuddyDialog(
            ctx = this,
            palette = palette,
            onPickImage = { cb ->
                pendingImageCallback = cb
                pickImageLauncher.launch(arrayOf("image/*", "video/mp4", "video/*", "image/gif"))
            },
            onSaved = { created ->
                BuddyStorage.setActiveBuddyId(this, created.id)
                renderActiveTab()
            }
        )
    }

    private fun openHomePreview(
        target: BuddyHomeScreenPreviewDialog.PreviewTarget,
        palette: YaazhThemeHelper.HeritagePalette,
    ) {
        if (Settings.canDrawOverlays(this)) {
            BuddyOverlayService.startRealHomePreview(this, target)
            return
        }
        BuddyHomeScreenPreviewDialog.show(this, palette, target) {
            toggleHangOnScreen(currentlyActive = false)
        }
    }

    private fun openReminderEditor(palette: YaazhThemeHelper.HeritagePalette, existing: BuddyReminderItem?) {
        BuddyCustomCreatorDialogs.showReminderEditorDialog(this, palette, existing) { saved ->
            val list = BuddyStorage.allReminders(this).filterNot { it.id == saved.id } + saved
            BuddyStorage.saveReminders(this, list)
            BuddyReminderScheduler.rescheduleAll(this)
            renderActiveTab()
        }
    }

    companion object {
        const val EXTRA_OPEN_TAB = "extra_open_tab"
    }
}
