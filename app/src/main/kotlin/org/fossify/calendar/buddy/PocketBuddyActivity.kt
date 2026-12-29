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
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import org.fossify.calendar.R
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
            val saved = BuddyArtworkEngine.importUserUri(this, uri, "user_buddy_charm")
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
        renderActiveTab()
    }

    override fun onResume() {
        super.onResume()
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
            text = YaazhLabels.pickSettings(this@PocketBuddyActivity, "யாழ் சார்ம்ஸ் & பட்டி", "YAAZH Charms & Buddy")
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
        topBarTitleView.text = YaazhLabels.pickSettings(this, "யாழ் சார்ம்ஸ் & பட்டி", "YAAZH Charms & Buddy")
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
                onMeetBuddy = { },
                onCreateCustomBuddy = { openCustomBuddyCreator(palette) },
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

        contentCol.addView(buildHomeTopStage(palette, d))
        contentCol.addView(buildDragHintView(palette, d))
        contentCol.addView(buildHomeStudioPanel(palette, activeCharms, selectedCharm, d))
        val colAnchor = View(this).apply {
            layoutParams = LinearLayout.LayoutParams(1, (14 * d).toInt())
        }
        collectionAnchor = colAnchor
        contentCol.addView(colAnchor)
        PocketBuddyStudioTabs.appendCollectionSection(
            col = contentCol,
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

    private fun buildHomeTopStage(palette: YaazhThemeHelper.HeritagePalette, d: Float): LinearLayout {
        val topStage = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.TOP
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, (238 * d).toInt()
            )
        }
        topStage.addView(buildHomeActionColumn(palette, d))
        val charms = PhysicsCharmsCanvasView(this).apply {
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 0.56f)
            isRahuCaution = checkRahuCaution()
            onCharmSelected = { charm ->
                selectedCharmId = charm.id
                renderActiveTab()
            }
            onCharmsReordered = { ids ->
                BuddyStorage.setActiveCharmIds(this@PocketBuddyActivity, ids)
                BuddyOverlayService.sync(this@PocketBuddyActivity)
            }
        }
        charmsCanvas = charms
        topStage.addView(charms)
        return topStage
    }

    private fun buildHomeActionColumn(palette: YaazhThemeHelper.HeritagePalette, d: Float): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 0.44f)
            gravity = Gravity.CENTER_VERTICAL
            addView(TextView(context).apply {
                text = YaazhLabels.pickSettings(context, "யாழ் சார்ம்ஸ்", "Lucky Charms")
                textSize = 20f
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(palette.headingColor)
            })
            addView(TextView(context).apply {
                text = YaazhLabels.pickSettings(context, "திரை மேல் பதக்கங்கள்", "Pendant Collection")
                textSize = 11.5f
                setTextColor(palette.mutedTextColor)
                setPadding(0, 0, 0, (10 * d).toInt())
            })
            addView(studioHeroBtn(palette, "✨ லேசாகத் தட்டு", "✨ Give Flick", filled = false) {
                charmsCanvas?.giveFlick()
            })
            addView(studioHeroBtn(palette, "👁️ Home Preview", "👁️ Home Preview", filled = false) {
                BuddyHomeScreenPreviewDialog.show(this@PocketBuddyActivity, palette) {
                    toggleHangOnScreen(currentlyActive = false)
                }
            })
            addView(studioHeroBtn(palette, "✦ சொந்த Charm", "✦ Custom Charm", filled = true) {
                openCustomCharmCreator(palette)
            })
        }
    }

    private fun buildDragHintView(palette: YaazhThemeHelper.HeritagePalette, d: Float): TextView {
        return TextView(this).apply {
            text = YaazhLabels.pickCompact(
                this@PocketBuddyActivity,
                "பதக்கத்தை அழுத்தி இழுத்து வரிசை மாற்றலாம் • தட்டினால் ஆடும்",
                "Hold a charm, drag to swing or reorder • Tap for ritual"
            )
            textSize = 11.5f
            gravity = Gravity.CENTER
            setTextColor(palette.mutedTextColor)
            setPadding(0, (4 * d).toInt(), 0, (8 * d).toInt())
        }
    }

    private fun buildHomeStudioPanel(
        palette: YaazhThemeHelper.HeritagePalette,
        activeCharms: List<CharmItem>,
        selectedCharm: CharmItem,
        d: Float,
    ): LinearLayout {
        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding((14 * d).toInt(), (12 * d).toInt(), (14 * d).toInt(), (14 * d).toInt())
            YaazhThemeHelper.styleCard(this, palette, 20f)
        }
        panel.addView(buildThumbAndTakeOffRow(palette, activeCharms, selectedCharm, d))
        panel.addView(buildHangModesRow(palette, d))
        panel.addView(TextView(this).apply {
            text = YaazhLabels.pickCompact(this@PocketBuddyActivity, selectedCharm.nameTa, selectedCharm.nameEn)
            textSize = 19f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(palette.headingColor)
            setPadding(0, (10 * d).toInt(), 0, (4 * d).toInt())
        })
        panel.addView(TextView(this).apply {
            text = YaazhLabels.pickCompact(this@PocketBuddyActivity, selectedCharm.storyTa, selectedCharm.storyEn)
            textSize = 12.5f
            setTextColor(palette.mutedTextColor)
        })
        panel.addView(TextView(this).apply {
            val q = YaazhLabels.pickCompact(this@PocketBuddyActivity, selectedCharm.quoteTa, selectedCharm.quoteEn)
            text = "“$q”"
            textSize = 13.5f
            setTypeface(typeface, Typeface.ITALIC)
            setTextColor(palette.textColor)
            setPadding(0, (6 * d).toInt(), 0, (10 * d).toInt())
        })
        val subActions = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        subActions.addView(smallPanelBtn(palette, "லேசாகத் தட்டு ✨", "Give it a flick") {
            charmsCanvas?.giveFlick()
        })
        if (activeCharms.size > 1) {
            subActions.addView(smallPanelBtn(palette, "நீக்கு", "Take off") {
                removeActiveCharm(selectedCharm.id)
            }.apply { (layoutParams as LinearLayout.LayoutParams).marginStart = (8 * d).toInt() })
        }
        panel.addView(subActions)
        panel.addView(buildHomePreviewButton(palette, d))
        panel.addView(buildHangCtaButton(palette, d))
        return panel
    }

    private fun buildHomePreviewButton(palette: YaazhThemeHelper.HeritagePalette, d: Float): TextView {
        return TextView(this).apply {
            text = YaazhLabels.pickCompact(
                this@PocketBuddyActivity,
                "👁️ Home Screen-ல் முன்னோட்டம் பார்",
                "👁️ Preview on Home Screen"
            )
            textSize = 13.5f
            gravity = Gravity.CENTER
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(palette.headingColor)
            YaazhThemeHelper.styleCard(this, palette, 22f)
            setPadding(0, (11 * d).toInt(), 0, (11 * d).toInt())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = (12 * d).toInt() }
            setOnClickListener {
                BuddyHomeScreenPreviewDialog.show(this@PocketBuddyActivity, palette) {
                    toggleHangOnScreen(currentlyActive = false)
                }
            }
        }
    }

    private fun buildHangCtaButton(palette: YaazhThemeHelper.HeritagePalette, d: Float): TextView {
        val overlayActive = BuddyStorage.isOverlayCharmsEnabled(this) && Settings.canDrawOverlays(this)
        return TextView(this).apply {
            text = if (overlayActive) {
                YaazhLabels.pickCompact(
                    this@PocketBuddyActivity,
                    "✓ திரையில் தொங்குகிறது (மறைக்க அழுத்தவும்)",
                    "✓ Hanging on Screen (Tap to Hide)"
                )
            } else {
                YaazhLabels.pickCompact(this@PocketBuddyActivity, "திரையில் தொங்கவிடு ✨", "Hang on my screen ✨")
            }
            textSize = 15f
            gravity = Gravity.CENTER
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(0xFF093020.toInt())
            background = GradientDrawable().apply {
                setColor(0xFFEBC86C.toInt())
                cornerRadius = 24 * d
                setStroke((1.5f * d).toInt().coerceAtLeast(1), palette.accentColor)
            }
            setPadding(0, (13 * d).toInt(), 0, (13 * d).toInt())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = (12 * d).toInt() }
            setOnClickListener { toggleHangOnScreen(overlayActive) }
        }
    }

    private fun buildThumbAndTakeOffRow(
        palette: YaazhThemeHelper.HeritagePalette,
        activeCharms: List<CharmItem>,
        selected: CharmItem,
        d: Float,
    ): LinearLayout {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 0, 0, (8 * d).toInt())
        }
        activeCharms.forEach { charm ->
            val sel = charm.id == selected.id
            row.addView(ImageView(this).apply {
                val s = (44 * d).toInt()
                layoutParams = LinearLayout.LayoutParams(s, s).apply { marginEnd = (6 * d).toInt() }
                setPadding((4 * d).toInt(), (4 * d).toInt(), (4 * d).toInt(), (4 * d).toInt())
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(if (sel) palette.pillBgColor else palette.elevatedCardColor)
                    setStroke(
                        ((if (sel) 2f else 1f) * d).toInt().coerceAtLeast(1),
                        if (sel) palette.accentColor else palette.borderColor
                    )
                }
                setImageBitmap(BuddyArtworkEngine.loadCharmBitmap(this@PocketBuddyActivity, charm, 120))
                setOnClickListener {
                    selectedCharmId = charm.id
                    renderActiveTab()
                }
            })
        }
        row.addView(View(this).apply {
            layoutParams = LinearLayout.LayoutParams(0, 1, 1f)
        })
        row.addView(smallPanelBtn(palette, "+ சேர்க்க", "+ Add") {
            val anchorY = collectionAnchor?.top ?: 0
            charmsScroll?.smoothScrollTo(0, anchorY)
        })
        return row
    }

    private fun buildHangModesRow(palette: YaazhThemeHelper.HeritagePalette, d: Float): LinearLayout {
        val cur = BuddyStorage.hangMode(this)
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        HangMode.entries.forEachIndexed { idx, mode ->
            val sel = mode == cur
            row.addView(TextView(this).apply {
                text = YaazhLabels.pickCompact(this@PocketBuddyActivity, mode.nameTa, mode.nameEn)
                textSize = 11f
                maxLines = 1
                gravity = Gravity.CENTER
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(if (sel) palette.pillTextColor else palette.textColor)
                setPadding((8 * d).toInt(), (7 * d).toInt(), (8 * d).toInt(), (7 * d).toInt())
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                    if (idx > 0) marginStart = (6 * d).toInt()
                }
                if (sel) {
                    YaazhThemeHelper.stylePill(this, palette, 16f)
                } else {
                    YaazhThemeHelper.styleCard(this, palette, 16f)
                }
                setOnClickListener {
                    BuddyStorage.setHangMode(this@PocketBuddyActivity, mode)
                    charmsCanvas?.reloadFromStorage()
                    BuddyOverlayService.sync(this@PocketBuddyActivity)
                    renderActiveTab()
                }
            })
        }
        return row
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
        BuddyCustomCreatorDialogs.showCustomBuddyDialog(
            ctx = this,
            palette = palette,
            onPickImage = { cb ->
                pendingImageCallback = cb
                pickImageLauncher.launch(arrayOf("image/*"))
            },
            onSaved = { created ->
                BuddyStorage.setActiveBuddyId(this, created.id)
                renderActiveTab()
            }
        )
    }

    private fun openReminderEditor(palette: YaazhThemeHelper.HeritagePalette, existing: BuddyReminderItem?) {
        BuddyCustomCreatorDialogs.showReminderEditorDialog(this, palette, existing) { saved ->
            val list = BuddyStorage.allReminders(this).filterNot { it.id == saved.id } + saved
            BuddyStorage.saveReminders(this, list)
            BuddyReminderScheduler.rescheduleAll(this)
            renderActiveTab()
        }
    }

    private fun studioHeroBtn(
        palette: YaazhThemeHelper.HeritagePalette,
        ta: String,
        en: String,
        filled: Boolean,
        onTap: () -> Unit,
    ): TextView {
        val d = resources.displayMetrics.density
        return TextView(this).apply {
            text = YaazhLabels.pickCompact(this@PocketBuddyActivity, ta, en)
            textSize = 11.5f
            gravity = Gravity.CENTER
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(if (filled) 0xFF093020.toInt() else palette.textColor)
            setPadding((8 * d).toInt(), (8 * d).toInt(), (8 * d).toInt(), (8 * d).toInt())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = (6 * d).toInt() }
            if (filled) {
                background = GradientDrawable().apply {
                    setColor(0xFFEBC86C.toInt())
                    cornerRadius = 16 * d
                    setStroke((1 * d).toInt().coerceAtLeast(1), palette.accentColor)
                }
            } else {
                YaazhThemeHelper.styleCard(this, palette, 16f)
            }
            setOnClickListener { onTap() }
        }
    }

    private fun smallPanelBtn(
        palette: YaazhThemeHelper.HeritagePalette,
        ta: String,
        en: String,
        onTap: () -> Unit,
    ): TextView {
        val d = resources.displayMetrics.density
        return TextView(this).apply {
            text = YaazhLabels.pickCompact(this@PocketBuddyActivity, ta, en)
            textSize = 12f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(palette.textColor)
            setPadding((14 * d).toInt(), (7 * d).toInt(), (14 * d).toInt(), (7 * d).toInt())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT
            )
            YaazhThemeHelper.styleElevatedBox(this, palette, 16f)
            setOnClickListener { onTap() }
        }
    }
}
