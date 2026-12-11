package com.example.chevywear.presentation.status

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.chevywear.data.local.SettingsStore
import com.example.chevywear.data.repository.VehicleRepo
import com.example.chevywear.domain.model.ApiResult
import com.example.chevywear.domain.model.VehicleStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class StatusUiState(
    val isConfigured: Boolean = true,
    val isRefreshing: Boolean = false,
    val status: VehicleStatus? = null,
    val fetchedAtEpochMillis: Long? = null,
    val errorMessage: String? = null,
)

class StatusViewModel(
    private val repository: VehicleRepo,
    private val settingsStore: SettingsStore,
) : ViewModel() {

    private val isRefreshing = MutableStateFlow(false)
    private val errorMessage = MutableStateFlow<String?>(null)

    val uiState: StateFlow<StatusUiState> = combine(
        repository.cachedState,
        settingsStore.settings,
        isRefreshing,
        errorMessage,
    ) { cached, settings, refreshing, error ->
        StatusUiState(
            isConfigured = settings.isUrlValid && settings.hasToken,
            isRefreshing = refreshing,
            status = cached.status,
            fetchedAtEpochMillis = cached.fetchedAtEpochMillis,
            errorMessage = error,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = StatusUiState(
            isConfigured = settingsStore.currentSettings().let { it.isUrlValid && it.hasToken },
            status = repository.cachedState.value.status,
            fetchedAtEpochMillis = repository.cachedState.value.fetchedAtEpochMillis,
        ),
    )

    fun onRefresh() {
        if (isRefreshing.value) return
        viewModelScope.launch {
            isRefreshing.value = true
            errorMessage.value = null
            try {
                when (val result = repository.refreshDiagnostics()) {
                    is ApiResult.Success -> Unit
                    is ApiResult.Error -> {
                        errorMessage.value = result.message
                    }
                }
            } finally {
                isRefreshing.value = false
            }
        }
    }

    companion object {
        fun factory(
            repository: VehicleRepo,
            settingsStore: SettingsStore,
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return StatusViewModel(
                    repository = repository,
                    settingsStore = settingsStore,
                ) as T
            }
        }
    }
}
