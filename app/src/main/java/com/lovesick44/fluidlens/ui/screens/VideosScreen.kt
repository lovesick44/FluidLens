@file:OptIn(ExperimentalFoundationApi::class)

package com.lovesick44.fluidlens.ui.screens

import android.widget.VideoView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.lovesick44.fluidlens.data.GalleryVideo
import com.lovesick44.fluidlens.data.ToneStore
import com.lovesick44.fluidlens.data.brush
import com.lovesick44.fluidlens.data.formatDuration
import com.lovesick44.fluidlens.data.sceneBrush
import com.lovesick44.fluidlens.theme.GlassSpec
import com.lovesick44.fluidlens.theme.LocalFluidColors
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
 * along the bottom. Tapping opens the real player.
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
    onSettings: () -> Unit = {}
) {
    val colors = LocalFluidColors.current
    val topInset = topContentInset()
    val bottomInset = bottomContentInset()
    val backdropColors = videos.take(9).map { tones[it.key].average }
    val backdrop = remember(backdropColors) { sceneBackdrop(sceneBrush(backdropColors)) }

    Box(modifier.fillMaxSize()) {
        LazyColumn(
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = topInset, bottom = bottomInset),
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
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(204.dp)
                        .squircle(34.dp)
                        .combinedClickable(
                            interactionSource = interaction,
                            indication = null,
                            onClick = { onPlay(video) }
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
                        onClick = { onPlay(video) }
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
                        onClick = { onPlay(video) },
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
                }
            }
        }

        ScreenTopBar(
            title = "Videos",
            subtitle = videos.size.toString() + " clips",
            spec = spec,
            backdrop = backdrop,
            contentAverage = backdropColors.firstOrNull() ?: colors.rimBase,
            modifier = Modifier.align(Alignment.TopCenter),
            onSearch = onSearch,
            onSettings = onSettings
        )
    }
}

/**
 * Real video player overlay. A plain platform VideoView plays the clip (looping) inside a rounded
 * pane; the bottom transport pill shows the live position and seeks on tap, and the centre glass
 * bead pauses / resumes playback.
 */
@Composable
fun VideoPlayerScreen(
    video: GalleryVideo,
    spec: GlassSpec,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalFluidColors.current
    val context = LocalContext.current
    val chromeBrush = remember { sceneBrush(listOf(Color(0xFF3B332B), Color(0xFF1E1A16), Color(0xFF0E0C0A))) }
    val backdrop = remember(chromeBrush) { sceneBackdrop(chromeBrush) }
    val avg = remember { Color(0xFF6A5E52) }
    var playing by remember(video.id) { mutableStateOf(true) }
    var positionMs by remember(video.id) { mutableLongStateOf(0L) }
    var durationMs by remember(video.id) { mutableLongStateOf(video.durationSec * 1000L) }
    val progress = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f

    val videoView = remember(video.id, context) {
        VideoView(context).apply {
            setOnPreparedListener { mp ->
                mp.isLooping = true
                if (mp.duration > 0) durationMs = mp.duration.toLong()
                if (playing) runCatching { start() }
            }
            setOnErrorListener { _, _, _ -> true }
            runCatching { setVideoURI(video.uri) }
        }
    }
    DisposableEffect(videoView) {
        onDispose {
            runCatching { videoView.stopPlayback() }
        }
    }
    LaunchedEffect(playing, video.id) {
        while (playing) {
            runCatching {
                positionMs = videoView.currentPosition.toLong()
                if (videoView.duration > 0) durationMs = videoView.duration.toLong()
            }
            delay(200)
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

        // Top glass chrome: back pill + title pill.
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
                    Text("\u2039", color = colors.ink, fontSize = 22.sp, fontWeight = FontWeight.Medium)
                    Spacer(Modifier.width(6.dp))
                    Text("Back", color = colors.ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                }
            }
            Spacer(Modifier.weight(1f))
            LiquidSurface(
                modifier = Modifier.height(44.dp),
                radius = 22.dp,
                spec = spec,
                backdrop = backdrop,
                contentAverage = avg,
                castShadow = false,
                contentPadding = PaddingValues(horizontal = 16.dp)
            ) {
                Row(Modifier.fillMaxHeight(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = video.title,
                        color = colors.ink,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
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
            onClick = {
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
        ) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Canvas(Modifier.size(32.dp)) {
                    if (playing) drawPauseGlyph(colors.ink, 2.dp.toPx()) else drawPlayGlyph(colors.ink, 2.dp.toPx())
                }
            }
        }

        // Bottom transport pill: album / time + seekable progress track.
        LiquidSurface(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(start = 14.dp, end = 14.dp, bottom = 16.dp)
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
                        text = video.album.uppercase(),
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
                        .pointerInput(video.id) {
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
