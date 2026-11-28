package com.maxigimenez.nodes.domain.repository

import com.maxigimenez.nodes.domain.model.AppLanguage
import com.maxigimenez.nodes.domain.model.AppSettings
import com.maxigimenez.nodes.domain.model.AppTheme
import com.maxigimenez.nodes.domain.model.FontScaleOption
import kotlinx.coroutines.flow.Flow

interface SettingsRepository {
    val appSettings: Flow<AppSettings>
    suspend fun setLanguage(language: AppLanguage)
    suspend fun setTheme(theme: AppTheme)
    suspend fun setFontSize(fontSize: FontScaleOption)
}
