package com.example.chevywear.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.wear.compose.foundation.pager.HorizontalPager
import androidx.wear.compose.foundation.pager.PagerDefaults
import androidx.wear.compose.foundation.pager.rememberPagerState
import androidx.wear.compose.material3.AnimatedPage
import androidx.wear.compose.material3.AppScaffold
import androidx.wear.compose.material3.HorizontalPagerScaffold
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.PagerScaffoldDefaults
import com.example.chevywear.di.AppContainer
import com.example.chevywear.domain.model.VehicleCommand
import com.example.chevywear.presentation.controls.ControlsRoute
import com.example.chevywear.presentation.controls.ControlsViewModel
import com.example.chevywear.presentation.settings.SettingsRoute
import com.example.chevywear.presentation.settings.SettingsViewModel
import com.example.chevywear.presentation.status.StatusRoute
import com.example.chevywear.presentation.status.StatusViewModel
import com.example.chevywear.presentation.theme.ChevyWearTheme
import kotlinx.coroutines.launch

const val PAGE_CONTROLS = 0
const val PAGE_STATUS = 1
const val PAGE_SETTINGS = 2
private const val PAGE_COUNT = 3

@Composable
fun ChevyWearApp(
    container: AppContainer,
    initialPage: Int,
    confirmStartOnLaunch: Boolean = false,
    intentSequence: Int = 0,
) {
    ChevyWearTheme {
        AppScaffold {
            val pagerState = rememberPagerState(
                initialPage = initialPage.coerceIn(0, PAGE_COUNT - 1),
                pageCount = { PAGE_COUNT },
            )
            val coroutineScope = rememberCoroutineScope()

            val controlsViewModel: ControlsViewModel = viewModel(
                factory = ControlsViewModel.factory(
                    repository = container.vehicleRepository,
                    settingsStore = container.settingsStore,
                ),
            )
            val statusViewModel: StatusViewModel = viewModel(
                factory = StatusViewModel.factory(
                    repository = container.vehicleRepository,
                    settingsStore = container.settingsStore,
                ),
            )
            val settingsViewModel: SettingsViewModel = viewModel(
                factory = SettingsViewModel.factory(
                    settingsStore = container.settingsStore,
                    apiClient = container.apiClient,
                ),
            )

            LaunchedEffect(intentSequence, initialPage) {
                val target = initialPage.coerceIn(0, PAGE_COUNT - 1)
                if (pagerState.currentPage != target) {
                    pagerState.scrollToPage(target)
                }
            }

            LaunchedEffect(intentSequence, confirmStartOnLaunch) {
                if (confirmStartOnLaunch) {
                    pagerState.scrollToPage(PAGE_CONTROLS)
                    controlsViewModel.requestExternalConfirmation(VehicleCommand.REMOTE_START)
                }
            }

            val openSettings: () -> Unit = {
                coroutineScope.launch {
                    pagerState.animateScrollToPage(PAGE_SETTINGS)
                }
            }

            HorizontalPagerScaffold(pagerState = pagerState) {
                HorizontalPager(
                    state = pagerState,
                    flingBehavior = PagerDefaults.snapFlingBehavior(
                        state = pagerState,
                        maxFlingPages = 1,
                        snapPositionalThreshold = PagerScaffoldDefaults.HighSnapPositionalThreshold,
                        snapAnimationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
                    ),
                    rotaryScrollableBehavior = null,
                ) { page ->
                    AnimatedPage(pageIndex = page, pagerState = pagerState) {
                        when (page) {
                            PAGE_CONTROLS -> ControlsRoute(
                                viewModel = controlsViewModel,
                                onOpenSettings = openSettings,
                            )
                            PAGE_STATUS -> StatusRoute(
                                viewModel = statusViewModel,
                                onOpenSettings = openSettings,
                            )
                            PAGE_SETTINGS -> SettingsRoute(
                                viewModel = settingsViewModel,
                            )
                        }
                    }
                }
            }
        }
    }
}
