package com.example.chevywear.di

import android.content.Context
import com.example.chevywear.data.local.SettingsRepository
import com.example.chevywear.data.local.SettingsStore
import com.example.chevywear.data.local.VehicleCache
import com.example.chevywear.data.local.VehicleCacheStore
import com.example.chevywear.data.remote.OnStarApiClient
import com.example.chevywear.data.repository.VehicleRepo
import com.example.chevywear.data.repository.VehicleRepository
import com.example.chevywear.widget.SurfaceUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class AppContainer(context: Context) {

    private val appContext = context.applicationContext

    val appScope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val settingsStore: SettingsStore = SettingsRepository(
        context = appContext,
        scope = appScope,
    )

    val apiClient: OnStarApiClient = OnStarApiClient(
        configProvider = settingsStore,
    )

    val vehicleCache: VehicleCache = VehicleCacheStore(
        context = appContext,
        scope = appScope,
    )

    val vehicleRepository: VehicleRepo = VehicleRepository(
        apiClient = apiClient,
        cache = vehicleCache,
        onStatusRefreshed = {
            SurfaceUpdater.requestComplicationUpdate(appContext)
        },
        onCommandCompleted = {
            SurfaceUpdater.requestWidgetUpdate(appContext)
            SurfaceUpdater.requestStartComplicationUpdate(appContext)
        },
    )
}
