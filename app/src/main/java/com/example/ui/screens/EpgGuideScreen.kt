package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.localization.LocalizedStrings
import com.example.model.Channel
import com.example.model.EpgProgram
import com.example.ui.components.ChannelLogoBadge
import com.example.ui.components.LiveBadgePill
import com.example.ui.theme.CardBorderSubtle
import com.example.ui.theme.ElevatedNavy
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SecondaryNavy
import com.example.ui.theme.Turquoise
import com.example.ui.theme.Violet
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun EpgGuideScreen(
    channels: List<Channel>,
    strings: LocalizedStrings,
    getSchedule: (Channel) -> List<EpgProgram>,
    onPlayChannel: (Channel) -> Unit,
    modifier: Modifier = Modifier
) {
    val timeFormat = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    val nowMillis = remember { System.currentTimeMillis() }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = strings.programGuideTitle,
            style = MaterialTheme.typography.headlineMedium,
            color = PureWhite
        )

        LazyColumn(
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(channels.take(60), key = { it.id }) { channel ->
                val programs = remember(channel.id) { getSchedule(channel) }
                val liveProgram = programs.firstOrNull { it.isLiveAt(nowMillis) } ?: programs.firstOrNull()
                val upcoming = programs.filter { it.id != liveProgram?.id }
                var isFocused by remember { mutableStateOf(false) }
                val borderColor by animateColorAsState(
                    targetValue = if (isFocused) Turquoise else CardBorderSubtle,
                    label = "EpgRowBorder"
                )

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { isFocused = it.isFocused }
                        .focusable()
                        .clickable { onPlayChannel(channel) }
                        .testTag("epg_row_${channel.id}"),
                    shape = RoundedCornerShape(18.dp),
                    color = if (isFocused) ElevatedNavy else SecondaryNavy,
                    border = BorderStroke(if (isFocused) 2.dp else 1.dp, borderColor)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            ChannelLogoBadge(channel = channel, size = 48.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = channel.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = PureWhite
                                )
                                Text(
                                    text = strings.categoryLabel(channel.category),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Turquoise
                                )
                            }
                            LiveBadgePill(label = strings.liveBadge)
                        }

                        if (liveProgram != null) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MidnightNavy,
                                border = BorderStroke(1.dp, Turquoise.copy(alpha = 0.4f))
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = strings.nowPlaying,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Turquoise,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "${timeFormat.format(Date(liveProgram.startTimeMillis))} - ${timeFormat.format(Date(liveProgram.endTimeMillis))}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MutedSlate
                                        )
                                    }
                                    Text(
                                        text = liveProgram.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = PureWhite,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = liveProgram.description,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MutedSlate,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    LinearProgressIndicator(
                                        progress = { liveProgram.progressAt(nowMillis) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(4.dp)
                                            .clip(RoundedCornerShape(4.dp)),
                                        color = Turquoise,
                                        trackColor = SecondaryNavy
                                    )
                                }
                            }
                        }

                        if (upcoming.isNotEmpty()) {
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(upcoming, key = { it.id }) { prog ->
                                    Surface(
                                        modifier = Modifier.width(210.dp),
                                        shape = RoundedCornerShape(12.dp),
                                        color = MidnightNavy.copy(alpha = 0.7f),
                                        border = BorderStroke(1.dp, CardBorderSubtle)
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(10.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = "${strings.upNext} • ${timeFormat.format(Date(prog.startTimeMillis))}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Violet
                                            )
                                            Text(
                                                text = prog.title,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = PureWhite,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
