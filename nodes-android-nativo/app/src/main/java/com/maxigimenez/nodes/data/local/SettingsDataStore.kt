package com.maxigimenez.nodes.data.local

import android.content.Context
import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.maxigimenez.nodes.domain.model.AppLanguage
import com.maxigimenez.nodes.domain.model.AppSettings
import com.maxigimenez.nodes.domain.model.AppTheme
import com.maxigimenez.nodes.domain.model.FontScaleOption
import com.maxigimenez.nodes.domain.repository.SettingsRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

private val Context.nodesSettingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "app_settings"
)

@Singleton
class SettingsDataStore @Inject constructor(
    @param:ApplicationContext private val context: Context
) : SettingsRepository {

    private val dataStore: DataStore<Preferences>
        get() = context.nodesSettingsDataStore

    override val appSettings: Flow<AppSettings> = dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                Log.e(TAG, "Error leyendo preferencias", exception)
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { preferences ->
            AppSettings(
                theme = AppTheme.fromStorage(preferences[KEY_THEME]),
                language = AppLanguage.fromStorage(preferences[KEY_LANGUAGE]),
                fontSize = FontScaleOption.fromIndex(preferences[KEY_FONT_SIZE])
            )
        }

    override suspend fun setLanguage(language: AppLanguage) {
        dataStore.edit { it[KEY_LANGUAGE] = language.storageKey }
    }

    override suspend fun setTheme(theme: AppTheme) {
        dataStore.edit { it[KEY_THEME] = theme.storageKey }
    }

    override suspend fun setFontSize(fontSize: FontScaleOption) {
        dataStore.edit { it[KEY_FONT_SIZE] = fontSize.index }
    }

    private companion object {
        const val TAG = "SettingsDataStore"
        val KEY_LANGUAGE = stringPreferencesKey("key_language")
        val KEY_THEME = stringPreferencesKey("key_theme")
        val KEY_FONT_SIZE = intPreferencesKey("key_font_size")
    }
}
