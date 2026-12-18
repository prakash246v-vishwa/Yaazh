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
                    renderInfo(info, city.nameEn, city.timeZoneId)
                }
            }
        }
    }

    private fun renderInfo(info: TamilDayInfo, cityName: String, tzId: String) {
        val ctx = requireContext()
        val palette = YaazhThemeHelper.getPalette(ctx)
        val use24h = ctx.config.use24HourFormat
        val td = info.tamilDate
        val p = info.panchangam

        binding.panchangamScroll.setBackgroundColor(palette.backgroundColor)
        YaazhThemeHelper.styleCard(binding.panchangamLimbsCard, palette)
        YaazhThemeHelper.styleCard(binding.panchangamTimingsCard, palette)
        YaazhThemeHelper.styleCard(binding.panchangamSpecialCard, palette)

        binding.panchangamGregorianTitle.text = "%02d-%02d-%04d • %s".format(
            info.gregorianDay,
            info.gregorianMonth,
            info.gregorianYear,
            YaazhThemeHelper.formatBilingual(ctx, td.weekday)
        )
        binding.panchangamTamilSubtitle.text =
            "${td.tamilYear.ta} • ${td.month.ta} ${td.dayOfMonth} (${td.month.en} ${td.dayOfMonth})"
        binding.panchangamCityChip.text = "📍 $cityName"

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

        binding.panchangamLimbsHeader.setTextColor(palette.primaryColor)
        binding.panchangamTithiRow.setTextColor(palette.textColor)
        binding.panchangamTithiRow.text =
            "${getString(R.string.yaazh_tithi)}: ${YaazhThemeHelper.formatBilingual(ctx, p.paksha)} — " +
            "${YaazhThemeHelper.formatBilingual(ctx, p.tithi.name)} (until $tithiEnd)"

        binding.panchangamNakshatraRow.setTextColor(palette.textColor)
        binding.panchangamNakshatraRow.text =
            "${getString(R.string.yaazh_nakshatra)}: ${YaazhThemeHelper.formatBilingual(ctx, p.nakshatra.name)} " +
            "(Padam ${p.nakshatraPadam}, until $nakEnd)"

        binding.panchangamYogamRow.setTextColor(palette.textColor)
        binding.panchangamYogamRow.text =
            "${getString(R.string.yaazh_yogam)}: " +
            "${YaazhThemeHelper.formatBilingual(ctx, p.yogam.name)} (until $yogaEnd)"

        binding.panchangamKaranamRow.setTextColor(palette.textColor)
        binding.panchangamKaranamRow.text =
            "${getString(R.string.yaazh_karanam)}: ${YaazhThemeHelper.formatBilingual(ctx, p.karanam.name)} " +
            "(until $karEnd)"

        binding.panchangamRasiRow.setTextColor(palette.mutedTextColor)
        binding.panchangamRasiRow.text =
            "சூரிய ராசி / Sun: ${YaazhThemeHelper.formatBilingual(ctx, p.sunRasi)}  |  " +
            "சந்திர ராசி / Moon: ${YaazhThemeHelper.formatBilingual(ctx, p.moonRasi)}"
    }

    private fun renderTimingsSection(
        p: PanchangamInfo,
        palette: YaazhThemeHelper.HeritagePalette,
        use24h: Boolean,
    ) {
        val ctx = requireContext()
        val sunriseStr = TamilFormatter.formatMinutesOfDay(p.sunriseMinutes, use24h)
        val sunsetStr = TamilFormatter.formatMinutesOfDay(p.sunsetMinutes, use24h)
        binding.panchangamSunRow.setTextColor(palette.primaryColor)
        binding.panchangamSunRow.text =
            "☀ ${getString(R.string.yaazh_sunrise)}: $sunriseStr    🌇 ${getString(R.string.yaazh_sunset)}: $sunsetStr"

        binding.panchangamNallaNeramRow.setTextColor(palette.textColor)
        binding.panchangamNallaNeramRow.text =
            "${getString(R.string.yaazh_nalla_neram)}: ${TamilFormatter.formatWindow(p.nallaNeramMorning, use24h)}, " +
            TamilFormatter.formatWindow(p.nallaNeramEvening, use24h)

        binding.panchangamGowriRow.setTextColor(palette.textColor)
        binding.panchangamGowriRow.text =
            "${getString(R.string.yaazh_gowri_nalla_neram)}: " +
            "${TamilFormatter.formatWindow(p.gowriMorning, use24h)}, " +
            TamilFormatter.formatWindow(p.gowriEvening, use24h)

        binding.panchangamRahuRow.setTextColor(palette.textColor)
        binding.panchangamRahuRow.text =
            "${getString(R.string.yaazh_rahu_kalam)}: ${TamilFormatter.formatWindow(p.rahuKalam, use24h)}"

        binding.panchangamYamaRow.setTextColor(palette.textColor)
        binding.panchangamYamaRow.text =
            "${getString(R.string.yaazh_yamagandam)}: ${TamilFormatter.formatWindow(p.yamagandam, use24h)}"

        binding.panchangamKuligaiRow.setTextColor(palette.textColor)
        binding.panchangamKuligaiRow.text =
            "${getString(R.string.yaazh_kuligai)}: ${TamilFormatter.formatWindow(p.kuligai, use24h)}"

        binding.panchangamShoolamRow.setTextColor(palette.mutedTextColor)
        binding.panchangamShoolamRow.text =
            "${getString(R.string.yaazh_shoolam)}: ${YaazhThemeHelper.formatBilingual(ctx, p.shoolam)}"

        binding.panchangamChandrashtamamRow.setTextColor(palette.mutedTextColor)
        binding.panchangamChandrashtamamRow.text =
            "${getString(R.string.yaazh_chandrashtamam)}: " +
            YaazhThemeHelper.formatBilingual(ctx, p.chandrashtamamRasi)
    }

    private fun renderSpecialSection(info: TamilDayInfo, palette: YaazhThemeHelper.HeritagePalette) {
        val ctx = requireContext()
        binding.panchangamSpecialHeader.setTextColor(palette.primaryColor)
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
