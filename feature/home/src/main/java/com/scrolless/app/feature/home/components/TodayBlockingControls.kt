/*
 * Copyright (C) 2026 Scrolless
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */
package com.scrolless.app.feature.home.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonColors
import androidx.compose.material3.ToggleButtonShapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.scrolless.app.core.model.BlockOption
import com.scrolless.app.designsystem.component.AutoResizingText
import com.scrolless.app.designsystem.theme.ScrollessTheme
import com.scrolless.app.designsystem.tooling.DevicePreviews
import com.scrolless.app.feature.home.HomeUiState
import com.scrolless.app.feature.home.R

@Suppress("UNUSED_PARAMETER")
@Composable
fun TodayBlockingControls(
    uiState: HomeUiState,
    isBlockingActive: Boolean,
    isPauseActive: Boolean,
    pauseRemainingMillis: Long,
    onBlockOptionSelected: (BlockOption) -> Unit,
    onConfigureDailyLimit: () -> Unit,
    onIntervalTimerClick: () -> Unit,
    onIntervalTimerEdit: () -> Unit,
    onPauseToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val blockAllInteractionSource = remember { MutableInteractionSource() }
    val dailyLimitInteractionSource = remember { MutableInteractionSource() }
    val intervalInteractionSource = remember { MutableInteractionSource() }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        FeatureButtonsRow(
            selectedOption = uiState.blockOption,
            // Locked to Block All: tapping Block All still triggers the accessibility check if disabled.
            onBlockAllClick = { onBlockOptionSelected(BlockOption.BlockAll) },
            onDailyLimitClick = {},
            onIntervalTimerClick = {},
            blockAllInteractionSource = blockAllInteractionSource,
            dailyLimitInteractionSource = dailyLimitInteractionSource,
            intervalInteractionSource = intervalInteractionSource,
        )

        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
fun FeatureButtonsRow(
    selectedOption: BlockOption,
    onBlockAllClick: () -> Unit,
    onDailyLimitClick: () -> Unit,
    onIntervalTimerClick: () -> Unit,
    blockAllInteractionSource: MutableInteractionSource,
    dailyLimitInteractionSource: MutableInteractionSource,
    intervalInteractionSource: MutableInteractionSource,
    modifier: Modifier = Modifier,
) {
    ButtonGroup(
        overflowIndicator = {},
        modifier = modifier
            .fillMaxWidth()
            .height(128.dp),
    ) {
        customItem(
            buttonGroupContent = {
                FeatureButton(
                    onClick = onBlockAllClick,
                    icon = R.drawable.icons8_block_120,
                    text = stringResource(id = R.string.block_all),
                    isSelected = selectedOption == BlockOption.BlockAll,
                    interactionSource = blockAllInteractionSource,
                    modifier = Modifier
                        .weight(1f)
                        .animateWidth(blockAllInteractionSource),
                )
            },
            menuContent = {},
        )

        customItem(
            buttonGroupContent = {
                FeatureButton(
                    onClick = onDailyLimitClick,
                    icon = R.drawable.icons8_timer_no_shadow_64,
                    text = stringResource(id = R.string.daily_limit),
                    isSelected = false,
                    isEnabled = false,
                    interactionSource = dailyLimitInteractionSource,
                    modifier = Modifier.weight(1f),
                )
            },
            menuContent = {},
        )

        customItem(
            buttonGroupContent = {
                FeatureButton(
                    onClick = onIntervalTimerClick,
                    icon = R.drawable.icons8_stopwatch_no_shadow_64,
                    text = stringResource(id = R.string.time_interval),
                    isSelected = false,
                    isEnabled = false,
                    interactionSource = intervalInteractionSource,
                    modifier = Modifier.weight(1f),
                )
            },
            menuContent = {},
        )
    }
}

@Composable
fun FeatureButton(
    onClick: () -> Unit,
    icon: Int,
    text: String,
    modifier: Modifier = Modifier,
    isSelected: Boolean = false,
    isEnabled: Boolean = true,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    checkedShape: Shape = MaterialTheme.shapes.extraLarge,
) {
    val finalModifier = if (!isEnabled) modifier.alpha(0.7f) else modifier

    val iconRotation = remember { Animatable(0f) }
    val iconScale = remember { Animatable(1f) }

    LaunchedEffect(isSelected) {
        if (isSelected) {
            when (icon) {
                R.drawable.icons8_timer_no_shadow_64 -> {
                    iconRotation.snapTo(0f)
                    iconRotation.animateTo(
                        targetValue = 45f,
                        animationSpec = spring(stiffness = Spring.StiffnessMedium, dampingRatio = Spring.DampingRatioMediumBouncy),
                    )
                }

                R.drawable.icons8_stopwatch_no_shadow_64 -> {
                    iconRotation.snapTo(0f)
                    iconRotation.animateTo(15f, spring(stiffness = Spring.StiffnessHigh))
                    iconRotation.animateTo(-15f, spring(stiffness = Spring.StiffnessHigh))
                    iconRotation.animateTo(8f, spring(stiffness = Spring.StiffnessMedium))
                    iconRotation.animateTo(-8f, spring(stiffness = Spring.StiffnessMedium))
                    iconRotation.animateTo(0f, spring(stiffness = Spring.StiffnessLow))
                }

                R.drawable.icons8_block_120 -> {
                    iconScale.snapTo(1f)
                    iconScale.animateTo(1.25f, spring(stiffness = Spring.StiffnessMedium, dampingRatio = Spring.DampingRatioMediumBouncy))
                    iconScale.animateTo(1.0f, spring(stiffness = Spring.StiffnessLow))
                }
            }
        } else {
            iconRotation.snapTo(0f)
            iconScale.snapTo(1f)
        }
    }

    ToggleButton(
        checked = isSelected,
        onCheckedChange = { onClick() },
        modifier = finalModifier.fillMaxSize(),
        enabled = isEnabled,
        colors = ToggleButtonColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = MaterialTheme.colorScheme.onSurface,
            disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.38f),
            disabledContentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
            checkedContainerColor = MaterialTheme.colorScheme.primary,
            checkedContentColor = MaterialTheme.colorScheme.onPrimary,
        ),
        shapes = ToggleButtonShapes(
            shape = MaterialTheme.shapes.large,
            // Pressing a selected button keeps its selected shape, so nothing attached to it detaches
            pressedShape = if (isSelected) checkedShape else MaterialTheme.shapes.extraLarge,
            checkedShape = checkedShape,
        ),
        interactionSource = interactionSource,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Image(
                painter = painterResource(id = icon),
                // The text below already labels the button
                contentDescription = null,
                modifier = Modifier
                    .size(32.dp)
                    .graphicsLayer(
                        scaleX = iconScale.value,
                        scaleY = iconScale.value,
                        rotationZ = iconRotation.value,
                    ),
            )
            AutoResizingText(
                text = text,
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}

@DevicePreviews
@Composable
fun TodayBlockingControlsPreview() {
    ScrollessTheme(darkTheme = true) {
        Surface {
            TodayBlockingControls(
                uiState = HomeUiState(blockOption = BlockOption.BlockAll),
                isBlockingActive = true,
                isPauseActive = false,
                pauseRemainingMillis = 0L,
                onBlockOptionSelected = {},
                onConfigureDailyLimit = {},
                onIntervalTimerClick = {},
                onIntervalTimerEdit = {},
                onPauseToggle = { _ -> },
            )
        }
    }
}
