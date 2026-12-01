package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.localization.LocalizedStrings
import com.example.model.Channel
import com.example.model.ChannelCategory
import com.example.model.EpgProgram
import com.example.ui.components.ChannelLogoBadge
import com.example.ui.components.FocusableChannelCard
import com.example.ui.components.LiveBadgePill
import com.example.ui.theme.CardBorderSubtle
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SecondaryNavy
import com.example.ui.theme.Turquoise
import com.example.ui.theme.Violet

@Composable
fun SearchScreen(
    query: String,
    allChannels: List<Channel>,
    favoriteIds: Set<String>,
    strings: LocalizedStrings,
    getSchedule: (Channel) -> List<EpgProgram>,
    onQueryChange: (String) -> Unit,
    onPlayChannel: (Channel) -> Unit,
    onToggleFavorite: (Channel) -> Unit,
    modifier: Modifier = Modifier
) {
    val trimmed = query.trim()

    val matchingChannels = remember(trimmed, allChannels) {
        if (trimmed.isEmpty()) allChannels.take(18)
        else allChannels.filter { ch ->
            ch.name.contains(trimmed, ignoreCase = true) ||
                ch.category.key.contains(trimmed, ignoreCase = true) ||
                strings.categoryLabel(ch.category).contains(trimmed, ignoreCase = true) ||
                ch.region.contains(trimmed, ignoreCase = true)
        }
    }

    val matchingPrograms = remember(trimmed, allChannels) {
        if (trimmed.length < 2) emptyList()
        else allChannels.flatMap { ch ->
            getSchedule(ch).filter { prog ->
                prog.title.contains(trimmed, ignoreCase = true) ||
                    prog.description.contains(trimmed, ignoreCase = true)
            }.map { prog -> ch to prog }
        }.take(20)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = strings.navSearch,
            style = MaterialTheme.typography.headlineMedium,
            color = PureWhite
        )

        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            placeholder = {
                Text(text = strings.searchHint, color = MutedSlate)
            },
            leadingIcon = {
                Icon(imageVector = Icons.Filled.Search, contentDescription = null, tint = Turquoise)
            },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(imageVector = Icons.Filled.Clear, contentDescription = null, tint = MutedSlate)
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = SecondaryNavy,
                unfocusedContainerColor = SecondaryNavy,
                focusedBorderColor = Turquoise,
                unfocusedBorderColor = CardBorderSubtle,
                focusedTextColor = PureWhite,
                unfocusedTextColor = PureWhite
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("search_input")
        )

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(ChannelCategory.entries.filter { it != ChannelCategory.ALL }) { cat ->
                FilterChip(
                    selected = query.equals(cat.key, ignoreCase = true) ||
                        query.equals(strings.categoryLabel(cat), ignoreCase = true),
                    onClick = { onQueryChange(strings.categoryLabel(cat)) },
                    label = { Text(strings.categoryLabel(cat)) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Violet,
                        selectedLabelColor = PureWhite,
                        containerColor = SecondaryNavy,
                        labelColor = MutedSlate
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = false,
                        borderColor = CardBorderSubtle
                    )
                )
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            if (matchingChannels.isEmpty() && matchingPrograms.isEmpty()) {
                item {
                    Text(
                        text = strings.searchEmpty,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MutedSlate,
                        modifier = Modifier.padding(top = 24.dp)
                    )
                }
            }

            if (matchingChannels.isNotEmpty()) {
                item {
                    Text(
                        text = "${matchingChannels.size} ${strings.channelsFound}",
                        style = MaterialTheme.typography.titleMedium,
                        color = Turquoise
                    )
                }
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(matchingChannels, key = { it.id }) { ch ->
                            val prog = remember(ch.id) { getSchedule(ch).firstOrNull() }
                            FocusableChannelCard(
                                channel = ch,
                                currentProgram = prog,
                                isFavorite = favoriteIds.contains(ch.id),
                                strings = strings,
                                onPlay = { onPlayChannel(ch) },
                                onToggleFavorite = { onToggleFavorite(ch) }
                            )
                        }
                    }
                }
            }

            if (matchingPrograms.isNotEmpty()) {
                item {
                    Text(
                        text = strings.programsSection,
                        style = MaterialTheme.typography.titleMedium,
                        color = Violet
                    )
                }
                items(matchingPrograms, key = { (ch, prog) -> "${ch.id}_${prog.id}" }) { (ch, prog) ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onPlayChannel(ch) },
                        shape = RoundedCornerShape(16.dp),
                        color = SecondaryNavy,
                        border = BorderStroke(1.dp, CardBorderSubtle)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            ChannelLogoBadge(channel = ch, size = 44.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = prog.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = PureWhite,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${ch.name} • ${prog.description}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MutedSlate,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            LiveBadgePill(label = strings.liveBadge)
                        }
                    }
                }
            }
        }
    }
}
