package com.example.chevywear.complication

import android.app.PendingIntent
import android.content.Intent
import android.graphics.drawable.Icon
import androidx.wear.watchface.complications.data.ComplicationData
import androidx.wear.watchface.complications.data.ComplicationType
import androidx.wear.watchface.complications.data.LongTextComplicationData
import androidx.wear.watchface.complications.data.MonochromaticImage
import androidx.wear.watchface.complications.data.MonochromaticImageComplicationData
import androidx.wear.watchface.complications.data.PlainComplicationText
import androidx.wear.watchface.complications.data.ShortTextComplicationData
import androidx.wear.watchface.complications.data.SmallImage
import androidx.wear.watchface.complications.data.SmallImageComplicationData
import androidx.wear.watchface.complications.data.SmallImageType
import androidx.wear.watchface.complications.datasource.ComplicationRequest
import androidx.wear.watchface.complications.datasource.SuspendingComplicationDataSourceService
import com.example.chevywear.ChevyWearApplication
import com.example.chevywear.R
import com.example.chevywear.presentation.MainActivity
import com.example.chevywear.presentation.PAGE_CONTROLS

/**
 * Watch face complication that launches ChevyWear directly to the 1-tap
 * "Start Silverado?" confirmation dialog. Uses zero background polling.
 */
class RemoteStartComplicationService : SuspendingComplicationDataSourceService() {

    override fun getPreviewData(type: ComplicationType): ComplicationData? =
        buildComplicationData(
            type = type,
            remoteStartActive = false,
            tapAction = null,
        )

    override suspend fun onComplicationRequest(request: ComplicationRequest): ComplicationData? {
        val cached = (applicationContext as? ChevyWearApplication)
            ?.container
            ?.vehicleCache
            ?.awaitLoadedState()

        return buildComplicationData(
            type = request.complicationType,
            remoteStartActive = cached?.remoteStartActive == true,
            tapAction = createConfirmStartPendingIntent(),
        )
    }

    private fun buildComplicationData(
        type: ComplicationType,
        remoteStartActive: Boolean,
        tapAction: PendingIntent?,
    ): ComplicationData? {
        val shortLabel = if (remoteStartActive) {
            getString(R.string.complication_start_short_running)
        } else {
            getString(R.string.complication_start_short_idle)
        }
        val longLabel = if (remoteStartActive) {
            getString(R.string.complication_start_long_running)
        } else {
            getString(R.string.complication_start_long_idle)
        }
        val contentDescription = PlainComplicationText.Builder(
            getString(R.string.complication_start_content_desc),
        ).build()

        val icon = Icon.createWithResource(this, R.drawable.ic_remote_start)
        val monoImage = MonochromaticImage.Builder(icon).build()
        val smallImage = SmallImage.Builder(icon, SmallImageType.ICON).build()

        return when (type) {
            ComplicationType.MONOCHROMATIC_IMAGE -> {
                MonochromaticImageComplicationData.Builder(
                    monochromaticImage = monoImage,
                    contentDescription = contentDescription,
                )
                    .setTapAction(tapAction)
                    .build()
            }

            ComplicationType.SMALL_IMAGE -> {
                SmallImageComplicationData.Builder(
                    smallImage = smallImage,
                    contentDescription = contentDescription,
                )
                    .setTapAction(tapAction)
                    .build()
            }

            ComplicationType.SHORT_TEXT -> {
                ShortTextComplicationData.Builder(
                    text = PlainComplicationText.Builder(shortLabel).build(),
                    contentDescription = contentDescription,
                )
                    .setMonochromaticImage(monoImage)
                    .setTapAction(tapAction)
                    .build()
            }

            ComplicationType.LONG_TEXT -> {
                LongTextComplicationData.Builder(
                    text = PlainComplicationText.Builder(longLabel).build(),
                    contentDescription = contentDescription,
                )
                    .setMonochromaticImage(monoImage)
                    .setTapAction(tapAction)
                    .build()
            }

            else -> null
        }
    }

    private fun createConfirmStartPendingIntent(): PendingIntent {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MainActivity.EXTRA_INITIAL_PAGE, PAGE_CONTROLS)
            putExtra(MainActivity.EXTRA_CONFIRM_START, true)
        }
        return PendingIntent.getActivity(
            this,
            REQUEST_CODE_START_COMPLICATION,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    companion object {
        private const val REQUEST_CODE_START_COMPLICATION = 3002
    }
}
