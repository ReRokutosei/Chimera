package com.t8rin.embeddedpicker.presentation.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Circle
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
internal fun MediaCheckBox(
    modifier: Modifier = Modifier,
    isChecked: Boolean,
    selectionIndex: Int = -1,
    isError: Boolean = false,
    onCheck: (() -> Unit)? = null,
    checkedColor: Color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
    uncheckedColor: Color = Color.White.copy(alpha = 0.85f),
    size: Dp = 24.dp,
    showBackdropOnUnchecked: Boolean = true
) {
    val color by animateColorAsState(
        targetValue = if (isChecked) checkedColor else uncheckedColor,
        animationSpec = tween(150),
        label = "MediaCheckBoxColor"
    )
    val contentColor = contentColorFor(checkedColor).takeIf { it != Color.Unspecified }
        ?: MaterialTheme.colorScheme.onPrimary

    val interactionModifier = if (onCheck != null) {
        Modifier.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = onCheck
        )
    } else {
        Modifier
    }

    val stateKey = Triple(isChecked, selectionIndex >= 0, isError)

    Box(
        modifier = modifier
            .size(size)
            .then(interactionModifier),
        contentAlignment = Alignment.Center
    ) {
        AnimatedContent(
            targetState = stateKey,
            transitionSpec = {
                (fadeIn(tween(150)) + scaleIn(initialScale = 0.8f, animationSpec = tween(150))) togetherWith
                    (fadeOut(tween(120)) + scaleOut(targetScale = 0.8f, animationSpec = tween(120)))
            },
            label = "MediaCheckBoxState"
        ) { (checked, showNumber, error) ->
            when {
                checked && showNumber -> {
                    AnimatedContent(
                        targetState = selectionIndex + 1,
                        transitionSpec = {
                            (fadeIn(tween(120)) + scaleIn(initialScale = 0.85f, animationSpec = tween(120))) togetherWith
                                (fadeOut(tween(100)) + scaleOut(targetScale = 0.85f, animationSpec = tween(100)))
                        },
                        label = "MediaCheckBoxNumber"
                    ) { number ->
                        val fontSize = when {
                            number >= 100 -> 9.sp
                            number >= 10 -> 10.5.sp
                            else -> 12.sp
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(2.dp)
                                .clip(CircleShape)
                                .background(color),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = number.toString(),
                                color = contentColor,
                                style = TextStyle(
                                    fontSize = fontSize,
                                    fontWeight = FontWeight.Bold,
                                    lineHeight = TextUnit.Unspecified,
                                    textAlign = TextAlign.Center,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                                ),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
                checked -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(2.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (error) Icons.Rounded.Error else Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = color,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
                else -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(2.dp)
                            .then(
                                if (showBackdropOnUnchecked) {
                                    Modifier
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.18f))
                                } else {
                                    Modifier
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Circle,
                            contentDescription = null,
                            tint = color,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
        }
    }
}

internal fun badgeTextShadow(): Shadow = Shadow(
    color = Color.Black.copy(alpha = 0.72f),
    offset = Offset(0f, 1.5f),
    blurRadius = 6f
)
