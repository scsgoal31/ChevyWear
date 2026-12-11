package com.example.chevywear.complication

import android.app.PendingIntent
import android.content.Intent
import android.graphics.drawable.Icon
import androidx.wear.watchface.complications.data.ComplicationData
import androidx.wear.watchface.complications.data.ComplicationType
import androidx.wear.watchface.complications.data.LongTextComplicationData
import androidx.wear.watchface.complications.data.MonochromaticImage
import androidx.wear.watchface.complications.data.PlainComplicationText
import androidx.wear.watchface.complications.data.RangedValueComplicationData
import androidx.wear.watchface.complications.data.ShortTextComplicationData
import androidx.wear.watchface.complications.datasource.ComplicationRequest
import androidx.wear.watchface.complications.datasource.SuspendingComplicationDataSourceService
import com.example.chevywear.ChevyWearApplication
import com.example.chevywear.R
import com.example.chevywear.domain.model.ApiResult
import com.example.chevywear.domain.model.VehicleStatus
import com.example.chevywear.presentation.MainActivity
import com.example.chevywear.presentation.PAGE_STATUS

/**
 * Watch face complication data source displaying the Silverado's fuel level
 * as a ranged gauge (`RANGED_VALUE`), compact percentage (`SHORT_TEXT`), or fuel + range (`LONG_TEXT`).
 */
class FuelComplicationService : SuspendingComplicationDataSourceService() {

    override fun getPreviewData(type: ComplicationType): ComplicationData? {
        val sample = VehicleStatus(
            fuelLevelPercent = 74,
            fuelRangeMiles = 280,
        )
        return buildComplicationData(
            type = type,
            status = sample,
            tapAction = null,
        )
    }

    override suspend fun onComplicationRequest(request: ComplicationRequest): ComplicationData? {
        val container = (applicationContext as? ChevyWearApplication)?.container
            ?: return getPreviewData(request.complicationType)

        val settings = container.settingsStore.awaitLoadedSettings()
        val cached = container.vehicleCache.awaitLoadedState()

        val status = if (
            settings.isUrlValid &&
            settings.hasToken &&
            FuelComplicationFormatter.shouldRefreshCache(
                fetchedAtEpochMillis = cached.fetchedAtEpochMillis,
                nowEpochMillis = System.currentTimeMillis(),
            )
        ) {
            when (val fresh = container.vehicleRepository.refreshDiagnostics()) {
                is ApiResult.Success -> fresh.data
                is ApiResult.Error -> cached.status
            }
        } else {
            cached.status
        }

        return buildComplicationData(
            type = request.complicationType,
            status = status,
            tapAction = createOpenStatusPendingIntent(),
        )
    }

    private fun buildComplicationData(
        type: ComplicationType,
        status: VehicleStatus?,
        tapAction: PendingIntent?,
    ): ComplicationData? {
        val fuelPct = status?.fuelLevelPercent
        val shortText = FuelComplicationFormatter.formatShortText(fuelPct)
        val longText = FuelComplicationFormatter.formatLongText(status)
        val contentDescription = PlainComplicationText.Builder(
            getString(R.string.complication_fuel_content_desc) + ": " + shortText,
        ).build()

        val fuelIcon = MonochromaticImage.Builder(
            Icon.createWithResource(this, R.drawable.ic_fuel_pump),
        ).build()

        return when (type) {
            ComplicationType.RANGED_VALUE -> {
                RangedValueComplicationData.Builder(
                    value = FuelComplicationFormatter.rangedValue(fuelPct),
                    min = 0f,
                    max = 100f,
                    contentDescription = contentDescription,
                )
                    .setText(PlainComplicationText.Builder(shortText).build())
                    .setMonochromaticImage(fuelIcon)
                    .setTapAction(tapAction)
                    .build()
            }

            ComplicationType.SHORT_TEXT -> {
                ShortTextComplicationData.Builder(
                    text = PlainComplicationText.Builder(shortText).build(),
                    contentDescription = contentDescription,
                )
                    .setMonochromaticImage(fuelIcon)
                    .setTapAction(tapAction)
                    .build()
            }

            ComplicationType.LONG_TEXT -> {
                LongTextComplicationData.Builder(
                    text = PlainComplicationText.Builder(longText).build(),
                    contentDescription = contentDescription,
                )
                    .setMonochromaticImage(fuelIcon)
                    .setTapAction(tapAction)
                    .build()
            }

            else -> null
        }
    }

    private fun createOpenStatusPendingIntent(): PendingIntent {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MainActivity.EXTRA_INITIAL_PAGE, PAGE_STATUS)
        }
        return PendingIntent.getActivity(
            this,
            REQUEST_CODE_OPEN_STATUS,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    companion object {
        private const val REQUEST_CODE_OPEN_STATUS = 3001
    }
}
