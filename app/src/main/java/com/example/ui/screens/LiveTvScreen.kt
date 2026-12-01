package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.localization.LocalizedStrings
import com.example.model.Channel
import com.example.model.ChannelCategory
import com.example.model.EpgProgram
import com.example.ui.components.FocusableChannelCard
import com.example.ui.theme.CardBorderSubtle
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SecondaryNavy
import com.example.ui.theme.Turquoise

@Composable
fun LiveTvScreen(
    allChannels: List<Channel>,
    selectedCategory: ChannelCategory,
    favoriteIds: Set<String>,
    strings: LocalizedStrings,
    getSchedule: (Channel) -> List<EpgProgram>,
    onSelectCategory: (ChannelCategory) -> Unit,
    onPlayChannel: (Channel) -> Unit,
    onToggleFavorite: (Channel) -> Unit,
    modifier: Modifier = Modifier
) {
    val filtered = remember(allChannels, selectedCategory) {
        if (selectedCategory == ChannelCategory.ALL) allChannels
        else allChannels.filter { it.category == selectedCategory }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = strings.navLiveTv,
                style = MaterialTheme.typography.headlineMedium,
                color = PureWhite
            )
            Text(
                text = "${filtered.size} ${strings.channelsFound}",
                style = MaterialTheme.typography.labelLarge,
                color = Turquoise
            )
        }

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(ChannelCategory.entries) { cat ->
                val isSelected = cat == selectedCategory
                FilterChip(
                    selected = isSelected,
                    onClick = { onSelectCategory(cat) },
                    label = {
                        Text(
                            text = strings.categoryLabel(cat),
                            style = MaterialTheme.typography.labelLarge
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Turquoise,
                        selectedLabelColor = MidnightNavy,
                        containerColor = SecondaryNavy,
                        labelColor = PureWhite
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = isSelected,
                        borderColor = CardBorderSubtle,
                        selectedBorderColor = Turquoise
                    ),
                    modifier = Modifier.testTag("live_cat_${cat.key.lowercase()}")
                )
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 235.dp),
            contentPadding = PaddingValues(bottom = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(filtered, key = { it.id }) { channel ->
                val currentProg = remember(channel.id) { getSchedule(channel).firstOrNull() }
                FocusableChannelCard(
                    channel = channel,
                    currentProgram = currentProg,
                    isFavorite = favoriteIds.contains(channel.id),
                    strings = strings,
                    onPlay = { onPlayChannel(channel) },
                    onToggleFavorite = { onToggleFavorite(channel) },
                    cardWidth = 280.dp,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
