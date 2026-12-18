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
        binding.moreAttributionText.setTextColor(palette.mutedTextColor)
        val city = CityRepository.getSelectedCity(ctx)
        binding.moreCityPickerBtn.text = "📍 ${city.nameTa} (${city.nameEn})"
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
