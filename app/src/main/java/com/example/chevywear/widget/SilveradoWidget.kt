package com.example.chevywear.widget

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.compose.remote.creation.compose.action.rememberPendingIntentAction
import androidx.compose.remote.creation.compose.layout.RemoteAlignment
import androidx.compose.remote.creation.compose.layout.RemoteArrangement
import androidx.compose.remote.creation.compose.layout.RemoteBox
import androidx.compose.remote.creation.compose.layout.RemoteColumn
import androidx.compose.remote.creation.compose.layout.RemoteComposable
import androidx.compose.remote.creation.compose.layout.RemoteRow
import androidx.compose.remote.creation.compose.modifier.RemoteModifier
import androidx.compose.remote.creation.compose.modifier.background
import androidx.compose.remote.creation.compose.modifier.clickable
import androidx.compose.remote.creation.compose.modifier.fillMaxSize
import androidx.compose.remote.creation.compose.modifier.padding
import androidx.compose.remote.creation.compose.state.rc
import androidx.compose.remote.creation.compose.state.rdp
import androidx.compose.remote.creation.compose.state.rs
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.glance.wear.AssociateWithGlanceWearWidget
import androidx.glance.wear.GlanceWearWidget
import androidx.glance.wear.GlanceWearWidgetService
import androidx.glance.wear.WearWidgetData
import androidx.glance.wear.WearWidgetDocument
import androidx.glance.wear.core.ContainerInfo
import androidx.glance.wear.core.WearWidgetParams
import androidx.glance.wear.tooling.preview.RectangularAllWidgetPreviewParams
import androidx.glance.wear.tooling.preview.RoundAllWidgetPreviewParams
import androidx.glance.wear.tooling.preview.SquircleAllWidgetPreviewParams
import androidx.glance.wear.tooling.preview.WearWidgetPreview
import androidx.wear.compose.remote.material3.RemoteButton
import androidx.wear.compose.remote.material3.RemoteText
import com.example.chevywear.ChevyWearApplication
import com.example.chevywear.domain.model.CachedVehicleState
import com.example.chevywear.presentation.MainActivity
import com.example.chevywear.presentation.PAGE_CONTROLS

@AssociateWithGlanceWearWidget(SilveradoWidget::class)
class SilveradoWidgetService : GlanceWearWidgetService() {
    override val widget: GlanceWearWidget = SilveradoWidget()
}

class SilveradoWidget(
    private val previewState: CachedVehicleState = CachedVehicleState(),
) : GlanceWearWidget() {

    override suspend fun provideWidgetData(
        context: Context,
        params: WearWidgetParams,
    ): WearWidgetData {
        val state = (context.applicationContext as? ChevyWearApplication)
            ?.container
            ?.vehicleCache
            ?.awaitLoadedState()
            ?: previewState

        val isLarge = params.containerType != ContainerInfo.CONTAINER_TYPE_SMALL

        return WearWidgetDocument(
            background = {
                RemoteBox(
                    modifier = RemoteModifier
                        .fillMaxSize()
                        .background(Color(0xFF1C1B1F).rc),
                )
            },
        ) {
            SilveradoWidgetContent(
                isLarge = isLarge,
                pendingAction = state.pendingWidgetAction,
                lastStatus = state.lastWidgetStatus,
            )
        }
    }
}

@RemoteComposable
@Composable
fun SilveradoWidgetContent(
    isLarge: Boolean,
    pendingAction: String?,
    lastStatus: String?,
) {
    val openAppAction = rememberPendingIntentAction { ctx ->
        val intent = Intent(ctx, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MainActivity.EXTRA_INITIAL_PAGE, PAGE_CONTROLS)
        }
        PendingIntent.getActivity(
            ctx,
            REQUEST_CODE_OPEN_APP,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    val confirmStartAction = rememberPendingIntentAction { ctx ->
        val intent = Intent(ctx, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MainActivity.EXTRA_INITIAL_PAGE, PAGE_CONTROLS)
            putExtra(MainActivity.EXTRA_CONFIRM_START, true)
        }
        PendingIntent.getActivity(
            ctx,
            REQUEST_CODE_CONFIRM_START,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    val backgroundLockAction = rememberPendingIntentAction { ctx ->
        val intent = Intent(ctx, VehicleActionReceiver::class.java).apply {
            action = VehicleActionReceiver.ACTION_LOCK_VEHICLE
        }
        PendingIntent.getBroadcast(
            ctx,
            REQUEST_CODE_LOCK,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    val statusLine = pendingAction ?: lastStatus ?: "Quick Controls"
    val lockLabel = if (pendingAction != null) pendingAction else "Lock"

    RemoteColumn(
        modifier = RemoteModifier
            .fillMaxSize()
            .padding(if (isLarge) 12.rdp else 6.rdp),
        verticalArrangement = RemoteArrangement.Center,
        horizontalAlignment = RemoteAlignment.CenterHorizontally,
    ) {
        RemoteText(
            text = "Silverado".rs,
            color = Color(0xFFE6E1E5).rc,
            modifier = RemoteModifier
                .clickable(openAppAction)
                .padding(bottom = 4.rdp),
        )

        if (isLarge) {
            RemoteText(
                text = statusLine.rs,
                color = Color(0xFFD0BCFF).rc,
                modifier = RemoteModifier
                    .clickable(openAppAction)
                    .padding(bottom = 10.rdp),
            )
        }

        RemoteRow(
            horizontalArrangement = RemoteArrangement.spacedBy(8.rdp),
            verticalAlignment = RemoteAlignment.CenterVertically,
        ) {
            RemoteButton(onClick = confirmStartAction) {
                RemoteText(text = "Start".rs)
            }
            RemoteButton(onClick = backgroundLockAction) {
                RemoteText(text = lockLabel.rs)
            }
        }
    }
}

private const val REQUEST_CODE_OPEN_APP = 2001
private const val REQUEST_CODE_CONFIRM_START = 2002
private const val REQUEST_CODE_LOCK = 2003

private val previewSampleState = CachedVehicleState(
    lastWidgetStatus = "Doors Locked",
)

@Preview(
    name = "Squircle",
    device = "spec:width=1000dp,height=1000dp,dpi=320",
)
@Composable
fun SilveradoWidgetSquirclePreview(
    @PreviewParameter(SquircleAllWidgetPreviewParams::class)
    params: WearWidgetParams,
) {
    WearWidgetPreview(SilveradoWidget(previewSampleState), params)
}

@Preview(
    name = "Round",
    device = "spec:width=1000dp,height=1000dp,dpi=320",
)
@Composable
fun SilveradoWidgetRoundPreview(
    @PreviewParameter(RoundAllWidgetPreviewParams::class)
    params: WearWidgetParams,
) {
    WearWidgetPreview(SilveradoWidget(previewSampleState), params)
}

@Preview(
    name = "Widget Preview Asset",
    device = "spec:width=1000dp,height=1000dp,dpi=320",
)
@Composable
fun SilveradoWidgetCatalogPreview(
    @PreviewParameter(RectangularAllWidgetPreviewParams::class)
    params: WearWidgetParams,
) {
    WearWidgetPreview(SilveradoWidget(previewSampleState), params)
}
