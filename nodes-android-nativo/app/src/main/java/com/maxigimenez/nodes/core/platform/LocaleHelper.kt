package com.maxigimenez.nodes.core.platform

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import com.maxigimenez.nodes.domain.model.AppLanguage

object LocaleHelper {
    fun applyLanguage(language: AppLanguage) {
        val appLocale = LocaleListCompat.forLanguageTags(language.languageTag)
        if (AppCompatDelegate.getApplicationLocales() != appLocale) {
            AppCompatDelegate.setApplicationLocales(appLocale)
        }
    }
}
