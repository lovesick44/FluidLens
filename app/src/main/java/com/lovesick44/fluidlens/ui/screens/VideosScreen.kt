@file:OptIn(ExperimentalFoundationApi::class)

package com.lovesick44.fluidlens.ui.screens

import android.media.MediaPlayer
import android.widget.VideoView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.lovesick44.fluidlens.data.FolderOption
import com.lovesick44.fluidlens.data.GalleryFile
import com.lovesick44.fluidlens.data.GalleryVideo
import com.lovesick44.fluidlens.data.ToneStore
import com.lovesick44.fluidlens.data.brush
import com.lovesick44.fluidlens.data.formatDuration
import com.lovesick44.fluidlens.data.sceneBrush
import com.lovesick44.fluidlens.data.toFile
import com.lovesick44.fluidlens.theme.GlassSpec
import com.lovesick44.fluidlens.theme.LocalFluidColors
import com.lovesick44.fluidlens.ui.glass.BackdropDraw
import com.lovesick44.fluidlens.ui.glass.LiquidSurface
import com.lovesick44.fluidlens.ui.glass.ScreenTopBar
import com.lovesick44.fluidlens.ui.glass.VideoPoster
import com.lovesick44.fluidlens.ui.glass.bottomContentInset
import com.lovesick44.fluidlens.ui.glass.drawPauseGlyph
import com.lovesick44.fluidlens.ui.glass.drawPlayGlyph
import com.lovesick44.fluidlens.ui.glass.sceneBackdrop
import com.lovesick44.fluidlens.ui.glass.squircle
import com.lovesick44.fluidlens.ui.glass.topContentInset
import kotlinx.coroutines.delay

/**
 * Videos: a stack of pill cards, each showing a real poster frame decoded from the device clip
 * through Coil, a centred glass play bead, a duration pill top-right and a refracting caption pill
 * along the bottom. Tapping opens the real player; long-pressing selects cards for Move / Copy.
 */
@Composable
fun VideosScreen(
    videos: List<GalleryVideo>,
    tones: ToneStore,
    spec: GlassSpec,
    onPlay: (GalleryVideo) -> Unit,
    onAllowVideos: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    onSearch: () -> Unit = {},
    onSettings: () -> Unit = {},
    folders: List<FolderOption> = emptyList(),
    allFilesGranted: Boolean = false,
    onRequestAllFiles: () -> Unit = {},
    onTransfer: (List<GalleryFile>, String, TransferMode) -> Unit = { _, _, _ -> }
) {
    val colors = LocalFluidColors.current
    val topInset = topContentInset()
    val bottomInset = bottomContentInset()
    val backdropColors = videos.take(9).map { tones[it.key].average }
    val backdrop = remember(backdropColors) { sceneBackdrop(sceneBrush(backdropColors)) }
    val barAvg = backdropColors.firstOrNull() ?: colors.rimBase

    // Selection: long-press selects, tap toggles while anything is selected, tap plays otherwise.
    val selected = remember { mutableStateListOf<Long>() }
    var sheetMode by remember { mutableStateOf<TransferMode?>(null) }
    val selecting = selected.isNotEmpty()
    val selectedFiles = remember(selected.toList(), videos) {
        videos.filter { selected.contains(it.id) }.map { it.toFile() }
    }

    Box(modifier.fillMaxSize()) {
        LazyColumn(
            contentPadding = PaddingValues(
                start = 14.dp,
                end = 14.dp,
                top = if (selecting) topInset + 44.dp else topInset,
                bottom = bottomInset
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            if (videos.isEmpty()) {
                item(key = "empty") {
                    EmptyNote(
                        title = "No videos to pour",
                        body = if (onAllowVideos != null) {
                            "Video access is off, so clips on this device cannot be shown yet. Allow it and they will appear here as glass-framed posters."
                        } else {
                            "Videos recorded or saved on this device will appear here as glass-framed posters."
                        },
                        spec = spec,
                        backdrop = backdrop,
                        contentAverage = colors.rimBase,
                        actionLabel = if (onAllowVideos != null) "Allow video access" else null,
                        onAction = onAllowVideos
                    )
                }
            }
            items(videos, key = { it.id }) { video ->
                val interaction = remember(video.id) { MutableInteractionSource() }
                val tone = tones[video.key]
                val cardBackdrop = remember(tone) { sceneBackdrop(tone.brush()) }
                val isSelected = selected.contains(video.id)
                val toggle = {
                    if (isSelected) selected.remove(video.id)
                    else if (!selected.contains(video.id)) selected.add(video.id)
                }
                val activate = { if (selecting) toggle() else onPlay(video) }
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(204.dp)
                        .graphicsLayer {
                            val s = if (isSelected) 0.95f else 1f
                            scaleX = s
                            scaleY = s
                        }
                        .squircle(34.dp)
                        .combinedClickable(
                            interactionSource = interaction,
                            indication = null,
                            onClick = { activate() },
                            onLongClick = { toggle() }
                        )
                ) {
                    VideoPoster(
                        video = video,
                        contentDescription = video.title,
                        modifier = Modifier.fillMaxSize(),
                        placeholder = tone.average
                    )
                    // Duration pill, top-right.
                    LiquidSurface(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(12.dp)
                            .height(32.dp),
                        radius = 16.dp,
                        spec = spec,
                        backdrop = cardBackdrop,
                        contentAverage = tone.average,
                        castShadow = false,
                        contentPadding = PaddingValues(horizontal = 12.dp)
                    ) {
                        Row(Modifier.fillMaxHeight(), verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = video.durationLabel,
                                color = colors.ink,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                    }
                    // Glass play bead, centred over the poster.
                    LiquidSurface(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(68.dp),
                        radius = 34.dp,
                        spec = spec,
                        backdrop = cardBackdrop,
                        contentAverage = tone.average,
                        castShadow = false,
                        onClick = { activate() }
                    ) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Canvas(Modifier.size(26.dp)) {
                                drawPlayGlyph(colors.ink, 2.dp.toPx())
                            }
                        }
                    }
                    // Caption pill along the bottom, refracting the poster.
                    LiquidSurface(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(12.dp)
                            .fillMaxWidth()
                            .height(54.dp),
                        radius = 27.dp,
                        spec = spec,
                        backdrop = cardBackdrop,
                        contentAverage = tone.average,
                        castShadow = false,
                        onClick = { activate() },
                        contentPadding = PaddingValues(horizontal = 16.dp)
                    ) {
                        Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = video.title,
                                color = colors.ink,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = video.album,
                                color = colors.inkSoft,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1
                            )
                        }
                    }
                    // Selection bead, top-left.
                    if (isSelected) {
                        GlassCheckBead(
                            spec = spec,
                            backdrop = cardBackdrop,
                            contentAverage = tone.average,
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(12.dp)
                        )
                    }
                }
            }
        }

        if (selecting) {
            SelectionTopBar(
                count = selected.size,
                spec = spec,
                backdrop = backdrop,
                contentAverage = barAvg,
                modifier = Modifier.align(Alignment.TopCenter),
                onCancel = { selected.clear() }
            )
            val allSelected = videos.isNotEmpty() && videos.all { selected.contains(it.id) }
            SelectionActionStrip(
                actions = listOf(
                    (if (allSelected) "Clear all" else "Select all") to {
                        if (allSelected) {
                            selected.clear()
                        } else {
                            videos.forEach { if (!selected.contains(it.id)) selected.add(it.id) }
                        }
                    },
                    "Move" to { if (selected.isNotEmpty()) sheetMode = TransferMode.MOVE },
                    "Copy" to { if (selected.isNotEmpty()) sheetMode = TransferMode.COPY }
                ),
                spec = spec,
                backdrop = backdrop,
                contentAverage = barAvg,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = topInset - 6.dp)
            )
        } else {
            ScreenTopBar(
                title = "Videos",
                subtitle = videos.size.toString() + " clips",
                spec = spec,
                backdrop = backdrop,
                contentAverage = barAvg,
                modifier = Modifier.align(Alignment.TopCenter),
                onSearch = onSearch,
                onSettings = onSettings
            )
        }

        // Destination picker for moving / copying the selected videos.
        val mode = sheetMode
        if (mode != null) {
            DestinationSheet(
                mode = mode,
                count = selectedFiles.size,
                folders = folders,
                excludedPaths = emptySet(),
                allFilesGranted = allFilesGranted,
                onRequestAllFiles = onRequestAllFiles,
                spec = spec,
                backdrop = backdrop,
                contentAverage = barAvg,
                onPick = { path ->
                    val files = selectedFiles
                    sheetMode = null
                    selected.clear()
                    onTransfer(files, path, mode)
                },
                onDismiss = { sheetMode = null }
            )
        }
    }
}

/** Loop behaviour of the video playlist: play once, loop the whole playlist, or loop one clip. */
private enum class LoopMode(val label: String) {
    OFF("Off"),
    ALL("All"),
    ONE("One");

    fun next(): LoopMode = when (this) {
        OFF -> ALL
        ALL -> ONE
        ONE -> OFF
    }
}

/**
 * Real video player overlay with the playlist features of the previous gallery: plays through the
 * videos of the current scope with auto-next, loop Off / All / One, a Next toggle, previous / next
 * controls and a "i / n" counter in the title. A plain platform VideoView plays the clip inside a
 * rounded pane; the bottom transport pill shows the live position and seeks on tap.
 */
@Composable
fun VideoPlayerScreen(
    video: GalleryVideo,
    playlist: List<GalleryVideo>,
    spec: GlassSpec,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalFluidColors.current
    val context = LocalContext.current
    val chromeBrush = remember { sceneBrush(listOf(Color(0xFF3B332B), Color(0xFF1E1A16), Color(0xFF0E0C0A))) }
    val backdrop = remember(chromeBrush) { sceneBackdrop(chromeBrush) }
    val avg = remember { Color(0xFF6A5E52) }

    // The playlist is every video of the current scope; the tapped clip is the starting point.
    val items = remember(playlist, video.id) {
        if (playlist.any { it.id == video.id }) playlist else listOf(video)
    }
    var index by remember(video.id) {
        mutableIntStateOf(items.indexOfFirst { it.id == video.id }.coerceAtLeast(0))
    }
    val current = items[index.coerceIn(0, items.lastIndex)]
    var playing by remember(video.id) { mutableStateOf(true) }
    var positionMs by remember(video.id) { mutableLongStateOf(0L) }
    var durationMs by remember(video.id) { mutableLongStateOf(current.durationSec * 1000L) }
    var loopMode by remember(video.id) { mutableStateOf(LoopMode.OFF) }
    var autoNext by remember(video.id) { mutableStateOf(true) }
    var player by remember { mutableStateOf<MediaPlayer?>(null) }
    var completionTick by remember { mutableIntStateOf(0) }
    val progress = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f

    val videoView = remember(context) {
        VideoView(context).apply {
            setOnPreparedListener { mp ->
                player = mp
                mp.isLooping = loopMode == LoopMode.ONE
                if (mp.duration > 0) durationMs = mp.duration.toLong()
                if (playing) runCatching { start() }
            }
            setOnCompletionListener { completionTick++ }
            setOnErrorListener { _, _, _ -> true }
        }
    }
    DisposableEffect(videoView) {
        onDispose {
            player = null
            runCatching { videoView.stopPlayback() }
        }
    }

    // Load the current clip whenever the index changes. start()/pause() right after setVideoURI
    // tell VideoView whether to begin as soon as the clip is prepared.
    LaunchedEffect(index) {
        val clip = items.getOrNull(index) ?: return@LaunchedEffect
        positionMs = 0L
        durationMs = clip.durationSec * 1000L
        runCatching {
            videoView.setVideoURI(clip.uri)
            if (playing) videoView.start() else videoView.pause()
        }
    }
    // Loop one: keep the MediaPlayer looping the current clip.
    LaunchedEffect(loopMode, player) {
        runCatching { player?.isLooping = loopMode == LoopMode.ONE }
    }
    // End of a clip: loop one restarts it, loop all advances (wrapping), loop off advances when
    // auto-next is on and stops at the last clip.
    LaunchedEffect(completionTick) {
        if (completionTick == 0) return@LaunchedEffect
        when (loopMode) {
            LoopMode.ONE -> {
                runCatching {
                    videoView.seekTo(0)
                    if (playing) videoView.start()
                }
            }
            LoopMode.ALL -> {
                if (items.isNotEmpty()) {
                    playing = true
                    index = (index + 1) % items.size
                }
            }
            LoopMode.OFF -> {
                if (autoNext && index < items.lastIndex) {
                    playing = true
                    index += 1
                } else {
                    playing = false
                    positionMs = durationMs
                }
            }
        }
    }
    // Poll the live position while playing.
    LaunchedEffect(index, playing) {
        if (!playing) return@LaunchedEffect
        while (true) {
            runCatching {
                positionMs = videoView.currentPosition.toLong()
                if (videoView.duration > 0) durationMs = videoView.duration.toLong()
            }
            delay(200)
        }
    }

    val togglePlay: () -> Unit = {
        if (playing) {
            playing = false
            runCatching { videoView.pause() }
        } else {
            if (durationMs > 0L && positionMs >= durationMs - 200L) {
                positionMs = 0L
                runCatching { videoView.seekTo(0) }
            }
            playing = true
            runCatching { videoView.start() }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF0B0A09))
    ) {
        // Real video pane in a squircle.
        AndroidView(
            factory = { videoView },
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp)
                .squircle(36.dp)
        )

        // Top glass chrome: back pill + playlist counter / title pill.
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(start = 14.dp, end = 14.dp, top = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LiquidSurface(
                modifier = Modifier.height(44.dp),
                radius = 22.dp,
                spec = spec,
                backdrop = backdrop,
                contentAverage = avg,
                castShadow = false,
                onClick = onDismiss,
                contentPadding = PaddingValues(horizontal = 16.dp)
            ) {
                Row(Modifier.fillMaxHeight(), verticalAlignment = Alignment.CenterVertically) {
                    Text("‹", color = colors.ink, fontSize = 22.sp, fontWeight = FontWeight.Medium)
                    Spacer(Modifier.width(6.dp))
                    Text("Back", color = colors.ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                }
            }
            Spacer(Modifier.width(8.dp))
            LiquidSurface(
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp),
                radius = 22.dp,
                spec = spec,
                backdrop = backdrop,
                contentAverage = avg,
                castShadow = false,
                contentPadding = PaddingValues(horizontal = 16.dp)
            ) {
                Row(Modifier.fillMaxHeight(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = (index + 1).toString() + " / " + items.size + "  ·  " + current.title,
                        color = colors.ink,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Centre play / pause glass bead.
        LiquidSurface(
            modifier = Modifier
                .align(Alignment.Center)
                .size(88.dp),
            radius = 44.dp,
            spec = spec,
            backdrop = backdrop,
            contentAverage = avg,
            castShadow = false,
            onClick = togglePlay
        ) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Canvas(Modifier.size(32.dp)) {
                    if (playing) drawPauseGlyph(colors.ink, 2.dp.toPx()) else drawPlayGlyph(colors.ink, 2.dp.toPx())
                }
            }
        }

        // Bottom: playlist control pills above the transport pill.
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(start = 14.dp, end = 14.dp, bottom = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PlayerPill(
                    label = "‹ Prev",
                    spec = spec,
                    backdrop = backdrop,
                    contentAverage = avg,
                    onClick = {
                        if (items.isNotEmpty()) {
                            playing = true
                            index = (index - 1 + items.size) % items.size
                        }
                    }
                )
                PlayerPill(
                    label = "Next ›",
                    spec = spec,
                    backdrop = backdrop,
                    contentAverage = avg,
                    onClick = {
                        if (items.isNotEmpty()) {
                            playing = true
                            index = (index + 1) % items.size
                        }
                    }
                )
                PlayerPill(
                    label = "Loop: " + loopMode.label,
                    spec = spec,
                    backdrop = backdrop,
                    contentAverage = avg,
                    onClick = { loopMode = loopMode.next() }
                )
                PlayerPill(
                    label = "Next: " + if (autoNext) "On" else "Off",
                    spec = spec,
                    backdrop = backdrop,
                    contentAverage = avg,
                    onClick = { autoNext = !autoNext }
                )
            }
            Spacer(Modifier.height(8.dp))
            // Transport pill: album / time + seekable progress track.
            LiquidSurface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(76.dp),
                radius = 38.dp,
                spec = spec,
                backdrop = backdrop,
                contentAverage = avg,
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp)
            ) {
                Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = current.album.uppercase(),
                            color = colors.inkSoft,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 1.2.sp,
                            maxLines = 1,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = formatDuration((positionMs / 1000L).toInt()) + " / " + formatDuration((durationMs / 1000L).toInt()),
                            color = colors.ink,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .squircle(5.dp)
                            .background(colors.ink.copy(alpha = 0.16f))
                            .pointerInput(current.id) {
                                detectTapGestures { offset ->
                                    val frac = (offset.x / size.width).coerceIn(0f, 1f)
                                    if (durationMs > 0L) {
                                        val target = (frac * durationMs).toLong()
                                        positionMs = target
                                        runCatching { videoView.seekTo(target.toInt()) }
                                        if (!playing) {
                                            playing = true
                                            runCatching { videoView.start() }
                                        }
                                    }
                                }
                            }
                    ) {
                        Box(
                            Modifier
                                .fillMaxWidth(progress.coerceIn(0.03f, 1f))
                                .height(10.dp)
                                .squircle(5.dp)
                                .background(colors.ink)
                        )
                    }
                }
            }
        }
    }
}

/** Small glass pill used for the player's Prev / Next / Loop / Auto-next controls. */
@Composable
private fun PlayerPill(
    label: String,
    spec: GlassSpec,
    backdrop: BackdropDraw?,
    contentAverage: Color,
    onClick: () -> Unit
) {
    val colors = LocalFluidColors.current
    LiquidSurface(
        modifier = Modifier.height(40.dp),
        radius = 20.dp,
        spec = spec,
        backdrop = backdrop,
        contentAverage = contentAverage,
        castShadow = false,
        onClick = onClick,
        contentPadding = PaddingValues(horizontal = 14.dp)
    ) {
        Row(Modifier.fillMaxHeight(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = label,
                color = colors.ink,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}
