package org.fossify.calendar.tamil.ui

import android.content.Context
import android.content.res.Configuration
import java.util.Locale
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import org.fossify.calendar.extensions.config
import org.fossify.calendar.helpers.TAMIL_LANG_ENGLISH_ONLY

/**
 * Keeps the whole app UI aligned with the YAAZH language preference.
 *
 * Tamil-first is the default, so TAMIL_ONLY and BILINGUAL use Tamil resources
 * (bilingual labels add English secondary text through YaazhLabels). Only the
 * explicit English-only mode switches to English resources.
 */
object YaazhLocaleHelper {
    private const val LOCALE_TAMIL = "ta"
    private const val LOCALE_ENGLISH = "en"

    fun wrapContext(base: Context): Context {
        val desired = if (base.config.tamilLanguageMode == TAMIL_LANG_ENGLISH_ONLY) {
            LOCALE_ENGLISH
        } else {
            LOCALE_TAMIL
        }
        return wrapWithLocale(base, desired)
    }

    private fun wrapWithLocale(base: Context, languageTag: String): Context {
        val locale = Locale.forLanguageTag(languageTag)
        Locale.setDefault(locale)
        val configuration = Configuration(base.resources.configuration)
        configuration.setLocale(locale)
        return base.createConfigurationContext(configuration)
    }

    fun applyAppLocale(context: Context) {
        val desired = if (context.config.tamilLanguageMode == TAMIL_LANG_ENGLISH_ONLY) {
            LOCALE_ENGLISH
        } else {
            LOCALE_TAMIL
        }
        val current = AppCompatDelegate.getApplicationLocales()
        if (current.isEmpty || current.toLanguageTags() != desired) {
            AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(desired))
        }
    }
}
