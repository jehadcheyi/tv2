package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.CustomChannelEntity
import com.example.data.local.RegisteredDeviceEntity
import com.example.data.local.UserPreferences
import com.example.localization.LocalizedStrings
import com.example.model.AppLanguage
import com.example.model.ChannelCategory
import com.example.model.StreamQuality
import com.example.model.StreamType
import com.example.ui.theme.CardBorderSubtle
import com.example.ui.theme.LiveCoral
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SecondaryNavy
import com.example.ui.theme.Turquoise
import com.example.ui.theme.Violet

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    preferences: UserPreferences,
    devices: List<RegisteredDeviceEntity>,
    customChannels: List<CustomChannelEntity>,
    currentDeviceId: String,
    strings: LocalizedStrings,
    onLanguageChange: (AppLanguage) -> Unit,
    onQualityChange: (StreamQuality) -> Unit,
    onSubtitlesChange: (Boolean) -> Unit,
    onSyncSources: (String, String, String) -> Unit,
    onAddCustomChannel: (String, String, String, ChannelCategory, StreamType) -> Unit,
    onDeleteCustomChannel: (String) -> Unit,
    onRemoveDevice: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var m3uUrl by remember { mutableStateOf(preferences.customM3uUrl) }
    var xmltvUrl by remember { mutableStateOf(preferences.customXmltvUrl) }
    var apiServerUrl by remember { mutableStateOf(preferences.apiServerUrl) }

    LaunchedEffect(preferences.customM3uUrl, preferences.customXmltvUrl, preferences.apiServerUrl) {
        if (m3uUrl.isBlank() && preferences.customM3uUrl.isNotBlank()) m3uUrl = preferences.customM3uUrl
        if (xmltvUrl.isBlank() && preferences.customXmltvUrl.isNotBlank()) xmltvUrl = preferences.customXmltvUrl
        if (apiServerUrl.isBlank() && preferences.apiServerUrl.isNotBlank()) apiServerUrl = preferences.apiServerUrl
    }

    var newChannelName by remember { mutableStateOf("") }
    var newChannelUrl by remember { mutableStateOf("") }
    var newChannelLogo by remember { mutableStateOf("") }
    var newChannelStreamType by remember { mutableStateOf(StreamType.HLS) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            Text(
                text = strings.settingsTitle,
                style = MaterialTheme.typography.headlineMedium,
                color = PureWhite
            )
        }

        // Language Selection
        item {
            SettingsCard(title = strings.languageLabel) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AppLanguage.entries.forEach { lang ->
                        val selected = lang == preferences.language
                        FilterChip(
                            selected = selected,
                            onClick = { onLanguageChange(lang) },
                            label = { Text(lang.nativeLabel) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Turquoise,
                                selectedLabelColor = MidnightNavy,
                                containerColor = MidnightNavy,
                                labelColor = PureWhite
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = CardBorderSubtle
                            ),
                            modifier = Modifier.testTag("settings_lang_${lang.code}")
                        )
                    }
                }
            }
        }

        // Playback Quality & Subtitles
        item {
            SettingsCard(title = strings.qualityLabel) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StreamQuality.entries.forEach { q ->
                        val selected = q == preferences.preferredQuality
                        FilterChip(
                            selected = selected,
                            onClick = { onQualityChange(q) },
                            label = { Text(q.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Violet,
                                selectedLabelColor = PureWhite,
                                containerColor = MidnightNavy,
                                labelColor = MutedSlate
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = CardBorderSubtle
                            ),
                            modifier = Modifier.testTag("settings_quality_${q.name.lowercase()}")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = strings.subtitlesLabel,
                            style = MaterialTheme.typography.titleMedium,
                            color = PureWhite
                        )
                        Text(
                            text = if (preferences.subtitlesEnabled) strings.subtitlesOn else strings.subtitlesOff,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Turquoise
                        )
                    }
                    Switch(
                        checked = preferences.subtitlesEnabled,
                        onCheckedChange = onSubtitlesChange,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = MidnightNavy,
                            checkedTrackColor = Turquoise
                        ),
                        modifier = Modifier.testTag("settings_subtitles_switch")
                    )
                }
            }
        }

        // Device Management
        item {
            SettingsCard(title = strings.devicesSection) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    devices.forEach { dev ->
                        val isCurrent = dev.deviceId == currentDeviceId
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MidnightNavy,
                            border = BorderStroke(1.dp, if (isCurrent) Turquoise else CardBorderSubtle)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Devices,
                                        contentDescription = null,
                                        tint = if (isCurrent) Turquoise else Violet
                                    )
                                    Column {
                                        Text(
                                            text = dev.deviceName,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = PureWhite
                                        )
                                        Text(
                                            text = buildString {
                                                append(dev.platform)
                                                append(" • v")
                                                append(dev.appVersion)
                                                if (isCurrent) append(" • ${strings.thisDevice}")
                                            },
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = if (isCurrent) Turquoise else MutedSlate
                                        )
                                    }
                                }
                                if (!isCurrent) {
                                    IconButton(onClick = { onRemoveDevice(dev.deviceId) }) {
                                        Icon(
                                            imageVector = Icons.Filled.Delete,
                                            contentDescription = strings.removeDevice,
                                            tint = LiveCoral
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Optional M3U / XMLTV / FastAPI Sources + Custom Channels
        item {
            SettingsCard(title = strings.sourcesSection) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    DarkField(
                        value = m3uUrl,
                        onValueChange = { m3uUrl = it },
                        label = strings.customM3uLabel
                    )
                    DarkField(
                        value = xmltvUrl,
                        onValueChange = { xmltvUrl = it },
                        label = strings.customXmltvLabel
                    )
                    DarkField(
                        value = apiServerUrl,
                        onValueChange = { apiServerUrl = it },
                        label = strings.apiServerLabel,
                        placeholder = strings.apiServerHint
                    )
                    Button(
                        onClick = { onSyncSources(m3uUrl, xmltvUrl, apiServerUrl) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Turquoise,
                            contentColor = MidnightNavy
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("sync_sources_button")
                    ) {
                        Icon(imageVector = Icons.Filled.Refresh, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.syncSourcesButton, fontWeight = FontWeight.Bold)
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = strings.addChannelTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = PureWhite
                    )
                    DarkField(
                        value = newChannelName,
                        onValueChange = { newChannelName = it },
                        label = strings.channelNameHint
                    )
                    DarkField(
                        value = newChannelUrl,
                        onValueChange = { newChannelUrl = it },
                        label = strings.streamUrlHint
                    )
                    DarkField(
                        value = newChannelLogo,
                        onValueChange = { newChannelLogo = it },
                        label = strings.logoUrlHint
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StreamType.entries.forEach { st ->
                            FilterChip(
                                selected = newChannelStreamType == st,
                                onClick = { newChannelStreamType = st },
                                label = { Text(st.name) }
                            )
                        }
                    }
                    Button(
                        onClick = {
                            if (newChannelName.isNotBlank() && newChannelUrl.isNotBlank()) {
                                onAddCustomChannel(
                                    newChannelName,
                                    newChannelUrl,
                                    newChannelLogo,
                                    ChannelCategory.CUSTOM,
                                    newChannelStreamType
                                )
                                newChannelName = ""
                                newChannelUrl = ""
                                newChannelLogo = ""
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Violet,
                            contentColor = PureWhite
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("save_custom_channel_button")
                    ) {
                        Icon(imageVector = Icons.Filled.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.saveChannelButton)
                    }

                    customChannels.forEach { ch ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MidnightNavy,
                            border = BorderStroke(1.dp, CardBorderSubtle)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(ch.name, style = MaterialTheme.typography.titleMedium, color = PureWhite)
                                    Text("${ch.streamType} • ${ch.streamUrl}", style = MaterialTheme.typography.bodyMedium, color = MutedSlate, maxLines = 1)
                                }
                                IconButton(onClick = { onDeleteCustomChannel(ch.id) }) {
                                    Icon(imageVector = Icons.Filled.Delete, contentDescription = null, tint = LiveCoral)
                                }
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }
}

@Composable
private fun SettingsCard(
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = SecondaryNavy,
        border = BorderStroke(1.dp, CardBorderSubtle)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = Turquoise
            )
            Spacer(modifier = Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
private fun DarkField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String? = null
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        placeholder = placeholder?.let { { Text(it, color = MutedSlate) } },
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = MidnightNavy,
            unfocusedContainerColor = MidnightNavy,
            focusedBorderColor = Turquoise,
            unfocusedBorderColor = CardBorderSubtle,
            focusedTextColor = PureWhite,
            unfocusedTextColor = PureWhite,
            focusedLabelColor = Turquoise,
            unfocusedLabelColor = MutedSlate
        ),
        modifier = Modifier.fillMaxWidth()
    )
}
