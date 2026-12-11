package com.example.chevywear.presentation.status

import android.text.format.DateUtils
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberOverscrollEffect
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalScrollCaptureInProgress
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.AppScaffold
import androidx.wear.compose.material3.CardDefaults
import androidx.wear.compose.material3.CircularProgressIndicator
import androidx.wear.compose.material3.EdgeButton
import androidx.wear.compose.material3.LinearProgressIndicator
import androidx.wear.compose.material3.ListHeader
import androidx.wear.compose.material3.ListHeaderDefaults
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.ScrollIndicator
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.TitleCard
import androidx.wear.compose.material3.lazy.rememberTransformationSpec
import androidx.wear.compose.material3.lazy.transformedHeight
import androidx.wear.compose.ui.tooling.preview.WearPreviewDevices
import androidx.wear.compose.ui.tooling.preview.WearPreviewFontScales
import com.example.chevywear.R
import com.example.chevywear.domain.model.TirePressures
import com.example.chevywear.domain.model.TireReading
import com.example.chevywear.domain.model.VehicleStatus
import com.example.chevywear.presentation.theme.ChevyWearTheme
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun StatusRoute(
    viewModel: StatusViewModel,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    StatusScreen(
        uiState = uiState,
        onRefreshClick = viewModel::onRefresh,
        onOpenSettings = onOpenSettings,
        modifier = modifier,
    )
}

@Composable
fun StatusScreen(
    uiState: StatusUiState,
    onRefreshClick: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberTransformingLazyColumnState()
    val transformationSpec = rememberTransformationSpec()

    ScreenScaffold(
        modifier = modifier,
        scrollState = listState,
        scrollIndicator = {
            if (!LocalScrollCaptureInProgress.current) {
                ScrollIndicator(state = listState)
            }
        },
        edgeButton = {
            EdgeButton(
                onClick = onRefreshClick,
                enabled = uiState.isConfigured && !uiState.isRefreshing,
                modifier = Modifier.scrollable(
                    state = listState,
                    orientation = Orientation.Vertical,
                    reverseDirection = true,
                    overscrollEffect = rememberOverscrollEffect(),
                ),
            ) {
                Text(
                    text = if (uiState.isRefreshing) {
                        stringResource(R.string.status_refreshing)
                    } else {
                        stringResource(R.string.status_refresh)
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        },
    ) { contentPadding ->
        Box(modifier = Modifier.fillMaxSize()) {
            TransformingLazyColumn(
                modifier = Modifier.fillMaxSize(),
                state = listState,
                contentPadding = contentPadding,
            ) {
                item {
                    ListHeader(
                        modifier = Modifier
                            .fillMaxWidth()
                            .transformedHeight(this, transformationSpec)
                            .minimumVerticalContentPadding(ListHeaderDefaults.minimumTopListContentPadding),
                        transformation = SurfaceTransformation(transformationSpec),
                    ) {
                        Text(
                            text = stringResource(R.string.status_title),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                if (!uiState.isConfigured) {
                    item {
                        TitleCard(
                            onClick = onOpenSettings,
                            modifier = Modifier
                                .fillMaxWidth()
                                .transformedHeight(this, transformationSpec)
                                .minimumVerticalContentPadding(CardDefaults.minimumVerticalListContentPadding),
                            transformation = SurfaceTransformation(transformationSpec),
                            title = {
                                Text(
                                    text = stringResource(R.string.controls_not_configured_title),
                                    color = MaterialTheme.colorScheme.error,
                                )
                            },
                        ) {
                            Text(
                                text = stringResource(R.string.controls_not_configured_body),
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                }

                if (uiState.errorMessage != null) {
                    item {
                        TitleCard(
                            onClick = onRefreshClick,
                            enabled = uiState.isConfigured && !uiState.isRefreshing,
                            modifier = Modifier
                                .fillMaxWidth()
                                .transformedHeight(this, transformationSpec)
                                .minimumVerticalContentPadding(CardDefaults.minimumVerticalListContentPadding),
                            transformation = SurfaceTransformation(transformationSpec),
                            title = {
                                Text(
                                    text = stringResource(R.string.status_error_title),
                                    color = MaterialTheme.colorScheme.error,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                        ) {
                            Text(
                                text = uiState.errorMessage,
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                val status = uiState.status
                if (status == null) {
                    item {
                        TitleCard(
                            onClick = onRefreshClick,
                            enabled = uiState.isConfigured && !uiState.isRefreshing,
                            modifier = Modifier
                                .fillMaxWidth()
                                .transformedHeight(this, transformationSpec)
                                .minimumVerticalContentPadding(CardDefaults.minimumVerticalListContentPadding),
                            transformation = SurfaceTransformation(transformationSpec),
                            title = {
                                Text(
                                    text = if (uiState.isRefreshing) {
                                        stringResource(R.string.status_refreshing)
                                    } else {
                                        stringResource(R.string.status_empty_title)
                                    },
                                )
                            },
                        ) {
                            Text(
                                text = if (uiState.isRefreshing) {
                                    stringResource(R.string.controls_waiting_truck)
                                } else {
                                    stringResource(R.string.status_empty_body)
                                },
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                } else {
                    item {
                        val fuelPct = status.fuelLevelPercent
                        val fuelFraction = ((fuelPct ?: 0) / 100f).coerceIn(0f, 1f)
                        val isLowFuel = fuelPct != null && fuelPct <= 15

                        TitleCard(
                            onClick = onRefreshClick,
                            enabled = uiState.isConfigured && !uiState.isRefreshing,
                            modifier = Modifier
                                .fillMaxWidth()
                                .transformedHeight(this, transformationSpec)
                                .minimumVerticalContentPadding(CardDefaults.minimumVerticalListContentPadding),
                            transformation = SurfaceTransformation(transformationSpec),
                            title = {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(text = stringResource(R.string.status_fuel_title))
                                    Text(
                                        text = fuelPct?.let { "$it%" }
                                            ?: stringResource(R.string.status_unavailable),
                                        color = if (isLowFuel) {
                                            MaterialTheme.colorScheme.error
                                        } else {
                                            MaterialTheme.colorScheme.primary
                                        },
                                    )
                                }
                            },
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                if (fuelPct != null) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    LinearProgressIndicator(
                                        progress = { fuelFraction },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .semantics(mergeDescendants = true) {
                                                progressBarRangeInfo = ProgressBarRangeInfo(
                                                    current = fuelFraction,
                                                    range = 0f..1f,
                                                )
                                            },
                                    )
                                }
                                if (status.fuelRangeMiles != null) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = stringResource(
                                            R.string.status_range_format,
                                            status.fuelRangeMiles,
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                    )
                                }
                            }
                        }
                    }

                    item {
                        val oilPct = status.oilLifePercent
                        val oilFraction = ((oilPct ?: 0) / 100f).coerceIn(0f, 1f)
                        val isLowOil = oilPct != null && oilPct <= 15

                        TitleCard(
                            onClick = onRefreshClick,
                            enabled = uiState.isConfigured && !uiState.isRefreshing,
                            modifier = Modifier
                                .fillMaxWidth()
                                .transformedHeight(this, transformationSpec)
                                .minimumVerticalContentPadding(CardDefaults.minimumVerticalListContentPadding),
                            transformation = SurfaceTransformation(transformationSpec),
                            title = {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(text = stringResource(R.string.status_oil_title))
                                    Text(
                                        text = oilPct?.let { "$it%" }
                                            ?: stringResource(R.string.status_unavailable),
                                        color = if (isLowOil) {
                                            MaterialTheme.colorScheme.error
                                        } else {
                                            MaterialTheme.colorScheme.primary
                                        },
                                    )
                                }
                            },
                        ) {
                            if (oilPct != null) {
                                Spacer(modifier = Modifier.height(4.dp))
                                LinearProgressIndicator(
                                    progress = { oilFraction },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .semantics(mergeDescendants = true) {
                                            progressBarRangeInfo = ProgressBarRangeInfo(
                                                current = oilFraction,
                                                range = 0f..1f,
                                            )
                                        },
                                )
                            }
                        }
                    }

                    item {
                        TitleCard(
                            onClick = onRefreshClick,
                            enabled = uiState.isConfigured && !uiState.isRefreshing,
                            modifier = Modifier
                                .fillMaxWidth()
                                .transformedHeight(this, transformationSpec)
                                .minimumVerticalContentPadding(CardDefaults.minimumVerticalListContentPadding),
                            transformation = SurfaceTransformation(transformationSpec),
                            title = {
                                Text(text = stringResource(R.string.status_tires_title))
                            },
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    TireCell(
                                        position = stringResource(R.string.status_tire_fl),
                                        reading = status.tirePressures.frontLeft,
                                    )
                                    TireCell(
                                        position = stringResource(R.string.status_tire_fr),
                                        reading = status.tirePressures.frontRight,
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    TireCell(
                                        position = stringResource(R.string.status_tire_rl),
                                        reading = status.tirePressures.rearLeft,
                                    )
                                    TireCell(
                                        position = stringResource(R.string.status_tire_rr),
                                        reading = status.tirePressures.rearRight,
                                    )
                                }
                            }
                        }
                    }

                    item {
                        val odometerText = status.odometerMiles?.let { miles ->
                            val formatted = NumberFormat.getIntegerInstance(Locale.getDefault())
                                .format(miles.roundToInt())
                            "$formatted ${stringResource(R.string.status_miles_unit)}"
                        } ?: stringResource(R.string.status_unavailable)

                        val updatedText = uiState.fetchedAtEpochMillis?.let { millis ->
                            val relative = DateUtils.getRelativeTimeSpanString(
                                millis,
                                System.currentTimeMillis(),
                                DateUtils.MINUTE_IN_MILLIS,
                                DateUtils.FORMAT_ABBREV_RELATIVE,
                            ).toString()
                            stringResource(R.string.status_updated_prefix, relative)
                        }

                        TitleCard(
                            onClick = onRefreshClick,
                            enabled = uiState.isConfigured && !uiState.isRefreshing,
                            modifier = Modifier
                                .fillMaxWidth()
                                .transformedHeight(this, transformationSpec)
                                .minimumVerticalContentPadding(CardDefaults.minimumVerticalListContentPadding),
                            transformation = SurfaceTransformation(transformationSpec),
                            title = {
                                Text(text = stringResource(R.string.status_odometer_title))
                            },
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = odometerText,
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                if (updatedText != null) {
                                    Text(
                                        text = updatedText,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (uiState.isRefreshing) {
                CircularProgressIndicator(
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }
}

@Composable
private fun TireCell(
    position: String,
    reading: TireReading?,
) {
    val psiText = reading?.pressurePsi?.let { psi ->
        "${psi.roundToInt()} ${stringResource(R.string.status_psi_unit)}"
    } ?: stringResource(R.string.status_unavailable)

    val isWarning = reading?.statusColor.equals("YELLOW", ignoreCase = true) ||
        reading?.statusColor.equals("RED", ignoreCase = true) ||
        reading?.status.orEmpty().contains("LOW", ignoreCase = true)

    Text(
        text = "$position: $psiText",
        style = MaterialTheme.typography.bodySmall,
        color = if (isWarning) {
            MaterialTheme.colorScheme.error
        } else {
            MaterialTheme.colorScheme.onSurface
        },
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

@WearPreviewDevices
@WearPreviewFontScales
@Composable
private fun StatusScreenPreview() {
    ChevyWearTheme {
        AppScaffold {
            StatusScreen(
                uiState = StatusUiState(
                    isConfigured = true,
                    status = VehicleStatus(
                        fuelLevelPercent = 74,
                        fuelRangeMiles = 280,
                        oilLifePercent = 63,
                        odometerMiles = 12450.0,
                        tirePressures = TirePressures(
                            frontLeft = TireReading(36.0, "NORMAL", "GREEN"),
                            frontRight = TireReading(36.0, "NORMAL", "GREEN"),
                            rearLeft = TireReading(30.0, "LOW", "YELLOW"),
                            rearRight = TireReading(36.0, "NORMAL", "GREEN"),
                        ),
                    ),
                    fetchedAtEpochMillis = System.currentTimeMillis() - 180_000L,
                ),
                onRefreshClick = {},
                onOpenSettings = {},
            )
        }
    }
}
