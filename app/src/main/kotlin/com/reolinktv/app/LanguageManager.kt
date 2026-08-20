package com.reolinktv.app

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat

/**
 * Per-app language handling backed by AppCompat's application-locales storage,
 * which also drives RTL layout direction automatically.
 */
object LanguageManager {

    const val EN = "en"
    const val AR = "ar"

    fun current(): String {
        val tags = AppCompatDelegate.getApplicationLocales().toLanguageTags()
        return if (tags.startsWith(AR)) AR else EN
    }

    fun set(tag: String) {
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(tag))
    }
}
