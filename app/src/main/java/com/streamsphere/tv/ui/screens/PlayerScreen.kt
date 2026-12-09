package com.streamsphere.tv.ui.screens

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.res.Configuration
import android.os.Build
import android.view.KeyEvent
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil.compose.SubcomposeAsyncImage
import com.streamsphere.tv.PlayerContext
import com.streamsphere.tv.model.AppSettings
import com.streamsphere.tv.model.Channel
import com.streamsphere.tv.player.PlayerNetwork
import com.streamsphere.tv.ui.components.AppButton
import com.streamsphere.tv.ui.components.AppListItem
import com.streamsphere.tv.ui.components.computeInitials
import com.streamsphere.tv.ui.components.computeMonogramBrush
import com.streamsphere.tv.ui.theme.TvColors
import kotlinx.coroutines.delay

private data class VideoQualityOption(
    val id: String,
    val label: String,
    val groupIndex: Int = -1,
    val trackIndex: Int = -1,
)

@SuppressLint("ClickableViewAccessibility")
@kotlin.OptIn(ExperimentalLayoutApi::class)
@OptIn(UnstableApi::class)
@Composable
fun PlayerScreen(
    playerContext: PlayerContext,
    favorites: Set<Int>,
    settings: AppSettings,
    onZap: (Int) -> Unit,
    onZapNextWorking: () -> Unit,
    onSelectChannel: (Channel) -> Unit,
    onToggleFavorite: (Int) -> Unit,
    onClose: () -> Unit,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    val channel = playerContext.channel
    val isFavorite = channel.id in favorites
    val canUseServerProxy = settings.serverUrl.isNotBlank()

    // Immersive true fullscreen when watching in landscape; white status icons on black in portrait
    DisposableEffect(view, isLandscape) {
        val window = view.context.findActivity()?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        val prevCutoutMode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && window != null) {
            window.attributes.layoutInDisplayCutoutMode
        } else 0

        if (window != null && controller != null) {
            controller.isAppearanceLightStatusBars = false
            controller.isAppearanceLightNavigationBars = false
            if (isLandscape) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    window.attributes = window.attributes.apply {
                        layoutInDisplayCutoutMode =
                            WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                    }
                }
                controller.systemBarsBehavior =
                    WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                controller.hide(WindowInsetsCompat.Type.systemBars())
            } else {
                controller.show(WindowInsetsCompat.Type.systemBars())
            }
        }

        onDispose {
            if (window != null && controller != null) {
                controller.show(WindowInsetsCompat.Type.systemBars())
                controller.isAppearanceLightStatusBars = true
                controller.isAppearanceLightNavigationBars = true
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    window.attributes = window.attributes.apply {
                        layoutInDisplayCutoutMode = prevCutoutMode
                    }
                }
            }
        }
    }

    var showOsd by remember { mutableStateOf(true) }
    var showGuide by remember { mutableStateOf(false) }
    var showQualityDialog by remember { mutableStateOf(false) }
    var osdInteractionTick by remember { mutableIntStateOf(0) }

    var isBuffering by remember { mutableStateOf(true) }
    var isPlaying by remember { mutableStateOf(true) }
    var playbackError by remember { mutableStateOf<String?>(null) }

    var usingProxy by remember(channel.id, settings.alwaysUseProxy, settings.serverUrl) {
        mutableStateOf(settings.alwaysUseProxy && canUseServerProxy)
    }
    var forceProgressive by remember(channel.id) { mutableStateOf(false) }
    var triedAutoProxyFallback by remember(channel.id) { mutableStateOf(false) }
    var triedProgressiveFallback by remember(channel.id) { mutableStateOf(false) }
    var retryNonce by remember(channel.id) { mutableIntStateOf(0) }

    var resizeMode by remember { mutableIntStateOf(AspectRatioFrameLayout.RESIZE_MODE_FIT) }
    var currentTracks by remember { mutableStateOf(Tracks.EMPTY) }
    var selectedQualityId by remember(channel.id) { mutableStateOf("auto") }

    val rootFocusRequester = remember { FocusRequester() }
    val osdPlayPauseFocus = remember { FocusRequester() }
    val errorRetryFocus = remember { FocusRequester() }

    val currentChannelState by rememberUpdatedState(channel)
    val usingProxyState by rememberUpdatedState(usingProxy)
    val forceProgressiveState by rememberUpdatedState(forceProgressive)
    val settingsState by rememberUpdatedState(settings)

    val exoPlayer = remember {
        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(15_000, 50_000, 1_500, 3_500)
            .build()
        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
            .build()
        ExoPlayer.Builder(context)
            .setAudioAttributes(audioAttributes, true)
            .setLoadControl(loadControl)
            .build()
    }

    // Attach listener before any prepare() call, and release on exit
    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                isBuffering = playbackState == Player.STATE_BUFFERING
                if (playbackState == Player.STATE_READY) {
                    playbackError = null
                }
            }

            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onTracksChanged(tracks: Tracks) {
                currentTracks = tracks
            }

            override fun onPlayerError(error: PlaybackException) {
                val ch = currentChannelState
                if (!forceProgressiveState && !triedProgressiveFallback && ch.streamType == "stream") {
                    triedProgressiveFallback = true
                    forceProgressive = true
                    return
                }
                if (!usingProxyState && !triedAutoProxyFallback &&
                    settingsState.useProxyOnError && settingsState.serverUrl.isNotBlank()
                ) {
                    triedAutoProxyFallback = true
                    usingProxy = true
                    return
                }
                isBuffering = false
                playbackError = error.cause?.localizedMessage ?: error.message ?: "Stream playback error"
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    // Load or reload stream when channel or fallback flags change
    LaunchedEffect(channel.id, usingProxy, forceProgressive, retryNonce) {
        playbackError = null
        showOsd = true
        osdInteractionTick++

        val urlLower = channel.url.trim().lowercase()
        if (!urlLower.startsWith("http://") && !urlLower.startsWith("https://")) {
            exoPlayer.stop()
            isBuffering = false
            playbackError = "Unsupported stream protocol (${channel.url.substringBefore("://", "unknown")}). Only HTTP/HTTPS streams are supported."
            return@LaunchedEffect
        }

        isBuffering = true
        val dsFactory = PlayerNetwork.createDataSourceFactory(channel)
        val mediaSourceFactory = DefaultMediaSourceFactory(dsFactory)
        val mediaItem = PlayerNetwork.buildMediaItem(
            channel = channel,
            useProxy = usingProxy,
            serverUrl = settings.serverUrl,
            forceProgressive = forceProgressive,
        )
        val source = mediaSourceFactory.createMediaSource(mediaItem)
        exoPlayer.setMediaSource(source)
        exoPlayer.prepare()
        exoPlayer.playWhenReady = true
    }

    // Auto-hide OSD after 5 seconds when playing cleanly
    LaunchedEffect(showOsd, osdInteractionTick, showGuide, showQualityDialog, playbackError) {
        if (showOsd && !showGuide && !showQualityDialog && playbackError == null) {
            delay(5_000)
            showOsd = false
        }
    }

    // Focus management when overlays open/close (TV D-pad)
    LaunchedEffect(showOsd, showGuide, playbackError) {
        if (playbackError != null && !showGuide) {
            runCatching { errorRetryFocus.requestFocus() }
        } else if (showOsd && !showGuide && playbackError == null) {
            runCatching { osdPlayPauseFocus.requestFocus() }
        } else if (!showOsd && !showGuide && playbackError == null) {
            runCatching { rootFocusRequester.requestFocus() }
        }
    }

    BackHandler {
        when {
            showQualityDialog -> showQualityDialog = false
            showGuide -> showGuide = false
            showOsd && playbackError == null -> showOsd = false
            else -> onClose()
        }
    }

    val qualityOptions = remember(currentTracks) {
        val opts = mutableListOf(VideoQualityOption("auto", "Auto (Best Adaptive)"))
        currentTracks.groups.forEachIndexed { gIdx, group ->
            if (group.type == C.TRACK_TYPE_VIDEO) {
                for (tIdx in 0 until group.length) {
                    if (group.isTrackSupported(tIdx)) {
                        val fmt = group.getTrackFormat(tIdx)
                        val height = fmt.height
                        val bitrateKbps = if (fmt.bitrate > 0) fmt.bitrate / 1000 else 0
                        val label = buildString {
                            if (height > 0) append("${height}p") else append("Video ${tIdx + 1}")
                            if (bitrateKbps > 0) append(" (${bitrateKbps} kbps)")
                        }
                        opts.add(VideoQualityOption("${gIdx}_$tIdx", label, gIdx, tIdx))
                    }
                }
            }
        }
        opts
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .focusRequester(rootFocusRequester)
            .focusable()
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = {
                        if (playbackError == null && !showGuide && !showQualityDialog) {
                            showOsd = !showOsd
                            if (showOsd) osdInteractionTick++
                        }
                    }
                )
            }
            .onPreviewKeyEvent { keyEvent ->
                if (keyEvent.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                val code = keyEvent.nativeKeyEvent.keyCode

                if (code == KeyEvent.KEYCODE_CHANNEL_UP || code == KeyEvent.KEYCODE_PAGE_UP) {
                    onZap(1)
                    return@onPreviewKeyEvent true
                }
                if (code == KeyEvent.KEYCODE_CHANNEL_DOWN || code == KeyEvent.KEYCODE_PAGE_DOWN) {
                    onZap(-1)
                    return@onPreviewKeyEvent true
                }
                if (code == KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE || code == KeyEvent.KEYCODE_SPACE) {
                    if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                    showOsd = true
                    osdInteractionTick++
                    return@onPreviewKeyEvent true
                }

                if (showGuide || showQualityDialog) {
                    return@onPreviewKeyEvent false
                }

                if (!showOsd && playbackError == null) {
                    when (code) {
                        KeyEvent.KEYCODE_DPAD_UP -> {
                            onZap(1)
                            true
                        }
                        KeyEvent.KEYCODE_DPAD_DOWN -> {
                            onZap(-1)
                            true
                        }
                        KeyEvent.KEYCODE_DPAD_LEFT -> {
                            showGuide = true
                            true
                        }
                        KeyEvent.KEYCODE_DPAD_CENTER,
                        KeyEvent.KEYCODE_ENTER,
                        KeyEvent.KEYCODE_DPAD_RIGHT -> {
                            showOsd = true
                            osdInteractionTick++
                            true
                        }
                        else -> false
                    }
                } else {
                    osdInteractionTick++
                    false
                }
            },
    ) {
        // Video Surface (touch pass-through so Compose handles taps cleanly)
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    useController = false
                    keepScreenOn = true
                    isClickable = false
                    isFocusable = false
                    setOnTouchListener { _, _ -> false }
                    layoutParams = FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT,
                    )
                    player = exoPlayer
                }
            },
            update = { pv ->
                pv.player = exoPlayer
                pv.resizeMode = resizeMode
            },
            modifier = Modifier.fillMaxSize(),
        )

        // Buffering Indicator
        if (isBuffering && playbackError == null) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xCC0B101B))
                    .padding(horizontal = 24.dp, vertical = 14.dp),
            ) {
                Text(
                    text = "Connecting to ${channel.name}…",
                    color = TvColors.PlayerText,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                )
            }
        }

        // Playback Error Overlay
        if (playbackError != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xCC060911))
                    .then(if (isLandscape) Modifier.displayCutoutPadding() else Modifier.safeDrawingPadding()),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth(0.92f)
                        .widthIn(max = 560.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(TvColors.PlayerSurface)
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = "Unable to Play ${channel.name}",
                        color = TvColors.PlayerText,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = playbackError ?: "Stream offline or geo-blocked",
                        color = TvColors.PlayerTextSecondary,
                        fontSize = 14.sp,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(20.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        AppButton(
                            onClick = { retryNonce++ },
                            modifier = Modifier.focusRequester(errorRetryFocus),
                            containerColor = TvColors.Accent,
                            focusedContainerColor = TvColors.AccentBright,
                            contentColor = Color.White,
                            focusedContentColor = Color.White,
                            borderColor = TvColors.Accent,
                        ) {
                            Text("Retry", fontWeight = FontWeight.SemiBold)
                        }
                        if (canUseServerProxy && !usingProxy) {
                            AppButton(
                                onClick = { usingProxy = true },
                                containerColor = TvColors.PlayerElevated,
                                focusedContainerColor = TvColors.Accent,
                                contentColor = TvColors.PlayerText,
                                focusedContentColor = Color.White,
                                borderColor = TvColors.PlayerBorder,
                            ) {
                                Text("Try Proxy")
                            }
                        }
                        if (playerContext.playlist.size > 1) {
                            AppButton(
                                onClick = onZapNextWorking,
                                containerColor = TvColors.PlayerElevated,
                                focusedContainerColor = TvColors.Accent,
                                contentColor = TvColors.PlayerText,
                                focusedContentColor = Color.White,
                                borderColor = TvColors.PlayerBorder,
                            ) {
                                Text("Next Channel")
                            }
                        }
                        AppButton(
                            onClick = onClose,
                            containerColor = TvColors.PlayerElevated,
                            focusedContainerColor = TvColors.OfflineRed,
                            contentColor = TvColors.PlayerText,
                            focusedContentColor = Color.White,
                            borderColor = TvColors.PlayerBorder,
                        ) {
                            Text("Exit")
                        }
                    }
                }
            }
        }

        // OSD Top & Bottom Bars
        AnimatedVisibility(
            visible = showOsd && playbackError == null && !showGuide,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (isLandscape) Modifier.displayCutoutPadding() else Modifier.safeDrawingPadding()),
            ) {
                val compact = maxWidth < 680.dp

                // Top Info Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .background(
                            Brush.verticalGradient(listOf(Color(0xDD060A12), Color.Transparent))
                        )
                        .padding(horizontal = if (compact) 14.dp else 24.dp, vertical = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f),
                    ) {
                        ChannelOsdLogo(channel)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = channel.name,
                                    color = TvColors.PlayerText,
                                    fontSize = if (compact) 18.sp else 22.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false),
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(Color(0xFF14532D))
                                        .padding(horizontal = 8.dp, vertical = 3.dp),
                                ) {
                                    Text(
                                        text = if (usingProxy) "PROXY LIVE" else "LIVE",
                                        color = Color(0xFF4ADE80),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                                if (channel.resolution.isNotBlank()) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(TvColors.PlayerElevated)
                                            .padding(horizontal = 8.dp, vertical = 3.dp),
                                    ) {
                                        Text(
                                            text = channel.resolution.uppercase(),
                                            color = Color(0xFF93C5FD),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            val sub = listOfNotNull(
                                "${channel.flag} ${channel.countryName}".trim(),
                                channel.languages.firstOrNull(),
                                channel.categoryNames.firstOrNull(),
                                "${playerContext.currentIndex + 1} / ${playerContext.playlist.size}",
                            ).joinToString("  •  ")
                            Text(
                                text = sub,
                                color = TvColors.PlayerTextSecondary,
                                fontSize = 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    if (!compact) {
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = "▲/▼ Zap  ·  ◀ Guide  ·  OK Controls",
                            color = TvColors.PlayerTextSecondary,
                            fontSize = 12.sp,
                        )
                    }
                }

                // Bottom Controls Bar
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(listOf(Color.Transparent, Color(0xEE060A12)))
                        )
                        .padding(horizontal = if (compact) 14.dp else 24.dp, vertical = 18.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OsdButton(
                        label = "◀ Prev",
                        onClick = {
                            osdInteractionTick++
                            onZap(-1)
                        },
                    )
                    OsdButton(
                        label = if (isPlaying) "❚❚ Pause" else "▶ Play",
                        modifier = Modifier.focusRequester(osdPlayPauseFocus),
                        onClick = {
                            osdInteractionTick++
                            if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                        },
                    )
                    OsdButton(
                        label = "Next ▶",
                        onClick = {
                            osdInteractionTick++
                            onZap(1)
                        },
                    )
                    OsdButton(
                        label = if (isFavorite) "♥ Favorited" else "♡ Favorite",
                        active = isFavorite,
                        onClick = {
                            osdInteractionTick++
                            onToggleFavorite(channel.id)
                        },
                    )
                    OsdButton(
                        label = "Guide (${playerContext.playlist.size})",
                        onClick = {
                            showGuide = true
                        },
                    )
                    if (qualityOptions.size > 1) {
                        OsdButton(
                            label = "Quality",
                            onClick = { showQualityDialog = true },
                        )
                    }
                    OsdButton(
                        label = when (resizeMode) {
                            AspectRatioFrameLayout.RESIZE_MODE_ZOOM -> "Zoom"
                            AspectRatioFrameLayout.RESIZE_MODE_FILL -> "Stretch"
                            else -> "Fit"
                        },
                        onClick = {
                            osdInteractionTick++
                            resizeMode = when (resizeMode) {
                                AspectRatioFrameLayout.RESIZE_MODE_FIT -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                                AspectRatioFrameLayout.RESIZE_MODE_ZOOM -> AspectRatioFrameLayout.RESIZE_MODE_FILL
                                else -> AspectRatioFrameLayout.RESIZE_MODE_FIT
                            }
                        },
                    )
                    if (canUseServerProxy) {
                        OsdButton(
                            label = if (usingProxy) "Proxy: ON" else "Proxy: OFF",
                            active = usingProxy,
                            onClick = {
                                osdInteractionTick++
                                usingProxy = !usingProxy
                            },
                        )
                    }
                    OsdButton(
                        label = "Back",
                        onClick = onClose,
                    )
                }
            }
        }

        // Quick Channel Guide Overlay
        if (showGuide) {
            ChannelGuideOverlay(
                playlist = playerContext.playlist,
                currentChannelId = channel.id,
                favorites = favorites,
                isLandscape = isLandscape,
                onSelect = { selected ->
                    showGuide = false
                    onSelectChannel(selected)
                },
                onClose = { showGuide = false },
            )
        }

        // Video Quality Picker Dialog
        if (showQualityDialog) {
            Dialog(
                onDismissRequest = { showQualityDialog = false },
                properties = DialogProperties(usePlatformDefaultWidth = false),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth(0.9f)
                        .widthIn(max = 420.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(TvColors.PlayerSurface)
                        .padding(20.dp),
                ) {
                    Text(
                        text = "Stream Quality",
                        color = TvColors.PlayerText,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.height(12.dp))
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        itemsIndexed(qualityOptions) { _, opt ->
                            val selected = opt.id == selectedQualityId
                            AppListItem(
                                selected = selected,
                                onClick = {
                                    selectedQualityId = opt.id
                                    val builder = exoPlayer.trackSelectionParameters.buildUpon()
                                    if (opt.groupIndex < 0) {
                                        builder.clearOverridesOfType(C.TRACK_TYPE_VIDEO)
                                    } else {
                                        val grp = currentTracks.groups.getOrNull(opt.groupIndex)
                                        if (grp != null) {
                                            builder.setOverrideForType(
                                                TrackSelectionOverride(grp.mediaTrackGroup, listOf(opt.trackIndex))
                                            )
                                        }
                                    }
                                    exoPlayer.trackSelectionParameters = builder.build()
                                    showQualityDialog = false
                                },
                                containerColor = TvColors.PlayerCard,
                                selectedContainerColor = Color(0xFF1E3A8A),
                                focusedContainerColor = TvColors.Accent,
                                contentColor = TvColors.PlayerText,
                                selectedContentColor = Color.White,
                                borderColor = TvColors.PlayerBorder,
                                headlineContent = { Text(opt.label) },
                                trailingContent = {
                                    if (selected) Text("✓", color = Color(0xFF4ADE80), fontWeight = FontWeight.Bold)
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
private fun OsdButton(
    label: String,
    active: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    AppButton(
        onClick = onClick,
        modifier = modifier,
        containerColor = if (active) TvColors.Accent else Color(0xCC1E293B),
        focusedContainerColor = Color(0xFF60A5FA),
        contentColor = TvColors.PlayerText,
        focusedContentColor = Color(0xFF061326),
        borderColor = TvColors.PlayerBorder,
        focusedBorderColor = Color.White,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 9.dp),
    ) {
        Text(label, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun ChannelOsdLogo(channel: Channel) {
    val initials = remember(channel.name) { computeInitials(channel.name) }
    val brush = remember(channel.name) { computeMonogramBrush(channel.name) }
    Box(
        modifier = Modifier
            .size(56.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(
                Brush.linearGradient(listOf(TvColors.LogoBoxStart, TvColors.LogoBoxEnd))
            )
            .padding(6.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (channel.logo.isNotBlank()) {
            SubcomposeAsyncImage(
                model = channel.logo,
                contentDescription = channel.name,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize(),
                error = {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(8.dp))
                            .background(brush),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(initials, color = Color.White, fontWeight = FontWeight.Bold)
                    }
                },
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(8.dp))
                    .background(brush),
                contentAlignment = Alignment.Center,
            ) {
                Text(initials, color = Color.White, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun ChannelGuideOverlay(
    playlist: List<Channel>,
    currentChannelId: Int,
    favorites: Set<Int>,
    isLandscape: Boolean,
    onSelect: (Channel) -> Unit,
    onClose: () -> Unit,
) {
    val activeIdx = remember(playlist, currentChannelId) {
        playlist.indexOfFirst { it.id == currentChannelId }.coerceAtLeast(0)
    }
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = (activeIdx - 2).coerceAtLeast(0))

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0x99000000)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.86f)
                .widthIn(max = 380.dp)
                .fillMaxHeight()
                .align(Alignment.CenterStart)
                .background(Color(0xF20F172A))
                .then(if (isLandscape) Modifier.displayCutoutPadding() else Modifier.safeDrawingPadding())
                .padding(18.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "Channel Guide",
                        color = TvColors.PlayerText,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "${playlist.size} channels in list",
                        color = TvColors.PlayerTextSecondary,
                        fontSize = 12.sp,
                    )
                }
                AppButton(
                    onClick = onClose,
                    containerColor = TvColors.PlayerElevated,
                    focusedContainerColor = TvColors.Accent,
                    contentColor = Color.White,
                    borderColor = TvColors.PlayerBorder,
                ) {
                    Text("Close", fontSize = 12.sp)
                }
            }

            Spacer(Modifier.height(12.dp))

            LazyColumn(
                state = listState,
                verticalArrangement = Arrangement.spacedBy(6.dp),
                contentPadding = PaddingValues(bottom = 16.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                itemsIndexed(playlist, key = { idx, ch -> "${idx}_${ch.id}" }) { idx, ch ->
                    val isCurrent = ch.id == currentChannelId
                    AppListItem(
                        selected = isCurrent,
                        onClick = { onSelect(ch) },
                        modifier = Modifier.fillMaxWidth(),
                        containerColor = TvColors.PlayerCard,
                        selectedContainerColor = Color(0xFF1E3A8A),
                        focusedContainerColor = TvColors.Accent,
                        contentColor = TvColors.PlayerText,
                        selectedContentColor = Color.White,
                        borderColor = TvColors.PlayerBorder,
                        headlineContent = {
                            Text(
                                text = "${idx + 1}. ${ch.name}",
                                fontSize = 14.sp,
                                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        supportingContent = {
                            Text(
                                text = listOfNotNull(
                                    "${ch.flag} ${ch.countryName}".trim(),
                                    ch.resolution.ifBlank { null },
                                ).joinToString(" · "),
                                fontSize = 11.sp,
                                color = TvColors.PlayerTextSecondary,
                                maxLines = 1,
                            )
                        },
                        trailingContent = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (ch.id in favorites) {
                                    Text("♥ ", color = Color(0xFFFB7185), fontSize = 12.sp)
                                }
                                if (ch.isActive) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFF22C55E)),
                                    )
                                }
                            }
                        },
                    )
                }
            }
        }
    }
}
