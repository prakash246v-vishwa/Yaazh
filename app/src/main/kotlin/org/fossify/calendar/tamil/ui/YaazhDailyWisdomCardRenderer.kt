@file:Suppress("MagicNumber")

package org.fossify.calendar.tamil.ui

import android.content.Context
import android.content.Intent
import org.fossify.calendar.databinding.FragmentYaazhPanchangamBinding
import org.fossify.calendar.extensions.config
import org.fossify.calendar.tamil.engine.TamilDailyWisdomEngine
import org.fossify.calendar.tamil.models.PanchangamInfo
import org.fossify.calendar.tamil.models.TamilConstants
import org.joda.time.LocalDate
import java.util.Calendar

internal object YaazhDailyWisdomCardRenderer {
    fun bind(
        ctx: Context,
        binding: FragmentYaazhPanchangamBinding,
        palette: YaazhThemeHelper.HeritagePalette,
        date: LocalDate,
        panchangam: PanchangamInfo,
        kuralOffset: Int,
        onNextKural: () -> Unit,
        onRasiChanged: () -> Unit,
    ) {
        YaazhThemeHelper.styleCard(binding.panchangamWisdomCard, palette)
        binding.panchangamWisdomHeader.text = YaazhLabels.pickUi(
            ctx,
            tamil = "📜 இன்றைய திருக்குறள் & சுப ஓரை",
            friendly = "📜 திருக்குறள் & சுப ஓரை (Daily Wisdom)",
            english = "📜 Daily Thirukkural & Planetary Hora"
        )
        binding.panchangamWisdomHeader.setTextColor(palette.headingColor)

        val kural = TamilDailyWisdomEngine.kuralForDay(date, kuralOffset)
        binding.panchangamKuralMeta.text = YaazhLabels.pickCompact(
            ctx,
            "குறள் ${kural.number} • ${kural.chapterTa}",
            "Kural #${kural.number}"
        )
        binding.panchangamKuralMeta.setTextColor(palette.accentColor)
        binding.panchangamKuralCouplet.text = kural.couplet
        binding.panchangamKuralCouplet.setTextColor(palette.textColor)
        binding.panchangamKuralMeaning.text = if (YaazhLabels.isEnglishOnly(ctx)) {
            kural.meaningEn
        } else {
            kural.meaningTa
        }
        binding.panchangamKuralMeaning.setTextColor(palette.mutedTextColor)

        YaazhThemeHelper.stylePill(binding.panchangamKuralNextBtn, palette, 14f)
        binding.panchangamKuralNextBtn.setTextColor(palette.pillTextColor)
        binding.panchangamKuralNextBtn.text = YaazhLabels.pickUi(
            ctx, "அடுத்த குறள் ↻", "Next ↻", "Next ↻"
        )
        binding.panchangamKuralNextBtn.setOnClickListener { onNextKural() }

        YaazhThemeHelper.stylePill(binding.panchangamKuralShareBtn, palette, 14f)
        binding.panchangamKuralShareBtn.setTextColor(palette.pillTextColor)
        binding.panchangamKuralShareBtn.text = YaazhLabels.pickUi(
            ctx, "பகிர் ↗", "Share ↗", "Share ↗"
        )
        binding.panchangamKuralShareBtn.setOnClickListener {
            shareKural(ctx, kural)
        }

        val rasiStatus = TamilDailyWisdomEngine.evaluatePersonalRasi(ctx.config.userBirthRasiIdx, panchangam)
        YaazhThemeHelper.styleElevatedBox(binding.panchangamMyRasiRow, palette, 12f)
        if (rasiStatus != null) {
            val rasiTint = if (rasiStatus.isChandrashtamam) 0xFFB71C1C.toInt() else palette.headingColor
            binding.panchangamMyRasiRow.setTextColor(rasiTint)
            binding.panchangamMyRasiRow.text = if (YaazhLabels.isEnglishOnly(ctx)) {
                rasiStatus.messageEn
            } else {
                rasiStatus.messageTa
            }
        } else {
            binding.panchangamMyRasiRow.setTextColor(palette.headingColor)
            binding.panchangamMyRasiRow.text = YaazhLabels.pickUi(
                ctx,
                "🌟 என் ராசி தேர்வு செய் (சந்திராஷ்டமம் அறிய)",
                "🌟 My Rasi தேர்வு செய் (Chandrashtamam Check)",
                "🌟 Pick My Birth Rasi (Chandrashtamam Check)"
            )
        }
        binding.panchangamMyRasiRow.setOnClickListener {
            showRasiPicker(ctx, onRasiChanged)
        }

        val now = Calendar.getInstance()
        val minuteOfDay = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)
        val hora = TamilDailyWisdomEngine.currentHora(date.dayOfWeek, minuteOfDay)
        val horaInk = if (hora.isAuspicious) palette.headingColor else palette.mutedTextColor
        binding.panchangamHoraLine.setTextColor(horaInk)
        binding.panchangamHoraLine.text = if (YaazhLabels.isEnglishOnly(ctx)) {
            "🪐 Current Hora: ${hora.nameEn} — ${hora.tipEn}"
        } else {
            "🪐 இப்போதைய ஓரை: ${hora.nameTa} — ${hora.tipTa}"
        }
    }

    private fun shareKural(ctx: Context, kural: TamilDailyWisdomEngine.KuralEntry) {
        val text = "📜 திருக்குறள் #${kural.number} (${kural.chapterTa})\n\n" +
            "${kural.couplet}\n\n" +
            "பொருள்: ${kural.meaningTa}\n" +
            "Meaning: ${kural.meaningEn}\n\n— YAAZH Tamil Calendar"
        val share = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        ctx.startActivity(
            Intent.createChooser(share, YaazhLabels.pickUi(ctx, "திருக்குறள் பகிர்", "Share Kural", "Share Kural"))
        )
    }

    private fun showRasiPicker(ctx: Context, onChanged: () -> Unit) {
        val labels = ArrayList<String>(TamilConstants.RASIS.size + 1)
        labels.add(YaazhLabels.pickUi(ctx, "எதுவுமில்லை (நீக்கு)", "None (Clear)", "None (Clear)"))
        TamilConstants.RASIS.forEach { rasi ->
            labels.add(
                YaazhLabels.pickUi(ctx, rasi.ta, "${rasi.ta} (${rasi.en})", rasi.en)
            )
        }
        val currentSelection = (ctx.config.userBirthRasiIdx + 1).coerceIn(0, labels.lastIndex)
        val dlg = YaazhDialogHelper.builder(ctx)
            .setTitle(YaazhLabels.pickUi(ctx, "உங்கள் ராசி", "Select Your Rasi", "Select Birth Rasi"))
            .setSingleChoiceItems(labels.toTypedArray(), currentSelection) { d, which ->
                ctx.config.userBirthRasiIdx = which - 1
                d.dismiss()
                onChanged()
            }
            .setNegativeButton(android.R.string.cancel, null)
            .create()
        YaazhDialogHelper.showStyled(dlg, ctx)
    }
}
