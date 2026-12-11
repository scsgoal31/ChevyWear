package com.example.chevywear.widget

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.chevywear.ChevyWearApplication
import com.example.chevywear.domain.model.VehicleCommand
import com.example.chevywear.worker.VehicleCommandWorker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Receives background action PendingIntents from [SilveradoWidget] (e.g., Lock),
 * immediately updates the widget to show an in-progress label, and hands off the
 * synchronous OnStar API call to [VehicleCommandWorker].
 */
class VehicleActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_LOCK_VEHICLE) return

        val pendingResult = goAsync()
        val appContext = context.applicationContext
        val container = (appContext as ChevyWearApplication).container

        CoroutineScope(Dispatchers.IO).launch {
            try {
                container.vehicleCache.setWidgetActionStatus(
                    pendingAction = VehicleCommand.LOCK.inProgressLabel,
                    lastStatus = null,
                )
                SurfaceUpdater.requestWidgetUpdate(appContext)
                VehicleCommandWorker.enqueue(appContext, VehicleCommand.LOCK)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_LOCK_VEHICLE = "com.example.chevywear.action.LOCK_VEHICLE"
    }
}
