/*
 * Copyright (C) 2024-2026 Lunaris AOSP
 * SPDX-License-Identifier: Apache-2.0
 */

@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package org.lunaris.dolby.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.ClearAll
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import androidx.navigation.NavController
import kotlinx.coroutines.launch
import org.lunaris.dolby.R
import org.lunaris.dolby.data.AppInfo
import org.lunaris.dolby.domain.models.AppProfileUiState
import org.lunaris.dolby.ui.components.DolbyCollapsibleHeaderScaffold
import org.lunaris.dolby.ui.components.DolbyHeaderAction
import org.lunaris.dolby.ui.components.DolbyHeaderActionGroup
import org.lunaris.dolby.ui.components.DolbyPageHeading
import org.lunaris.dolby.ui.components.DolbyTopAppBar
import org.lunaris.dolby.ui.components.ExpressiveEmptyState
import org.lunaris.dolby.ui.components.ExpressiveErrorState
import org.lunaris.dolby.ui.components.ExpressiveLoadingState
import org.lunaris.dolby.ui.components.ModernConfirmDialog
import org.lunaris.dolby.ui.components.ModernSettingSelector
import org.lunaris.dolby.ui.components.BottomSheet
import org.lunaris.dolby.ui.components.expressivePress
import org.lunaris.dolby.ui.components.groupedItemShape
import org.lunaris.dolby.ui.components.profileIconFor
import org.lunaris.dolby.ui.viewmodel.AppProfileViewModel
import org.lunaris.dolby.utils.HapticFeedbackHelper
import org.lunaris.dolby.utils.rememberHapticFeedback

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun PerAppAudioProfilesScreen(
    viewModel: AppProfileViewModel,
    navController: NavController
) {
    val uiState by viewModel.uiState.collectAsState()
    val listState = rememberLazyListState()
    var searchQuery by remember { mutableStateOf("") }
    var assignedOnly by remember { mutableStateOf(false) }
    var showClearAllDialog by remember { mutableStateOf(false) }

    val headerContent: (@Composable () -> Unit)? = if (uiState is AppProfileUiState.Success) {
        val state = uiState as AppProfileUiState.Success
        {
            AppProfileSearchHeader(
                searchQuery = searchQuery,
                onSearchQueryChange = { searchQuery = it },
                assignedOnly = assignedOnly,
                onAssignedOnlyChange = { assignedOnly = it },
                totalCount = state.apps.size,
                assignedCount = state.apps.count { it.assignedProfile >= 0 },
            )
        }
    } else null

    DolbyCollapsibleHeaderScaffold(
        title = stringResource(R.string.app_profiles_title),
        navigationIcon = {
            IconButton(
                onClick = { navController.navigateUp() },
                modifier = Modifier.padding(start = 12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(50))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.dolby_back),
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(25.dp),
                    )
                }
            }
        },
        actions = {
            val state = uiState as? AppProfileUiState.Success
            val headerActions = buildList {
                if (state != null && state.appsWithProfiles.isNotEmpty()) {
                    add(
                        DolbyHeaderAction(
                            icon = Icons.Rounded.ClearAll,
                            contentDescription = stringResource(R.string.app_profiles_clear_all),
                            onClick = { showClearAllDialog = true },
                        )
                    )
                }
                add(
                    DolbyHeaderAction(
                        icon = Icons.Rounded.Refresh,
                        contentDescription = stringResource(R.string.dolby_refresh),
                        onClick = { viewModel.loadApps() },
                    )
                )
            }
            DolbyHeaderActionGroup(actions = headerActions)
        },
        headerContent = headerContent,
        containerColor = MaterialTheme.colorScheme.surface,
    ) { paddingValues ->
        when (val state = uiState) {
            is AppProfileUiState.Loading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues),
                    contentAlignment = Alignment.Center
                ) {
                    ExpressiveLoadingState(message = stringResource(R.string.app_profiles_loading))
                }
            }
            is AppProfileUiState.Success -> {
                val assignedCount = remember(state.apps) { state.apps.count { it.assignedProfile >= 0 } }
                val filteredApps = remember(state.apps, searchQuery, assignedOnly) {
                    state.apps.filter { app ->
                        val matchesFilter = !assignedOnly || app.assignedProfile >= 0
                        val matchesQuery = searchQuery.isBlank() ||
                            app.appName.contains(searchQuery, ignoreCase = true) ||
                            app.packageName.contains(searchQuery, ignoreCase = true)
                        matchesFilter && matchesQuery
                    }
                }

                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
                        .navigationBarsPadding(),
                    contentPadding = PaddingValues(start = 20.dp, top = 32.dp, end = 20.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    if (filteredApps.isEmpty()) {
                        item(key = "empty") {
                            ExpressiveEmptyState(
                                icon = Icons.Rounded.SearchOff,
                                title = stringResource(R.string.app_profiles_no_apps_found),
                                modifier = Modifier.padding(top = 24.dp)
                            )
                        }
                    } else {
                        itemsIndexed(filteredApps, key = { _, app -> app.packageName }) { index, app ->
                            AppProfileItem(
                                app = app,
                                shape = groupedItemShape(index, filteredApps.size),
                                onProfileSelected = { profile ->
                                    viewModel.setAppProfile(app.packageName, profile)
                                }
                            )
                        }
                    }
                }
            }
            is AppProfileUiState.Error -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues),
                    contentAlignment = Alignment.Center
                ) {
                    ExpressiveErrorState(
                        message = state.message,
                        onRetry = { viewModel.loadApps() }
                    )
                }
            }
        }
    }

    if (showClearAllDialog) {
        ModernConfirmDialog(
            title = stringResource(R.string.app_profiles_clear_all),
            message = stringResource(R.string.app_profiles_clear_all_message),
            icon = Icons.Rounded.ClearAll,
            isDestructive = true,
            onConfirm = {
                viewModel.clearAllAppProfiles()
                showClearAllDialog = false
            },
            onDismiss = { showClearAllDialog = false }
        )
    }
}

@Composable
private fun AppProfileSearchHeader(
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    assignedOnly: Boolean,
    onAssignedOnlyChange: (Boolean) -> Unit,
    totalCount: Int,
    assignedCount: Int,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .padding(start = 16.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.width(8.dp))
                BasicTextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        color = MaterialTheme.colorScheme.onSurface,
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    decorationBox = { innerTextField ->
                        Box(contentAlignment = Alignment.CenterStart) {
                            if (searchQuery.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.app_profiles_search_placeholder),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            innerTextField()
                        }
                    },
                )
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchQueryChange("") }) {
                        Icon(
                            imageVector = Icons.Rounded.Clear,
                            contentDescription = stringResource(R.string.dolby_autoeq_clear),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        ModernSettingSelector(
            title = null,
            options = listOf(
                0 to stringResource(R.string.app_profiles_filter_all, totalCount),
                1 to stringResource(R.string.app_profiles_filter_assigned, assignedCount),
            ),
            currentValue = if (assignedOnly) 1 else 0,
            onValueChange = { onAssignedOnlyChange(it == 1) },
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(0.dp),
        )
    }
}

@Composable
private fun AppProfileItem(
    app: AppInfo,
    shape: Shape,
    onProfileSelected: (Int) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val profiles = stringArrayResource(R.array.dolby_profile_entries)
    val profileValues = stringArrayResource(R.array.dolby_profile_values)
    val haptic = rememberHapticFeedback()
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val iconPx = with(density) { 44.dp.roundToPx() }
    val appBitmap: ImageBitmap? = remember(app.packageName, iconPx) {
        runCatching { app.icon?.toBitmap(iconPx, iconPx)?.asImageBitmap() }.getOrNull()
    }

    val isAssigned = app.assignedProfile >= 0
    val containerColor by animateColorAsState(
        targetValue = if (isAssigned) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        },
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "app_row_bg"
    )
    val contentColor by animateColorAsState(
        targetValue = if (isAssigned) {
            MaterialTheme.colorScheme.onSecondaryContainer
        } else {
            MaterialTheme.colorScheme.onSurface
        },
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "app_row_fg"
    )

    val currentProfileName = if (isAssigned) {
        val index = profileValues.indexOfFirst { it.toIntOrNull() == app.assignedProfile }
        if (index >= 0) profiles[index] else stringResource(R.string.app_profiles_default)
    } else {
        stringResource(R.string.app_profiles_default)
    }

    val pillInteraction = remember { MutableInteractionSource() }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = shape,
        color = containerColor,
        contentColor = contentColor
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (appBitmap != null) {
                Image(
                    bitmap = appBitmap,
                    contentDescription = app.appName,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(13.dp))
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.Apps,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(26.dp)
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = app.appName,
                    style = MaterialTheme.typography.titleSmallEmphasized,
                    color = contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = app.packageName,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isAssigned) {
                        contentColor.copy(alpha = 0.78f)
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            Box {
                Surface(
                    onClick = {
                        scope.launch { haptic.performHaptic(HapticFeedbackHelper.HapticIntensity.TICK) }
                        expanded = true
                    },
                    interactionSource = pillInteraction,
                    modifier = Modifier.expressivePress(pillInteraction, scaleDown = 0.94f),
                    shape = CircleShape,
                    color = if (isAssigned) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHighest
                    },
                    contentColor = if (isAssigned) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (isAssigned) {
                            Icon(
                                imageVector = profileIconFor(app.assignedProfile),
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Text(
                            text = currentProfileName,
                            style = MaterialTheme.typography.labelLargeEmphasized,
                            maxLines = 1
                        )
                        Icon(
                            imageVector = Icons.Rounded.ArrowDropDown,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

            }
        }
    }

    if (expanded) {
        AppProfilePickerSheet(
            appName = app.appName,
            currentProfile = app.assignedProfile,
            onDismiss = { expanded = false },
            onSelected = { profile ->
                scope.launch { haptic.performHaptic(HapticFeedbackHelper.HapticIntensity.CLICK) }
                onProfileSelected(profile)
                expanded = false
            }
        )
    }
}

@Composable
private fun AppProfilePickerSheet(
    appName: String,
    currentProfile: Int,
    onDismiss: () -> Unit,
    onSelected: (Int) -> Unit,
) {
    val profiles = stringArrayResource(R.array.dolby_profile_entries)
    val profileValues = stringArrayResource(R.array.dolby_profile_values)
    val profileOptions = buildList {
        add(-1 to stringResource(R.string.app_profiles_default))
        profiles.forEachIndexed { index, name ->
            profileValues.getOrNull(index)?.toIntOrNull()?.let { add(it to name) }
        }
    }

    BottomSheet(
        onDismissRequest = onDismiss,
        title = appName,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            profileOptions.forEachIndexed { index, (value, label) ->
                val selected = value == currentProfile
                Surface(
                    onClick = { onSelected(value) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = groupedItemShape(index, profileOptions.size),
                    color = if (selected) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                    contentColor = if (selected) {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = if (value < 0) Icons.Rounded.Apps else profileIconFor(value),
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                            tint = if (selected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = label,
                            style = if (selected) {
                                MaterialTheme.typography.bodyLargeEmphasized
                            } else {
                                MaterialTheme.typography.bodyLarge
                            },
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (selected) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
            }
        }
    }
}
