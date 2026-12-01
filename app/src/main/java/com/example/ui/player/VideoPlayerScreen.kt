package com.example.ui.player

import android.net.Uri
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.Hd
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import androidx.media3.ui.PlayerView
import com.example.localization.LocalizedStrings
import com.example.model.Channel
import com.example.model.EpgProgram
import com.example.model.StreamQuality
import com.example.model.StreamType
import com.example.ui.components.ChannelLogoBadge
import com.example.ui.components.LiveBadgePill
import com.example.ui.theme.CardBorderSubtle
import com.example.ui.theme.LiveCoral
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SecondaryNavy
import com.example.ui.theme.Turquoise
import com.example.ui.theme.Violet
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private data class TrackOption(
    val label: String,
    val groupIndex: Int,
    val trackIndex: Int,
    val selected: Boolean
)

@OptIn(UnstableApi::class)
@Composable
fun VideoPlayerScreen(
    channel: Channel,
    allChannels: List<Channel>,
    currentProgram: EpgProgram?,
    isFavorite: Boolean,
    preferredQuality: StreamQuality,
    subtitlesEnabled: Boolean,
    strings: LocalizedStrings,
    onSelectChannel: (Channel) -> Unit,
    onSwitchRelative: (Int) -> Unit,
    onToggleFavorite: () -> Unit,
    onQualitySelected: (StreamQuality) -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val focusRequester = remember { FocusRequester() }

    var showControls by remember { mutableStateOf(true) }
    var showChannelDrawer by remember { mutableStateOf(false) }
    var showAudioDialog by remember { mutableStateOf(false) }
    var showSubtitleDialog by remember { mutableStateOf(false) }
    var showQualityDialog by remember { mutableStateOf(false) }

    var isBuffering by remember { mutableStateOf(true) }
    var isPlaying by remember { mutableStateOf(true) }
    var playbackError by remember { mutableStateOf<String?>(null) }
    var reconnectAttempt by remember { mutableIntStateOf(0) }
    var streamResolution by remember { mutableStateOf("") }
    var audioTracks by remember { mutableStateOf<List<TrackOption>>(emptyList()) }
    var subtitleTracks by remember { mutableStateOf<List<TrackOption>>(emptyList()) }
    var currentTracksSnapshot by remember { mutableStateOf<Tracks?>(null) }

    var autoHideJob by remember { mutableStateOf<Job?>(null) }
    fun scheduleAutoHide() {
        autoHideJob?.cancel()
        autoHideJob = scope.launch {
            delay(5000)
            if (!showChannelDrawer && !showAudioDialog && !showSubtitleDialog && !showQualityDialog) {
                showControls = false
            }
        }
    }

    val trackSelector = remember(context) {
        DefaultTrackSelector(context).apply {
            setParameters(
                buildUponParameters()
                    .setMaxVideoBitrate(preferredQuality.maxBitrate)
                    .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, !subtitlesEnabled)
            )
        }
    }

    val exoPlayer = remember(context) {
        val httpFactory = DefaultHttpDataSource.Factory()
            .setUserAgent("KurdVisionTV/1.0 (AndroidTV)")
            .setAllowCrossProtocolRedirects(true)
            .setConnectTimeoutMs(12_000)
            .setReadTimeoutMs(15_000)

        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(12_000, 45_000, 2_000, 4_000)
            .build()

        ExoPlayer.Builder(context)
            .setTrackSelector(trackSelector)
            .setMediaSourceFactory(DefaultMediaSourceFactory(httpFactory))
            .setLoadControl(loadControl)
            .build()
    }

    LaunchedEffect(preferredQuality, subtitlesEnabled) {
        trackSelector.setParameters(
            trackSelector.buildUponParameters()
                .setMaxVideoBitrate(preferredQuality.maxBitrate)
                .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, !subtitlesEnabled)
        )
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(state: Int) {
                isBuffering = state == Player.STATE_BUFFERING
                if (state == Player.STATE_READY) {
                    playbackError = null
                    reconnectAttempt = 0
                }
            }

            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onVideoSizeChanged(videoSize: VideoSize) {
                if (videoSize.height > 0) {
                    streamResolution = "${videoSize.width}×${videoSize.height}"
                }
            }

            override fun onTracksChanged(tracks: Tracks) {
                currentTracksSnapshot = tracks
                val audioList = mutableListOf<TrackOption>()
                val subList = mutableListOf<TrackOption>()
                tracks.groups.forEachIndexed { gIdx, group ->
                    if (group.type == C.TRACK_TYPE_AUDIO) {
                        for (tIdx in 0 until group.length) {
                            val fmt = group.getTrackFormat(tIdx)
                            val label = listOfNotNull(fmt.label, fmt.language).joinToString(" • ")
                                .ifBlank { "${strings.audioDefault} ${audioList.size + 1}" }
                            audioList.add(TrackOption(label, gIdx, tIdx, group.isTrackSelected(tIdx)))
                        }
                    } else if (group.type == C.TRACK_TYPE_TEXT) {
                        for (tIdx in 0 until group.length) {
                            val fmt = group.getTrackFormat(tIdx)
                            val label = listOfNotNull(fmt.label, fmt.language).joinToString(" • ")
                                .ifBlank { "CC ${subList.size + 1}" }
                            subList.add(TrackOption(label, gIdx, tIdx, group.isTrackSelected(tIdx)))
                        }
                    }
                }
                audioTracks = audioList
                subtitleTracks = subList
            }

            override fun onPlayerError(error: PlaybackException) {
                if (reconnectAttempt < 3) {
                    reconnectAttempt += 1
                    playbackError = "${strings.playerReconnecting} ($reconnectAttempt/3)"
                    scope.launch {
                        delay(1800L * reconnectAttempt)
                        exoPlayer.prepare()
                        exoPlayer.playWhenReady = true
                    }
                } else {
                    playbackError = error.localizedMessage ?: strings.playerErrorTitle
                }
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            autoHideJob?.cancel()
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    LaunchedEffect(channel.id, channel.streamUrl) {
        playbackError = null
        isBuffering = true
        reconnectAttempt = 0
        streamResolution = ""
        showControls = true
        scheduleAutoHide()

        val mimeType = when {
            channel.streamType == StreamType.DASH || channel.streamUrl.contains(".mpd", ignoreCase = true) ->
                MimeTypes.APPLICATION_MPD
            channel.streamUrl.contains(".m3u8", ignoreCase = true) ->
                MimeTypes.APPLICATION_M3U8
            else -> null
        }
        val mediaItemBuilder = MediaItem.Builder()
            .setUri(Uri.parse(channel.streamUrl))
        if (mimeType != null) {
            mediaItemBuilder.setMimeType(mimeType)
        }
        exoPlayer.setMediaItem(mediaItemBuilder.build())
        exoPlayer.prepare()
        exoPlayer.playWhenReady = true
        runCatching { focusRequester.requestFocus() }
    }

    BackHandler {
        when {
            showAudioDialog -> showAudioDialog = false
            showSubtitleDialog -> showSubtitleDialog = false
            showQualityDialog -> showQualityDialog = false
            showChannelDrawer -> showChannelDrawer = false
            else -> onClose()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .focusRequester(focusRequester)
            .focusable()
            .onPreviewKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when (event.key) {
                    Key.MediaPlayPause, Key.Spacebar -> {
                        if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                        showControls = true
                        scheduleAutoHide()
                        true
                    }
                    Key.ChannelUp -> {
                        onSwitchRelative(-1)
                        true
                    }
                    Key.ChannelDown -> {
                        onSwitchRelative(1)
                        true
                    }
                    Key.DirectionCenter, Key.Enter -> {
                        if (!showControls) {
                            showControls = true
                            scheduleAutoHide()
                            true
                        } else false
                    }
                    Key.DirectionUp, Key.DirectionDown -> {
                        if (!showControls) {
                            showControls = true
                            scheduleAutoHide()
                            true
                        } else false
                    }
                    else -> false
                }
            }
            .clickable {
                showControls = !showControls
                if (showControls) scheduleAutoHide()
            }
            .testTag("video_player_root")
    ) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    player = exoPlayer
                    useController = false
                    keepScreenOn = true
                    layoutParams = FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                }
            },
            update = { view ->
                if (view.player !== exoPlayer) {
                    view.player = exoPlayer
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        // Buffering Indicator
        if (isBuffering && playbackError == null) {
            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CircularProgressIndicator(color = Turquoise)
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MidnightNavy.copy(alpha = 0.8f)
                ) {
                    Text(
                        text = strings.playerBuffering,
                        style = MaterialTheme.typography.bodyMedium,
                        color = PureWhite,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }
        }

        // Error Recovery Overlay
        if (playbackError != null) {
            Surface(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp),
                shape = RoundedCornerShape(22.dp),
                color = SecondaryNavy.copy(alpha = 0.95f),
                border = BorderStroke(1.dp, LiveCoral)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = strings.playerErrorTitle,
                        style = MaterialTheme.typography.titleLarge,
                        color = LiveCoral
                    )
                    Text(
                        text = playbackError.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = PureWhite
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Button(
                            onClick = {
                                playbackError = null
                                reconnectAttempt = 0
                                exoPlayer.prepare()
                                exoPlayer.playWhenReady = true
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Turquoise,
                                contentColor = MidnightNavy
                            )
                        ) {
                            Icon(imageVector = Icons.Filled.Refresh, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.playerRetry)
                        }
                        OutlinedButton(onClick = { onSwitchRelative(1) }) {
                            Text(strings.playerNext, color = PureWhite)
                        }
                    }
                }
            }
        }

        // Player Controls Overlay
        AnimatedVisibility(
            visible = showControls,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.78f),
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.88f)
                            )
                        )
                    )
                    .safeDrawingPadding()
                    .padding(20.dp)
            ) {
                // Top Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        IconButton(
                            onClick = onClose,
                            modifier = Modifier
                                .background(SecondaryNavy.copy(alpha = 0.8f), CircleShape)
                                .testTag("player_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = strings.backLabel,
                                tint = PureWhite
                            )
                        }
                        ChannelLogoBadge(channel = channel, size = 46.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = channel.name,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = PureWhite,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                LiveBadgePill(label = strings.liveBadge)
                            }
                            if (currentProgram != null) {
                                Text(
                                    text = currentProgram.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Turquoise,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = SecondaryNavy.copy(alpha = 0.85f),
                            border = BorderStroke(1.dp, CardBorderSubtle)
                        ) {
                            Text(
                                text = buildString {
                                    append(channel.streamType.name)
                                    if (streamResolution.isNotBlank()) {
                                        append(" • ")
                                        append(streamResolution)
                                    } else {
                                        append(" • ")
                                        append(preferredQuality.name.removePrefix("Q"))
                                    }
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = Turquoise,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                        IconButton(
                            onClick = onToggleFavorite,
                            modifier = Modifier.background(SecondaryNavy.copy(alpha = 0.8f), CircleShape)
                        ) {
                            Icon(
                                imageVector = if (isFavorite) Icons.Filled.Star else Icons.Outlined.StarBorder,
                                contentDescription = strings.addFavorite,
                                tint = if (isFavorite) Turquoise else PureWhite
                            )
                        }
                    }
                }

                // Bottom Controls
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = {
                                    onSwitchRelative(-1)
                                    scheduleAutoHide()
                                },
                                modifier = Modifier
                                    .background(SecondaryNavy.copy(alpha = 0.9f), CircleShape)
                                    .testTag("player_prev_button")
                            ) {
                                Icon(Icons.Filled.SkipPrevious, strings.playerPrevious, tint = PureWhite)
                            }
                            IconButton(
                                onClick = {
                                    if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                                    scheduleAutoHide()
                                },
                                modifier = Modifier
                                    .size(54.dp)
                                    .background(Turquoise, CircleShape)
                                    .testTag("player_play_pause_button")
                            ) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                    contentDescription = "Play/Pause",
                                    tint = MidnightNavy,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                            IconButton(
                                onClick = {
                                    onSwitchRelative(1)
                                    scheduleAutoHide()
                                },
                                modifier = Modifier
                                    .background(SecondaryNavy.copy(alpha = 0.9f), CircleShape)
                                    .testTag("player_next_button")
                            ) {
                                Icon(Icons.Filled.SkipNext, strings.playerNext, tint = PureWhite)
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PlayerChipAction(
                                icon = Icons.AutoMirrored.Filled.List,
                                label = strings.playerChannelList,
                                onClick = { showChannelDrawer = !showChannelDrawer }
                            )
                            PlayerChipAction(
                                icon = Icons.Filled.Audiotrack,
                                label = strings.playerAudioTracks,
                                onClick = { showAudioDialog = true }
                            )
                            PlayerChipAction(
                                icon = Icons.Filled.ClosedCaption,
                                label = strings.playerSubtitles,
                                onClick = { showSubtitleDialog = true }
                            )
                            PlayerChipAction(
                                icon = Icons.Filled.Hd,
                                label = strings.playerQuality,
                                onClick = { showQualityDialog = true }
                            )
                        }
                    }
                }
            }
        }

        // Quick Channel Switcher Side Drawer
        if (showChannelDrawer) {
            Surface(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .width(310.dp)
                    .fillMaxHeight()
                    .safeDrawingPadding()
                    .padding(12.dp),
                shape = RoundedCornerShape(20.dp),
                color = SecondaryNavy.copy(alpha = 0.96f),
                border = BorderStroke(1.dp, CardBorderSubtle)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = strings.playerChannelList,
                        style = MaterialTheme.typography.titleLarge,
                        color = Turquoise
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    LazyColumn(
                        contentPadding = PaddingValues(bottom = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(allChannels, key = { it.id }) { ch ->
                            val selected = ch.id == channel.id
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onSelectChannel(ch)
                                        showChannelDrawer = false
                                    },
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) Turquoise.copy(alpha = 0.18f) else MidnightNavy,
                                border = BorderStroke(1.dp, if (selected) Turquoise else CardBorderSubtle)
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    ChannelLogoBadge(channel = ch, size = 36.dp)
                                    Text(
                                        text = ch.name,
                                        style = MaterialTheme.typography.bodyLarge,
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

        // Track / Quality Selection Popovers
        if (showQualityDialog) {
            SelectionOverlayDialog(
                title = strings.playerQuality,
                options = StreamQuality.entries.map { it.label to (it == preferredQuality) },
                onSelectIndex = { idx ->
                    onQualitySelected(StreamQuality.entries[idx])
                    showQualityDialog = false
                },
                onDismiss = { showQualityDialog = false }
            )
        }

        if (showAudioDialog) {
            val opts = if (audioTracks.isEmpty()) listOf(strings.audioDefault to true)
            else audioTracks.map { it.label to it.selected }
            SelectionOverlayDialog(
                title = strings.playerAudioTracks,
                options = opts,
                onSelectIndex = { idx ->
                    val chosen = audioTracks.getOrNull(idx)
                    val tracks = currentTracksSnapshot
                    if (chosen != null && tracks != null) {
                        val group = tracks.groups[chosen.groupIndex].mediaTrackGroup
                        trackSelector.setParameters(
                            trackSelector.buildUponParameters()
                                .setOverrideForType(TrackSelectionOverride(group, chosen.trackIndex))
                        )
                    }
                    showAudioDialog = false
                },
                onDismiss = { showAudioDialog = false }
            )
        }

        if (showSubtitleDialog) {
            val opts = listOf(strings.subtitlesNone to subtitleTracks.none { it.selected }) +
                subtitleTracks.map { it.label to it.selected }
            SelectionOverlayDialog(
                title = strings.playerSubtitles,
                options = opts,
                onSelectIndex = { idx ->
                    if (idx == 0) {
                        trackSelector.setParameters(
                            trackSelector.buildUponParameters()
                                .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                        )
                    } else {
                        val chosen = subtitleTracks.getOrNull(idx - 1)
                        val tracks = currentTracksSnapshot
                        if (chosen != null && tracks != null) {
                            val group = tracks.groups[chosen.groupIndex].mediaTrackGroup
                            trackSelector.setParameters(
                                trackSelector.buildUponParameters()
                                    .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                                    .setOverrideForType(TrackSelectionOverride(group, chosen.trackIndex))
                            )
                        }
                    }
                    showSubtitleDialog = false
                },
                onDismiss = { showSubtitleDialog = false }
            )
        }
    }
}

@Composable
private fun PlayerChipAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = SecondaryNavy.copy(alpha = 0.9f),
        border = BorderStroke(1.dp, CardBorderSubtle)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(imageVector = icon, contentDescription = label, tint = Turquoise, modifier = Modifier.size(18.dp))
            Text(text = label, style = MaterialTheme.typography.labelLarge, color = PureWhite)
        }
    }
}

@Composable
private fun SelectionOverlayDialog(
    title: String,
    options: List<Pair<String, Boolean>>,
    onSelectIndex: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.65f))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .width(340.dp)
                .clickable(enabled = false) {},
            shape = RoundedCornerShape(20.dp),
            color = SecondaryNavy,
            border = BorderStroke(1.dp, CardBorderSubtle)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(text = title, style = MaterialTheme.typography.titleLarge, color = Turquoise)
                options.forEachIndexed { index, (label, selected) ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectIndex(index) },
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) Violet.copy(alpha = 0.25f) else MidnightNavy,
                        border = BorderStroke(1.dp, if (selected) Turquoise else CardBorderSubtle)
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodyLarge,
                            color = PureWhite,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            }
        }
    }
}
