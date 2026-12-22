package org.fossify.calendar.tamil.ui

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import org.fossify.calendar.R
import org.fossify.calendar.databinding.FragmentYaazhPanchangamBinding
import org.fossify.calendar.extensions.config
import org.fossify.calendar.tamil.data.CityRepository
import org.fossify.calendar.tamil.data.TamilPackRepository
import org.fossify.calendar.tamil.engine.TamilFormatter
import org.fossify.calendar.tamil.models.BilingualText
import org.fossify.calendar.tamil.models.CityLocation
import org.fossify.calendar.tamil.models.PanchangamInfo
import org.fossify.calendar.tamil.models.TamilDayInfo
import org.fossify.commons.helpers.ensureBackgroundThread
import org.joda.time.LocalDate

class PanchangamFragment : Fragment() {
    private var _binding: FragmentYaazhPanchangamBinding? = null
    private val binding get() = _binding!!
    private var currentDate: LocalDate = LocalDate.now()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentYaazhPanchangamBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        TamilFormatter.parseDayCode(arguments?.getString(ARG_DAY_CODE))?.let {
            currentDate = it
        }

        binding.panchangamBackBtn.setOnClickListener {
            (activity as? org.fossify.calendar.activities.MainActivity)?.returnToMonthlyView()
        }
        binding.panchangamPrevDay.setOnClickListener {
            currentDate = currentDate.minusDays(1)
            loadPanchangam()
        }
        binding.panchangamNextDay.setOnClickListener {
            currentDate = currentDate.plusDays(1)
            loadPanchangam()
        }
        binding.panchangamTodayChip.setOnClickListener {
            currentDate = LocalDate.now()
            loadPanchangam()
        }
        binding.panchangamCityChip.setOnClickListener {
            activity?.let { act ->
                CityPickerDialog.show(act) { loadPanchangam() }
            }
        }
        binding.panchangamOpenConverterBtn.setOnClickListener {
            startActivity(Intent(requireContext(), DateConverterActivity::class.java))
        }
    }

    override fun onResume() {
        super.onResume()
        loadPanchangam()
    }

    fun setDate(date: LocalDate) {
        currentDate = date
        if (_binding != null) {
            loadPanchangam()
        }
    }

    private fun loadPanchangam() {
        val ctx = context ?: return
        val city = CityRepository.getSelectedCity(ctx)
        val dateToLoad = currentDate
        ensureBackgroundThread {
            val info = TamilPackRepository(ctx).getDayInfo(dateToLoad, city)
            activity?.runOnUiThread {
                if (_binding != null) {
                    renderInfo(info, city, city.timeZoneId)
                }
            }
        }
    }

    private fun renderInfo(info: TamilDayInfo, city: CityLocation, tzId: String) {
        val ctx = requireContext()
        val palette = YaazhThemeHelper.getPalette(ctx)
        val use24h = ctx.config.use24HourFormat
        val td = info.tamilDate
        val p = info.panchangam

        binding.panchangamScroll.setBackgroundColor(palette.backgroundColor)
        binding.panchangamRoot.setBackgroundColor(palette.backgroundColor)
        val headerText = YaazhLabels.pickCompact(ctx, "பஞ்சாங்கம்", getString(R.string.yaazh_nav_panchangam))
        binding.panchangamHeaderTitle.text = headerText
        YaazhThemeHelper.styleCard(binding.panchangamLimbsCard, palette)
        YaazhThemeHelper.styleCard(binding.panchangamTimingsCard, palette)
        YaazhThemeHelper.styleCard(binding.panchangamSpecialCard, palette)

        val gmtTitle = YaazhLabels.gregorianMonth(ctx, info.gregorianMonth)
        val weekdayStr = YaazhThemeHelper.formatBilingual(ctx, td.weekday)
        binding.panchangamGregorianTitle.text =
            "✦ $gmtTitle ${info.gregorianDay}, ${info.gregorianYear} • $weekdayStr"
        binding.panchangamTamilSubtitle.text =
            "${td.tamilYear.ta} • ${td.month.ta} ${td.dayOfMonth} (${td.month.en} ${td.dayOfMonth})"
        val cityLabel = YaazhThemeHelper.formatBilingual(
            ctx,
            BilingualText(city.nameTa, city.nameEn)
        )
        binding.panchangamCityChip.text = "📍 $cityLabel"
        binding.panchangamTodayChip.text = YaazhLabels.pickCompact(ctx, "இன்று", getString(R.string.go_to_today))
        binding.panchangamOpenConverterBtn.text = YaazhLabels.pickCompact(
            ctx,
            "தமிழ் தேதி மாற்றி",
            getString(R.string.yaazh_date_converter)
        )

        renderLimbsSection(p, palette, tzId, use24h)
        renderTimingsSection(p, palette, use24h)
        renderSpecialSection(info, palette)
    }

    private fun renderLimbsSection(
        p: PanchangamInfo,
        palette: YaazhThemeHelper.HeritagePalette,
        tzId: String,
        use24h: Boolean,
    ) {
        val ctx = requireContext()
        val tithiEnd = TamilFormatter.formatEpochTime(p.tithi.endEpochSeconds, tzId, use24h)
        val nakEnd = TamilFormatter.formatEpochTime(p.nakshatra.endEpochSeconds, tzId, use24h)
        val yogaEnd = TamilFormatter.formatEpochTime(p.yogam.endEpochSeconds, tzId, use24h)
        val karEnd = TamilFormatter.formatEpochTime(p.karanam.endEpochSeconds, tzId, use24h)

        binding.panchangamTithiLabel.text = YaazhLabels.pickCompact(ctx, "திதி", getString(R.string.yaazh_tithi))
        binding.panchangamTithiRow.setTextColor(palette.textColor)
        val tithiName = YaazhThemeHelper.formatBilingual(ctx, p.tithi.name)
        val pakshaName = YaazhThemeHelper.formatBilingual(ctx, p.paksha)
        binding.panchangamTithiRow.text = "$pakshaName - $tithiName ($tithiEnd)"

        val nakTitle = YaazhLabels.pickCompact(ctx, "நட்சத்திரம்", getString(R.string.yaazh_nakshatra))
        binding.panchangamNakshatraLabel.text = nakTitle
        binding.panchangamNakshatraRow.setTextColor(palette.textColor)
        val nakName = YaazhThemeHelper.formatBilingual(ctx, p.nakshatra.name)
        binding.panchangamNakshatraRow.text = "$nakName (P${p.nakshatraPadam}, $nakEnd)"

        binding.panchangamYogamLabel.text = YaazhLabels.pickCompact(ctx, "யோகம்", getString(R.string.yaazh_yogam))
        binding.panchangamYogamRow.setTextColor(palette.textColor)
        binding.panchangamYogamRow.text = "${YaazhThemeHelper.formatBilingual(ctx, p.yogam.name)} ($yogaEnd)"

        binding.panchangamKaranamLabel.text = YaazhLabels.pickCompact(ctx, "கரணம்", getString(R.string.yaazh_karanam))
        binding.panchangamKaranamRow.setTextColor(palette.textColor)
        binding.panchangamKaranamRow.text = "${YaazhThemeHelper.formatBilingual(ctx, p.karanam.name)} ($karEnd)"

        val sunRasi = YaazhThemeHelper.formatBilingual(ctx, p.sunRasi)
        val moonRasi = YaazhThemeHelper.formatBilingual(ctx, p.moonRasi)
        val sunLbl = YaazhLabels.pickCompact(ctx, "சூரிய ராசி", "Sun")
        val moonLbl = YaazhLabels.pickCompact(ctx, "சந்திர ராசி", "Moon")
        binding.panchangamRasiRow.setTextColor(palette.mutedTextColor)
        binding.panchangamRasiRow.text = "$sunLbl: $sunRasi  |  $moonLbl: $moonRasi"
    }

    private fun renderTimingsSection(
        p: PanchangamInfo,
        palette: YaazhThemeHelper.HeritagePalette,
        use24h: Boolean,
    ) {
        val ctx = requireContext()
        val sunriseStr = TamilFormatter.formatMinutesOfDay(p.sunriseMinutes, use24h)
        val sunsetStr = TamilFormatter.formatMinutesOfDay(p.sunsetMinutes, use24h)
        val sunriseLbl = YaazhLabels.pickCompact(ctx, "சூரிய உதயம்", getString(R.string.yaazh_sunrise))
        val sunsetLbl = YaazhLabels.pickCompact(ctx, "சூரிய அஸ்தமனம்", getString(R.string.yaazh_sunset))
        YaazhArtworkHelper.applyCutoutIcon(binding.panchangamSunriseIcon, R.drawable.art_yaazh_sun)
        binding.panchangamSunriseLabel.text = sunriseLbl
        binding.panchangamSunriseValue.text = sunriseStr
        binding.panchangamSunsetLabel.text = sunsetLbl
        binding.panchangamSunsetValue.text = sunsetStr

        val nallaLabel = YaazhLabels.pickCompact(ctx, "நல்ல நேரம்", getString(R.string.yaazh_nalla_neram))
        val nallaM = TamilFormatter.formatWindow(p.nallaNeramMorning, use24h)
        val nallaE = TamilFormatter.formatWindow(p.nallaNeramEvening, use24h)
        binding.panchangamNallaNeramRow.setTextColor(palette.textColor)
        binding.panchangamNallaNeramRow.text = "$nallaLabel: $nallaM, $nallaE"

        val gowriLabel = YaazhLabels.pickCompact(ctx, "கௌரி நல்ல நேரம்", getString(R.string.yaazh_gowri_nalla_neram))
        val gowriM = TamilFormatter.formatWindow(p.gowriMorning, use24h)
        val gowriE = TamilFormatter.formatWindow(p.gowriEvening, use24h)
        binding.panchangamGowriRow.setTextColor(palette.textColor)
        binding.panchangamGowriRow.text = "$gowriLabel: $gowriM, $gowriE"

        val rahuLbl = YaazhLabels.pickCompact(ctx, "ராகு காலம்", getString(R.string.yaazh_rahu_kalam))
        binding.panchangamRahuLabel.text = rahuLbl
        binding.panchangamRahuRow.setTextColor(palette.textColor)
        binding.panchangamRahuRow.text = TamilFormatter.formatWindow(p.rahuKalam, use24h)

        val yamaLbl = YaazhLabels.pickCompact(ctx, "எமகண்டம்", getString(R.string.yaazh_yamagandam))
        binding.panchangamYamaLabel.text = yamaLbl
        binding.panchangamYamaRow.setTextColor(palette.textColor)
        binding.panchangamYamaRow.text = TamilFormatter.formatWindow(p.yamagandam, use24h)

        binding.panchangamKuligaiLabel.text = YaazhLabels.pickCompact(ctx, "குளிகை", getString(R.string.yaazh_kuligai))
        binding.panchangamKuligaiRow.setTextColor(palette.textColor)
        binding.panchangamKuligaiRow.text = TamilFormatter.formatWindow(p.kuligai, use24h)

        val shoolamLbl = YaazhLabels.pickCompact(ctx, "சூலம்", getString(R.string.yaazh_shoolam))
        binding.panchangamShoolamRow.setTextColor(palette.mutedTextColor)
        binding.panchangamShoolamRow.text = "$shoolamLbl: ${YaazhThemeHelper.formatBilingual(ctx, p.shoolam)}"

        val chandraLbl = YaazhLabels.pickCompact(ctx, "சந்திராஷ்டமம்", getString(R.string.yaazh_chandrashtamam))
        binding.panchangamChandrashtamamRow.setTextColor(palette.mutedTextColor)
        binding.panchangamChandrashtamamRow.text =
            "$chandraLbl: ${YaazhThemeHelper.formatBilingual(ctx, p.chandrashtamamRasi)}"
    }

    private fun renderSpecialSection(info: TamilDayInfo, palette: YaazhThemeHelper.HeritagePalette) {
        val ctx = requireContext()
        binding.panchangamSpecialHeader.setTextColor(palette.primaryColor)
        binding.panchangamSpecialHeader.text = YaazhLabels.pickCompact(
            ctx,
            "இன்றைய சிறப்பு",
            getString(R.string.yaazh_todays_special)
        )
        val specialObs = info.observances.firstOrNull { !it.isGovtHoliday && it.virathamType == null }
            ?: info.observances.firstOrNull()
        val specialRes = when {
            specialObs != null -> YaazhOccasionArtworkRegistry.resolve(specialObs).illustrationRes
            info.isSubhaMuhurtham -> YaazhOccasionArtworkRegistry.resolveMuhurtham(true).illustrationRes
            else -> null
        }
        if (specialRes != null) {
            YaazhArtworkHelper.applyOccasionArtwork(binding.panchangamSpecialIcon, specialRes)
        } else {
            YaazhArtworkHelper.applyCutoutIcon(binding.panchangamSpecialIcon, R.drawable.art_yaazh_peacock)
        }
        val lines = ArrayList<String>()
        if (info.isSubhaMuhurtham) {
            lines.add("✦ சுப முகூர்த்தம் (Subha Muhurtham): ${info.muhurthamNote}")
        }
        info.observances.forEach { obs ->
            val symbol = obs.virathamType?.badgeSymbol ?: "•"
            lines.add("$symbol ${YaazhThemeHelper.formatBilingual(ctx, obs.title)} — ${obs.description.ta}")
        }
        binding.panchangamSpecialBody.setTextColor(palette.textColor)
        binding.panchangamSpecialBody.text = if (lines.isEmpty()) {
            "வழக்கமான சுப நாள் / Regular day"
        } else {
            lines.joinToString("\n")
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        const val ARG_DAY_CODE = "arg_day_code"
    }
}
