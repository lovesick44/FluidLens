@file:OptIn(ExperimentalFoundationApi::class)

package com.lovesick44.fluidlens.ui.screens

import android.content.Context
import android.graphics.Matrix
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.view.TextureView
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.exoplayer.ExoPlayer
import com.lovesick44.fluidlens.data.GalleryFile
import com.lovesick44.fluidlens.data.GalleryVideo
import com.lovesick44.fluidlens.data.formatDuration
import com.lovesick44.fluidlens.data.sceneBrush
import com.lovesick44.fluidlens.data.toFile
import com.lovesick44.fluidlens.theme.FluidMotion
import com.lovesick44.fluidlens.theme.GlassSpec
import com.lovesick44.fluidlens.theme.LocalFluidColors
import com.lovesick44.fluidlens.ui.glass.BackdropDraw
import com.lovesick44.fluidlens.ui.glass.LiquidSurface
import com.lovesick44.fluidlens.ui.glass.SystemBarsWithChrome
import com.lovesick44.fluidlens.ui.glass.VideoPoster
import com.lovesick44.fluidlens.ui.glass.drawBackGlyph
import com.lovesick44.fluidlens.ui.glass.drawForwardGlyph
import com.lovesick44.fluidlens.ui.glass.drawLoopGlyph
import com.lovesick44.fluidlens.ui.glass.drawPauseGlyph
import com.lovesick44.fluidlens.ui.glass.drawPinGlyph
import com.lovesick44.fluidlens.ui.glass.drawPlayGlyph
import com.lovesick44.fluidlens.ui.glass.drawRotateGlyph
import com.lovesick44.fluidlens.ui.glass.drawTrashGlyph
import com.lovesick44.fluidlens.ui.glass.ViewerInsetDiagnostics
import com.lovesick44.fluidlens.ui.glass.sceneBackdrop
import com.lovesick44.fluidlens.ui.glass.squircle
import com.lovesick44.fluidlens.ui.glass.viewerBottomChromePadding
import com.lovesick44.fluidlens.ui.glass.viewerTopChrome
import com.lovesick44.fluidlens.ui.glass.viewerTopChromePadding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.max

/** Loop behaviour of the video playlist: play once, loop the whole playlist, or loop one clip. */
private enum class LoopMode {
    OFF,
    ALL,
    ONE;

    fun next(): LoopMode = when (this) {
        OFF -> ALL
        ALL -> ONE
        ONE -> OFF
    }
}

/**
 * Real video player overlay, rebuilt on the same model as the MIT gallery-android viewer:
 * a Compose HorizontalPager turns between clips (the finger scrolls the pager itself, so a swipe
 * can grab a moving page mid-slide and rapid swipes always land) and the clip on screen plays
 * through Media3 ExoPlayer, which drives the phone's hardware decoders and falls back to software
 * decoders when a codec is missing. Each page draws its clip into a TextureView, scaled to cover
 * the screen edge to edge, and the neighbouring pages show their poster frame. Chrome, gestures,
 * loop Off / All / One, auto-next, info sheet and trash work as before: pin / title / Esc on top,
 * rotate / prev / play-pause / next / loop on the right rail, trash and the scrub line at the
 * bottom; tap toggles the chrome and the phone bars with it, pinch / double-tap zoom, drag to pan
 * while zoomed, swipe left / right for the next / previous clip at 1x, swipe up for clip info.
 */
@Composable
fun VideoPlayerScreen(
    video: GalleryVideo,
    playlist: List<GalleryVideo>,
    spec: GlassSpec,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    allFilesGranted: Boolean = false,
    onRequestAllFiles: () -> Unit = {},
    onTrash: (List<GalleryFile>) -> Unit = {},
    initialLoop: Int = 0,
    initialAutoNext: Boolean = true,
    hideSec: Int = 5
) {
    // A new opening clip starts a brand-new player: pager position, playback, zoom and chrome
    // state all reset together.
    key(video.id) {
        VideoPlayerContent(
            video = video,
            playlist = playlist,
            spec = spec,
            onDismiss = onDismiss,
            modifier = modifier,
            allFilesGranted = allFilesGranted,
            onRequestAllFiles = onRequestAllFiles,
            onTrash = onTrash,
            initialLoop = initialLoop,
            initialAutoNext = initialAutoNext,
            hideSec = hideSec
        )
    }
}

@Composable
private fun VideoPlayerContent(
    video: GalleryVideo,
    playlist: List<GalleryVideo>,
    spec: GlassSpec,
    onDismiss: () -> Unit,
    modifier: Modifier,
    allFilesGranted: Boolean,
    onRequestAllFiles: () -> Unit,
    onTrash: (List<GalleryFile>) -> Unit,
    initialLoop: Int,
    initialAutoNext: Boolean,
    hideSec: Int
) {
    val colors = LocalFluidColors.current
    val context = LocalContext.current
    // Top chrome padding (viewerTopChrome in ui/glass/TopBar.kt) is built from the chrome state
    // itself: the max of the live, remembered and framework status bar heights, so the row sits
    // below the bar even on OEM builds whose inset reporting goes stale after an immersive hide.
    val chromeBrush = remember { sceneBrush(listOf(Color(0xFF3B332B), Color(0xFF1E1A16), Color(0xFF0E0C0A))) }
    val backdrop = remember(chromeBrush) { sceneBackdrop(chromeBrush) }
    val avg = remember { Color(0xFF6A5E52) }

    // The playlist is every video of the current scope; the tapped clip is the starting point.
    // It lives in a snapshot list so the trash button can remove the current clip and move on.
    val queue = remember(playlist, video.id) {
        mutableStateListOf<GalleryVideo>().apply {
            addAll(if (playlist.any { it.id == video.id }) playlist else listOf(video))
        }
    }
    if (queue.isEmpty()) {
        LaunchedEffect(Unit) { onDismiss() }
        return
    }
    val startIndex = remember { queue.indexOfFirst { it.id == video.id }.coerceAtLeast(0) }
    val pager = rememberPagerState(initialPage = startIndex) { queue.size }
    val safeIndex = pager.currentPage.coerceIn(0, queue.lastIndex)
    val current = queue[safeIndex]

    var playing by remember { mutableStateOf(true) }
    var positionMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(current.durationSec * 1000L) }
    var loopMode by remember {
        mutableStateOf(LoopMode.entries.getOrElse(initialLoop) { LoopMode.OFF })
    }
    var autoNext by remember { mutableStateOf(initialAutoNext) }
    // The ExoPlayer of the clip on screen. Each active page owns its own player and releases it
    // when it scrolls away; this reference lets seek / pause / polling talk to the current clip.
    var player by remember { mutableStateOf<ExoPlayer?>(null) }
    var videoW by remember { mutableIntStateOf(0) }
    var videoH by remember { mutableIntStateOf(0) }
    var confirmDelete by remember { mutableStateOf(false) }
    // Unreadable / undecodable clip: a quiet note instead of a silent black screen.
    var playError by remember { mutableStateOf(false) }
    // Player chrome auto-hides after a moment; tapping the video toggles it back on. The pin
    // button keeps the chrome pinned open (no auto-hide) and a tap no longer hides it, which is
    // handy while working through a run of clips to trash.
    var chromeVisible by remember { mutableStateOf(true) }
    var chromeTick by remember { mutableIntStateOf(0) }
    var pinned by remember { mutableStateOf(false) }
    // Phone status / navigation bars follow the chrome, like the system gallery and the photo
    // viewer: a tap reveals the chrome and the phone bars together, tapping again (or the
    // auto-hide timer) hides both, and pin keeps both open.
    SystemBarsWithChrome(chromeVisible)
    // Orientation: each tap of the rotate button turns the clip a further 90 degrees.
    var quarterTurns by remember { mutableIntStateOf(0) }
    // Info sheet: swipe up on the video opens the floating media info card; swipe down on the
    // card, swipe down on the video or Back closes it before the player itself is dismissed.
    var sheetOpen by remember { mutableStateOf(false) }
    var sheetDrag by remember { mutableFloatStateOf(0f) }
    val sheetProgress by animateFloatAsState(
        targetValue = if (sheetOpen) 1f else 0f,
        animationSpec = FluidMotion.pour(),
        label = "videoSheetPour"
    )
    BackHandler(enabled = sheetOpen) { sheetOpen = false }
    // Info sheet contents: clip facts pulled from MediaMetadataRetriever and the file on disk,
    // merged with the live dimensions and duration the player learns once the clip is prepared.
    var videoExtras by remember { mutableStateOf(VideoExtras()) }
    LaunchedEffect(current.id) {
        videoExtras = VideoExtras()
    }
    LaunchedEffect(current.id) {
        videoExtras = withContext(Dispatchers.IO) { readVideoExtras(context, current) }
    }
    val mediaInfo = remember(current.id, videoExtras, videoW, videoH, durationMs) {
        buildVideoInfo(current, videoExtras, videoW, videoH, durationMs)
    }
    val poke: () -> Unit = {
        chromeVisible = true
        chromeTick++
    }
    // Paused while the trash confirmation or the info sheet is open (as in the photo viewer),
    // so the chrome and the phone bars stay put until the sheet closes.
    LaunchedEffect(chromeVisible, chromeTick, pinned, confirmDelete, sheetOpen) {
        if (chromeVisible && !pinned && !confirmDelete && !sheetOpen) {
            delay(hideSec * 1000L)
            chromeVisible = false
        }
    }
    // The ring's sweep is derived from the polled position and only read in the draw phase, so
    // the live position redraws the thin ring without recomposing the player tree.
    val progressState = remember {
        derivedStateOf {
            if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
        }
    }

    // Zoom: pinch with two fingers, double-tap toggles 1x / 2x, drag to pan while zoomed.
    var zoom by remember { mutableFloatStateOf(1f) }
    var panX by remember { mutableFloatStateOf(0f) }
    var panY by remember { mutableFloatStateOf(0f) }
    var boxW by remember { mutableIntStateOf(0) }
    var boxH by remember { mutableIntStateOf(0) }
    var lastTapMs by remember { mutableLongStateOf(0L) }
    val scope = rememberCoroutineScope()

    // New clip on screen: fresh zoom, playback and sheet state. The new page's ExoPlayer is
    // created with playWhenReady already true; the clip takes over from here.
    LaunchedEffect(current.id) {
        zoom = 1f
        panX = 0f
        panY = 0f
        playing = true
        playError = false
        positionMs = 0L
        durationMs = current.durationSec * 1000L
        // For the info sheet only: the page's own cover matrix keeps its last decoder size
        // until the new clip reports its own, so the video never draws stretched.
        videoW = 0
        videoH = 0
        sheetOpen = false
        sheetDrag = 0f
    }

    // Move the pager by [step] pages (+1 next, -1 previous), wrapping past either end. A step of
    // one animates exactly like a finger swipe; a wrap from the last clip to the first (or back)
    // jumps directly so the playlist never flashes through every clip in between. While a scroll
    // is running the next press counts from the page the pager is heading to, so quick repeated
    // presses add up instead of collapsing onto the same page.
    val goTo: (Int) -> Unit = { step ->
        if (queue.isNotEmpty() && step != 0) {
            poke()
            playing = true
            val n = queue.size
            val from = if (pager.isScrollInProgress) pager.targetPage else pager.currentPage
            val next = ((from + step) % n + n) % n
            if (next != from) {
                scope.launch {
                    val cur = pager.currentPage
                    if (abs(next - cur) <= 1) pager.animateScrollToPage(next) else pager.scrollToPage(next)
                }
            }
        }
    }

    // A clip reached its end. Loop one never gets here (ExoPlayer repeats the clip itself).
    // Loop all advances and wraps; loop off advances while auto-next is on and stops at the end.
    val onClipEnded: (Long) -> Unit = { id ->
        if (id == current.id && !confirmDelete) {
            when (loopMode) {
                LoopMode.ONE -> Unit
                LoopMode.ALL -> if (queue.size > 1) {
                    goTo(1)
                } else {
                    positionMs = 0L
                    runCatching { player?.seekTo(0) }
                }
                LoopMode.OFF -> if (autoNext && safeIndex < queue.lastIndex) {
                    goTo(1)
                } else {
                    playing = false
                    positionMs = durationMs
                }
            }
        }
    }
    val onClipError: (Long) -> Unit = { id ->
        if (id == current.id) playError = true
    }
    val onClipSize: (Long, Int, Int) -> Unit = { id, w, h ->
        if (id == current.id && w > 0 && h > 0) {
            videoW = w
            videoH = h
        }
    }

    // Poll the live position while playing (four times a second is plenty for the ring).
    LaunchedEffect(current.id, playing, player) {
        if (!playing) return@LaunchedEffect
        while (true) {
            val p = player
            if (p != null) {
                runCatching {
                    positionMs = p.currentPosition.coerceAtLeast(0L)
                    val d = p.duration
                    if (d > 0L) durationMs = d
                }
            }
            delay(250)
        }
    }

    val togglePlay: () -> Unit = {
        poke()
        if (playing) {
            playing = false
        } else {
            val p = player
            if (p != null) {
                if (p.playbackState == Player.STATE_ENDED) {
                    positionMs = 0L
                    runCatching { p.seekTo(0) }
                }
                playing = true
            }
        }
    }

    val seekToFraction: (Float) -> Unit = { frac ->
        if (durationMs > 0L) {
            val target = (frac.coerceIn(0f, 1f) * durationMs).toLong()
            positionMs = target
            val p = player
            if (p != null) runCatching { p.seekTo(target) }
        }
    }

    // Per-clip touch handling, placed on the active page like gallery-android does: the finger
    // works the page content first, and horizontal drags at 1x are left unconsumed so the pager
    // underneath scrolls natively. Pinch zooms 1x..4x, drag pans while zoomed, a vertical drag at
    // 1x is the info-sheet pull, a tap toggles the chrome, a double tap toggles zoom.
    val pageGestures: Modifier = Modifier.pointerInput(current.id) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            var dx = 0f
            var dy = 0f
            var moved = false
            var multi = false
            var axis = 0
            var pinchStartZoom = zoom
            var zoomAcc = 1f
            var event: androidx.compose.ui.input.pointer.PointerEvent
            do {
                event = awaitPointerEvent()
                val pressedChanges = event.changes.filter { it.pressed }
                val pressed = pressedChanges.size
                if (pressed >= 2) {
                    // Pinch: zoom is the zoom at pinch start times the product of every
                    // incremental zoom ratio since, clamped 1x..4x. Tracking the ratio
                    // explicitly keeps slow pinches steady.
                    if (!multi) {
                        pinchStartZoom = zoom
                        zoomAcc = 1f
                    }
                    multi = true
                    moved = true
                    zoomAcc *= event.calculateZoom()
                    val z = (pinchStartZoom * zoomAcc).coerceIn(1f, 4f)
                    zoom = z
                    val pan = event.calculatePan()
                    if (z > 1f) {
                        val maxX = (boxW * (z - 1f)) / 2f
                        val maxY = (boxH * (z - 1f)) / 2f
                        panX = (panX + pan.x).coerceIn(-maxX, maxX)
                        panY = (panY + pan.y).coerceIn(-maxY, maxY)
                    } else {
                        panX = 0f
                        panY = 0f
                    }
                    event.changes.forEach { if (it.positionChanged()) it.consume() }
                } else if (pressed == 1 && !multi) {
                    val change = pressedChanges.first()
                    val delta = change.positionChange()
                    dx += delta.x
                    dy += delta.y
                    if (abs(dx) > 14f || abs(dy) > 14f) moved = true
                    if (zoom > 1f) {
                        moved = true
                        val maxX = (boxW * (zoom - 1f)) / 2f
                        val maxY = (boxH * (zoom - 1f)) / 2f
                        panX = (panX + delta.x).coerceIn(-maxX, maxX)
                        panY = (panY + delta.y).coerceIn(-maxY, maxY)
                        change.consume()
                    } else if (moved) {
                        // Axis lock on the first clear movement, so a diagonal pull commits to
                        // either the pager or the info sheet, never both.
                        if (axis == 0) axis = if (abs(dx) > abs(dy)) 1 else 2
                        if (axis == 2) change.consume()
                        // axis == 1 (horizontal): leave the change unconsumed so the pager's
                        // own scroll takes the swipe, with its fling and snap physics.
                    }
                }
            } while (event.changes.any { it.pressed })
            if (!moved) {
                val now = down.uptimeMillis
                if (now - lastTapMs in 0..320) {
                    lastTapMs = 0L
                    if (zoom > 1f) {
                        zoom = 1f
                        panX = 0f
                        panY = 0f
                    } else {
                        zoom = 2f
                        panX = 0f
                        panY = 0f
                    }
                } else {
                    lastTapMs = now
                    if (pinned) {
                        // Pinned chrome never hides on a tap.
                        chromeVisible = true
                    } else {
                        chromeVisible = !chromeVisible
                        if (chromeVisible) chromeTick++
                    }
                }
            } else if (!multi && zoom <= 1f && axis == 2) {
                // Vertical swipe at 1x: up opens the floating info sheet, down closes it.
                if (dy < -110f) sheetOpen = true else if (dy > 110f && sheetOpen) sheetOpen = false
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.videoBackdrop)
    ) {
        // The carousel: one Compose pager page per clip. Only the page on screen holds an
        // ExoPlayer; the neighbours one page away sit ready with their poster frame, so the
        // next clip is already in place when a swipe lands on it.
        HorizontalPager(
            state = pager,
            modifier = Modifier
                .fillMaxSize()
                .onSizeChanged {
                    boxW = it.width
                    boxH = it.height
                },
            key = { queue[it].id },
            beyondViewportPageCount = 1,
            userScrollEnabled = zoom <= 1.001f && !sheetOpen && !confirmDelete
        ) { page ->
            val clip = queue.getOrNull(page)
            if (clip != null) {
                VideoPage(
                    clip = clip,
                    active = page == pager.currentPage,
                    playing = playing,
                    loopMode = loopMode,
                    zoom = zoom,
                    panX = panX,
                    panY = panY,
                    quarterTurns = quarterTurns,
                    boxW = boxW,
                    boxH = boxH,
                    placeholder = avg,
                    gestureModifier = pageGestures,
                    onPlayerReady = { exo -> player = exo },
                    onPlayerRelease = { exo -> if (player === exo) player = null },
                    onEnded = onClipEnded,
                    onError = onClipError,
                    onVideoSize = onClipSize
                )
            }
        }

        // Unreadable clip: a quiet note over the dark backdrop so the screen is not silently black.
        if (playError) {
            Text(
                text = "Can't play this clip",
                color = colors.onInk.copy(alpha = 0.82f),
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.align(Alignment.Center)
            )
        }

        // Top chrome, as in the approved player preview: pin on the left (holds the chrome open),
        // the clip name centred between pin and the round Esc button on the right (no back arrow).
        AnimatedVisibility(
            visible = chromeVisible && !confirmDelete,
            enter = fadeIn(FluidMotion.standard<Float>()),
            exit = fadeOut(FluidMotion.standard<Float>()),
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .viewerTopChrome(chromeVisible)
                    .padding(start = 12.dp, end = 12.dp, top = 1.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RoundGlyphButton(
                    spec = spec,
                    backdrop = backdrop,
                    contentAverage = avg,
                    size = 43.dp,
                    active = pinned,
                    label = if (pinned) "Unpin controls" else "Pin controls",
                    glyph = { tint, sw -> drawPinGlyph(tint, sw, pinned) },
                    onClick = {
                        pinned = !pinned
                        chromeVisible = true
                        chromeTick++
                    }
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    // Clip name + counter/album in a glass pill: dark ink on the light glass stays
                    // readable over bright or dark video frames alike.
                    LiquidSurface(
                        modifier = Modifier.height(34.dp),
                        radius = 17.dp,
                        spec = spec,
                        backdrop = backdrop,
                        contentAverage = avg,
                        castShadow = false,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 2.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxHeight(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = current.title,
                                color = colors.ink,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = (safeIndex + 1).toString() + " / " + queue.size + "  \u00B7  " + current.album,
                                color = colors.inkSoft,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
                EscButton(
                    spec = spec,
                    backdrop = backdrop,
                    contentAverage = avg,
                    onClick = onDismiss,
                    size = 43.dp
                )
            }
        }

        // TEMPORARY diagnostic readout (see ViewerInsetDiagnostics in ui/glass/TopBar.kt): a
        // tiny white line under the top chrome while it is shown, carrying the build version
        // and the exact inset numbers the row's padding is built from. One screenshot of this
        // line settles what the phone really reports; remove once confirmed.
        AnimatedVisibility(
            visible = chromeVisible && !confirmDelete,
            enter = fadeIn(FluidMotion.standard<Float>()),
            exit = fadeOut(FluidMotion.standard<Float>()),
            modifier = Modifier.align(Alignment.TopStart)
        ) {
            ViewerInsetDiagnostics(
                modifier = Modifier.padding(start = 12.dp, top = viewerTopChromePadding(chromeVisible) + 52.dp)
            )
        }

        // Zoom readout: the same small glass pill as the photo viewer, shown while zoomed past 1x.
        AnimatedVisibility(
            visible = zoom > 1.02f,
            enter = fadeIn(FluidMotion.standard<Float>()),
            exit = fadeOut(FluidMotion.standard<Float>()),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .viewerTopChrome(chromeVisible)
                .padding(top = 52.dp)
        ) {
            LiquidSurface(
                modifier = Modifier.height(30.dp),
                radius = 15.dp,
                spec = spec,
                backdrop = backdrop,
                contentAverage = avg,
                castShadow = false,
                contentPadding = PaddingValues(horizontal = 12.dp)
            ) {
                Row(Modifier.fillMaxHeight(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = zoomLabel(zoom),
                        color = colors.ink,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }

        // Player chrome, in the order of the approved player preview: controls live on a right
        // rail - rotate on top, the prev / play-pause / next transport capsule centred, the loop
        // toggle under it - and trash at the bottom just above the full-width scrub line, which
        // owns the bottom edge (elapsed time, played fill, draggable knob, clip length).
        AnimatedVisibility(
            visible = chromeVisible && !confirmDelete,
            enter = fadeIn(FluidMotion.standard<Float>()),
            exit = fadeOut(FluidMotion.standard<Float>()),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .fillMaxHeight()
                        .viewerTopChrome(chromeVisible)
                        .padding(top = 64.dp, bottom = 74.dp, end = 12.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Spacer balances the trash button so the middle group sits dead centre.
                    Spacer(Modifier.size(43.dp))
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Rotate: turns the clip a further 90 degrees (tap action, stays light).
                        RoundGlyphButton(
                            spec = spec,
                            backdrop = backdrop,
                            contentAverage = avg,
                            size = 43.dp,
                            label = "Rotate 90 degrees",
                            glyph = { tint, sw -> drawRotateGlyph(tint, sw) },
                            onClick = {
                                poke()
                                quarterTurns = (quarterTurns + 1) % 4
                            }
                        )
                        // Transport capsule: prev / play-pause / next grouped as one glass unit.
                        TransportCapsule(
                            spec = spec,
                            backdrop = backdrop,
                            contentAverage = avg,
                            playing = playing,
                            onPrev = { goTo(-1) },
                            onPlay = togglePlay,
                            onNext = { goTo(1) }
                        )
                        // Loop: off -> all -> one.
                        RoundGlyphButton(
                            spec = spec,
                            backdrop = backdrop,
                            contentAverage = avg,
                            size = 43.dp,
                            active = loopMode != LoopMode.OFF,
                            label = "Loop",
                            glyph = { tint, sw -> drawLoopGlyph(tint, sw, one = loopMode == LoopMode.ONE) },
                            onClick = {
                                poke()
                                loopMode = loopMode.next()
                            }
                        )
                    }
                    // Trash: moves the current clip into FluidLens Trash (needs All files access).
                    RoundGlyphButton(
                        spec = spec,
                        backdrop = backdrop,
                        contentAverage = avg,
                        size = 43.dp,
                        label = "Move to trash",
                        glyph = { tint, sw -> drawTrashGlyph(tint, sw) },
                        onClick = {
                            poke()
                            if (allFilesGranted) confirmDelete = true else onRequestAllFiles()
                        }
                    )
                }
                // Bottom scrub line: elapsed | track + knob | length, full width under the rail.
                ScrubBar(
                    progressState = progressState,
                    positionMs = { positionMs },
                    durationMs = { durationMs },
                    onSeek = seekToFraction,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(bottom = viewerBottomChromePadding(chromeVisible) + 18.dp, start = 16.dp, end = 16.dp)
                )
            }
        }

        // Media info sheet: a floating glass card centred at the bottom, inset 10dp from the
        // screen edges and 75% of the screen tall, opened with a swipe up. It swallows touches
        // over its own area so the rail, transport capsule and scrub line behind the glass never
        // react, and a downward pull on the card closes it.
        MediaInfoSheet(
            info = mediaInfo,
            progress = sheetProgress,
            spec = spec,
            backdrop = backdrop,
            contentAverage = avg,
            onDragY = { dy -> sheetDrag = (sheetDrag + dy).coerceIn(0f, 260f) },
            onDragEnd = { dismiss ->
                sheetDrag = 0f
                if (dismiss) sheetOpen = false
            },
            onClose = {
                sheetDrag = 0f
                sheetOpen = false
            },
            dragY = { sheetDrag },
            modifier = Modifier.align(Alignment.BottomCenter)
        )

        // Trash confirmation: a solid light sheet over a dimmed scrim, never lost against the clip.
        TrashConfirmSheet(
            visible = confirmDelete,
            title = current.title,
            meta = current.album + "  \u00B7  " + current.durationLabel + "  \u00B7  " + current.date.toString(),
            onCancel = { confirmDelete = false },
            onConfirm = {
                val clip = current
                confirmDelete = false
                runCatching { player?.pause() }
                playing = false
                onTrash(listOf(clip.toFile()))
                queue.removeAll { it.id == clip.id }
                if (queue.isEmpty()) {
                    onDismiss()
                } else {
                    // The next clip takes this slot; if the last clip was removed, step back one.
                    val target = safeIndex.coerceAtMost(queue.lastIndex)
                    scope.launch { pager.scrollToPage(target) }
                }
            },
            modifier = Modifier.fillMaxSize()
        ) {
            VideoPoster(
                video = current,
                contentDescription = null,
                modifier = it.squircle(16.dp),
                placeholder = avg,
                thumbPx = 512
            )
        }
    }
}

/**
 * One page of the video carousel. Inactive pages (and the brief moment before a new page turns
 * active) show the clip's poster frame. The active page creates its own Media3 ExoPlayer, feeds
 * it into a TextureView and releases both when the page scrolls away or the player closes; the
 * callbacks are read through rememberUpdatedState so the long-lived player listener always calls
 * the latest parent lambdas.
 */
@Composable
private fun VideoPage(
    clip: GalleryVideo,
    active: Boolean,
    playing: Boolean,
    loopMode: LoopMode,
    zoom: Float,
    panX: Float,
    panY: Float,
    quarterTurns: Int,
    boxW: Int,
    boxH: Int,
    placeholder: Color,
    gestureModifier: Modifier,
    onPlayerReady: (ExoPlayer) -> Unit,
    onPlayerRelease: (ExoPlayer) -> Unit,
    onEnded: (Long) -> Unit,
    onError: (Long) -> Unit,
    onVideoSize: (Long, Int, Int) -> Unit
) {
    if (!active) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            VideoPoster(
                video = clip,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                placeholder = placeholder,
                // Full-screen neighbour preview: a larger system thumbnail than grid tiles,
                // still far cheaper than decoding every neighbour with MediaMetadataRetriever.
                thumbPx = 720
            )
        }
        return
    }
    val context = LocalContext.current
    val playingNow by rememberUpdatedState(playing)
    val loopNow by rememberUpdatedState(loopMode)
    val readyNow by rememberUpdatedState(onPlayerReady)
    val releaseNow by rememberUpdatedState(onPlayerRelease)
    val endedNow by rememberUpdatedState(onEnded)
    val errorNow by rememberUpdatedState(onError)
    val sizeNow by rememberUpdatedState(onVideoSize)

    // One ExoPlayer per page: hardware decoders first, automatic software fallback, playback
    // starting as soon as the page is the active one. It is prepared only once the TextureView
    // already has the clip's correct scaling (see below), so the decoder starts straight on the
    // real surface: no placeholder surface, no second setup and no waiting before playback.
    val exo = remember(clip.uri) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(clip.uri))
            repeatMode = if (loopNow == LoopMode.ONE) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
            playWhenReady = playingNow
        }
    }
    // TextureView renders the video inside the normal view hierarchy, so the surface can be
    // scaled to cover the screen edge to edge and transformed by the pinch zoom. A plain
    // SurfaceView cannot be scaled or centre-cropped reliably.
    val textureView = remember(context) { TextureView(context) }
    // The clip's display size, read from its own header before playback starts. This is what
    // prevents the stretch at its source: a TextureView without a transform stretches whatever
    // the decoder outputs over the whole view, and the player delivers its first frame before
    // any app callback can react to it. With the size known up front, the cover-crop matrix is
    // on the TextureView BEFORE the surface is attached and before prepare(), so the very first
    // frame is already scaled correctly and playback starts immediately. While the TextureView
    // has no frame yet it is transparent, so the still poster underneath shows through.
    var metaW by remember(clip.id) { mutableIntStateOf(0) }
    var metaH by remember(clip.id) { mutableIntStateOf(0) }
    var metaDone by remember(clip.id) { mutableStateOf(false) }
    var started by remember(clip.id) { mutableStateOf(false) }
    LaunchedEffect(exo, clip.id) {
        val size = withContext(Dispatchers.IO) { videoDisplaySize(context, clip.uri) }
        if (size != null) {
            metaW = size.first
            metaH = size.second
        }
        metaDone = true
    }
    // Authoritative size from the player itself, used to refine the matrix (for example
    // non-square pixels) once decoding is under way.
    var frameW by remember(clip.id) { mutableIntStateOf(0) }
    var frameH by remember(clip.id) { mutableIntStateOf(0) }
    var frameRatio by remember(clip.id) { mutableFloatStateOf(1f) }
    val boxWNow by rememberUpdatedState(boxW)
    val boxHNow by rememberUpdatedState(boxH)
    val turnsNow by rememberUpdatedState(quarterTurns)
    val applyTransform: (Int, Int, Float) -> Unit = remember(textureView) {
        { w, h, ratio ->
            val bw = boxWNow
            val bh = boxHNow
            if (w > 0 && h > 0 && bw > 0 && bh > 0) {
                // Cover the whole screen: keep the display aspect ratio (decoder size times the
                // pixel aspect ratio), scale to fill and centre-crop. A quarter turn swaps the
                // view's width and height (its layout box is rotated).
                val m = Matrix()
                val turned = turnsNow % 2 == 1
                val tw = if (turned) bh else bw
                val th = if (turned) bw else bh
                val vw = w * (if (ratio > 0f) ratio else 1f)
                val cover = max(tw.toFloat() / vw, th.toFloat() / h)
                m.setScale(vw * cover / tw, h * cover / th, tw / 2f, th / 2f)
                textureView.setTransform(m)
            }
        }
    }
    DisposableEffect(exo, clip.id) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED) endedNow(clip.id)
            }
            override fun onVideoSizeChanged(videoSize: VideoSize) {
                if (videoSize.width > 0 && videoSize.height > 0) {
                    val ratio = videoSize.pixelWidthHeightRatio
                    frameW = videoSize.width
                    frameH = videoSize.height
                    frameRatio = ratio
                    // Correct the matrix the instant the player reports its own size.
                    applyTransform(videoSize.width, videoSize.height, ratio)
                    sizeNow(clip.id, videoSize.width, videoSize.height)
                }
            }
            override fun onPlayerError(error: PlaybackException) {
                errorNow(clip.id)
            }
        }
        exo.addListener(listener)
        readyNow(exo)
        onDispose {
            exo.removeListener(listener)
            runCatching { exo.clearVideoTextureView(textureView) }
            releaseNow(exo)
            runCatching { exo.release() }
        }
    }
    LaunchedEffect(exo, playing) { exo.playWhenReady = playing }
    LaunchedEffect(exo, loopMode) {
        exo.repeatMode = if (loopMode == LoopMode.ONE) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
    }
    // Fit the video whenever the box, rotation or size changes. The first time the clip size and
    // the measured box are both known, the scaling goes on the TextureView FIRST and only then
    // is the surface attached and the player prepared, so the very first frame is already right.
    // If the header could not be read, the player still starts and the authoritatively reported
    // size corrects the matrix as soon as it arrives.
    LaunchedEffect(frameW, frameH, frameRatio, metaW, metaH, metaDone, boxW, boxH, quarterTurns, textureView) {
        if (frameW > 0 && frameH > 0) {
            applyTransform(frameW, frameH, frameRatio)
        } else if (metaW > 0 && metaH > 0) {
            applyTransform(metaW, metaH, 1f)
        }
        if (!started && boxW > 0 && boxH > 0 && (metaW > 0 || metaDone)) {
            started = true
            runCatching { exo.setVideoTextureView(textureView) }
            runCatching { exo.prepare() }
        }
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .then(gestureModifier),
        contentAlignment = Alignment.Center
    ) {
        // Poster UNDERNEATH the video. It is the same 720px thumbnail the page showed while it
        // was a quiet neighbour (so it is already in memory): it stays visible while the new
        // decoder prepares its first frame, and the instant this page turns back into a
        // neighbour the live video is swapped for the very same picture. No placeholder colour
        // flash, no black frame - that was the "blink" while swiping from clip to clip.
        VideoPoster(
            video = clip,
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            placeholder = placeholder,
            thumbPx = 720
        )
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = zoom
                    scaleY = zoom
                    translationX = panX
                    translationY = panY
                },
            contentAlignment = Alignment.Center
        ) {
            val turned = quarterTurns % 2 == 1
            AndroidView(
                factory = { textureView },
                modifier = (if (turned) Modifier.requiredWidth(maxHeight).requiredHeight(maxWidth) else Modifier.fillMaxSize())
                    .graphicsLayer {
                        rotationZ = 90f * quarterTurns
                    }
            )
        }
    }
}

/** Transport capsule: previous, play / pause and next grouped as one vertical glass pill. */
@Composable
private fun TransportCapsule(
    spec: GlassSpec,
    backdrop: BackdropDraw?,
    contentAverage: Color,
    playing: Boolean,
    onPrev: () -> Unit,
    onPlay: () -> Unit,
    onNext: () -> Unit
) {
    LiquidSurface(
        modifier = Modifier.width(64.dp),
        radius = 32.dp,
        spec = spec,
        backdrop = backdrop,
        contentAverage = contentAverage,
        contentPadding = PaddingValues(5.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            CapsuleGlyphButton(glyph = { tint, sw -> drawBackGlyph(tint, sw) }, onClick = onPrev)
            RoundGlyphButton(
                spec = spec,
                backdrop = backdrop,
                contentAverage = contentAverage,
                size = 50.dp,
                label = if (playing) "Pause" else "Play",
                glyph = { tint, sw -> if (playing) drawPauseGlyph(tint, sw) else drawPlayGlyph(tint, sw) },
                onClick = onPlay
            )
            CapsuleGlyphButton(glyph = { tint, sw -> drawForwardGlyph(tint, sw) }, onClick = onNext)
        }
    }
}

/** Glyph-only tap target used inside the transport capsule (no second glass circle), spring press. */
@Composable
private fun CapsuleGlyphButton(
    glyph: DrawScope.(Color, Float) -> Unit,
    onClick: () -> Unit
) {
    val colors = LocalFluidColors.current
    val pop = remember { Animatable(1f) }
    val scope = rememberCoroutineScope()
    Box(
        modifier = Modifier
            .size(46.dp)
            .pointerInput(Unit) {
                detectTapGestures {
                    onClick()
                    scope.launch {
                        pop.snapTo(0.74f)
                        pop.animateTo(1f, spring(dampingRatio = 0.38f, stiffness = Spring.StiffnessMedium))
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            Modifier
                .size(46.dp * 0.44f)
                .graphicsLayer {
                    scaleX = pop.value
                    scaleY = pop.value
                }
        ) {
            glyph(colors.ink.copy(alpha = 0.72f), size.width * 0.095f)
        }
    }
}

/**
 * Bottom scrub line: elapsed time, the played fill with a draggable round knob, and the clip
 * length. The fill and knob read [progressState] in the draw phase only, so polling the player
 * never recomposes the bar; tap or drag anywhere on the track to seek.
 */
@Composable
private fun ScrubBar(
    progressState: State<Float>,
    positionMs: () -> Long,
    durationMs: () -> Long,
    onSeek: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val posText by remember { derivedStateOf { formatDuration((positionMs() / 1000L).toInt()) } }
    val durText by remember { derivedStateOf { formatDuration((durationMs() / 1000L).toInt()) } }
    var width by remember { mutableIntStateOf(0) }
    val labelStyle = TextStyle(
        color = Color.White,
        fontSize = 11.sp,
        fontWeight = FontWeight.ExtraBold,
        shadow = Shadow(Color.Black.copy(alpha = 0.6f), Offset(0f, 1f), 4f)
    )
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(text = posText, maxLines = 1, softWrap = false, style = labelStyle)
        Canvas(
            Modifier
                .weight(1f)
                .height(34.dp)
                .onSizeChanged { width = it.width }
                // TalkBack: announced as a progress bar; the range info is read when the
                // accessibility tree is built, so polling the player doesn't recompose the bar.
                .semantics {
                    contentDescription = "Playback position"
                    progressBarRangeInfo = ProgressBarRangeInfo(progressState.value.coerceIn(0f, 1f), 0f..1f)
                }
                .pointerInput(Unit) {
                    detectTapGestures { off -> if (width > 0) onSeek(off.x / width) }
                }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures(
                        onDragStart = { off -> if (width > 0) onSeek(off.x / width) },
                        onDragEnd = {},
                        onDragCancel = {}
                    ) { change, _ ->
                        if (width > 0) onSeek(change.position.x / width)
                        change.consume()
                    }
                }
        ) {
            val cy = size.height / 2f
            val trackH = 7.dp.toPx()
            val inset = trackH / 2f + 1.dp.toPx()
            val left = inset
            val right = size.width - inset
            // Base track.
            drawLine(
                color = Color.White.copy(alpha = 0.28f),
                start = Offset(left, cy),
                end = Offset(right, cy),
                strokeWidth = trackH,
                cap = StrokeCap.Round
            )
            val frac = progressState.value.coerceIn(0f, 1f)
            val x = left + (right - left) * frac
            // Played fill.
            if (x > left) {
                drawLine(
                    color = Color(0xFFFBF7F0),
                    start = Offset(left, cy),
                    end = Offset(x, cy),
                    strokeWidth = trackH,
                    cap = StrokeCap.Round
                )
            }
            // Knob.
            val kr = 12.dp.toPx()
            drawCircle(color = Color(0xFFBDB5AA), radius = kr, center = Offset(x, cy))
            drawCircle(color = Color(0xFFF3EDE4), radius = kr * 0.86f, center = Offset(x, cy))
        }
        Text(text = durText, maxLines = 1, softWrap = false, textAlign = TextAlign.End, style = labelStyle)
    }
}

/**
 * The clip's display size (width, height in the orientation it should be shown) read from the
 * file header. Used to put the cover-crop matrix on the video view before playback starts.
 */
private fun videoDisplaySize(context: Context, uri: Uri): Pair<Int, Int>? {
    val retriever = MediaMetadataRetriever()
    return try {
        retriever.setDataSource(context, uri)
        val w = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
        val h = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
        val rot = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
        if (w > 0 && h > 0) {
            val deg = ((rot % 360) + 360) % 360
            if (deg == 90 || deg == 270) Pair(h, w) else Pair(w, h)
        } else null
    } catch (_: Exception) {
        null
    } finally {
        runCatching { retriever.release() }
    }
}
