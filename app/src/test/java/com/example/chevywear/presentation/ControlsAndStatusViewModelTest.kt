package com.example.chevywear.presentation

import com.example.chevywear.data.local.SettingsStore
import com.example.chevywear.data.repository.VehicleRepo
import com.example.chevywear.domain.model.ApiResult
import com.example.chevywear.domain.model.BackendSettings
import com.example.chevywear.domain.model.CachedVehicleState
import com.example.chevywear.domain.model.VehicleCommand
import com.example.chevywear.domain.model.VehicleStatus
import com.example.chevywear.presentation.controls.ControlsViewModel
import com.example.chevywear.presentation.status.StatusViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ControlsAndStatusViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `remote start requires confirmation before executing`() = runTest(testDispatcher) {
        val repo = FakeVehicleRepo()
        val settings = FakeSettingsStore()
        val vm = ControlsViewModel(repo, settings)
        val collector = startCollecting(vm.uiState)

        vm.onCommandClicked(VehicleCommand.REMOTE_START)
        advanceUntilIdle()

        assertEquals(VehicleCommand.REMOTE_START, vm.uiState.value.pendingConfirmation)
        assertTrue(repo.executedCommands.isEmpty())

        vm.onConfirmPendingCommand()
        advanceUntilIdle()

        assertNull(vm.uiState.value.pendingConfirmation)
        assertEquals(listOf(VehicleCommand.REMOTE_START), repo.executedCommands)
        assertTrue(vm.uiState.value.remoteStartActive)
        assertEquals(true, vm.uiState.value.feedbackDialog?.isSuccess)
        assertEquals("Engine Started", vm.uiState.value.feedbackDialog?.message)

        collector.cancel()
    }

    @Test
    fun `lock executes immediately and surfaces error on failure`() = runTest(testDispatcher) {
        val repo = FakeVehicleRepo().apply {
            nextCommandResult = ApiResult.Error("Command Timeout", httpCode = 500)
        }
        val vm = ControlsViewModel(repo, FakeSettingsStore())
        val collector = startCollecting(vm.uiState)

        vm.onCommandClicked(VehicleCommand.LOCK)
        advanceUntilIdle()

        assertEquals(listOf(VehicleCommand.LOCK), repo.executedCommands)
        assertEquals("Command Timeout", vm.uiState.value.lastErrorMessage)
        assertEquals(false, vm.uiState.value.feedbackDialog?.isSuccess)

        collector.cancel()
    }

    @Test
    fun `status refresh updates cached status and preserves cache on later error`() = runTest(testDispatcher) {
        val sampleStatus = VehicleStatus(fuelLevelPercent = 74, oilLifePercent = 63, odometerMiles = 12450.0)
        val repo = FakeVehicleRepo().apply {
            nextDiagnosticsResult = ApiResult.Success(sampleStatus)
        }
        val vm = StatusViewModel(repo, FakeSettingsStore())
        val collector = startCollecting(vm.uiState)

        vm.onRefresh()
        advanceUntilIdle()

        assertFalse(vm.uiState.value.isRefreshing)
        assertEquals(74, vm.uiState.value.status?.fuelLevelPercent)
        assertNull(vm.uiState.value.errorMessage)

        repo.nextDiagnosticsResult = ApiResult.Error("Network error")
        vm.onRefresh()
        advanceUntilIdle()

        assertEquals("Network error", vm.uiState.value.errorMessage)
        assertEquals(74, vm.uiState.value.status?.fuelLevelPercent)

        collector.cancel()
    }

    private fun <T> TestScope.startCollecting(flow: StateFlow<T>) = backgroundScope.launch {
        flow.collect {}
    }

    private class FakeSettingsStore : SettingsStore {
        private val _settings = MutableStateFlow(
            BackendSettings(
                baseUrl = "https://onstar.example.com",
                apiKey = "test-token",
            )
        )
        override val settings: StateFlow<BackendSettings> = _settings
        override fun currentSettings(): BackendSettings = _settings.value
        override suspend fun awaitLoadedSettings(): BackendSettings = _settings.value
        override suspend fun updateBaseUrl(rawUrl: String) {
            _settings.value = _settings.value.copy(baseUrl = rawUrl)
        }
        override suspend fun updateApiKey(rawToken: String) {
            _settings.value = _settings.value.copy(apiKey = rawToken)
        }
        override suspend fun resetToDefaults() = Unit
    }

    private class FakeVehicleRepo : VehicleRepo {
        private val _cachedState = MutableStateFlow(CachedVehicleState())
        override val cachedState: StateFlow<CachedVehicleState> = _cachedState

        val executedCommands = mutableListOf<VehicleCommand>()
        var nextCommandResult: ApiResult<Unit> = ApiResult.Success(Unit)
        var nextDiagnosticsResult: ApiResult<VehicleStatus> = ApiResult.Success(VehicleStatus())

        override suspend fun refreshDiagnostics(): ApiResult<VehicleStatus> {
            val result = nextDiagnosticsResult
            if (result is ApiResult.Success) {
                _cachedState.value = _cachedState.value.copy(
                    status = result.data,
                    fetchedAtEpochMillis = 1_700_000_000_000L,
                )
            }
            return result
        }

        override suspend fun executeCommand(command: VehicleCommand): ApiResult<Unit> {
            executedCommands.add(command)
            val result = nextCommandResult
            if (result is ApiResult.Success) {
                _cachedState.value = _cachedState.value.copy(
                    remoteStartActive = when (command) {
                        VehicleCommand.REMOTE_START -> true
                        VehicleCommand.CANCEL_START -> false
                        else -> _cachedState.value.remoteStartActive
                    },
                    alertActive = when (command) {
                        VehicleCommand.HORN_LIGHTS -> true
                        VehicleCommand.CANCEL_ALERT -> false
                        else -> _cachedState.value.alertActive
                    },
                    lastCommandMessage = command.successLabel,
                )
            }
            return result
        }
    }
}
