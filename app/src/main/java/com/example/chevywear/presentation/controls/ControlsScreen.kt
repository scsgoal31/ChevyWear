package com.example.chevywear.presentation.controls

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalScrollCaptureInProgress
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.AlertDialog
import androidx.wear.compose.material3.AlertDialogDefaults
import androidx.wear.compose.material3.AppScaffold
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.ButtonGroup
import androidx.wear.compose.material3.CardDefaults
import androidx.wear.compose.material3.CircularProgressIndicator
import androidx.wear.compose.material3.ConfirmationDialogDefaults
import androidx.wear.compose.material3.FailureConfirmationDialog
import androidx.wear.compose.material3.FilledTonalButton
import androidx.wear.compose.material3.ListHeader
import androidx.wear.compose.material3.ListHeaderDefaults
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.OutlinedButton
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.ScrollIndicator
import androidx.wear.compose.material3.SuccessConfirmationDialog
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.TitleCard
import androidx.wear.compose.material3.confirmationDialogCurvedText
import androidx.wear.compose.material3.lazy.rememberTransformationSpec
import androidx.wear.compose.material3.lazy.transformedHeight
import androidx.wear.compose.ui.tooling.preview.WearPreviewDevices
import androidx.wear.compose.ui.tooling.preview.WearPreviewFontScales
import com.example.chevywear.R
import com.example.chevywear.domain.model.VehicleCommand
import com.example.chevywear.presentation.theme.ChevyWearTheme

@Composable
fun ControlsRoute(
    viewModel: ControlsViewModel,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    ControlsScreen(
        uiState = uiState,
        onCommandClick = viewModel::onCommandClicked,
        onConfirmCommand = viewModel::onConfirmPendingCommand,
        onDismissConfirmation = viewModel::onDismissConfirmation,
        onDismissFeedback = viewModel::onDismissFeedback,
        onOpenSettings = onOpenSettings,
        modifier = modifier,
    )
}

@Composable
fun ControlsScreen(
    uiState: ControlsUiState,
    onCommandClick: (VehicleCommand) -> Unit,
    onConfirmCommand: () -> Unit,
    onDismissConfirmation: () -> Unit,
    onDismissFeedback: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberTransformingLazyColumnState()
    val transformationSpec = rememberTransformationSpec()
    val controlsEnabled = uiState.isConfigured && !uiState.isBusy

    ScreenScaffold(
        modifier = modifier,
        scrollState = listState,
        scrollIndicator = {
            if (!LocalScrollCaptureInProgress.current) {
                ScrollIndicator(state = listState)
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
                    val headerText = uiState.fuelLevelPercent?.let { fuel ->
                        "${stringResource(R.string.controls_title)} • $fuel%"
                    } ?: stringResource(R.string.controls_title)

                    ListHeader(
                        modifier = Modifier
                            .fillMaxWidth()
                            .transformedHeight(this, transformationSpec)
                            .minimumVerticalContentPadding(ListHeaderDefaults.minimumTopListContentPadding),
                        transformation = SurfaceTransformation(transformationSpec),
                    ) {
                        Text(
                            text = headerText,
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
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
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

                if (uiState.activeCommand != null) {
                    item {
                        TitleCard(
                            onClick = {},
                            enabled = false,
                            modifier = Modifier
                                .fillMaxWidth()
                                .transformedHeight(this, transformationSpec)
                                .minimumVerticalContentPadding(CardDefaults.minimumVerticalListContentPadding),
                            transformation = SurfaceTransformation(transformationSpec),
                            title = {
                                Text(
                                    text = uiState.activeCommand.inProgressLabel,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                        ) {
                            Text(
                                text = stringResource(R.string.controls_waiting_truck),
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                }

                item {
                    Button(
                        onClick = { onCommandClick(VehicleCommand.REMOTE_START) },
                        enabled = controlsEnabled,
                        modifier = Modifier
                            .fillMaxWidth()
                            .transformedHeight(this, transformationSpec)
                            .minimumVerticalContentPadding(ButtonDefaults.minimumVerticalListContentPadding),
                        transformation = SurfaceTransformation(transformationSpec),
                        label = {
                            Text(
                                text = stringResource(R.string.controls_remote_start),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        secondaryLabel = {
                            Text(
                                text = if (uiState.remoteStartActive) {
                                    stringResource(R.string.controls_remote_start_running)
                                } else {
                                    stringResource(R.string.controls_remote_start_sub)
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                    )
                }

                item {
                    OutlinedButton(
                        onClick = { onCommandClick(VehicleCommand.CANCEL_START) },
                        enabled = controlsEnabled,
                        modifier = Modifier
                            .fillMaxWidth()
                            .transformedHeight(this, transformationSpec)
                            .minimumVerticalContentPadding(ButtonDefaults.minimumVerticalListContentPadding),
                        transformation = SurfaceTransformation(transformationSpec),
                        label = {
                            Text(
                                text = stringResource(R.string.controls_cancel_start),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                    )
                }

                item {
                    val lockInteraction = remember { MutableInteractionSource() }
                    val unlockInteraction = remember { MutableInteractionSource() }

                    ButtonGroup(
                        modifier = Modifier
                            .fillMaxWidth()
                            .transformedHeight(this, transformationSpec)
                            .minimumVerticalContentPadding(ButtonDefaults.minimumVerticalListContentPadding),
                    ) {
                        FilledTonalButton(
                            onClick = { onCommandClick(VehicleCommand.LOCK) },
                            enabled = controlsEnabled,
                            modifier = Modifier.animateWidth(lockInteraction),
                            interactionSource = lockInteraction,
                            transformation = SurfaceTransformation(transformationSpec),
                        ) {
                            Box(
                                modifier = Modifier.fillMaxWidth(),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = stringResource(R.string.controls_lock),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }

                        FilledTonalButton(
                            onClick = { onCommandClick(VehicleCommand.UNLOCK) },
                            enabled = controlsEnabled,
                            modifier = Modifier.animateWidth(unlockInteraction),
                            interactionSource = unlockInteraction,
                            transformation = SurfaceTransformation(transformationSpec),
                        ) {
                            Box(
                                modifier = Modifier.fillMaxWidth(),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = stringResource(R.string.controls_unlock),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }

                item {
                    FilledTonalButton(
                        onClick = { onCommandClick(VehicleCommand.HORN_LIGHTS) },
                        enabled = controlsEnabled,
                        modifier = Modifier
                            .fillMaxWidth()
                            .transformedHeight(this, transformationSpec)
                            .minimumVerticalContentPadding(ButtonDefaults.minimumVerticalListContentPadding),
                        transformation = SurfaceTransformation(transformationSpec),
                        label = {
                            Text(
                                text = stringResource(R.string.controls_horn_lights),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                    )
                }

                if (uiState.alertActive) {
                    item {
                        OutlinedButton(
                            onClick = { onCommandClick(VehicleCommand.CANCEL_ALERT) },
                            enabled = controlsEnabled,
                            modifier = Modifier
                                .fillMaxWidth()
                                .transformedHeight(this, transformationSpec)
                                .minimumVerticalContentPadding(ButtonDefaults.minimumVerticalListContentPadding),
                            transformation = SurfaceTransformation(transformationSpec),
                            label = {
                                Text(
                                    text = stringResource(R.string.controls_stop_alert),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                        )
                    }
                }

                if (uiState.lastErrorMessage != null) {
                    item {
                        TitleCard(
                            onClick = {},
                            enabled = false,
                            modifier = Modifier
                                .fillMaxWidth()
                                .transformedHeight(this, transformationSpec)
                                .minimumVerticalContentPadding(CardDefaults.minimumVerticalListContentPadding),
                            transformation = SurfaceTransformation(transformationSpec),
                            title = {
                                Text(
                                    text = stringResource(R.string.controls_last_error),
                                    color = MaterialTheme.colorScheme.error,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                        ) {
                            Text(
                                text = uiState.lastErrorMessage,
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            if (uiState.isBusy) {
                CircularProgressIndicator(
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }

    val pending = uiState.pendingConfirmation
    AlertDialog(
        visible = pending != null,
        onDismissRequest = onDismissConfirmation,
        title = {
            Text(
                text = when (pending) {
                    VehicleCommand.UNLOCK -> stringResource(R.string.controls_confirm_unlock_title)
                    else -> stringResource(R.string.controls_confirm_start_title)
                },
            )
        },
        text = {
            Text(
                text = when (pending) {
                    VehicleCommand.UNLOCK -> stringResource(R.string.controls_confirm_unlock_body)
                    else -> stringResource(R.string.controls_confirm_start_body)
                },
            )
        },
        confirmButton = {
            AlertDialogDefaults.ConfirmButton(onClick = onConfirmCommand)
        },
        dismissButton = {
            AlertDialogDefaults.DismissButton(onClick = onDismissConfirmation)
        },
    )

    val feedback = uiState.feedbackDialog
    val curvedStyle = ConfirmationDialogDefaults.curvedTextStyle
    SuccessConfirmationDialog(
        visible = feedback != null && feedback.isSuccess,
        onDismissRequest = onDismissFeedback,
        curvedText = {
            confirmationDialogCurvedText(
                text = feedback?.message.orEmpty(),
                style = curvedStyle,
            )
        },
    )
    FailureConfirmationDialog(
        visible = feedback != null && !feedback.isSuccess,
        onDismissRequest = onDismissFeedback,
        curvedText = {
            confirmationDialogCurvedText(
                text = feedback?.message.orEmpty(),
                style = curvedStyle,
            )
        },
    )
}

@WearPreviewDevices
@WearPreviewFontScales
@Composable
private fun ControlsScreenPreview() {
    ChevyWearTheme {
        AppScaffold {
            ControlsScreen(
                uiState = ControlsUiState(
                    isConfigured = true,
                    fuelLevelPercent = 74,
                    remoteStartActive = false,
                ),
                onCommandClick = {},
                onConfirmCommand = {},
                onDismissConfirmation = {},
                onDismissFeedback = {},
                onOpenSettings = {},
            )
        }
    }
}
