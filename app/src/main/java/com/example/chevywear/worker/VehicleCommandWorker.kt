package com.example.chevywear.worker

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.OutOfQuotaPolicy
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.example.chevywear.ChevyWearApplication
import com.example.chevywear.domain.model.ApiResult
import com.example.chevywear.domain.model.VehicleCommand
import com.example.chevywear.widget.SurfaceUpdater

/**
 * Executes long-running synchronous OnStar vehicle commands (15-45s, up to 120s timeout)
 * safely outside BroadcastReceiver limits when triggered from the Wear OS 7 Glance Widget.
 */
class VehicleCommandWorker(
    appContext: Context,
    workerParams: WorkerParameters,
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val commandName = inputData.getString(KEY_COMMAND) ?: return Result.failure()
        val command = runCatching { VehicleCommand.valueOf(commandName) }.getOrNull()
            ?: return Result.failure()

        val container = (applicationContext as ChevyWearApplication).container
        container.settingsStore.awaitLoadedSettings()
        container.vehicleCache.setWidgetActionStatus(
            pendingAction = command.inProgressLabel,
            lastStatus = null,
        )
        SurfaceUpdater.requestWidgetUpdate(applicationContext)

        return when (val result = container.vehicleRepository.executeCommand(command)) {
            is ApiResult.Success -> {
                // VehicleRepository already persisted success status and requested widget refresh.
                Result.success()
            }
            is ApiResult.Error -> {
                container.vehicleCache.setWidgetActionStatus(
                    pendingAction = null,
                    lastStatus = result.message,
                )
                SurfaceUpdater.requestWidgetUpdate(applicationContext)
                Result.failure(workDataOf(KEY_ERROR to result.message))
            }
        }
    }

    companion object {
        const val KEY_COMMAND = "vehicle_command"
        const val KEY_ERROR = "vehicle_error"
        private const val UNIQUE_WORK_PREFIX = "chevy_widget_command_"

        fun enqueue(context: Context, command: VehicleCommand) {
            val request = OneTimeWorkRequestBuilder<VehicleCommandWorker>()
                .setInputData(workDataOf(KEY_COMMAND to command.name))
                .setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
                .setConstraints(
                    Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.CONNECTED)
                        .build(),
                )
                .build()

            WorkManager.getInstance(context.applicationContext)
                .enqueueUniqueWork(
                    "$UNIQUE_WORK_PREFIX${command.name}",
                    ExistingWorkPolicy.KEEP,
                    request,
                )
        }
    }
}
