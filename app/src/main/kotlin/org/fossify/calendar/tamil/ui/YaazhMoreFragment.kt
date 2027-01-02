package org.fossify.calendar.tamil.ui

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import org.fossify.calendar.BuildConfig
import org.fossify.calendar.activities.ManageCalendarsActivity
import org.fossify.calendar.activities.SettingsActivity
import org.fossify.calendar.databinding.FragmentYaazhMoreBinding
import org.fossify.calendar.extensions.config
import org.fossify.calendar.google.ui.GoogleSyncActivity
import org.fossify.calendar.helpers.SETTINGS_LANG_EASY_HYBRID
import org.fossify.calendar.helpers.SETTINGS_LANG_ENGLISH
import org.fossify.calendar.helpers.SETTINGS_LANG_PURE_TAMIL
import org.fossify.calendar.tamil.data.CityRepository
import org.fossify.commons.extensions.toast

class YaazhMoreFragment : Fragment() {
    private var _binding: FragmentYaazhMoreBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentYaazhMoreBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.moreGoogleSyncRow.setOnClickListener {
            startActivity(Intent(requireContext(), GoogleSyncActivity::class.java))
        }
        binding.moreSettingsRow.setOnClickListener {
            startActivity(Intent(requireContext(), SettingsActivity::class.java))
        }
        binding.moreCustomizationRow.setOnClickListener {
            startActivity(Intent(requireContext(), YaazhCustomizationActivity::class.java))
        }
        binding.moreDateConverterRow.setOnClickListener {
            startActivity(Intent(requireContext(), DateConverterActivity::class.java))
        }
        binding.moreCityPickerRow.setOnClickListener {
            activity?.let { act ->
                CityPickerDialog.show(act) { city ->
                    act.toast(YaazhLabels.pickCompact(act, city.nameTa, city.nameEn))
                    refreshContent()
                }
            }
        }
        binding.moreManageCalendarsRow.setOnClickListener {
            startActivity(Intent(requireContext(), ManageCalendarsActivity::class.java))
        }
        binding.moreMenuLangRow.setOnClickListener { showMenuLangPicker() }
        binding.moreCrashLogRow.setOnClickListener { context?.let { YaazhCrashLogger.showDialog(it) } }
        binding.moreAboutRow.setOnClickListener {
            startActivity(Intent(requireContext(), YaazhAboutActivity::class.java))
        }
    }

    private fun showMenuLangPicker() {
        val ctx = context ?: return
        val labels = arrayOf(
            "Easy Tamil + English (Recommended)",
            "தூய தமிழ் (Pure Tamil)",
            "English Only"
        )
        val dlg = YaazhDialogHelper.builder(ctx)
            .setTitle(YaazhLabels.pickSettings(ctx, "அமைப்புகள் மொழி", "Settings & Menu Language"))
            .setSingleChoiceItems(labels, ctx.config.settingsLangStyle) { d, which ->
                ctx.config.settingsLangStyle = which
                d.dismiss()
                refreshContent()
            }
            .setNegativeButton(android.R.string.cancel, null)
            .create()
        YaazhDialogHelper.showStyled(dlg, ctx)
    }

    override fun onResume() {
        super.onResume()
        refreshContent()
    }

    private fun refreshContent() {
        val ctx = context ?: return
        val palette = YaazhThemeHelper.getPalette(ctx)
        YaazhArtworkHelper.applyWallpaperBackground(binding.moreScroll, palette)
        YaazhArtworkHelper.applyBannerBackground(
            binding.moreHeroBanner,
            org.fossify.calendar.R.drawable.art_yaazh_month_header,
            topCornerDp = BANNER_CORNER_DP,
            bottomCornerDp = BANNER_CORNER_DP,
            customSlot = YaazhCustomAssets.SLOT_MORE_BANNER
        )
        YaazhArtworkHelper.applyCrest(binding.moreBrandCrest, org.fossify.calendar.R.drawable.art_yaazh_crest)
        YaazhThemeHelper.styleCard(binding.moreToolsCard, palette)
        YaazhThemeHelper.styleCard(binding.moreAppearanceCard, palette)
        YaazhThemeHelper.styleCard(binding.moreListCard, palette)

        listOf(
            binding.moreCatToolsTitle,
            binding.moreCatAppearanceTitle,
            binding.moreCatSettingsTitle
        ).forEach { it.setTextColor(palette.headingColor) }

        listOf(
            binding.moreGoogleSyncBtn,
            binding.moreSettingsBtn,
            binding.moreCustomizationBtn,
            binding.moreDateConverterBtn,
            binding.moreCityPickerBtn,
            binding.moreManageCalendarsBtn,
            binding.moreMenuLangBtn,
            binding.moreCrashLogBtn,
            binding.moreAboutBtn
        ).forEach { it.setTextColor(palette.headingColor) }

        listOf(
            binding.moreGoogleSyncSubtitle,
            binding.moreSettingsSubtitle,
            binding.moreCustomizationSubtitle,
            binding.moreDateConverterSubtitle,
            binding.moreCityPickerSubtitle,
            binding.moreManageCalendarsSubtitle,
            binding.moreMenuLangSubtitle,
            binding.moreCrashLogSubtitle,
            binding.moreAboutSubtitle
        ).forEach { it.setTextColor(palette.mutedTextColor) }

        listOf(
            binding.moreGoogleSyncIcon,
            binding.moreSettingsIcon,
            binding.moreCustomizationIcon,
            binding.moreDateConverterIcon,
            binding.moreCityPickerIcon,
            binding.moreManageCalendarsIcon,
            binding.moreMenuLangIcon,
            binding.moreCrashLogIcon,
            binding.moreAboutIcon
        ).forEach { it.setColorFilter(palette.headingColor) }

        listOf(
            binding.moreGoogleSyncChevron,
            binding.moreSettingsChevron,
            binding.moreCustomizationChevron,
            binding.moreDateConverterChevron,
            binding.moreCityPickerChevron,
            binding.moreManageCalendarsChevron,
            binding.moreMenuLangChevron,
            binding.moreCrashLogChevron,
            binding.moreAboutChevron
        ).forEach { it.setColorFilter(palette.accentColor) }

        bindMoreMenuText(ctx, palette)
    }

    private fun bindMoreMenuText(ctx: Context, palette: YaazhThemeHelper.HeritagePalette) {
        binding.moreCatToolsTitle.text = YaazhLabels.pickSettings(ctx, "காலண்டர் & பஞ்சாங்கம்", "Calendar & Panchangam")
        binding.moreCatAppearanceTitle.text = YaazhLabels.pickSettings(ctx, "தீம் & தோற்றம்", "Themes & Visual Studio")
        binding.moreCatSettingsTitle.text = YaazhLabels.pickSettings(
            ctx, "இணைப்பு, அமைப்புகள் & உதவி", "Sync, Preferences & Diagnostics"
        )

        binding.moreDateConverterBtn.text = YaazhLabels.pickSettings(ctx, "தமிழ் தேதி மாற்றி", "Tamil Date Converter")
        binding.moreDateConverterSubtitle.text = YaazhLabels.pickSettings(
            ctx, "கிரிகோரியன் ↔ தமிழ் நாள்", "Gregorian ↔ Tamil Date"
        )
        val city = CityRepository.getSelectedCity(ctx)
        binding.moreCityPickerBtn.text = YaazhLabels.pickCompact(ctx, "பஞ்சாங்க நகரம்", "Panchangam City")
        binding.moreCityPickerSubtitle.text = "📍 ${YaazhLabels.pick(ctx, city.nameTa, city.nameEn)}"

        binding.moreManageCalendarsBtn.text = YaazhLabels.pickSettings(ctx, "காலண்டர் மேலாண்மை", "Manage Calendars")
        binding.moreManageCalendarsSubtitle.text = YaazhLabels.pickSettings(
            ctx, "நிகழ்வு வகைகள் & இணைப்பு", "Event types & sync"
        )

        binding.moreCustomizationBtn.text = YaazhLabels.pickSettings(
            ctx, "தீம்ஸ், சொந்த தீம் & அளவுகள்", "Themes, Custom Theme & Widgets"
        )
        binding.moreCustomizationSubtitle.text = YaazhLabels.pickSettings(
            ctx, "Pearl Bento, சொந்த நிறங்கள், விட்ஜெட் & Sliders", "Pearl Bento Glass, Own Colors & Sliders"
        )

        binding.moreGoogleSyncBtn.text = YaazhLabels.pickSettings(
            ctx, "கூகுள் காலண்டர் இணைப்பு", "Google Calendar Sync"
        )
        binding.moreGoogleSyncSubtitle.text = YaazhLabels.pickSettings(ctx, "OAuth 2.0 • CalDAV", "OAuth 2.0 • CalDAV")

        binding.moreSettingsBtn.text = YaazhLabels.pickSettings(
            ctx, "பொது அமைப்புகள் & காப்பு", "App Settings & Backup"
        )
        binding.moreSettingsSubtitle.text = YaazhLabels.pickSettings(
            ctx, "அலாரம், நினைவூட்டல், வார முதல் நாள், Backup", "Alarms, Reminders, Calendar Rules & Backup"
        )

        binding.moreMenuLangBtn.text = YaazhLabels.pickSettings(ctx, "அமைப்புகள் மொழி", "Menu Language")
        binding.moreMenuLangSubtitle.text = when (ctx.config.settingsLangStyle) {
            SETTINGS_LANG_PURE_TAMIL -> "தூய தமிழ் (Pure Tamil)"
            SETTINGS_LANG_ENGLISH -> "English Only"
            SETTINGS_LANG_EASY_HYBRID -> "Easy Tamil + English"
            else -> "Easy Tamil + English"
        }

        binding.moreCrashLogBtn.text = YaazhLabels.pickSettings(ctx, "கண்டறியும் பதிவு", "Diagnostic & Crash Log")
        val hasLog = YaazhCrashLogger.readLogs(ctx).isNotBlank()
        binding.moreCrashLogSubtitle.text = if (hasLog) {
            YaazhLabels.pickSettings(
                ctx, "பிழைப் பதிவு உள்ளது — பார்க்கத் தட்டவும்", "Crash log recorded — tap to inspect"
            )
        } else {
            YaazhLabels.pickSettings(ctx, "பிழைகள் எதுவும் இல்லை ✓", "No errors recorded ✓")
        }

        binding.moreAboutBtn.text = YaazhLabels.pickSettings(ctx, "செயலி பற்றி", "About YAAZH")
        binding.moreAboutSubtitle.text = "v${BuildConfig.VERSION_NAME} • GNU GPL-3.0"
        binding.moreAttributionText.setTextColor(palette.mutedTextColor)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        private const val BANNER_CORNER_DP = 14f
    }
}
