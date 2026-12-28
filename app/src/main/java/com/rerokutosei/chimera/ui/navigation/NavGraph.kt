/*
 * Chimera is an image stitching tool
 * Copyright (c) 2025 ReRokutosei
 *
 * Licensed under the GNU General Public License v3.0 (the "License");
 * you may redistribute and/or modify this program under the terms of the GNU
 * General Public License as published by the Free Software Foundation, version 3 of the License.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/gpl-3.0.en.html>.
 */

package com.rerokutosei.chimera.ui.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.rerokutosei.chimera.data.local.ImageSettingsManager
import com.rerokutosei.chimera.data.local.StitchSettingsManager
import com.rerokutosei.chimera.demo.DemoScene
import com.rerokutosei.chimera.demo.LocalDemoLaunchRequest
import com.rerokutosei.chimera.ui.main.MainScreen
import com.rerokutosei.chimera.ui.main.MainViewModel
import com.rerokutosei.chimera.ui.main.OverlayMode
import com.rerokutosei.chimera.ui.main.StitchMode
import com.rerokutosei.chimera.ui.main.WidthScale
import com.rerokutosei.chimera.ui.mosaic.LocalIncomingMosaicRequest
import com.rerokutosei.chimera.ui.mosaic.LocalMosaicNavigator
import com.rerokutosei.chimera.ui.mosaic.MosaicNavigator
import com.rerokutosei.chimera.ui.mosaic.MosaicScreen
import com.rerokutosei.chimera.ui.mosaic.MosaicViewModel
import com.rerokutosei.chimera.ui.settings.SettingsScreen
import com.rerokutosei.chimera.ui.stitch.StitchState
import com.rerokutosei.chimera.ui.stitch.StitchViewModel
import com.rerokutosei.chimera.ui.viewer.ImageViewerScreen
import com.rerokutosei.chimera.ui.viewer.ImageViewerViewModel
import com.rerokutosei.chimera.utils.common.LogManager
import com.rerokutosei.chimera.utils.stitch.StitchOrientation
import kotlinx.coroutines.flow.first

/**
 * 应用导航图
 * 使用Compose Navigation管理所有屏幕间的导航
 */
@Composable
fun AppNavGraph(
    navController: NavHostController
) {
    val incomingMosaic = LocalIncomingMosaicRequest.current
    val demoRequest = LocalDemoLaunchRequest.current
    LaunchedEffect(incomingMosaic.uri) {
        if (incomingMosaic.uri != null) {
            navController.navigate(Route.Mosaic) {
                launchSingleTop = true
            }
        }
    }
    NavHost(
        navController = navController,
        startDestination = Route.Main,
        enterTransition = {
            slideIntoContainer(
                AnimatedContentTransitionScope.SlideDirection.Start,
                animationSpec = tween(300)
            )
        },
        exitTransition = {
            slideOutOfContainer(
                AnimatedContentTransitionScope.SlideDirection.Start,
                animationSpec = tween(300)
            )
        },
        popEnterTransition = {
            slideIntoContainer(
                AnimatedContentTransitionScope.SlideDirection.End,
                animationSpec = tween(300)
            )
        },
        popExitTransition = {
            slideOutOfContainer(
                AnimatedContentTransitionScope.SlideDirection.End,
                animationSpec = tween(300)
            )
        }
    ) {
        composable<Route.Main> {
            val mainViewModel: MainViewModel = viewModel()

            val mainUiState by mainViewModel.uiState.collectAsStateWithLifecycle()

            LaunchedEffect(demoRequest.config, demoRequest.imageUris) {
                val cfg = demoRequest.config ?: return@LaunchedEffect
                if (cfg.imageCount > 0 && demoRequest.imageUris.isEmpty()) return@LaunchedEffect
                when (cfg.scene) {
                    DemoScene.STITCH -> {
                        if (mainViewModel.uiState.value.isCutMode) {
                            mainViewModel.toggleCutMode()
                        }
                        mainViewModel.selectImages(demoRequest.imageUris)
                        if (cfg.autoRun && demoRequest.imageUris.size >= 2) {
                            mainViewModel.setPendingStitchUris(demoRequest.imageUris)
                            val ui = mainViewModel.uiState.value
                            val widthScale = when (ui.widthScale) {
                                WidthScale.MAX_WIDTH -> "MAX_WIDTH"
                                WidthScale.MIN_WIDTH -> "MIN_WIDTH"
                                else -> "NONE"
                            }
                            val stitchMode = when (ui.stitchMode) {
                                StitchMode.DIRECT_HORIZONTAL -> "DIRECT_HORIZONTAL"
                                StitchMode.DIRECT_VERTICAL -> "DIRECT_VERTICAL"
                            }
                            navController.navigate(
                                Route.ImageViewer(
                                    widthScale = widthScale,
                                    stitchMode = stitchMode,
                                    imageSpacing = ui.imageSpacing.toString(),
                                    triggerStitch = "true"
                                )
                            )
                        }
                    }

                    DemoScene.SPLIT -> {
                        if (!mainViewModel.uiState.value.isCutMode) {
                            mainViewModel.toggleCutMode()
                        }
                        val splitUris = demoRequest.imageUris.take(1)
                        mainViewModel.selectImages(splitUris)
                        if (cfg.autoRun && splitUris.isNotEmpty()) {
                            mainViewModel.setPendingStitchUris(splitUris)
                            navController.navigate(
                                Route.ImageViewer(
                                    isCutMode = "true",
                                    cutGrid = mainViewModel.uiState.value.cutConfig.id
                                )
                            )
                        }
                    }

                    DemoScene.MOSAIC -> {
                        demoRequest.imageUris.firstOrNull()?.let { uri ->
                            mainViewModel.setPendingMosaicBitmap(null)
                            mainViewModel.setPendingMosaicUri(uri)
                        }
                        navController.navigate(Route.Mosaic) {
                            launchSingleTop = true
                        }
                    }

                    DemoScene.SETTINGS -> {
                        navController.navigate(Route.Settings) {
                            launchSingleTop = true
                        }
                    }
                }
                demoRequest.consume()
            }

            val mosaicNavigator = remember(mainViewModel, navController) {
                MosaicNavigator(
                    openEmpty = {
                        mainViewModel.setPendingMosaicBitmap(null)
                        mainViewModel.setPendingMosaicUri(null)
                        navController.navigate(Route.Mosaic)
                    },
                    openWithBitmap = { bitmap ->
                        mainViewModel.setPendingMosaicUri(null)
                        mainViewModel.setPendingMosaicBitmap(bitmap)
                        navController.navigate(Route.Mosaic)
                    },
                    openWithUri = { uri ->
                        mainViewModel.setPendingMosaicBitmap(null)
                        mainViewModel.setPendingMosaicUri(uri)
                        navController.navigate(Route.Mosaic)
                    }
                )
            }

            CompositionLocalProvider(LocalMosaicNavigator provides mosaicNavigator) {
                MainScreen(
                    viewModel = mainViewModel,
                    onNavigateToStitch = {
                        val imageUris = mainUiState.selectedImages.map { it.uri }
                        mainViewModel.setPendingStitchUris(imageUris)

                        val widthScale = when (mainUiState.widthScale) {
                            WidthScale.MAX_WIDTH -> "MAX_WIDTH"
                            WidthScale.MIN_WIDTH -> "MIN_WIDTH"
                            else -> "NONE"
                        }
                        val stitchMode = when (mainUiState.stitchMode) {
                            StitchMode.DIRECT_HORIZONTAL -> "DIRECT_HORIZONTAL"
                            StitchMode.DIRECT_VERTICAL -> "DIRECT_VERTICAL"
                        }
                        navController.navigate(
                            Route.ImageViewer(
                                widthScale = widthScale,
                                stitchMode = stitchMode,
                                imageSpacing = mainUiState.imageSpacing.toString(),
                                triggerStitch = "true"
                            )
                        )
                    },
                    onNavigateToCut = {
                        val imageUris = mainUiState.selectedImages.map { it.uri }
                        mainViewModel.setPendingStitchUris(imageUris)
                        navController.navigate(
                            Route.ImageViewer(
                                isCutMode = "true",
                                cutGrid = mainUiState.cutConfig.id
                            )
                        ) {
                            popUpTo(Route.Main) { inclusive = false }
                        }
                    },
                    onNavigateToSettings = {
                        navController.navigate(Route.Settings)
                    }
                )
            }
        }

        composable<Route.Settings> { backStackEntry ->
            val mainViewModel: MainViewModel = viewModel(
                viewModelStoreOwner = remember(backStackEntry) {
                    navController.getBackStackEntry(Route.Main)
                }
            )
            val windowInfo = androidx.compose.ui.platform.LocalWindowInfo.current
            val density = androidx.compose.ui.platform.LocalDensity.current
            val containerWidth = with(density) { windowInfo.containerSize.width.toDp() }
            val isWorkstationMode = containerWidth >= 840.dp

            LaunchedEffect(isWorkstationMode) {
                if (isWorkstationMode) {
                    mainViewModel.setShowSettingsInCanvas(true)
                    navController.popBackStack(Route.Main, inclusive = false)
                }
            }

            SettingsScreen()
        }

        composable<Route.ImageViewer> { backStackEntry ->
            val args = backStackEntry.toRoute<Route.ImageViewer>()
            val widthScaleParam = args.widthScale.ifEmpty { null }
            val stitchModeParam = args.stitchMode.ifEmpty { null }
            val imageSpacingParam = args.imageSpacing.ifEmpty { null }
            val triggerStitchParam = args.triggerStitch.ifEmpty { null }
            val isCutModeParam = args.isCutMode.ifEmpty { null }
            val cutGridParam = args.cutGrid.ifEmpty { null }

            val context = LocalContext.current
            val logManager = remember(context) { LogManager.getInstance(context) }
            LaunchedEffect(widthScaleParam, stitchModeParam, imageSpacingParam) {
                logManager.debug(
                    "NavGraph",
                    "ImageViewer composable被调用，widthScaleParam: $widthScaleParam, " +
                        "stitchModeParam: $stitchModeParam, imageSpacingParam: $imageSpacingParam"
                )
            }

            val stitchViewModel: StitchViewModel = viewModel()
            val imageViewerViewModel: ImageViewerViewModel = viewModel()
            val mainViewModel: MainViewModel = viewModel(
                viewModelStoreOwner = remember(backStackEntry) {
                    navController.getBackStackEntry(Route.Main)
                }
            )

            val pendingStitchUris by mainViewModel.pendingStitchUris.collectAsStateWithLifecycle()
            val stitchUiState by stitchViewModel.uiState.collectAsStateWithLifecycle()

            LaunchedEffect(isCutModeParam, cutGridParam, pendingStitchUris) {
                if (isCutModeParam == "true" && pendingStitchUris.isNotEmpty()) {
                    val config = com.rerokutosei.chimera.data.model.SplitConfig.fromId(cutGridParam)
                    imageViewerViewModel.setCutMode(
                        imageUris = pendingStitchUris,
                        gridCols = config.cols,
                        gridRows = config.rows
                    )
                }
            }

            if (isCutModeParam != "true") {
                LaunchedEffect(
                    widthScaleParam,
                    stitchModeParam,
                    imageSpacingParam,
                    triggerStitchParam,
                    pendingStitchUris
                ) {
                    logManager.debug(
                        "NavGraph",
                        "LaunchedEffect触发，stitchState: ${stitchUiState.stitchState}, triggerStitchParam: $triggerStitchParam"
                    )

                    if (stitchUiState.stitchState is StitchState.Idle &&
                        triggerStitchParam == "true" && pendingStitchUris.isNotEmpty()
                    ) {

                        logManager.debug("NavGraph", "开始拼接流程")

                        val uris = pendingStitchUris
                        logManager.debug("NavGraph", "从ViewModel获取到${uris.size}个图片URI")
                        stitchViewModel.setSelectedImages(uris)

                        val stitchMode = when (stitchModeParam) {
                            "DIRECT_HORIZONTAL" -> StitchMode.DIRECT_HORIZONTAL
                            else -> StitchMode.DIRECT_VERTICAL
                        }
                        logManager.debug("NavGraph", "设置拼接模式: $stitchMode")
                        stitchViewModel.updateStitchMode(stitchMode)

                        val widthScale = when (widthScaleParam) {
                            "MAX_WIDTH" -> WidthScale.MAX_WIDTH
                            "MIN_WIDTH" -> WidthScale.MIN_WIDTH
                            else -> WidthScale.NONE
                        }
                        logManager.debug("NavGraph", "设置宽度缩放: $widthScale")

                        val imageSpacing = imageSpacingParam?.toIntOrNull() ?: 0
                        logManager.debug("NavGraph", "设置图片间隔: $imageSpacing")

                        val orientation = when (stitchMode) {
                            StitchMode.DIRECT_HORIZONTAL -> StitchOrientation.HORIZONTAL
                            else -> StitchOrientation.VERTICAL
                        }
                        logManager.debug("NavGraph", "设置拼接方向: $orientation")
                        logManager.debug("NavGraph", "调用stitchViewModel.stitchImages")

                        val overlayMode = mainViewModel.uiState.value.overlayMode

                        if (overlayMode == OverlayMode.ENABLED) {
                            val stitchSettingsManager = StitchSettingsManager.getInstance(context)
                            val overlayRatio: Int =
                                stitchSettingsManager.getOverlayAreaFlow().first()

                            val widthScale = when (mainViewModel.uiState.value.widthScale) {
                                WidthScale.MAX_WIDTH -> WidthScale.MAX_WIDTH
                                else -> WidthScale.MIN_WIDTH
                            }

                            stitchViewModel.stitchOverlay(
                                overlayRatio = overlayRatio,
                                widthScale = widthScale,
                                orientation = orientation
                            )
                        } else {
                            stitchViewModel.stitchImages(
                                orientation,
                                widthScale = widthScale,
                                imageSpacing = imageSpacing
                            )
                        }
                    } else {
                        logManager.debug("NavGraph", "未满足拼接条件")
                    }
                }

                LaunchedEffect(stitchUiState.stitchState) {
                    if (stitchUiState.stitchState is StitchState.Success) {
                        val imageSettingsManager = ImageSettingsManager.getInstance(context)
                        if (imageSettingsManager.getAutoClearImagesFlow().first()) {
                            mainViewModel.clearImages()
                        }
                    }
                }
            }

            val mosaicNavigator = remember(mainViewModel, navController) {
                MosaicNavigator(
                    openEmpty = {
                        mainViewModel.setPendingMosaicBitmap(null)
                        mainViewModel.setPendingMosaicUri(null)
                        navController.navigate(Route.Mosaic)
                    },
                    openWithBitmap = { bitmap ->
                        mainViewModel.setPendingMosaicUri(null)
                        mainViewModel.setPendingMosaicBitmap(bitmap)
                        navController.navigate(Route.Mosaic)
                    },
                    openWithUri = { uri ->
                        mainViewModel.setPendingMosaicBitmap(null)
                        mainViewModel.setPendingMosaicUri(uri)
                        navController.navigate(Route.Mosaic)
                    }
                )
            }

            CompositionLocalProvider(LocalMosaicNavigator provides mosaicNavigator) {
                ImageViewerScreen(
                    viewModel = imageViewerViewModel,
                    stitchState = stitchUiState.stitchState,
                    onBackClick = { navController.popBackStack() },
                )
            }
        }

        composable<Route.Mosaic> { backStackEntry ->
            val mainViewModel: MainViewModel = viewModel(
                viewModelStoreOwner = remember(backStackEntry) {
                    navController.getBackStackEntry(Route.Main)
                }
            )
            val mosaicViewModel: MosaicViewModel = viewModel()

            LaunchedEffect(incomingMosaic.uri) {
                val externalUri = incomingMosaic.uri
                if (externalUri != null) {
                    mosaicViewModel.loadFromUri(externalUri)
                    incomingMosaic.consume()
                    return@LaunchedEffect
                }
                val pendingUri = mainViewModel.consumePendingMosaicUri()
                if (pendingUri != null) {
                    mosaicViewModel.loadFromUri(pendingUri)
                    return@LaunchedEffect
                }
                val borrowed = mainViewModel.consumePendingMosaicBitmap()
                if (borrowed != null && !borrowed.isRecycled) {
                    mosaicViewModel.loadFromBorrowedBitmap(borrowed)
                }
            }

            MosaicScreen(
                viewModel = mosaicViewModel,
                onBackClick = { navController.popBackStack() }
            )
        }
    }
}
