package com.example.chevywear.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.chevywear.domain.model.CachedVehicleState
import com.example.chevywear.domain.model.VehicleCommand
import com.example.chevywear.domain.model.VehicleStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import java.io.IOException

private val Context.vehicleCacheDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "chevy_vehicle_cache",
)

interface VehicleCache {
    val state: StateFlow<CachedVehicleState>
    suspend fun awaitLoadedState(): CachedVehicleState
    suspend fun saveStatus(status: VehicleStatus, fetchedAtEpochMillis: Long)
    suspend fun saveCommandOutcome(command: VehicleCommand, timestampEpochMillis: Long)
    suspend fun setWidgetActionStatus(pendingAction: String?, lastStatus: String?)
}

/**
 * Shared local cache for vehicle diagnostics and recent command state.
 * Keeps the Status screen, Wear OS Widget, and Fuel Complication in sync across restarts.
 */
class VehicleCacheStore(
    private val dataStore: DataStore<Preferences>,
    scope: CoroutineScope,
) : VehicleCache {

    constructor(context: Context, scope: CoroutineScope) : this(
        dataStore = context.applicationContext.vehicleCacheDataStore,
        scope = scope,
    )

    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
    }

    private val _state = MutableStateFlow(CachedVehicleState())
    override val state: StateFlow<CachedVehicleState> = _state.asStateFlow()

    init {
        scope.launch {
            dataStore.data
                .catch { e ->
                    if (e !is IOException) throw e
                }
                .map(::toCachedState)
                .collect { loaded ->
                    _state.value = loaded
                }
        }
    }

    override suspend fun awaitLoadedState(): CachedVehicleState {
        val loaded = toCachedState(dataStore.data.first())
        _state.value = loaded
        return loaded
    }

    override suspend fun saveStatus(status: VehicleStatus, fetchedAtEpochMillis: Long) {
        val updated = _state.value.copy(
            status = status,
            fetchedAtEpochMillis = fetchedAtEpochMillis,
        )
        _state.value = updated
        dataStore.edit { prefs ->
            prefs[KEY_STATUS_JSON] = json.encodeToString(status)
            prefs[KEY_FETCHED_AT] = fetchedAtEpochMillis
        }
    }

    override suspend fun saveCommandOutcome(command: VehicleCommand, timestampEpochMillis: Long) {
        val remoteStartActive = when (command) {
            VehicleCommand.REMOTE_START -> true
            VehicleCommand.CANCEL_START -> false
            else -> _state.value.remoteStartActive
        }
        val alertActive = when (command) {
            VehicleCommand.HORN_LIGHTS -> true
            VehicleCommand.CANCEL_ALERT -> false
            else -> _state.value.alertActive
        }

        val updated = _state.value.copy(
            remoteStartActive = remoteStartActive,
            alertActive = alertActive,
            lastCommandMessage = command.successLabel,
            lastCommandAtEpochMillis = timestampEpochMillis,
            pendingWidgetAction = null,
            lastWidgetStatus = command.successLabel,
        )
        _state.value = updated
        dataStore.edit { prefs ->
            prefs[KEY_REMOTE_START_ACTIVE] = remoteStartActive
            prefs[KEY_ALERT_ACTIVE] = alertActive
            prefs[KEY_LAST_COMMAND_MSG] = command.successLabel
            prefs[KEY_LAST_COMMAND_AT] = timestampEpochMillis
            prefs.remove(KEY_PENDING_WIDGET_ACTION)
            prefs[KEY_LAST_WIDGET_STATUS] = command.successLabel
        }
    }

    override suspend fun setWidgetActionStatus(pendingAction: String?, lastStatus: String?) {
        val updated = _state.value.copy(
            pendingWidgetAction = pendingAction,
            lastWidgetStatus = lastStatus ?: _state.value.lastWidgetStatus,
        )
        _state.value = updated
        dataStore.edit { prefs ->
            if (pendingAction != null) {
                prefs[KEY_PENDING_WIDGET_ACTION] = pendingAction
            } else {
                prefs.remove(KEY_PENDING_WIDGET_ACTION)
            }
            if (lastStatus != null) {
                prefs[KEY_LAST_WIDGET_STATUS] = lastStatus
            }
        }
    }

    private fun toCachedState(prefs: Preferences): CachedVehicleState {
        val status = prefs[KEY_STATUS_JSON]?.let { encoded ->
            try {
                json.decodeFromString<VehicleStatus>(encoded)
            } catch (_: Exception) {
                null
            }
        }
        return CachedVehicleState(
            status = status,
            fetchedAtEpochMillis = prefs[KEY_FETCHED_AT],
            remoteStartActive = prefs[KEY_REMOTE_START_ACTIVE] ?: false,
            alertActive = prefs[KEY_ALERT_ACTIVE] ?: false,
            lastCommandMessage = prefs[KEY_LAST_COMMAND_MSG],
            lastCommandAtEpochMillis = prefs[KEY_LAST_COMMAND_AT],
            pendingWidgetAction = prefs[KEY_PENDING_WIDGET_ACTION],
            lastWidgetStatus = prefs[KEY_LAST_WIDGET_STATUS],
        )
    }

    companion object {
        private val KEY_STATUS_JSON = stringPreferencesKey("status_json")
        private val KEY_FETCHED_AT = longPreferencesKey("fetched_at_millis")
        private val KEY_REMOTE_START_ACTIVE = booleanPreferencesKey("remote_start_active")
        private val KEY_ALERT_ACTIVE = booleanPreferencesKey("alert_active")
        private val KEY_LAST_COMMAND_MSG = stringPreferencesKey("last_command_msg")
        private val KEY_LAST_COMMAND_AT = longPreferencesKey("last_command_at_millis")
        private val KEY_PENDING_WIDGET_ACTION = stringPreferencesKey("pending_widget_action")
        private val KEY_LAST_WIDGET_STATUS = stringPreferencesKey("last_widget_status")
    }
}
