package com.example.chevywear.presentation.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.chevywear.data.local.SettingsStore
import com.example.chevywear.data.remote.OnStarApiClient
import com.example.chevywear.domain.model.ConnectionTestResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class FeedbackDialogState(
    val isSuccess: Boolean,
    val message: String,
)

data class SettingsUiState(
    val baseUrl: String = "",
    val maskedToken: String = "",
    val isUrlValid: Boolean = false,
    val hasToken: Boolean = false,
    val isTestingConnection: Boolean = false,
    val connectionResult: ConnectionTestResult? = null,
    val feedbackDialog: FeedbackDialogState? = null,
)

class SettingsViewModel(
    private val settingsStore: SettingsStore,
    private val apiClient: OnStarApiClient,
) : ViewModel() {

    private val isTesting = MutableStateFlow(false)
    private val connectionResult = MutableStateFlow<ConnectionTestResult?>(null)
    private val feedbackDialog = MutableStateFlow<FeedbackDialogState?>(null)

    val uiState: StateFlow<SettingsUiState> = combine(
        settingsStore.settings,
        isTesting,
        connectionResult,
        feedbackDialog,
    ) { settings, testing, result, dialog ->
        SettingsUiState(
            baseUrl = settings.normalizedBaseUrl,
            maskedToken = settings.maskedToken,
            isUrlValid = settings.isUrlValid,
            hasToken = settings.hasToken,
            isTestingConnection = testing,
            connectionResult = result,
            feedbackDialog = dialog,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = settingsStore.currentSettings().let { current ->
            SettingsUiState(
                baseUrl = current.normalizedBaseUrl,
                maskedToken = current.maskedToken,
                isUrlValid = current.isUrlValid,
                hasToken = current.hasToken,
            )
        },
    )

    fun onBaseUrlEntered(rawUrl: String) {
        viewModelScope.launch {
            settingsStore.updateBaseUrl(rawUrl)
            connectionResult.value = null
        }
    }

    fun onTokenEntered(rawToken: String) {
        viewModelScope.launch {
            settingsStore.updateApiKey(rawToken)
            connectionResult.value = null
        }
    }

    fun onResetDefaults() {
        viewModelScope.launch {
            settingsStore.resetToDefaults()
            connectionResult.value = null
        }
    }

    fun onTestConnection() {
        if (isTesting.value) return
        viewModelScope.launch {
            isTesting.value = true
            connectionResult.value = null
            try {
                val result = apiClient.verifyConnection()
                connectionResult.value = result
                val ok = result.serverReachable && result.authVerified
                feedbackDialog.value = FeedbackDialogState(
                    isSuccess = ok,
                    message = if (ok) "Connected" else "Check Config",
                )
            } finally {
                isTesting.value = false
            }
        }
    }

    fun onDismissFeedbackDialog() {
        feedbackDialog.value = null
    }

    companion object {
        fun factory(
            settingsStore: SettingsStore,
            apiClient: OnStarApiClient,
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return SettingsViewModel(
                    settingsStore = settingsStore,
                    apiClient = apiClient,
                ) as T
            }
        }
    }
}
