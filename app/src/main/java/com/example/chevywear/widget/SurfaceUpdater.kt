package com.example.chevywear.widget

import android.content.ComponentName
import android.content.Context
import android.util.Log
import androidx.wear.watchface.complications.datasource.ComplicationDataSourceUpdateRequester
import com.example.chevywear.complication.FuelComplicationService
import com.example.chevywear.complication.RemoteStartComplicationService
import kotlinx.coroutines.CancellationException

/**
 * Coordinates updates to Wear OS system surfaces (Glance Wear Widget and Complications)
 * whenever vehicle status or remote command state changes.
 */
object SurfaceUpdater {

    private const val TAG = "SurfaceUpdater"

    suspend fun requestWidgetUpdate(context: Context) {
        try {
            SilveradoWidget().triggerUpdateAll(context.applicationContext)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Log.w(TAG, "Unable to trigger widget update", e)
        }
    }

    fun requestComplicationUpdate(context: Context) {
        requestComplicationUpdate(context, FuelComplicationService::class.java)
        requestComplicationUpdate(context, RemoteStartComplicationService::class.java)
    }

    fun requestStartComplicationUpdate(context: Context) {
        requestComplicationUpdate(context, RemoteStartComplicationService::class.java)
    }

    private fun requestComplicationUpdate(context: Context, serviceClass: Class<*>) {
        try {
            val appContext = context.applicationContext
            ComplicationDataSourceUpdateRequester.create(
                context = appContext,
                complicationDataSourceComponent = ComponentName(appContext, serviceClass),
            ).requestUpdateAll()
        } catch (e: Exception) {
            Log.w(TAG, "Unable to trigger complication update for ${serviceClass.simpleName}", e)
        }
    }

    suspend fun requestAllSurfaceUpdates(context: Context) {
        requestWidgetUpdate(context)
        requestComplicationUpdate(context)
    }
}
