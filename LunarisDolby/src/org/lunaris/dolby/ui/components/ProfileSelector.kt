/*
 * Copyright (C) 2026 Lunaris AOSP
 * SPDX-License-Identifier: Apache-2.0
 */

@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
)

package org.lunaris.dolby.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Coffee
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.lunaris.dolby.R
import org.lunaris.dolby.utils.HapticFeedbackHelper
import org.lunaris.dolby.utils.rememberHapticFeedback

@Composable
fun ProfileSelector(
    currentProfile: Int,
    onProfileChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val profiles = stringArrayResource(R.array.dolby_profile_entries)
    val values = stringArrayResource(R.array.dolby_profile_values)
    val haptic = rememberHapticFeedback()
    val scope = rememberCoroutineScope()
    val options = profiles.mapIndexedNotNull { index, name ->
        values.getOrNull(index)?.toIntOrNull()?.let { it to name }
    }
    val selectProfile: (Int) -> Unit = { value ->
        if (value != currentProfile) {
            scope.launch {
                haptic.performHaptic(HapticFeedbackHelper.HapticIntensity.CLICK)
            }
            onProfileChange(value)
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        DolbySectionLabel(stringResource(R.string.dolby_profile_title))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .selectableGroup(),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                val readableWidth = maxWidth / LocalDensity.current.fontScale
                val columns = when {
                    readableWidth >= 420.dp -> 3
                    readableWidth >= 240.dp -> 2
                    else -> 1
                }
                // With an odd number of profiles, Dynamic takes the full-width
                // row so the remaining profiles pair up evenly below it.
                val profileValues = options.map { it.first }
                val rows = if (columns > 1 && profileValues.size % columns != 0) {
                    buildList {
                        add(listOf(profileValues.first()))
                        addAll(profileValues.drop(1).chunked(columns))
                    }
                } else {
                    profileValues.chunked(columns)
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    rows.forEachIndexed { rowIndex, row ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Min),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            row.forEachIndexed { colIndex, value ->
                                val name = options.first { it.first == value }.second
                                ProfileTile(
                                    title = name,
                                    icon = profileIconFor(value),
                                    selected = currentProfile == value,
                                    onClick = { selectProfile(value) },
                                    shape = connectedTileShape(
                                        row = rowIndex,
                                        col = colIndex,
                                        rowCount = rows.size,
                                        columnCount = row.size,
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight(),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

fun connectedTileShape(
    row: Int,
    col: Int,
    rowCount: Int,
    columnCount: Int,
    outerCorner: Dp = 20.dp,
    edgeCorner: Dp = 12.dp,
    innerCorner: Dp = 4.dp,
): RoundedCornerShape {
    fun corner(outerRow: Boolean, outerColumn: Boolean) = when {
        outerRow && outerColumn -> outerCorner
        outerRow || outerColumn -> edgeCorner
        else -> innerCorner
    }

    return RoundedCornerShape(
        topStart = corner(row == 0, col == 0),
        topEnd = corner(row == 0, col == columnCount - 1),
        bottomStart = corner(row == rowCount - 1, col == 0),
        bottomEnd = corner(row == rowCount - 1, col == columnCount - 1),
    )
}

fun profileIconFor(profileValue: Int): ImageVector = when (profileValue) {
    0 -> Icons.Rounded.AutoAwesome
    1 -> Icons.Rounded.Movie
    2 -> Icons.Rounded.MusicNote
    3 -> Icons.Rounded.SportsEsports
    4 -> Icons.Rounded.Work
    5 -> Icons.Rounded.Coffee
    else -> Icons.Rounded.Favorite
}

@Composable
private fun ProfileTile(
    title: String,
    icon: ImageVector,
    selected: Boolean,
    shape: RoundedCornerShape,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "profile_press",
    )
    val containerColor by animateColorAsState(
        targetValue = if (selected) colors.primary else colors.surfaceContainer,
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "profile_container",
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) colors.onPrimary else colors.onSurface,
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "profile_content",
    )

    Surface(
        selected = selected,
        onClick = onClick,
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .semantics { role = Role.RadioButton },
        shape = shape,
        color = containerColor,
        contentColor = contentColor,
        interactionSource = interactionSource,
    ) {
        Column(
            modifier = Modifier
                .heightIn(min = 96.dp)
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically),
        ) {
            ProfileIcon(icon, selected)
            Text(
                text = title,
                style = if (selected) MaterialTheme.typography.titleSmallEmphasized
                else MaterialTheme.typography.titleSmall,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ProfileIcon(icon: ImageVector, selected: Boolean) {
    val tintColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.onPrimary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "profile_icon_tint"
    )
    val iconScale by animateFloatAsState(
        targetValue = if (selected) 1.06f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "profile_icon_scale"
    )

    Icon(
        imageVector = icon,
        contentDescription = null,
        modifier = Modifier
            .size(26.dp)
            .graphicsLayer {
                scaleX = iconScale
                scaleY = iconScale
            },
        tint = tintColor,
    )
}

@Composable
private fun ProfileSelectionMark(selected: Boolean) {
    Box(Modifier.size(22.dp), contentAlignment = Alignment.Center) {
        AnimatedVisibility(
            visible = selected,
            enter = scaleIn(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium
                )
            ) + fadeIn(MaterialTheme.motionScheme.fastEffectsSpec()),
            exit = scaleOut(MaterialTheme.motionScheme.fastSpatialSpec()) +
                fadeOut(MaterialTheme.motionScheme.fastEffectsSpec())
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.onPrimary,
                contentColor = MaterialTheme.colorScheme.primary,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    modifier = Modifier
                        .size(22.dp)
                        .padding(3.dp),
                )
            }
        }
    }
}
