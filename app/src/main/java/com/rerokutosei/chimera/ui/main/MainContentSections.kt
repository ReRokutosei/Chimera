/*
 * Chimera is an image stitching tool
 * Copyright (c) 2025 ReRokutosei
 *
 * Licensed under the GNU General Public License v3.0 (the "License");
 * you may not use this program and/or modify this program under the terms of the GNU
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

package com.rerokutosei.chimera.ui.main

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.rerokutosei.chimera.R
import com.rerokutosei.chimera.data.model.ImageListDirectionMode
import com.t8rin.imagereordercarousel.CarouselScrollDirection
import com.t8rin.imagereordercarousel.ImageReorderCarousel

@Composable
internal fun MainSettingsSection(
    uiState: MainUiState,
    viewModel: MainViewModel,
    isPageEntered: Boolean,
    isDataLoaded: Boolean,
    sliderThumbShape: Int,
    resolutionValidationState: ResolutionValidationState,
    showResolutionErrorToast: String?,
    isInteractionEnabled: Boolean = true,
) {
    if (uiState.isCutMode) {
        SplitSettingsCard(
            cutConfig = uiState.cutConfig,
            sliderThumbShape = sliderThumbShape,
            onColsChange = { viewModel.updateCutCols(it) },
            onRowsChange = { viewModel.updateCutRows(it) }
        )
        Spacer(modifier = Modifier.height(16.dp))
        SplitGridPreviewCard(
            cutConfig = uiState.cutConfig
        )
    } else {
        ParameterSettingsCard(
            uiState = uiState,
            isPageEntered = isPageEntered,
            isDataLoaded = isDataLoaded,
            isInteractionEnabled = isInteractionEnabled,
            sliderThumbShape = sliderThumbShape,
            onUpdateStitchMode = { viewModel.updateStitchMode(it) },
            onUpdateOverlayMode = { viewModel.updateOverlayMode(it) },
            onUpdateWidthScale = { viewModel.updateWidthScale(it) },
            onUpdateOverlayArea = { viewModel.updateOverlayArea(it) },
            onUpdateImageSpacing = { viewModel.updateImageSpacing(it) },
            onUpdateImageSpacingColor = { viewModel.updateImageSpacingColor(it) }
        )
    }

    Spacer(modifier = Modifier.height(16.dp))

    AnimatedVisibility(visible = !uiState.isCutMode && uiState.selectedImages.isNotEmpty()) {
        Column {
            EstimatedResolutionCard(
                resolutionValidationState = resolutionValidationState,
                showResolutionErrorToast = showResolutionErrorToast,
                onToastShown = { viewModel.clearResolutionErrorToast() }
            )
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
internal fun MainSelectionSection(
    uiState: MainUiState,
    viewModel: MainViewModel,
    imageListDirection: ImageListDirectionMode,
    isPageEntered: Boolean,
    isDataLoaded: Boolean,
    isStartButtonEnabled: Boolean,
    callbacks: MainSelectionCallbacks,
) {
    if (uiState.selectedImages.isNotEmpty()) {
        val imageUris = uiState.selectedImages.map { it.uri }
        BottomActionButtons(
            uiState = uiState,
            isCutMode = uiState.isCutMode,
            controlsEnabled = isPageEntered && isDataLoaded,
            onClearImages = { viewModel.clearImages() },
            onAddImages = callbacks.onAddImages,
            onStartStitching = callbacks.onStartStitching,
            onStartCutting = callbacks.onStartCutting,
            onNavigateToStitch = callbacks.onNavigateToStitch,
            isStartButtonEnabled = isStartButtonEnabled
        )

        Spacer(modifier = Modifier.height(16.dp))

        ImageReorderCarousel(
            images = imageUris,
            onReorder = { reorderedUris -> viewModel.reorderImages(reorderedUris) },
            onNeedToAddImage = {},
            onNeedToRemoveImageAt = { index ->
                if (index in uiState.selectedImages.indices) {
                    viewModel.removeImage(uiState.selectedImages[index])
                }
            },
            showAddButton = false,
            showSortButton = false,
            enableImagePreview = false,
            scrollDirection = resolveCarouselScrollDirection(
                isCutMode = uiState.isCutMode,
                stitchMode = uiState.stitchMode,
                imageListDirection = imageListDirection
            ),
            onInteractionStateChanged = callbacks.onInteractionStateChanged,
            extraMenuContent = { dismiss ->
                CarouselSortMenuSection(
                    currentSortMode = uiState.currentSortMode,
                    onSortModeSelected = { mode ->
                        dismiss()
                        viewModel.sortSelectedImages(mode)
                    }
                )
            },
            modifier = Modifier
                .fillMaxWidth()
                .alpha(if (isPageEntered && isDataLoaded) 1f else 0f)
        )
    } else {
        EmptyImageSelectionPlaceholder(
            isPageEntered = isPageEntered,
            isDataLoaded = isDataLoaded,
            isLoading = uiState.isImagePreviewLoading,
            onClick = callbacks.onAddImages
        )
    }
}

private fun resolveCarouselScrollDirection(
    isCutMode: Boolean,
    stitchMode: StitchMode,
    imageListDirection: ImageListDirectionMode,
): CarouselScrollDirection {
    if (isCutMode) return CarouselScrollDirection.HORIZONTAL
    return when (imageListDirection) {
        ImageListDirectionMode.HORIZONTAL -> CarouselScrollDirection.HORIZONTAL
        ImageListDirectionMode.VERTICAL -> CarouselScrollDirection.VERTICAL
        ImageListDirectionMode.AUTO -> if (stitchMode == StitchMode.DIRECT_HORIZONTAL) {
            CarouselScrollDirection.HORIZONTAL
        } else {
            CarouselScrollDirection.VERTICAL
        }
    }
}

@Composable
private fun CarouselSortMenuSection(
    currentSortMode: ImageSortMode?,
    onSortModeSelected: (ImageSortMode) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .width(220.dp)
            .padding(bottom = 4.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = stringResource(R.string.sort_all_images),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.Medium
        )
        Text(
            text = stringResource(R.string.sort_by_time),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold
        )
        CustomSegmentedButtonRow(
            options = listOf(
                ImageSortMode.TIME_ASC,
                ImageSortMode.TIME_DESC
            ),
            selectedOption = currentSortMode,
            onOptionSelected = onSortModeSelected,
            optionDisplayName = {
                when (it) {
                    ImageSortMode.TIME_ASC -> stringResource(R.string.sort_old_to_new)
                    ImageSortMode.TIME_DESC -> stringResource(R.string.sort_new_to_old)
                    else -> ""
                }
            },
            modifier = Modifier.fillMaxWidth()
        )
        Text(
            text = stringResource(R.string.sort_by_name),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold
        )
        CustomSegmentedButtonRow(
            options = listOf(
                ImageSortMode.NAME_ASC,
                ImageSortMode.NAME_DESC
            ),
            selectedOption = currentSortMode,
            onOptionSelected = onSortModeSelected,
            optionDisplayName = {
                when (it) {
                    ImageSortMode.NAME_ASC -> stringResource(R.string.sort_a_to_z)
                    ImageSortMode.NAME_DESC -> stringResource(R.string.sort_z_to_a)
                    else -> ""
                }
            },
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun EmptyImageSelectionPlaceholder(
    isPageEntered: Boolean,
    isDataLoaded: Boolean,
    isLoading: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.42f)
    Surface(
        onClick = onClick,
        enabled = !isLoading && isPageEntered && isDataLoaded,
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier
            .fillMaxWidth()
            .height(200.dp)
            .alpha(if (isPageEntered && isDataLoaded) 1f else 0f)
            .drawWithContent {
                drawContent()
                val strokeWidth = 1.5.dp.toPx()
                val inset = strokeWidth / 2f
                drawRoundRect(
                    color = borderColor,
                    topLeft = Offset(inset, inset),
                    size = Size(size.width - strokeWidth, size.height - strokeWidth),
                    cornerRadius = CornerRadius(24.dp.toPx(), 24.dp.toPx()),
                    style = Stroke(
                        width = strokeWidth,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 14f))
                    )
                )
            }
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            if (isLoading) {
                ContainedLoadingIndicator()
            } else {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier.size(52.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = ImageVector.vectorResource(R.drawable.ic_ms_add_photo_alternate),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                    Text(
                        text = stringResource(R.string.please_select_images),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
