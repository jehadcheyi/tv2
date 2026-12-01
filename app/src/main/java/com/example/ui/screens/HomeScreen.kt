package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.localization.LocalizedStrings
import com.example.model.Channel
import com.example.model.ChannelCategory
import com.example.model.EpgProgram
import com.example.ui.components.FocusableChannelCard
import com.example.ui.components.HeroFeaturedBanner
import com.example.ui.theme.CardBorderSubtle
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SecondaryNavy
import com.example.ui.theme.Turquoise
import com.example.ui.theme.Violet

@Composable
fun HomeScreen(
    allChannels: List<Channel>,
    recentChannels: List<Channel>,
    favoriteIds: Set<String>,
    selectedCategory: ChannelCategory,
    strings: LocalizedStrings,
    getSchedule: (Channel) -> List<EpgProgram>,
    onSelectCategory: (ChannelCategory) -> Unit,
    onPlayChannel: (Channel) -> Unit,
    onToggleFavorite: (Channel) -> Unit,
    onOpenLiveGrid: (ChannelCategory) -> Unit,
    modifier: Modifier = Modifier
) {
    val featured = remember(allChannels) {
        allChannels.filter { it.featured }.ifEmpty { allChannels.take(8) }
    }
    val popular = remember(allChannels) {
        allChannels.filter { it.popular }.ifEmpty { allChannels.take(12) }
    }
    val heroChannel = featured.firstOrNull()

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = strings.appName,
                        style = MaterialTheme.typography.headlineMedium,
                        color = PureWhite,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = strings.tagline,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Turquoise
                    )
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SecondaryNavy,
                    border = BorderStroke(1.dp, CardBorderSubtle)
                ) {
                    Text(
                        text = "${allChannels.size} ${strings.navLiveTv}",
                        style = MaterialTheme.typography.labelLarge,
                        color = PureWhite,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }
        }

        if (heroChannel != null) {
            item {
                val heroProg = remember(heroChannel.id) { getSchedule(heroChannel).firstOrNull() }
                HeroFeaturedBanner(
                    channel = heroChannel,
                    currentProgram = heroProg,
                    strings = strings,
                    onWatchNow = { onPlayChannel(heroChannel) }
                )
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = strings.categories,
                    style = MaterialTheme.typography.titleLarge,
                    color = PureWhite
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(ChannelCategory.entries) { category ->
                        val isSelected = category == selectedCategory
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                onSelectCategory(category)
                                onOpenLiveGrid(category)
                            },
                            label = {
                                Text(
                                    text = strings.categoryLabel(category),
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
                            modifier = Modifier.testTag("home_cat_${category.key.lowercase()}")
                        )
                    }
                }
            }
        }

        if (recentChannels.isNotEmpty()) {
            item {
                ChannelHorizontalSection(
                    title = strings.recentlyWatched,
                    channels = recentChannels,
                    favoriteIds = favoriteIds,
                    strings = strings,
                    getSchedule = getSchedule,
                    onPlayChannel = onPlayChannel,
                    onToggleFavorite = onToggleFavorite
                )
            }
        }

        if (featured.isNotEmpty()) {
            item {
                ChannelHorizontalSection(
                    title = strings.featuredChannels,
                    channels = featured,
                    favoriteIds = favoriteIds,
                    strings = strings,
                    getSchedule = getSchedule,
                    onPlayChannel = onPlayChannel,
                    onToggleFavorite = onToggleFavorite
                )
            }
        }

        if (popular.isNotEmpty()) {
            item {
                ChannelHorizontalSection(
                    title = strings.popularChannels,
                    channels = popular,
                    favoriteIds = favoriteIds,
                    strings = strings,
                    getSchedule = getSchedule,
                    onPlayChannel = onPlayChannel,
                    onToggleFavorite = onToggleFavorite
                )
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun ChannelHorizontalSection(
    title: String,
    channels: List<Channel>,
    favoriteIds: Set<String>,
    strings: LocalizedStrings,
    getSchedule: (Channel) -> List<EpgProgram>,
    onPlayChannel: (Channel) -> Unit,
    onToggleFavorite: (Channel) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = PureWhite
            )
            Text(
                text = "${channels.size}",
                style = MaterialTheme.typography.labelLarge,
                color = Violet
            )
        }
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            items(channels, key = { it.id }) { channel ->
                val currentProg = remember(channel.id) { getSchedule(channel).firstOrNull() }
                FocusableChannelCard(
                    channel = channel,
                    currentProgram = currentProg,
                    isFavorite = favoriteIds.contains(channel.id),
                    strings = strings,
                    onPlay = { onPlayChannel(channel) },
                    onToggleFavorite = { onToggleFavorite(channel) }
                )
            }
        }
    }
}
