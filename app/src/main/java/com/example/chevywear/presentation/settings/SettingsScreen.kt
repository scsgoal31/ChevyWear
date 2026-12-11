package com.example.chevywear.presentation.settings

import android.app.RemoteInput
import android.content.Intent
import android.view.inputmethod.EditorInfo
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberOverscrollEffect
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalScrollCaptureInProgress
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.AppScaffold
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.CardDefaults
import androidx.wear.compose.material3.ConfirmationDialogDefaults
import androidx.wear.compose.material3.EdgeButton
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
import androidx.wear.input.RemoteInputIntentHelper
import androidx.wear.input.wearableExtender
import com.example.chevywear.R
import com.example.chevywear.domain.model.ConnectionTestResult
import com.example.chevywear.presentation.theme.ChevyWearTheme

private const val REMOTE_INPUT_KEY_URL = "backend_url"
private const val REMOTE_INPUT_KEY_TOKEN = "bearer_token"

@Composable
fun SettingsRoute(
    viewModel: SettingsViewModel,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val urlLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        val entered = result.data?.let { data ->
            RemoteInput.getResultsFromIntent(data)?.getCharSequence(REMOTE_INPUT_KEY_URL)?.toString()
        }
        if (entered != null) {
            viewModel.onBaseUrlEntered(entered)
        }
    }

    val tokenLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        val entered = result.data?.let { data ->
            RemoteInput.getResultsFromIntent(data)?.getCharSequence(REMOTE_INPUT_KEY_TOKEN)?.toString()
        }
        if (entered != null) {
            viewModel.onTokenEntered(entered)
        }
    }

    val urlInputLabel = stringResource(R.string.settings_enter_url_prompt)
    val tokenInputLabel = stringResource(R.string.settings_enter_token_prompt)

    SettingsScreen(
        uiState = uiState,
        onEditUrlClick = {
            urlLauncher.launch(createRemoteInputIntent(REMOTE_INPUT_KEY_URL, urlInputLabel))
        },
        onEditTokenClick = {
            tokenLauncher.launch(createRemoteInputIntent(REMOTE_INPUT_KEY_TOKEN, tokenInputLabel))
        },
        onTestConnectionClick = viewModel::onTestConnection,
        onResetDefaultsClick = viewModel::onResetDefaults,
        onDismissFeedbackDialog = viewModel::onDismissFeedbackDialog,
        modifier = modifier,
    )
}

@Composable
fun SettingsScreen(
    uiState: SettingsUiState,
    onEditUrlClick: () -> Unit,
    onEditTokenClick: () -> Unit,
    onTestConnectionClick: () -> Unit,
    onResetDefaultsClick: () -> Unit,
    onDismissFeedbackDialog: () -> Unit,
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
                onClick = onTestConnectionClick,
                enabled = !uiState.isTestingConnection && uiState.isUrlValid,
                modifier = Modifier.scrollable(
                    state = listState,
                    orientation = Orientation.Vertical,
                    reverseDirection = true,
                    overscrollEffect = rememberOverscrollEffect(),
                ),
            ) {
                Text(
                    text = if (uiState.isTestingConnection) {
                        stringResource(R.string.settings_testing)
                    } else {
                        stringResource(R.string.settings_test_connection)
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        },
    ) { contentPadding ->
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
                        text = stringResource(R.string.settings_title),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            item {
                val urlSubtitle = when {
                    uiState.baseUrl.isBlank() -> stringResource(R.string.settings_not_set)
                    !uiState.isUrlValid -> stringResource(R.string.settings_invalid_url)
                    else -> uiState.baseUrl
                        .removePrefix("https://")
                        .removePrefix("http://")
                }

                FilledTonalButton(
                    onClick = onEditUrlClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .transformedHeight(this, transformationSpec)
                        .minimumVerticalContentPadding(ButtonDefaults.minimumVerticalListContentPadding),
                    transformation = SurfaceTransformation(transformationSpec),
                    label = {
                        Text(
                            text = stringResource(R.string.settings_backend_url),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    secondaryLabel = {
                        Text(
                            text = urlSubtitle,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                )
            }

            item {
                val tokenSubtitle = if (uiState.hasToken) {
                    uiState.maskedToken
                } else {
                    stringResource(R.string.settings_not_set)
                }

                FilledTonalButton(
                    onClick = onEditTokenClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .transformedHeight(this, transformationSpec)
                        .minimumVerticalContentPadding(ButtonDefaults.minimumVerticalListContentPadding),
                    transformation = SurfaceTransformation(transformationSpec),
                    label = {
                        Text(
                            text = stringResource(R.string.settings_bearer_token),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    secondaryLabel = {
                        Text(
                            text = tokenSubtitle,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                )
            }

            if (uiState.isTestingConnection || uiState.connectionResult != null) {
                item {
                    val result = uiState.connectionResult
                    val statusTitle = when {
                        uiState.isTestingConnection -> stringResource(R.string.settings_status_checking)
                        result != null && result.serverReachable && result.authVerified ->
                            stringResource(R.string.settings_status_connected)
                        result != null && result.serverReachable ->
                            stringResource(R.string.settings_status_auth_needed)
                        else -> stringResource(R.string.settings_status_error)
                    }
                    val statusBody = when {
                        uiState.isTestingConnection -> stringResource(R.string.settings_status_contacting)
                        else -> result?.message.orEmpty()
                    }
                    val titleColor = when {
                        uiState.isTestingConnection -> MaterialTheme.colorScheme.onSurface
                        result != null && result.serverReachable && result.authVerified ->
                            MaterialTheme.colorScheme.primary
                        else -> MaterialTheme.colorScheme.error
                    }

                    TitleCard(
                        onClick = onTestConnectionClick,
                        enabled = !uiState.isTestingConnection && uiState.isUrlValid,
                        modifier = Modifier
                            .fillMaxWidth()
                            .transformedHeight(this, transformationSpec)
                            .minimumVerticalContentPadding(CardDefaults.minimumVerticalListContentPadding),
                        transformation = SurfaceTransformation(transformationSpec),
                        title = {
                            Text(
                                text = statusTitle,
                                color = titleColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                    ) {
                        Text(
                            text = statusBody,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            item {
                OutlinedButton(
                    onClick = onResetDefaultsClick,
                    enabled = !uiState.isTestingConnection,
                    modifier = Modifier
                        .fillMaxWidth()
                        .transformedHeight(this, transformationSpec)
                        .minimumVerticalContentPadding(ButtonDefaults.minimumVerticalListContentPadding),
                    transformation = SurfaceTransformation(transformationSpec),
                    label = {
                        Text(
                            text = stringResource(R.string.settings_reset_defaults),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                )
            }
        }
    }

    val dialog = uiState.feedbackDialog
    val curvedStyle = ConfirmationDialogDefaults.curvedTextStyle
    SuccessConfirmationDialog(
        visible = dialog != null && dialog.isSuccess,
        onDismissRequest = onDismissFeedbackDialog,
        curvedText = {
            confirmationDialogCurvedText(
                text = dialog?.message.orEmpty(),
                style = curvedStyle,
            )
        },
    )
    FailureConfirmationDialog(
        visible = dialog != null && !dialog.isSuccess,
        onDismissRequest = onDismissFeedbackDialog,
        curvedText = {
            confirmationDialogCurvedText(
                text = dialog?.message.orEmpty(),
                style = curvedStyle,
            )
        },
    )
}

private fun createRemoteInputIntent(key: String, label: String): Intent {
    val remoteInput = RemoteInput.Builder(key)
        .setLabel(label)
        .wearableExtender {
            setEmojisAllowed(false)
            setInputActionType(EditorInfo.IME_ACTION_DONE)
        }
        .build()

    return RemoteInputIntentHelper.createActionRemoteInputIntent().also { intent ->
        RemoteInputIntentHelper.putRemoteInputsExtra(intent, listOf(remoteInput))
    }
}

@WearPreviewDevices
@WearPreviewFontScales
@Composable
private fun SettingsScreenPreview() {
    ChevyWearTheme {
        AppScaffold {
            SettingsScreen(
                uiState = SettingsUiState(
                    baseUrl = "https://onstar.example.com",
                    maskedToken = "sk_l••••9a2f",
                    isUrlValid = true,
                    hasToken = true,
                    connectionResult = ConnectionTestResult(
                        serverReachable = true,
                        authVerified = true,
                        vehicleLabel = "2025 Silverado",
                        message = "Connected • 2025 Silverado",
                    ),
                ),
                onEditUrlClick = {},
                onEditTokenClick = {},
                onTestConnectionClick = {},
                onResetDefaultsClick = {},
                onDismissFeedbackDialog = {},
            )
        }
    }
}
