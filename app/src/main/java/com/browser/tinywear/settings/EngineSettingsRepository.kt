package com.browser.tinywear.settings

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.browser.tinywear.engine.EngineType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.engineDataStore by preferencesDataStore(name = "engine_settings")

/**
 * 内核选择持久化（DataStore Preferences）。默认系统 WebView。
 */
object EngineSettingsRepository {

    private val KEY_ENGINE = stringPreferencesKey("browser_engine")

    fun engineTypeFlow(context: Context): Flow<EngineType> =
        context.engineDataStore.data.map { preferences ->
            runCatching {
                EngineType.valueOf(preferences[KEY_ENGINE] ?: EngineType.WEBVIEW.name)
            }.getOrDefault(EngineType.WEBVIEW)
        }

    suspend fun setEngine(context: Context, type: EngineType) {
        context.engineDataStore.edit { preferences ->
            preferences[KEY_ENGINE] = type.name
        }
    }
}
