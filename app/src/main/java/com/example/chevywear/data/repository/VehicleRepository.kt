package com.example.chevywear.data.repository

import com.example.chevywear.data.local.VehicleCache
import com.example.chevywear.data.remote.OnStarApiClient
import com.example.chevywear.domain.model.ApiResult
import com.example.chevywear.domain.model.CachedVehicleState
import com.example.chevywear.domain.model.VehicleCommand
import com.example.chevywear.domain.model.VehicleStatus
import kotlinx.coroutines.flow.StateFlow

interface VehicleRepo {
    val cachedState: StateFlow<CachedVehicleState>
    suspend fun refreshDiagnostics(): ApiResult<VehicleStatus>
    suspend fun executeCommand(command: VehicleCommand): ApiResult<Unit>
}

class VehicleRepository(
    private val apiClient: OnStarApiClient,
    private val cache: VehicleCache,
    private val onStatusRefreshed: suspend () -> Unit = {},
    private val onCommandCompleted: suspend () -> Unit = {},
    private val clock: () -> Long = System::currentTimeMillis,
) : VehicleRepo {

    override val cachedState: StateFlow<CachedVehicleState> = cache.state

    override suspend fun refreshDiagnostics(): ApiResult<VehicleStatus> {
        val result = apiClient.getDiagnostics()
        if (result is ApiResult.Success) {
            cache.saveStatus(result.data, clock())
            onStatusRefreshed()
        }
        return result
    }

    override suspend fun executeCommand(command: VehicleCommand): ApiResult<Unit> {
        val result = when (command) {
            VehicleCommand.REMOTE_START -> apiClient.remoteStart()
            VehicleCommand.CANCEL_START -> apiClient.cancelRemoteStart()
            VehicleCommand.LOCK -> apiClient.lock()
            VehicleCommand.UNLOCK -> apiClient.unlock()
            VehicleCommand.HORN_LIGHTS -> apiClient.alert()
            VehicleCommand.CANCEL_ALERT -> apiClient.cancelAlert()
        }
        if (result is ApiResult.Success) {
            cache.saveCommandOutcome(command, clock())
            onCommandCompleted()
        }
        return result
    }
}
