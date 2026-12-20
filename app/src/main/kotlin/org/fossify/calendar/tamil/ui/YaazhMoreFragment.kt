package org.fossify.calendar.tamil.ui

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import org.fossify.calendar.activities.ManageCalendarsActivity
import org.fossify.calendar.activities.SettingsActivity
import org.fossify.calendar.databinding.FragmentYaazhMoreBinding
import org.fossify.calendar.google.ui.GoogleSyncActivity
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
        binding.moreGoogleSyncBtn.setOnClickListener {
            startActivity(Intent(requireContext(), GoogleSyncActivity::class.java))
        }
        binding.moreSettingsBtn.setOnClickListener {
            startActivity(Intent(requireContext(), SettingsActivity::class.java))
        }
        binding.moreCustomizationBtn.setOnClickListener {
            startActivity(Intent(requireContext(), YaazhCustomizationActivity::class.java))
        }
        binding.moreDateConverterBtn.setOnClickListener {
            startActivity(Intent(requireContext(), DateConverterActivity::class.java))
        }
        binding.moreCityPickerBtn.setOnClickListener {
            activity?.let { act ->
                CityPickerDialog.show(act) { city ->
                    act.toast("${city.nameTa} (${city.nameEn})")
                }
            }
        }
        binding.moreManageCalendarsBtn.setOnClickListener {
            startActivity(Intent(requireContext(), ManageCalendarsActivity::class.java))
        }
    }

    override fun onResume() {
        super.onResume()
        val ctx = context ?: return
        val palette = YaazhThemeHelper.getPalette(ctx)
        binding.moreScroll.setBackgroundColor(palette.backgroundColor)
        YaazhArtworkHelper.applyBannerBackground(
            binding.moreHeroBanner,
            org.fossify.calendar.R.drawable.art_yaazh_month_header,
            topCornerDp = BANNER_CORNER_DP,
            bottomCornerDp = BANNER_CORNER_DP
        )
        YaazhArtworkHelper.applyCrest(binding.moreBrandCrest, org.fossify.calendar.R.drawable.art_yaazh_crest)
        val syncLbl = YaazhLabels.pickCompact(ctx, "Google Calendar ஒத்திசைவு", "Google Calendar Sync")
        binding.moreGoogleSyncBtn.text = syncLbl
        binding.moreSettingsBtn.text = YaazhLabels.pickCompact(ctx, "அமைப்புகள்", "Settings")
        binding.moreCustomizationBtn.text = YaazhLabels.pickCompact(ctx, "தோற்ற அமைப்புகள்", "Appearance Customization")
        binding.moreDateConverterBtn.text = YaazhLabels.pickCompact(ctx, "தமிழ் தேதி மாற்றி", "Tamil Date Converter")
        binding.moreManageCalendarsBtn.text = YaazhLabels.pickCompact(ctx, "காலண்டர் மேலாண்மை", "Manage Calendars")
        binding.moreAttributionText.setTextColor(palette.mutedTextColor)
        val city = CityRepository.getSelectedCity(ctx)
        binding.moreCityPickerBtn.text = "📍 ${city.nameTa} (${city.nameEn})"
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        private const val BANNER_CORNER_DP = 14f
    }
}
