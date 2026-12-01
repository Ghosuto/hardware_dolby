/*
 * Copyright (C) 2024-2026 Lunaris AOSP
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lunaris.dolby.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.core.EaseInOutQuart
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDp
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import org.lunaris.dolby.ui.components.FloatingNavToolbar
import org.lunaris.dolby.ui.components.SettingsCookieButton
import org.lunaris.dolby.ui.viewmodel.AppProfileViewModel
import org.lunaris.dolby.ui.viewmodel.DolbyViewModel
import org.lunaris.dolby.ui.viewmodel.EqualizerViewModel

sealed class Screen(val route: String) {
    object Settings : Screen("settings")
    object Equalizer : Screen("equalizer")
    object Advanced : Screen("advanced")
    object AppProfiles : Screen("app_profiles")
    object ImportExport : Screen("import_export")
}

@Stable
class DolbyNavigator internal constructor(
    private val onNavigate: (String) -> Unit,
    private val onBack: () -> Unit,
) {
    fun navigate(route: String) = onNavigate(route)

    fun navigateUp() = onBack()
}

private const val PAGE_SETTINGS = 0
private const val PAGE_EQUALIZER = 1
private const val PAGE_ADVANCED = 2
private const val PAGE_COUNT = 3

private val PageScrollSpec = tween<Float>(durationMillis = 320, easing = FastOutSlowInEasing)

private fun pageForRoute(route: String): Int = when (route) {
    Screen.Equalizer.route -> PAGE_EQUALIZER
    Screen.Advanced.route -> PAGE_ADVANCED
    else -> PAGE_SETTINGS
}

private fun routeForPage(page: Int): String = when (page) {
    PAGE_EQUALIZER -> Screen.Equalizer.route
    PAGE_ADVANCED -> Screen.Advanced.route
    else -> Screen.Settings.route
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MainPagerScreen(
    dolbyViewModel: DolbyViewModel,
    equalizerViewModel: EqualizerViewModel,
    navController: DolbyNavigator,
    initialPage: Int = PAGE_SETTINGS,
    onPageSettled: (Int) -> Unit = {},
) {
    val pagerState = rememberPagerState(
        initialPage = initialPage,
        pageCount = { PAGE_COUNT },
    )
    val coroutineScope = rememberCoroutineScope()
    val density = LocalDensity.current
    var toolbarHeightPx by remember { mutableIntStateOf(0) }
    val bottomPadding = with(density) { toolbarHeightPx.toDp() } + 36.dp
    val currentRoute = routeForPage(pagerState.currentPage)

    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }
            .distinctUntilChanged()
            .collect { page ->
                onPageSettled(page)
                if (page == PAGE_EQUALIZER) {
                    equalizerViewModel.loadEqualizer()
                }
            }
    }

    val goToPage: (String) -> Unit = { route ->
        val page = pageForRoute(route)
        if (page != pagerState.currentPage) {
            coroutineScope.launch(start = CoroutineStart.UNDISPATCHED) {
                pagerState.animateScrollToPage(page, animationSpec = PageScrollSpec)
            }
        }
    }

    Surface(color = MaterialTheme.colorScheme.surface) {
        Box(Modifier.fillMaxSize()) {
            HorizontalPager(
                state = pagerState,
                beyondViewportPageCount = PAGE_COUNT,
                modifier = Modifier.fillMaxSize(),
            ) { page ->
                when (page) {
                    PAGE_SETTINGS -> LunarisDolbyScreen(
                        viewModel = dolbyViewModel,
                        navController = navController,
                        bottomPadding = bottomPadding,
                    )
                    PAGE_EQUALIZER -> EqualizerScreen(
                        viewModel = equalizerViewModel,
                        navController = navController,
                        bottomPadding = bottomPadding,
                    )
                    PAGE_ADVANCED -> LunarisSettingsScreen(
                        viewModel = dolbyViewModel,
                        navController = navController,
                        bottomPadding = bottomPadding,
                    )
                }
            }

            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(168.dp)
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Transparent,
                            0.45f to MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
                            1f to MaterialTheme.colorScheme.surface,
                        )
                    )
            )

            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .windowInsetsPadding(
                        WindowInsets.navigationBars.union(WindowInsets.displayCutout)
                            .only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal)
                    )
                    .padding(start = 16.dp, end = 16.dp, bottom = 14.dp)
                    .onSizeChanged { toolbarHeightPx = it.height },
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FloatingNavToolbar(
                    currentRoute = currentRoute,
                    onNavigate = goToPage,
                    modifier = Modifier.weight(1f, fill = false),
                )
                SettingsCookieButton(
                    currentRoute = currentRoute,
                    onNavigate = goToPage,
                )
            }
        }
    }
}

@Composable
fun DolbyNavHost(
    dolbyViewModel: DolbyViewModel,
    equalizerViewModel: EqualizerViewModel,
) {
    var detailRoute by rememberSaveable { mutableStateOf<String?>(null) }
    var currentPage by rememberSaveable { mutableIntStateOf(PAGE_SETTINGS) }

    val navigator = remember {
        DolbyNavigator(
            onNavigate = { route -> detailRoute = route },
            onBack = { detailRoute = null },
        )
    }

    val context = LocalContext.current
    val appProfileViewModel: AppProfileViewModel = viewModel(
        factory = androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.getInstance(
            context.applicationContext as android.app.Application
        )
    )

    BackHandler(enabled = detailRoute != null) { navigator.navigateUp() }

    Box(Modifier.fillMaxSize()) {
        MainPagerScreen(
            dolbyViewModel = dolbyViewModel,
            equalizerViewModel = equalizerViewModel,
            navController = navigator,
            initialPage = currentPage,
            onPageSettled = { currentPage = it },
        )

        AnimatedContent(
            targetState = detailRoute,
            transitionSpec = {
                if (targetState != null) {
                    (fadeIn(animationSpec = tween(300)) + slideInVertically(
                        initialOffsetY = { it / 4 },
                        animationSpec = tween(350, easing = EaseInOutQuart),
                    )) togetherWith fadeOut(animationSpec = tween(300))
                } else {
                    fadeIn(animationSpec = tween(200)) togetherWith
                        (fadeOut(animationSpec = tween(300)) + slideOutVertically(
                            targetOffsetY = { it / 4 },
                            animationSpec = tween(350, easing = EaseInOutQuart),
                        ))
                }
            },
            label = "detail_layer",
        ) { route ->
            when (route) {
                Screen.AppProfiles.route -> SlideUpCornerWrapper {
                    PerAppAudioProfilesScreen(
                        viewModel = appProfileViewModel,
                        navController = navigator,
                    )
                }
                Screen.ImportExport.route -> SlideUpCornerWrapper {
                    ImportExportPresetsScreen(
                        viewModel = equalizerViewModel,
                        navController = navigator,
                    )
                }
            }
        }
    }
}

@Composable
private fun AnimatedVisibilityScope.SlideUpCornerWrapper(
    content: @Composable () -> Unit,
) {
    val cornerRadius by transition.animateDp(
        label = "slide_up_corner_radius",
        transitionSpec = { spring(stiffness = Spring.StiffnessMedium) },
    ) { state ->
        if (state == EnterExitState.Visible) 0.dp else 28.dp
    }

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(topStart = cornerRadius, topEnd = cornerRadius)),
        color = Color.Transparent,
    ) {
        content()
    }
}
