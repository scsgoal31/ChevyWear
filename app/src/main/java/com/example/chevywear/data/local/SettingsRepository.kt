package com.example.chevywear.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.chevywear.BuildConfig
import com.example.chevywear.data.remote.BackendConfigProvider
import com.example.chevywear.domain.model.BackendSettings
import com.example.chevywear.domain.model.normalizeBackendBaseUrl
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.io.IOException

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "chevy_wear_settings",
)

interface SettingsStore : BackendConfigProvider {
    val settings: StateFlow<BackendSettings>
    suspend fun awaitLoadedSettings(): BackendSettings
    suspend fun updateBaseUrl(rawUrl: String)
    suspend fun updateApiKey(rawToken: String)
    suspend fun resetToDefaults()
}

/**
 * Persists backend URL and bearer token overrides in Preferences DataStore,
 * falling back to `BuildConfig.DEFAULT_BASE_URL` and `BuildConfig.DEFAULT_API_KEY`
 * injected from `local.properties`.
 */
class SettingsRepository(
    private val dataStore: DataStore<Preferences>,
    scope: CoroutineScope,
    private val defaultBaseUrl: String = BuildConfig.DEFAULT_BASE_URL,
    private val defaultApiKey: String = BuildConfig.DEFAULT_API_KEY,
) : SettingsStore {

    constructor(
        context: Context,
        scope: CoroutineScope,
        defaultBaseUrl: String = BuildConfig.DEFAULT_BASE_URL,
        defaultApiKey: String = BuildConfig.DEFAULT_API_KEY,
    ) : this(
        dataStore = context.applicationContext.settingsDataStore,
        scope = scope,
        defaultBaseUrl = defaultBaseUrl,
        defaultApiKey = defaultApiKey,
    )

    private val defaultSettings = BackendSettings(
        baseUrl = normalizeBackendBaseUrl(defaultBaseUrl),
        apiKey = defaultApiKey.trim(),
    )

    private val _settings = MutableStateFlow(defaultSettings)
    override val settings: StateFlow<BackendSettings> = _settings.asStateFlow()

    init {
        scope.launch {
            dataStore.data
                .catch { e ->
                    if (e !is IOException) throw e
                }
                .map(::toBackendSettings)
                .collect { loaded ->
                    _settings.value = loaded
                }
        }
    }

    override fun currentSettings(): BackendSettings = _settings.value

    override suspend fun awaitLoadedSettings(): BackendSettings {
        val loaded = toBackendSettings(dataStore.data.first())
        _settings.value = loaded
        return loaded
    }

    override suspend fun updateBaseUrl(rawUrl: String) {
        val normalized = normalizeBackendBaseUrl(rawUrl)
        _settings.value = _settings.value.copy(baseUrl = normalized)
        dataStore.edit { prefs ->
            prefs[KEY_BASE_URL] = normalized
        }
    }

    override suspend fun updateApiKey(rawToken: String) {
        val trimmed = rawToken.trim()
        _settings.value = _settings.value.copy(apiKey = trimmed)
        dataStore.edit { prefs ->
            prefs[KEY_API_KEY] = trimmed
        }
    }

    override suspend fun resetToDefaults() {
        _settings.value = defaultSettings
        dataStore.edit { prefs ->
            prefs.remove(KEY_BASE_URL)
            prefs.remove(KEY_API_KEY)
        }
    }

    private fun toBackendSettings(prefs: Preferences): BackendSettings {
        val url = prefs[KEY_BASE_URL] ?: defaultSettings.baseUrl
        val token = prefs[KEY_API_KEY] ?: defaultSettings.apiKey
        return BackendSettings(
            baseUrl = url,
            apiKey = token,
        )
    }

    companion object {
        private val KEY_BASE_URL = stringPreferencesKey("backend_base_url")
        private val KEY_API_KEY = stringPreferencesKey("backend_api_key")
    }
}
