@file:OptIn(ExperimentalFoundationApi::class)

package com.lovesick44.fluidlens.ui.screens

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lovesick44.fluidlens.data.ExifEraseResult
import com.lovesick44.fluidlens.data.ExifEraser
import com.lovesick44.fluidlens.data.GalleryFile
import com.lovesick44.fluidlens.data.GalleryPhoto
import com.lovesick44.fluidlens.data.ToneStore
import com.lovesick44.fluidlens.data.brush
import com.lovesick44.fluidlens.data.sceneBrush
import com.lovesick44.fluidlens.data.toFile
import com.lovesick44.fluidlens.theme.FluidMotion
import com.lovesick44.fluidlens.theme.GlassSpec
import com.lovesick44.fluidlens.theme.LocalFluidColors
import com.lovesick44.fluidlens.ui.glass.GalleryImage
import com.lovesick44.fluidlens.ui.glass.LiquidSurface
import com.lovesick44.fluidlens.ui.glass.SystemBarsWithChrome
import com.lovesick44.fluidlens.ui.glass.drawBackGlyph
import com.lovesick44.fluidlens.ui.glass.drawForwardGlyph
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

/**
 * Full-screen Photo Detail for a real gallery photo. The image fills the screen edge to edge in
 * immersive mode (phone bars follow the auto-hiding chrome); the chrome is a single row of
 * floating glass circles top and bottom. Swipe left / right to move to the next / previous photo,
 * swipe up for the glass info sheet (fully hidden until pulled up), swipe down to close it (or
 * dismiss when it is already closed). A tap toggles the chrome; the pin circle keeps the chrome
 * open while working through a run of photos, and the trash circle asks before moving the photo
 * into FluidLens Trash.
 *
 * Rebuilt on the same model as the video player (and the MIT gallery-android viewer): a Compose
 * HorizontalPager turns between photos, so the finger scrolls the pager itself - it can grab a
 * moving page mid-slide, rapid swipes always land, and the neighbours one page away are already
 * composed (and loading their full image) before they slide in. The playlist is every photo of
 * the current scope, snapshotted when the viewer opens; the tapped photo is the starting page.
 * Prev / next arrows and the slideshow wrap around, and trashing a photo removes it from the
 * running queue so the next photo takes its slot.
 */
@Composable
fun PhotoDetailScreen(
    photo: GalleryPhoto,
    playlist: List<GalleryPhoto>,
    tones: ToneStore,
    spec: GlassSpec,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    allFilesGranted: Boolean = false,
    onRequestAllFiles: () -> Unit = {},
    onTrash: (List<GalleryFile>) -> Unit = {},
    slideshowSec: Int = 4,
    hideSec: Int = 5,
    startSlideshow: Boolean = false
) {
    // A new opening photo starts a brand-new viewer: pager position, zoom, chrome, slideshow and
    // sheet state all reset together. Swiping inside the pager does NOT change photo.id here, so
    // the overlay is never rebuilt per swipe.
    key(photo.id) {
        PhotoViewerContent(
            photo = photo,
            playlist = playlist,
            tones = tones,
            spec = spec,
            onDismiss = onDismiss,
            modifier = modifier,
            allFilesGranted = allFilesGranted,
            onRequestAllFiles = onRequestAllFiles,
            onTrash = onTrash,
            slideshowSec = slideshowSec,
            hideSec = hideSec,
            startSlideshow = startSlideshow
        )
    }
}

@Composable
private fun PhotoViewerContent(
    photo: GalleryPhoto,
    playlist: List<GalleryPhoto>,
    tones: ToneStore,
    spec: GlassSpec,
    onDismiss: () -> Unit,
    modifier: Modifier,
    allFilesGranted: Boolean,
    onRequestAllFiles: () -> Unit,
    onTrash: (List<GalleryFile>) -> Unit,
    slideshowSec: Int,
    hideSec: Int,
    startSlideshow: Boolean
) {
    val colors = LocalFluidColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // The playlist is every photo of the current scope; the tapped photo is the starting point.
    // It lives in a snapshot list so trashing the current photo can remove it and move on.
    val queue = remember {
        mutableStateListOf<GalleryPhoto>().apply {
            addAll(if (playlist.any { it.id == photo.id }) playlist else listOf(photo))
        }
    }
    if (queue.isEmpty()) {
        LaunchedEffect(Unit) { onDismiss() }
        return
    }
    val startIndex = remember { queue.indexOfFirst { it.id == photo.id }.coerceAtLeast(0) }
    val pager = rememberPagerState(initialPage = startIndex) { queue.size }
    val safeIndex = pager.currentPage.coerceIn(0, queue.lastIndex)
    val current = queue[safeIndex]
    val tone = tones[current.key]

    // Enter "pour" progress: 0 = thumbnail-sized, 1 = full. Runs once when the viewer opens and
    // is read only inside each page's graphicsLayer, so it never recomposes the viewer.
    val pour = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        pour.animateTo(1f, FluidMotion.pour())
    }

    var chromeVisible by remember { mutableStateOf(true) }
    // Slideshow persists across photos (keyed to the overlay, not the photo id).
    var slideshow by remember { mutableStateOf(startSlideshow) }
    var chromeTick by remember { mutableIntStateOf(0) }
    // Pin: holds the chrome open (no auto-hide) and a tap no longer hides it.
    var pinned by remember { mutableStateOf(false) }
    // Phone status / navigation bars follow the chrome, like the video player and the system
    // gallery: a tap reveals the chrome and the phone bars together, tapping again (or the
    // auto-hide timer) hides both, and pin keeps both open. The earlier Plan B (bars always
    // hidden while the viewer is open) hid the overlap instead of fixing it and broke the
    // "bars follow viewer chrome" design rule; the hardened SystemBarsWithChrome plus
    // viewerTopChrome(chromeVisible) below now holds the row below the bar on OEM builds whose
    // inset reporting goes stale after an immersive hide.
    SystemBarsWithChrome(chromeVisible)

    // Per-photo state. Keying to the page id resets rotation, zoom, sheet and delete confirmation
    // the moment another photo settles, so nothing leaks from one photo to the next.
    var quarterTurns by remember(current.id) { mutableIntStateOf(0) }
    var confirmDelete by remember(current.id) { mutableStateOf(false) }
    var sheetOpen by remember(current.id) { mutableStateOf(false) }
    var dragY by remember(current.id) { mutableFloatStateOf(0f) }
    // Zoom: pinch with two fingers, double-tap toggles 1x / 2.2x, drag to pan while zoomed.
    var zoom by remember(current.id) { mutableFloatStateOf(1f) }
    var panX by remember(current.id) { mutableFloatStateOf(0f) }
    var panY by remember(current.id) { mutableFloatStateOf(0f) }
    var lastTapMs by remember(current.id) { mutableLongStateOf(0L) }
    var boxW by remember { mutableIntStateOf(0) }
    var boxH by remember { mutableIntStateOf(0) }

    // Chrome auto-hides after a short moment unless pinned; a tap brings it back. Never while a
    // sheet is open, so the controls are still there when the sheet closes.
    LaunchedEffect(chromeVisible, chromeTick, pinned, confirmDelete, sheetOpen) {
        if (chromeVisible && !pinned && !confirmDelete && !sheetOpen) {
            delay(hideSec * 1000L)
            chromeVisible = false
        }
    }

    val sheetProgress by animateFloatAsState(
        targetValue = if (sheetOpen) 1f else 0f,
        animationSpec = FluidMotion.pour(),
        label = "sheetPour"
    )
    val backdrop = remember(tone) { sceneBackdrop(tone.brush()) }
    // Back closes the info sheet before it leaves the viewer.
    BackHandler(enabled = sheetOpen) { sheetOpen = false }

    // Info sheet contents: built from the photo row and its palette first so the sheet has
    // something to show immediately, then refreshed with EXIF, file size and modified time as
    // soon as the IO read of the real file lands.
    var mediaInfo by remember(current.id, tone) { mutableStateOf(buildPhotoInfo(current, tone)) }
    LaunchedEffect(current.id) {
        val exif = withContext(Dispatchers.IO) { readPhotoExif(context, current.uri) }
        val facts = withContext(Dispatchers.IO) { readFileFacts(context, current.path, current.uri) }
        mediaInfo = buildPhotoInfo(current, tone, exif, facts.first, facts.second)
    }

    // EXIF erase: strips the metadata out of the real file (JPEG / PNG / WebP) on an IO thread,
    // then refreshes the sheet with the now EXIF-free info and shows the camera / exposure row
    // replaced by the quiet no-EXIF note. The erase button turns dark once the file is clean.
    var exifBusy by remember(current.id) { mutableStateOf(false) }
    var exifErased by remember(current.id) { mutableStateOf(false) }
    val eraseExif: () -> Unit = {
        if (!exifBusy && !exifErased) {
            exifBusy = true
            val target = current
            val targetTone = tone
            scope.launch {
                try {
                    val result = withContext(Dispatchers.IO) {
                        ExifEraser.erase(context, target.path, target.uri, target.fileName.ifEmpty { target.title })
                    }
                    when (result) {
                        ExifEraseResult.DONE, ExifEraseResult.DONE_ROTATED, ExifEraseResult.DONE_ORIENTATION_LOST -> {
                            exifErased = true
                            val facts = withContext(Dispatchers.IO) { readFileFacts(context, target.path, target.uri) }
                            mediaInfo = buildPhotoInfo(target, targetTone, PhotoExif(), facts.first, facts.second)
                            val note = when (result) {
                                ExifEraseResult.DONE_ROTATED ->
                                    "EXIF removed. The photo's rotation was baked in and it was re-saved upright."
                                ExifEraseResult.DONE_ORIENTATION_LOST ->
                                    "EXIF removed. Its orientation tag is gone, so this photo may now look rotated."
                                else -> "EXIF data removed"
                            }
                            Toast.makeText(context, note, Toast.LENGTH_LONG).show()
                        }
                        ExifEraseResult.CLEAN -> {
                            exifErased = true
                            Toast.makeText(context, "No EXIF data left in this file", Toast.LENGTH_SHORT).show()
                        }
                        ExifEraseResult.UNSUPPORTED ->
                            Toast.makeText(context, "EXIF erase works on JPEG, PNG and WebP photos", Toast.LENGTH_LONG).show()
                        ExifEraseResult.FAILED ->
                            Toast.makeText(context, "Could not modify this photo - allow All files access", Toast.LENGTH_LONG).show()
                    }
                } catch (t: Throwable) {
                    Toast.makeText(context, "Could not modify this photo", Toast.LENGTH_LONG).show()
                } finally {
                    // The button must never stay stuck busy, even if the coroutine is cancelled.
                    exifBusy = false
                }
            }
        }
    }

    // Move the pager by [step] pages (+1 next, -1 previous), wrapping past either end. A step of
    // one animates exactly like a finger swipe; a wrap from the last photo to the first (or back)
    // jumps directly so the gallery never flashes through every photo in between. While a scroll
    // is running the next press counts from the page the pager is heading to, so quick repeated
    // presses (or a slideshow tick) add up instead of collapsing onto the same page.
    val goTo: (Int) -> Unit = { step ->
        if (queue.isNotEmpty() && step != 0) {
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
    val goNext: () -> Unit = { goTo(1) }
    val goPrev: () -> Unit = { goTo(-1) }

    // Slideshow: advance to the next photo every slideshowSec seconds; the viewer wraps around.
    // Paused while the info sheet or the trash confirmation is open (so the photo can never change
    // under an open sheet), and retried if a manual page turn is still running when the timer
    // fires - the timer is never simply dropped, so the slideshow cannot stall.
    LaunchedEffect(slideshow, current.id, slideshowSec, confirmDelete, sheetOpen) {
        if (slideshow && !confirmDelete && !sheetOpen) {
            delay(slideshowSec * 1000L)
            while (pager.isScrollInProgress) delay(150L)
            goTo(1)
        }
    }

    // Per-photo touch handling, placed on the active page like the video player and
    // gallery-android: the finger works the page content first, and horizontal drags at 1x are
    // left unconsumed so the pager underneath scrolls natively with its fling and snap physics.
    // Pinch zooms 1x..5x, drag pans while zoomed, a vertical drag at 1x is the info-sheet pull
    // (the photo follows a little), a tap toggles the chrome, a double tap toggles zoom.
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
            var event: PointerEvent
            do {
                event = awaitPointerEvent()
                val pressedChanges = event.changes.filter { it.pressed }
                val pressed = pressedChanges.size
                if (pressed >= 2) {
                    // Pinch: zoom is the zoom at pinch start times the product of every
                    // incremental zoom ratio since, clamped 1x..5x. Tracking the ratio explicitly
                    // keeps small slow pinches steady.
                    if (!multi) {
                        pinchStartZoom = zoom
                        zoomAcc = 1f
                    }
                    multi = true
                    moved = true
                    zoomAcc *= event.calculateZoom()
                    val z = (pinchStartZoom * zoomAcc).coerceIn(1f, 5f)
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
                        if (axis == 2) {
                            dragY = (dragY + delta.y).coerceIn(-420f, 260f)
                            change.consume()
                        }
                        // axis == 1 (horizontal): leave the change unconsumed so the pager's
                        // own scroll takes the swipe.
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
                        zoom = 2.2f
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
                // Vertical swipe at 1x: up opens the floating info sheet, down closes it (or
                // dismisses the viewer when the sheet is already closed).
                if (dragY < -110f) {
                    sheetOpen = true
                } else if (dragY > 110f) {
                    if (sheetOpen) sheetOpen = false else onDismiss()
                }
                dragY = 0f
            } else {
                dragY = 0f
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(colors.backdrop, colors.backdropDeep)
                )
            )
    ) {
        // The carousel: one Compose pager page per photo. Only the page on screen takes touch
        // input and zoom / rotation; the neighbours one page away sit ready with their full image,
        // so the next photo is already in place when a swipe lands on it.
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
            val item = queue.getOrNull(page)
            if (item != null) {
                PhotoPage(
                    photo = item,
                    active = page == pager.currentPage,
                    average = tones[item.key].average,
                    fullKey = "f" + item.id + ":" + item.width + "x" + item.height,
                    quarterTurns = if (page == pager.currentPage) quarterTurns else 0,
                    zoom = { zoom },
                    panX = { panX },
                    panY = { panY },
                    dragY = { dragY },
                    pourValue = { pour.value },
                    gestureModifier = pageGestures
                )
            }
        }

        // Top chrome, as in the approved preview: pin on the left (holds the chrome open), the
        // title centred between pin and the round Esc button on the right (no back arrow);
        // auto-hides. viewerTopChrome(chromeVisible) pads below the phone's status bar from
        // the chrome state itself (max of live / remembered / framework bar heights), so the
        // row cannot land under the clock even when the inset dispatch goes stale.
        AnimatedVisibility(
            visible = chromeVisible && !confirmDelete,
            enter = fadeIn(FluidMotion.standard<Float>()),
            exit = fadeOut(FluidMotion.standard<Float>()),
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            Row(
                modifier = Modifier
                    .viewerTopChrome(chromeVisible)
                    .padding(top = 1.dp, start = 12.dp, end = 12.dp)
                    .fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RoundGlyphButton(
                    spec = spec,
                    backdrop = backdrop,
                    contentAverage = tone.average,
                    label = if (pinned) "Unpin controls" else "Pin controls",
                    glyph = { tint, sw -> drawPinGlyph(tint, sw, pinned) },
                    onClick = {
                        pinned = !pinned
                        chromeVisible = true
                        chromeTick++
                    },
                    size = 43.dp,
                    active = pinned
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    // Media title in a glass pill: the light glass and dark ink stay readable
                    // over any photo (plain dark text vanished on dark media).
                    LiquidSurface(
                        modifier = Modifier.height(30.dp),
                        radius = 15.dp,
                        spec = spec,
                        backdrop = backdrop,
                        contentAverage = tone.average,
                        castShadow = false,
                        contentPadding = PaddingValues(horizontal = 14.dp)
                    ) {
                        Row(Modifier.fillMaxHeight(), verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = current.title,
                                color = colors.ink,
                                fontSize = 12.sp,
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
                    contentAverage = tone.average,
                    onClick = onDismiss,
                    size = 43.dp
                )
            }
        }

        // TEMPORARY diagnostic readout (see ViewerInsetDiagnostics in ui/glass/TopBar.kt): a
        // tiny white line under the top row while the chrome is shown, carrying the build
        // version and the exact inset numbers the row's padding is built from. One screenshot
        // of this line settles what the phone really reports; remove once confirmed.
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

        // Zoom readout: a small glass pill under the top row that shows the live zoom level
        // whenever the photo is magnified past 1x, whether by pinch or by double-tap.
        AnimatedVisibility(
            visible = zoom > 1.02f && chromeVisible && !confirmDelete,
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
                contentAverage = tone.average,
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

        // Bottom glass chrome, in the order of the approved preview: rotate on the left (turns the
        // photo 90 degrees, a tap action so it stays light), the transport controls centred
        // (previous / slideshow play-pause / next) and trash on the right. Every control is 43dp
        // round except the 58dp play / pause.
        AnimatedVisibility(
            visible = chromeVisible && !confirmDelete,
            enter = fadeIn(FluidMotion.standard<Float>()),
            exit = fadeOut(FluidMotion.standard<Float>()),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = viewerBottomChromePadding(chromeVisible) + 14.dp)
                    .padding(horizontal = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Rotate: turns the photo a further 90 degrees inside the frame.
                RoundGlyphButton(
                    spec = spec,
                    backdrop = backdrop,
                    contentAverage = tone.average,
                    label = "Rotate 90 degrees",
                    glyph = { tint, sw -> drawRotateGlyph(tint, sw) },
                    onClick = {
                        quarterTurns = (quarterTurns + 1) % 4
                        chromeVisible = true
                        chromeTick++
                    },
                    size = 43.dp
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RoundGlyphButton(
                        spec = spec,
                        backdrop = backdrop,
                        contentAverage = tone.average,
                        label = "Previous photo",
                        glyph = { tint, sw -> drawBackGlyph(tint, sw) },
                        onClick = goPrev,
                        size = 43.dp
                    )
                    // Slideshow toggle: play glyph when off, pause glyph when running (full ink while on).
                    RoundGlyphButton(
                        spec = spec,
                        backdrop = backdrop,
                        contentAverage = tone.average,
                        label = if (slideshow) "Pause slideshow" else "Play slideshow",
                        glyph = { tint, sw -> if (slideshow) drawPauseGlyph(tint, sw) else drawPlayGlyph(tint, sw) },
                        onClick = { slideshow = !slideshow },
                        size = 58.dp,
                        active = slideshow
                    )
                    RoundGlyphButton(
                        spec = spec,
                        backdrop = backdrop,
                        contentAverage = tone.average,
                        label = "Next photo",
                        glyph = { tint, sw -> drawForwardGlyph(tint, sw) },
                        onClick = goNext,
                        size = 43.dp
                    )
                }
                // Trash: moves this photo into FluidLens Trash (needs All files access).
                RoundGlyphButton(
                    spec = spec,
                    backdrop = backdrop,
                    contentAverage = tone.average,
                    label = "Move to trash",
                    glyph = { tint, sw -> drawTrashGlyph(tint, sw) },
                    onClick = {
                        chromeVisible = true
                        chromeTick++
                        if (allFilesGranted) confirmDelete = true else onRequestAllFiles()
                    },
                    size = 43.dp
                )
            }
        }

        // Media info sheet: a floating glass card centred at the bottom, inset 10dp from the
        // screen edges and 75% of the screen tall, pulled up with a swipe. Its header carries the
        // EXIF erase button on the left, the file name centred and the round Esc on the right.
        // Back or a swipe down closes it before the viewer itself is dismissed.
        MediaInfoSheet(
            info = mediaInfo,
            progress = sheetProgress,
            spec = spec,
            backdrop = backdrop,
            contentAverage = tone.average,
            dragY = { dragY },
            onDragY = { dy -> dragY = (dragY + dy).coerceIn(0f, 260f) },
            onDragEnd = { dismiss ->
                dragY = 0f
                if (dismiss) sheetOpen = false
            },
            onClose = {
                dragY = 0f
                sheetOpen = false
            },
            onEraseExif = eraseExif,
            exifErased = exifErased,
            modifier = Modifier.align(Alignment.BottomCenter)
        )

        // Trash confirmation: a solid light sheet over a dimmed scrim, never lost against the photo.
        TrashConfirmSheet(
            visible = confirmDelete,
            title = current.title,
            meta = current.album + "  \u00B7  " + current.date.toString() + "  \u00B7  " + current.sizeLabel,
            onCancel = { confirmDelete = false },
            onConfirm = {
                val target = current
                confirmDelete = false
                slideshow = false
                onTrash(listOf(target.toFile()))
                // The next photo takes this slot; if the last photo was removed, step back one.
                queue.removeAll { it.id == target.id }
                if (queue.isEmpty()) {
                    onDismiss()
                } else {
                    val targetIndex = safeIndex.coerceAtMost(queue.lastIndex)
                    scope.launch { pager.scrollToPage(targetIndex) }
                }
            },
            modifier = Modifier.fillMaxSize()
        ) {
            GalleryImage(
                model = current.uri,
                contentDescription = null,
                modifier = it.squircle(16.dp),
                placeholder = tone.average,
                thumbPx = 512
            )
        }
    }
}

/**
 * One page of the photo carousel. Inactive pages (and the moment before a new page turns active)
 * show the photo's full image without touch handling. The active page adds the shared zoom / pan
 * layer and the gesture handler; all transforms are read inside graphicsLayer, so pinching,
 * panning, the sheet pull and the open pour animate in draw with no recomposition per frame.
 */
@Composable
private fun PhotoPage(
    photo: GalleryPhoto,
    active: Boolean,
    average: Color,
    fullKey: String,
    quarterTurns: Int,
    zoom: () -> Float,
    panX: () -> Float,
    panY: () -> Float,
    dragY: () -> Float,
    pourValue: () -> Float,
    gestureModifier: Modifier
) {
    if (!active) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val pv = pourValue()
                    val s = 0.74f + 0.26f * pv
                    scaleX = s
                    scaleY = s
                    translationY = 90.dp.toPx() * (1f - pv)
                },
            contentAlignment = Alignment.Center
        ) {
            PhotoFrame(
                uri = photo.uri,
                title = null,
                average = average,
                quarterTurns = 0,
                fullKey = fullKey
            )
        }
        return
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .then(gestureModifier),
        contentAlignment = Alignment.Center
    ) {
        PhotoFrame(
            uri = photo.uri,
            title = photo.title,
            average = average,
            quarterTurns = quarterTurns,
            fullKey = fullKey,
            modifier = Modifier.graphicsLayer {
                val z = zoom()
                val pv = pourValue()
                val s = 0.74f + 0.26f * pv
                scaleX = z * s
                scaleY = z * s
                translationX = panX()
                translationY = panY() + (if (z <= 1f) dragY() * 0.25f else 0f) +
                    90.dp.toPx() * (1f - pv)
            }
        )
    }
}

/**
 * One full-size photo layer: fitted inside the screen, optionally turned by quarter turns (the
 * layout box swaps width and height so a rotated photo is re-fitted upright instead of cropped).
 */
@Composable
private fun PhotoFrame(
    uri: Uri,
    title: String?,
    average: Color,
    quarterTurns: Int,
    fullKey: String,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        val turned = quarterTurns % 2 == 1
        Box(
            modifier = Modifier
                .then(
                    if (turned) Modifier.requiredWidth(maxHeight).requiredHeight(maxWidth)
                    else Modifier.fillMaxSize()
                )
                .graphicsLayer { rotationZ = 90f * quarterTurns },
            contentAlignment = Alignment.Center
        ) {
            GalleryImage(
                model = uri,
                contentDescription = title,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Fit,
                placeholder = average,
                thumbPx = null,
                memoryKey = fullKey
            )
        }
    }
}

/** "1.4x" style readout for the zoom pill; trims a trailing ".0" so 2x reads as "2x". */
internal fun zoomLabel(zoom: Float): String {
    val rounded = Math.round(zoom * 10f) / 10f
    return if (rounded == rounded.toInt().toFloat()) rounded.toInt().toString() + "x" else rounded.toString() + "x"
}
