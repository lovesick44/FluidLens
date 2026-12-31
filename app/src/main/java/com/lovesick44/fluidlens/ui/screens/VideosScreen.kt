@file:OptIn(ExperimentalFoundationApi::class)

package com.lovesick44.fluidlens.ui.screens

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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lovesick44.fluidlens.data.MockVideo
import com.lovesick44.fluidlens.data.drawMockPhoto
import com.lovesick44.fluidlens.data.formatDuration
import com.lovesick44.fluidlens.data.sceneBrush
import com.lovesick44.fluidlens.theme.GlassSpec
import com.lovesick44.fluidlens.theme.LocalFluidColors
import com.lovesick44.fluidlens.ui.glass.LiquidSurface
import com.lovesick44.fluidlens.ui.glass.ScreenTopBar
import com.lovesick44.fluidlens.ui.glass.bottomContentInset
import com.lovesick44.fluidlens.ui.glass.drawPauseGlyph
import com.lovesick44.fluidlens.ui.glass.drawPlayGlyph
import com.lovesick44.fluidlens.ui.glass.sceneBackdrop
import com.lovesick44.fluidlens.ui.glass.squircle
import com.lovesick44.fluidlens.ui.glass.topContentInset
import kotlinx.coroutines.delay

/**
 * Videos: a stack of pill cards, each a procedural photo poster with a centred glass play bead, a
 * duration pill top-right and a refracting caption pill along the bottom. Tapping pours into the
 * mock player.
 */
@Composable
fun VideosScreen(
    videos: List<MockVideo>,
    spec: GlassSpec,
    onPlay: (MockVideo) -> Unit,
    modifier: Modifier = Modifier,
    onSearch: () -> Unit = {},
    onSettings: () -> Unit = {}
) {
    val colors = LocalFluidColors.current
    val topInset = topContentInset()
    val bottomInset = bottomContentInset()
    val backdrop = remember(videos) { sceneBackdrop(sceneBrush(videos.map { it.photo })) }

    Box(modifier.fillMaxSize()) {
        LazyColumn(
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = topInset, bottom = bottomInset),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(videos, key = { it.id }) { video ->
                val interaction = remember(video.id) { MutableInteractionSource() }
                val cardBackdrop = remember(video.id) { sceneBackdrop(sceneBrush(listOf(video.photo))) }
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
                    Canvas(Modifier.fillMaxSize()) { drawMockPhoto(video.photo) }
                    // Duration pill, top-right.
                    LiquidSurface(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(12.dp)
                            .height(32.dp),
                        radius = 16.dp,
                        spec = spec,
                        backdrop = cardBackdrop,
                        contentAverage = video.photo.average,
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
                        contentAverage = video.photo.average,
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
                        contentAverage = video.photo.average,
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
                                text = "mock clip",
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
            contentAverage = remember(videos) { videos.firstOrNull()?.photo?.average ?: colors.rimBase },
            modifier = Modifier.align(Alignment.TopCenter),
            onSearch = onSearch,
            onSettings = onSettings
        )
    }
}

/**
 * Mock video player overlay. There is no real media: the poster stays on screen, the transport pill
 * at the bottom simulates playback progress (quarter-second ticks, advances only while playing,
 * tap the track to seek), and the centre glass bead toggles play / pause.
 */
@Composable
fun VideoPlayerScreen(
    video: MockVideo,
    spec: GlassSpec,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalFluidColors.current
    val backdrop = remember(video.id) { sceneBackdrop(sceneBrush(listOf(video.photo))) }
    var playing by remember(video.id) { mutableStateOf(true) }
    var progress by remember(video.id) { mutableFloatStateOf(0f) }

    LaunchedEffect(playing, video.id) {
        while (playing && progress < 1f) {
            delay(250)
            progress = (progress + 0.25f / video.durationSec.toFloat()).coerceAtMost(1f)
        }
        if (progress >= 1f) playing = false
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF0B0A09))
    ) {
        // Full-bleed poster in a squircle pane.
        Box(
            Modifier
                .fillMaxSize()
                .padding(10.dp)
                .squircle(36.dp)
        ) {
            Canvas(Modifier.fillMaxSize()) { drawMockPhoto(video.photo) }
        }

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
                contentAverage = video.photo.average,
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
                contentAverage = video.photo.average,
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
            contentAverage = video.photo.average,
            castShadow = false,
            onClick = { if (progress >= 1f) progress = 0f; playing = !playing }
        ) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Canvas(Modifier.size(32.dp)) {
                    if (playing) drawPauseGlyph(colors.ink, 2.dp.toPx()) else drawPlayGlyph(colors.ink, 2.dp.toPx())
                }
            }
        }

        // Bottom transport pill: elapsed / total + seekable progress track.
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
            contentAverage = video.photo.average,
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp)
        ) {
            Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "SIMULATED PLAYBACK",
                        color = colors.inkSoft,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = formatDuration((progress * video.durationSec).toInt()) + " / " + video.durationLabel,
                        color = colors.ink,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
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
                                progress = (offset.x / size.width).coerceIn(0f, 1f)
                                if (progress < 1f) playing = true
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
