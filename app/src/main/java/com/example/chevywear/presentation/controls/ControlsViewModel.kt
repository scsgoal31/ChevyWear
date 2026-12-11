package com.example.chevywear.presentation.controls

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.chevywear.data.local.SettingsStore
import com.example.chevywear.data.repository.VehicleRepo
import com.example.chevywear.domain.model.ApiResult
import com.example.chevywear.domain.model.VehicleCommand
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class CommandFeedback(
    val isSuccess: Boolean,
    val message: String,
)

data class ControlsUiState(
    val isConfigured: Boolean = true,
    val activeCommand: VehicleCommand? = null,
    val pendingConfirmation: VehicleCommand? = null,
    val remoteStartActive: Boolean = false,
    val alertActive: Boolean = false,
    val fuelLevelPercent: Int? = null,
    val lastCommandMessage: String? = null,
    val lastErrorMessage: String? = null,
    val feedbackDialog: CommandFeedback? = null,
) {
    val isBusy: Boolean
        get() = activeCommand != null
}

class ControlsViewModel(
    private val repository: VehicleRepo,
    private val settingsStore: SettingsStore,
) : ViewModel() {

    private val activeCommand = MutableStateFlow<VehicleCommand?>(null)
    private val pendingConfirmation = MutableStateFlow<VehicleCommand?>(null)
    private val lastErrorMessage = MutableStateFlow<String?>(null)
    private val feedbackDialog = MutableStateFlow<CommandFeedback?>(null)

    private data class TransientState(
        val activeCommand: VehicleCommand?,
        val pendingConfirmation: VehicleCommand?,
        val lastErrorMessage: String?,
        val feedbackDialog: CommandFeedback?,
    )

    private val transientState = combine(
        activeCommand,
        pendingConfirmation,
        lastErrorMessage,
        feedbackDialog,
    ) { active, pending, error, feedback ->
        TransientState(active, pending, error, feedback)
    }

    val uiState: StateFlow<ControlsUiState> = combine(
        repository.cachedState,
        settingsStore.settings,
        transientState,
    ) { cached, settings, transient ->
        ControlsUiState(
            isConfigured = settings.isUrlValid && settings.hasToken,
            activeCommand = transient.activeCommand,
            pendingConfirmation = transient.pendingConfirmation,
            remoteStartActive = cached.remoteStartActive,
            alertActive = cached.alertActive,
            fuelLevelPercent = cached.status?.fuelLevelPercent,
            lastCommandMessage = cached.lastCommandMessage,
            lastErrorMessage = transient.lastErrorMessage,
            feedbackDialog = transient.feedbackDialog,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ControlsUiState(
            isConfigured = settingsStore.currentSettings().let { it.isUrlValid && it.hasToken },
            remoteStartActive = repository.cachedState.value.remoteStartActive,
            alertActive = repository.cachedState.value.alertActive,
            fuelLevelPercent = repository.cachedState.value.status?.fuelLevelPercent,
            lastCommandMessage = repository.cachedState.value.lastCommandMessage,
        ),
    )

    fun onCommandClicked(command: VehicleCommand) {
        if (activeCommand.value != null) return
        if (command.requiresConfirmation) {
            pendingConfirmation.value = command
        } else {
            execute(command)
        }
    }

    fun requestExternalConfirmation(command: VehicleCommand) {
        if (activeCommand.value != null) return
        pendingConfirmation.value = command
    }

    fun onConfirmPendingCommand() {
        val command = pendingConfirmation.value ?: return
        pendingConfirmation.value = null
        execute(command)
    }

    fun onDismissConfirmation() {
        pendingConfirmation.value = null
    }

    fun onDismissFeedback() {
        feedbackDialog.value = null
    }

    private fun execute(command: VehicleCommand) {
        if (activeCommand.value != null) return
        viewModelScope.launch {
            activeCommand.value = command
            lastErrorMessage.value = null
            try {
                when (val result = repository.executeCommand(command)) {
                    is ApiResult.Success -> {
                        feedbackDialog.value = CommandFeedback(
                            isSuccess = true,
                            message = command.successLabel,
                        )
                    }
                    is ApiResult.Error -> {
                        lastErrorMessage.value = result.message
                        feedbackDialog.value = CommandFeedback(
                            isSuccess = false,
                            message = "Failed",
                        )
                    }
                }
            } finally {
                activeCommand.value = null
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
                return ControlsViewModel(
                    repository = repository,
                    settingsStore = settingsStore,
                ) as T
            }
        }
    }
}
