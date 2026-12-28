package org.fossify.calendar.tamil.ui

import android.app.DatePickerDialog
import android.os.Bundle
import android.widget.ArrayAdapter
import org.fossify.calendar.R
import org.fossify.calendar.activities.SimpleActivity
import org.fossify.calendar.databinding.ActivityYaazhDateConverterBinding
import org.fossify.calendar.tamil.data.CityRepository
import org.fossify.calendar.tamil.engine.PanchangamCalculator
import org.fossify.calendar.tamil.engine.TamilDateCalculator
import org.fossify.calendar.tamil.engine.TamilFormatter
import org.fossify.calendar.tamil.models.TamilConstants
import org.fossify.commons.extensions.viewBinding
import org.joda.time.LocalDate

class DateConverterActivity : SimpleActivity() {
    private val binding by viewBinding(ActivityYaazhDateConverterBinding::inflate)
    private var selectedGregDate = LocalDate.now()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(binding.root)
        title = getString(R.string.yaazh_date_converter)

        val palette = YaazhThemeHelper.getPalette(this)
        binding.converterScroll.setBackgroundColor(palette.backgroundColor)
        binding.converterTitle.setTextColor(palette.headingColor)
        binding.converterGregResult.setTextColor(palette.textColor)
        binding.converterTamilResult.setTextColor(palette.textColor)
        binding.converterTamilDayInput.setTextColor(palette.textColor)
        binding.converterTamilYearInput.setTextColor(palette.textColor)
        YaazhThemeHelper.styleCard(binding.converterGregCard, palette)
        YaazhThemeHelper.styleCard(binding.converterTamilCard, palette)

        val monthLabels = TamilConstants.TAMIL_MONTHS.map { "${it.ta} (${it.en})" }
        binding.converterTamilMonthSpinner.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            monthLabels
        )
        binding.converterTamilYearInput.setText(selectedGregDate.year.toString())

        binding.converterPickGregBtn.setOnClickListener {
            DatePickerDialog(
                this,
                { _, y, m, d ->
                    selectedGregDate = LocalDate(y, m + 1, d)
                    updateGregToTamil()
                },
                selectedGregDate.year,
                selectedGregDate.monthOfYear - 1,
                selectedGregDate.dayOfMonth
            ).show()
        }

        binding.converterToGregBtn.setOnClickListener {
            convertTamilToGreg()
        }

        updateGregToTamil()
    }

    private fun updateGregToTamil() {
        val city = CityRepository.getSelectedCity(this)
        val td = TamilDateCalculator.computeTamilDate(selectedGregDate, city)
        val pan = PanchangamCalculator.computePanchangam(selectedGregDate, city)
        binding.converterPickGregBtn.text = "%02d-%02d-%04d".format(
            selectedGregDate.dayOfMonth,
            selectedGregDate.monthOfYear,
            selectedGregDate.year
        )
        binding.converterGregResult.text =
            "${td.tamilYear.ta} (${td.tamilYear.en})\n" +
            "${td.month.ta} ${td.dayOfMonth} (${td.month.en} ${td.dayOfMonth})\n" +
            "${td.weekday.ta} • ${pan.tithi.name.ta} • ${pan.nakshatra.name.ta}"
    }

    private fun convertTamilToGreg() {
        val monthIdx = binding.converterTamilMonthSpinner.selectedItemPosition
        val day = binding.converterTamilDayInput.text.toString().toIntOrNull()?.coerceIn(1, MAX_TAMIL_DAY) ?: 1
        val anchorYear = binding.converterTamilYearInput.text.toString().toIntOrNull() ?: LocalDate.now().year
        val city = CityRepository.getSelectedCity(this)
        val greg = TamilFormatter.tamilToGregorian(monthIdx, day, anchorYear, city)
        binding.converterTamilResult.text = if (greg != null) {
            val td = TamilDateCalculator.computeTamilDate(greg, city)
            "%02d-%02d-%04d (%s • %s %d)".format(
                greg.dayOfMonth,
                greg.monthOfYear,
                greg.year,
                td.weekday.ta,
                td.month.ta,
                td.dayOfMonth
            )
        } else {
            getString(R.string.yaazh_converter_not_found)
        }
    }

    companion object {
        private const val MAX_TAMIL_DAY = 32
    }
}
