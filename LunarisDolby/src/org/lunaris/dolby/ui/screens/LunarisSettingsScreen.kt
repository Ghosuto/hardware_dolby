/*
 * Copyright (C) 2024-2026 Lunaris AOSP
 * SPDX-License-Identifier: Apache-2.0
 */

@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package org.lunaris.dolby.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.SpatialAudio
import androidx.compose.material.icons.rounded.SpatialTracking
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import org.lunaris.dolby.R
import org.lunaris.dolby.domain.models.DolbyUiState
import org.lunaris.dolby.ui.components.DolbyCollapsibleHeaderScaffold
import org.lunaris.dolby.ui.components.ExpressiveEmptyState
import org.lunaris.dolby.ui.components.ExpressiveErrorState
import org.lunaris.dolby.ui.components.ExpressiveLoadingState
import org.lunaris.dolby.ui.components.ModernSettingSelector
import org.lunaris.dolby.ui.components.ModernSettingSlider
import org.lunaris.dolby.ui.components.ModernSettingSwitch
import org.lunaris.dolby.ui.components.ModernSettingsGroup
import org.lunaris.dolby.ui.viewmodel.DolbyViewModel

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun LunarisSettingsScreen(
    viewModel: DolbyViewModel,
    navController: NavController,
    bottomPadding: Dp = 0.dp,
) {
    val uiState by viewModel.uiState.collectAsState()
    val listState = rememberLazyListState()

    DolbyCollapsibleHeaderScaffold(
        title = stringResource(R.string.lunaris_settings),
        containerColor = MaterialTheme.colorScheme.surface,
    ) { paddingValues ->
        Box(modifier = Modifier.fillMaxSize()) {
            when (val state = uiState) {
                is DolbyUiState.Loading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(paddingValues),
                        contentAlignment = Alignment.Center,
                    ) {
                        ExpressiveLoadingState(message = stringResource(R.string.loading))
                    }
                }

                is DolbyUiState.Success -> {
                    ModernAdvancedSettingsContent(
                        state = state,
                        listState = listState,
                        viewModel = viewModel,
                        bottomPadding = bottomPadding,
                        modifier = Modifier.padding(paddingValues),
                    )
                }

                is DolbyUiState.Error -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(paddingValues),
                        contentAlignment = Alignment.Center,
                    ) {
                        ExpressiveErrorState(
                            message = state.message,
                            onRetry = { viewModel.loadSettings() },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ModernAdvancedSettingsContent(
    state: DolbyUiState.Success,
    listState: LazyListState,
    viewModel: DolbyViewModel,
    bottomPadding: Dp,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        state = listState,
        contentPadding = PaddingValues(
            start = 20.dp,
            top = 32.dp,
            end = 20.dp,
            bottom = 16.dp + bottomPadding,
        ),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        if (!state.settings.enabled) {
            item {
                DisabledAdvancedCard(onEnable = { viewModel.setDolbyEnabled(true) })
            }
            return@LazyColumn
        }

        val bassOn = state.profileSettings.bassLevel > 0
        val midOn = state.profileSettings.midLevel > 0
        val trebleOn = state.profileSettings.trebleLevel > 0

        item {
            ModernSettingsGroup(
                title = stringResource(R.string.dolby_category_settings),
            ) {
                item {
                    ModernSettingSwitch(
                        title = stringResource(R.string.dolby_bass_enhancer),
                        subtitle = stringResource(R.string.dolby_bass_enhancer_summary),
                        checked = bassOn,
                        onCheckedChange = { enabled ->
                            if (enabled && state.profileSettings.bassLevel == 0) {
                                viewModel.setBassLevel(50)
                            } else if (!enabled) {
                                viewModel.setBassLevel(0)
                            }
                        },
                        icon = Icons.Rounded.MusicNote,
                    )
                }

                item(visible = bassOn) {
                    ModernSettingSelector(
                        title = stringResource(R.string.dolby_bass_curve),
                        currentValue = state.profileSettings.bassCurve,
                        entries = R.array.dolby_bass_curve_entries,
                        values = R.array.dolby_bass_curve_values,
                        onValueChange = { viewModel.setBassCurve(it) },
                        icon = Icons.Rounded.Equalizer,
                    )
                }

                item(visible = bassOn) {
                    ModernSettingSlider(
                        title = stringResource(R.string.dolby_bass_level),
                        value = state.profileSettings.bassLevel,
                        onValueChange = { viewModel.setBassLevel(it.toInt()) },
                        valueRange = 0f..100f,
                        steps = 19,
                        valueLabel = { "$it%" },
                    )
                }

                item {
                    ModernSettingSwitch(
                        title = stringResource(R.string.dolby_mid_enhancer),
                        subtitle = stringResource(R.string.dolby_mid_enhancer_summary),
                        checked = midOn,
                        onCheckedChange = { enabled ->
                            if (enabled && state.profileSettings.midLevel == 0) {
                                viewModel.setMidLevel(40)
                            } else if (!enabled) {
                                viewModel.setMidLevel(0)
                            }
                        },
                        icon = Icons.Rounded.VolumeUp,
                    )
                }

                item(visible = midOn) {
                    ModernSettingSlider(
                        title = stringResource(R.string.dolby_mid_level),
                        value = state.profileSettings.midLevel,
                        onValueChange = { viewModel.setMidLevel(it.toInt()) },
                        valueRange = 0f..100f,
                        steps = 19,
                        valueLabel = { "$it%" },
                    )
                }

                item {
                    ModernSettingSwitch(
                        title = stringResource(R.string.dolby_treble_enhancer),
                        subtitle = stringResource(R.string.dolby_treble_enhancer_summary),
                        checked = trebleOn,
                        onCheckedChange = { enabled ->
                            if (enabled && state.profileSettings.trebleLevel == 0) {
                                viewModel.setTrebleLevel(30)
                            } else if (!enabled) {
                                viewModel.setTrebleLevel(0)
                            }
                        },
                        icon = Icons.Rounded.GraphicEq,
                    )
                }

                item(visible = trebleOn) {
                    ModernSettingSlider(
                        title = stringResource(R.string.dolby_treble_level),
                        value = state.profileSettings.trebleLevel,
                        onValueChange = { viewModel.setTrebleLevel(it.toInt()) },
                        valueRange = 0f..100f,
                        steps = 19,
                        valueLabel = { "$it%" },
                    )
                }
            }
        }

        val spatial = state.spatialAudio
        if (spatial.supported) {
            val showHeadTracking = spatial.enabled && spatial.headTrackingAvailable
            item {
                ModernSettingsGroup(title = stringResource(R.string.dolby_spatial_audio)) {
                    item {
                        ModernSettingSwitch(
                            title = stringResource(R.string.dolby_spatial_audio),
                            subtitle = stringResource(
                                if (spatial.available) {
                                    R.string.dolby_spatial_audio_summary
                                } else {
                                    R.string.dolby_spatial_audio_unavailable
                                }
                            ),
                            checked = spatial.enabled,
                            enabled = spatial.available,
                            onCheckedChange = { viewModel.setSpatialAudioEnabled(it) },
                            icon = Icons.Rounded.SpatialAudio,
                        )
                    }

                    item(visible = showHeadTracking) {
                        ModernSettingSwitch(
                            title = stringResource(R.string.dolby_head_tracking),
                            subtitle = stringResource(R.string.dolby_head_tracking_summary),
                            checked = spatial.headTrackingEnabled,
                            onCheckedChange = { viewModel.setHeadTrackingEnabled(it) },
                            icon = Icons.Rounded.SpatialTracking,
                        )
                    }
                }
            }
        }

        item {
            ModernSettingsGroup(title = stringResource(R.string.dolby_volume_leveler)) {
                item {
                    ModernSettingSwitch(
                        title = stringResource(R.string.dolby_volume_leveler),
                        subtitle = stringResource(R.string.dolby_volume_leveler_summary),
                        checked = state.settings.volumeLevelerEnabled,
                        onCheckedChange = { viewModel.setVolumeLeveler(it) },
                        icon = Icons.Rounded.BarChart,
                    )
                }
            }
        }

        if (state.settings.currentProfile == 0) {
            item {
                ProfileFooter()
            }
            return@LazyColumn
        }

        item {
            ModernSettingsGroup(title = stringResource(R.string.dolby_surround_virtualizer)) {
                item {
                    if (state.isOnSpeaker) {
                        ModernSettingSwitch(
                            title = stringResource(R.string.dolby_spk_virtualizer),
                            subtitle = stringResource(R.string.dolby_spk_virtualizer_summary),
                            checked = state.profileSettings.speakerVirtualizerEnabled,
                            onCheckedChange = { viewModel.setSpeakerVirtualizer(it) },
                            icon = Icons.Rounded.Speaker,
                        )
                    } else {
                        ModernSettingSwitch(
                            title = stringResource(R.string.dolby_hp_virtualizer),
                            subtitle = stringResource(R.string.dolby_hp_virtualizer_summary),
                                                            checked = state.profileSettings.headphoneVirtualizerEnabled,

                            onCheckedChange = { viewModel.setHeadphoneVirtualizer(it) },
                            icon = Icons.Rounded.Headphones,
                        )
                    }
                }

                item(visible = !state.isOnSpeaker && state.profileSettings.headphoneVirtualizerEnabled) {
                    ModernSettingSlider(
                        title = stringResource(R.string.dolby_hp_virtualizer_dolby_strength),
                        value = state.profileSettings.stereoWideningAmount,
                        onValueChange = { viewModel.setStereoWidening(it.toInt()) },
                        valueRange = 4f..64f,
                        steps = 59,
                    )
                }
            }
        }

        item {
            ModernSettingsGroup(title = stringResource(R.string.dolby_dialogue_enhancer)) {
                item {
                    ModernSettingSwitch(
                        title = stringResource(R.string.dolby_dialogue_enhancer),
                        subtitle = stringResource(R.string.dolby_dialogue_enhancer_summary),
                                                    checked = state.profileSettings.dialogueEnhancerEnabled,

                        onCheckedChange = { viewModel.setDialogueEnhancer(it) },
                        icon = Icons.Rounded.RecordVoiceOver,
                    )
                }

                item(visible = state.profileSettings.dialogueEnhancerEnabled) {
                    ModernSettingSlider(
                        title = stringResource(R.string.dolby_dialogue_enhancer_dolby_strength),
                        value = state.profileSettings.dialogueEnhancerAmount,
                        onValueChange = { viewModel.setDialogueEnhancerAmount(it.toInt()) },
                        valueRange = 1f..12f,
                        steps = 10,
                    )
                }
            }
        }
    }
}

@Composable
private fun ProfileFooter() {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
    ) {
        Row(
            modifier = Modifier.padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.Info,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(22.dp),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = stringResource(R.string.dolby_adv_settings_footer),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
        }
    }
}

@Composable
private fun DisabledAdvancedCard(onEnable: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        ExpressiveEmptyState(
            icon = Icons.Rounded.PowerSettingsNew,
            title = stringResource(R.string.dolby_disabled_title),
            subtitle = stringResource(R.string.dolby_disabled_advanced_summary),
            actionLabel = stringResource(R.string.dolby_enable_action),
            onAction = onEnable,
        )
    }
}

@Composable
@Suppress("unused")
private fun UnusedStringArrays() {
    stringArrayResource(R.array.dolby_profile_entries)
    stringArrayResource(R.array.dolby_profile_values)
}
