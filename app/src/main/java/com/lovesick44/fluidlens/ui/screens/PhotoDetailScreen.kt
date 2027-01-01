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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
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
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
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
import com.lovesick44.fluidlens.ui.glass.drawBackGlyph
import com.lovesick44.fluidlens.ui.glass.drawForwardGlyph
import com.lovesick44.fluidlens.ui.glass.drawPauseGlyph
import com.lovesick44.fluidlens.ui.glass.drawPinGlyph
import com.lovesick44.fluidlens.ui.glass.drawPlayGlyph
import com.lovesick44.fluidlens.ui.glass.drawRotateGlyph
import com.lovesick44.fluidlens.ui.glass.drawTrashGlyph
import com.lovesick44.fluidlens.ui.glass.rememberViewerTopLift
import com.lovesick44.fluidlens.ui.glass.sceneBackdrop
import com.lovesick44.fluidlens.ui.glass.squircle
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

/** Snapshot of the photo that slides away while a swipe, arrow or slideshow advances. */
private data class OutgoingPhoto(
    val uri: Uri,
    val title: String,
    val average: Color,
    val quarterTurns: Int
)

/**
 * Full-screen Photo Detail for a real gallery photo. The image fills the screen edge to edge in
 * immersive mode (system bars hidden while open, restored on the way out); the chrome is an
 * auto-hiding single row of floating glass circles top and bottom. Swipe left / right to move to
 * the next / previous photo, swipe up for the glass info sheet (fully hidden until pulled up),
 * swipe down to close it (or dismiss when it is already closed). A tap toggles the chrome; the pin
 * circle keeps the chrome open while working through a run of photos, and the trash circle asks
 * before moving the photo into FluidLens Trash.
 *
 * Swipe and next / previous both use one pager animation: the photo follows the finger 1:1 with
 * its neighbours peeking in from the screen edges (scaled slightly at rest for depth), a commit
 * is decided by distance (a fifth of the screen) or fling velocity, and the outgoing photo then
 * slides out behind the incoming one as a single glued, spring-driven page turn.
 *
 * [nextPhoto] / [prevPhoto] are the wrapping neighbours from the gallery queue: they feed the
 * peeking layers while dragging and tell the viewer whether an animated step is possible.
 */
@Composable
fun PhotoDetailScreen(
    photo: GalleryPhoto,
    tones: ToneStore,
    spec: GlassSpec,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    onNext: () -> Unit = {},
    onPrev: () -> Unit = {},
    nextPhoto: GalleryPhoto? = null,
    prevPhoto: GalleryPhoto? = null,
    allFilesGranted: Boolean = false,
    onRequestAllFiles: () -> Unit = {},
    onTrash: (List<GalleryFile>) -> Unit = {},
    slideshowSec: Int = 4,
    hideSec: Int = 5,
    startSlideshow: Boolean = false
) {
    val colors = LocalFluidColors.current
    val tone = tones[photo.key]
    val context = LocalContext.current
    val view = LocalView.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    // Immersive full screen: hide the status and navigation bars while the viewer is open and
    // bring them back when it closes, mirroring the video player.
    DisposableEffect(view) {
        val window = view.context.findActivity()?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        val previousBehavior = controller?.systemBarsBehavior
        if (controller != null) {
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
        }
        onDispose {
            if (controller != null) {
                controller.show(WindowInsetsCompat.Type.systemBars())
                if (previousBehavior != null) controller.systemBarsBehavior = previousBehavior
            }
        }
    }

    // Enter "pour" progress: 0 = thumbnail-sized, 1 = full. Runs once when the viewer opens so
    // swiping between photos stays steady instead of re-pouring on every photo.
    val pour = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        pour.animateTo(1f, FluidMotion.pour())
    }
    // pour.value is deliberately NOT read here: the open animation is read inside the photo's
    // graphicsLayer only, so it runs in the draw phase with zero recomposition per frame.

    var chromeVisible by remember { mutableStateOf(true) }
    // Slideshow persists across photos (keyed to the overlay, not the photo id).
    var slideshow by remember { mutableStateOf(startSlideshow) }
    var chromeTick by remember { mutableIntStateOf(0) }
    // Pin: holds the chrome open (no auto-hide) and a tap no longer hides it, which is handy
    // while working through a run of photos to trash.
    var pinned by remember { mutableStateOf(false) }
    // Orientation: each tap of the rotate button turns the photo a further 90 degrees, so the
    // photo turns inside the full-screen frame (0..3 quarter turns). Resets per photo.
    var quarterTurns by remember(photo.id) { mutableIntStateOf(0) }
    // Trash confirmation: the solid sheet is shown while this is true. Keyed to the photo, so if
    // the photo changes underneath (slideshow, prev / next) the sheet closes instead of letting
    // "Move to trash?" confirm a different photo than the one it was opened for.
    var confirmDelete by remember(photo.id) { mutableStateOf(false) }

    // Top bar lift: a few px up, computed from this device's screen and camera cutout geometry
    // (see rememberViewerTopLift) so it stays clear of the notch on any phone.
    val topLift = rememberViewerTopLift()
    val topLiftPx = with(density) { topLift.roundToPx() }

    // --- Pager state (shared across photo swaps within this viewer) -------------------------
    var boxW by remember { mutableIntStateOf(0) }
    var boxH by remember { mutableIntStateOf(0) }
    val slideX = remember { Animatable(0f) }
    var enterDir by remember { mutableIntStateOf(0) }
    var transitioning by remember { mutableStateOf(false) }
    var outgoing by remember { mutableStateOf<OutgoingPhoto?>(null) }

    // Swipe offset in px (1:1 with the finger) plus a spring-back job; plain state instead of an
    // Animatable because the gesture coroutine runs in a restricted pointer-input scope.
    var dragX by remember(photo.id) { mutableFloatStateOf(0f) }
    var dragSpring by remember(photo.id) { mutableStateOf<Job?>(null) }
    var dragY by remember(photo.id) { mutableFloatStateOf(0f) }
    var sheetOpen by remember(photo.id) { mutableStateOf(false) }
    // Zoom: pinch with two fingers, double-tap to toggle 1x / 2.2x, drag to pan while zoomed.
    var zoom by remember(photo.id) { mutableFloatStateOf(1f) }
    var panX by remember(photo.id) { mutableFloatStateOf(0f) }
    var panY by remember(photo.id) { mutableFloatStateOf(0f) }
    var lastTapMs by remember(photo.id) { mutableLongStateOf(0L) }

    // Chrome auto-hides after a short moment unless pinned; a tap brings it back. Never while a
    // sheet is open, so the controls are still there when the sheet closes.
    LaunchedEffect(chromeTick, slideshow, pinned, chromeVisible, confirmDelete, sheetOpen) {
        if (chromeVisible && !pinned && !confirmDelete && !sheetOpen) {
            delay(hideSec * 1000L)
            chromeVisible = false
        }
    }

    // Latest neighbours and callbacks, so the long-lived gesture coroutine never holds a stale one.
    val nextRef by rememberUpdatedState(nextPhoto)
    val prevRef by rememberUpdatedState(prevPhoto)
    val onNextRef by rememberUpdatedState(onNext)
    val onPrevRef by rememberUpdatedState(onPrev)

    // One page turn for swipe commits, prev / next buttons and the slideshow:
    //  - snapshot the leaving photo into [outgoing] so it keeps sliding out behind the new one;
    //  - the incoming photo starts exactly one screen away from where the leaving photo was
    //    (under the finger for a swipe commit, or fully off-screen for a button press) and both
    //    layers move on one spring (standard), carrying the fling velocity when there is one.
    val navigate: (Int, Float, Float) -> Unit = { dir, startX, flingVx ->
        if (!transitioning) {
            val target = if (dir > 0) nextRef else prevRef
            if (target == null) {
                // No neighbour to animate towards (single photo or unknown queue): keep the old
                // plain next / prev call.
                if (dir > 0) onNextRef() else onPrevRef()
            } else {
                val w = boxW.toFloat().coerceAtLeast(1f)
                outgoing = OutgoingPhoto(photo.uri, photo.title, tone.average, quarterTurns)
                enterDir = dir
                transitioning = true
                sheetOpen = false
                dragY = 0f
                val clamped = startX.coerceIn(-w, w)
                val incomingStart = dir * w + clamped
                val speed = abs(flingVx).coerceAtMost(with(density) { 9000.dp.toPx() })
                dragSpring?.cancel()
                dragSpring = null
                dragX = 0f
                scope.launch(start = CoroutineStart.UNDISPATCHED) {
                    slideX.snapTo(incomingStart)
                    slideX.animateTo(
                        targetValue = 0f,
                        animationSpec = FluidMotion.standard(),
                        initialVelocity = -dir * speed
                    )
                    transitioning = false
                    outgoing = null
                }
                if (dir > 0) onNextRef() else onPrevRef()
            }
        }
    }
    val goNext: () -> Unit = { navigate(1, 0f, 0f) }
    val goPrev: () -> Unit = { navigate(-1, 0f, 0f) }

    // Slideshow: advance to the next photo every slideshowSec seconds; the overlay wraps around.
    // Paused while the info sheet or the trash confirmation is open (so the photo can never change
    // under an open sheet), and retried if a manual page turn is still animating when the timer
    // fires - the timer is never simply dropped, so the slideshow cannot stall.
    LaunchedEffect(slideshow, photo.id, slideshowSec, confirmDelete, sheetOpen) {
        if (slideshow && !confirmDelete && !sheetOpen) {
            delay(slideshowSec * 1000L)
            // A manual page turn may still be animating: wait for it to settle rather than
            // dropping the tick (navigate() ignores calls while transitioning). Cancelled by the
            // effect lifecycle if the photo changes or a sheet opens meanwhile.
            while (transitioning) delay(150L)
            goNext()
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
    var mediaInfo by remember(photo.id, tone) { mutableStateOf(buildPhotoInfo(photo, tone)) }
    LaunchedEffect(photo.id) {
        val exif = withContext(Dispatchers.IO) { readPhotoExif(context, photo.uri) }
        val facts = withContext(Dispatchers.IO) { readFileFacts(context, photo.path, photo.uri) }
        mediaInfo = buildPhotoInfo(photo, tone, exif, facts.first, facts.second)
    }

    // EXIF erase: strips the metadata out of the real file (JPEG / PNG / WebP) on an IO thread,
    // then refreshes the sheet with the now EXIF-free info and shows the camera / exposure row
    // replaced by the quiet no-EXIF note. The erase button turns dark once the file is clean.
    var exifBusy by remember(photo.id) { mutableStateOf(false) }
    var exifErased by remember(photo.id) { mutableStateOf(false) }
    val eraseExif: () -> Unit = {
        if (!exifBusy && !exifErased) {
            exifBusy = true
            scope.launch {
                try {
                    val result = withContext(Dispatchers.IO) {
                        ExifEraser.erase(context, photo.path, photo.uri, photo.fileName.ifEmpty { photo.title })
                    }
                    when (result) {
                        ExifEraseResult.DONE, ExifEraseResult.DONE_ROTATED, ExifEraseResult.DONE_ORIENTATION_LOST -> {
                            exifErased = true
                            val facts = withContext(Dispatchers.IO) { readFileFacts(context, photo.path, photo.uri) }
                            mediaInfo = buildPhotoInfo(photo, tone, PhotoExif(), facts.first, facts.second)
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

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(colors.backdrop, colors.backdropDeep)
                )
            )
    ) {
        // Leaving photo: drawn behind everything while a page turn is running, glued exactly one
        // screen behind the incoming photo (its x is slideX - dir * width), so the two layers
        // move like a ViewPager instead of the old photo vanishing on the swap frame.
        val leaving = outgoing
        if (leaving != null) {
            Box(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val w = boxW.toFloat().coerceAtLeast(1f)
                        val x = slideX.value - enterDir * w
                        translationX = x
                        val s = 1f - 0.055f * (abs(x) / w).coerceIn(0f, 1f)
                        scaleX = s
                        scaleY = s
                    }
            ) {
                PhotoFrame(
                    uri = leaving.uri,
                    title = leaving.title,
                    average = leaving.average,
                    quarterTurns = leaving.quarterTurns
                )
            }
        }

        // Peeking neighbours: the next and previous photos sit exactly one screen to either side
        // of the current one. They are composed whenever the pager could move (not mid page-turn,
        // not zoomed in), not only once a drag has started: that lets Coil load them up front so
        // the neighbour is already decoded when the finger moves, and dragX is read only inside
        // each graphicsLayer, so dragging never recomposes the viewer.
        if (!transitioning && leaving == null && zoom <= 1f && boxW > 0) {
            val w = boxW.toFloat()
            nextRef?.let { n ->
                Box(
                    Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val x = w + dragX
                            translationX = x
                            val s = 1f - 0.055f * (abs(x) / w).coerceIn(0f, 1f)
                            scaleX = s
                            scaleY = s
                        }
                ) {
                    GalleryImage(
                        model = n.uri,
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Fit,
                        placeholder = tones[n.key].average
                    )
                }
            }
            prevRef?.let { pr ->
                Box(
                    Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val x = -w + dragX
                            translationX = x
                            val s = 1f - 0.055f * (abs(x) / w).coerceIn(0f, 1f)
                            scaleX = s
                            scaleY = s
                        }
                ) {
                    GalleryImage(
                        model = pr.uri,
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Fit,
                        placeholder = tones[pr.key].average
                    )
                }
            }
        }

        // Edge-to-edge photo with one unified gesture handler:
        //  - pinch with two fingers to zoom (1x..5x), drag to pan while zoomed
        //  - double-tap toggles 1x / 2.2x zoom
        //  - single-finger swipe left / right = next / previous photo (when at 1x); the first
        //    clear direction locks the axis so a diagonal pull never moves both axes at once
        //  - swipe up opens the info sheet, swipe down closes it or dismisses (when at 1x)
        //  - tap toggles the auto-hiding chrome (a no-op on hiding while pinned)
        Box(
            Modifier
                .fillMaxSize()
                .onSizeChanged {
                    boxW = it.width
                    boxH = it.height
                }
                .pointerInput(photo.id) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        var dx = 0f
                        var dy = 0f
                        var moved = false
                        var multi = false
                        var axis = 0
                        var pinchStartZoom = zoom
                        var zoomAcc = 1f
                        val tracker = VelocityTracker()
                        tracker.addPosition(down.uptimeMillis, down.position)
                        var event: PointerEvent
                        do {
                            event = awaitPointerEvent()
                            val pressedChanges = event.changes.filter { it.pressed }
                            val pressed = pressedChanges.size
                            if (pressed >= 2) {
                                // Pinch: zoom is the zoom at pinch start times the product of every
                                // incremental zoom ratio since, clamped 1x..5x. Tracking the ratio
                                // explicitly keeps small slow pinches steady - a 1.2x spread lands
                                // exactly on 1.2x instead of being lost to counting rounding.
                                if (!multi) {
                                    pinchStartZoom = zoom
                                    zoomAcc = 1f
                                    dragSpring?.cancel()
                                    dragSpring = null
                                    dragX = 0f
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
                                tracker.addPosition(change.uptimeMillis, change.position)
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
                                } else if (moved && !transitioning) {
                                    // Axis lock on the first clear movement.
                                    if (axis == 0) axis = if (abs(dx) > abs(dy)) 1 else 2
                                    if (axis == 1) {
                                        dragSpring?.cancel()
                                        dragSpring = null
                                        dragX = (dragX + delta.x).coerceIn(-boxW.toFloat(), boxW.toFloat())
                                    } else {
                                        dragY = (dragY + delta.y).coerceIn(-420f, 260f)
                                    }
                                    change.consume()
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
                        } else if (!multi && zoom <= 1f && !transitioning) {
                            val w = boxW.toFloat()
                            val vx = runCatching { tracker.calculateVelocity().x }.getOrDefault(0f)
                            if (axis == 1) {
                                val travelled = dragX
                                // Commit when the photo travelled a fifth of the screen (at least
                                // 64 dp) or was flicked faster than 600 dp/s; otherwise spring it
                                // back to the centre under a standard spring.
                                val commitDist = max(w * 0.20f, with(density) { 64.dp.toPx() })
                                val commitFling = with(density) { 600.dp.toPx() }
                                val commit = abs(travelled) > commitDist || abs(vx) > commitFling
                                if (commit) {
                                    val dir = if (travelled < 0f || (travelled == 0f && vx < 0f)) 1 else -1
                                    navigate(dir, travelled, vx)
                                } else {
                                    // Too short and too slow: spring the photo back under a standard spring.
                                    val start = dragX
                                    dragSpring?.cancel()
                                    dragSpring = scope.launch {
                                        Animatable(start).animateTo(0f, FluidMotion.standard()) { dragX = value }
                                    }
                                }
                            } else if (axis == 2) {
                                if (dragY < -110f) {
                                    sheetOpen = true
                                } else if (dragY > 110f) {
                                    if (sheetOpen) sheetOpen = false else onDismiss()
                                }
                                dragY = 0f
                            }
                        } else {
                            dragY = 0f
                        }
                        if (zoom <= 1f) dragY = 0f
                    }
                }
                .graphicsLayer {
                    val w = boxW.toFloat()
                    val baseX = if (transitioning) slideX.value else dragX
                    val swipeScale = if (zoom > 1f || w <= 0f) 1f else 1f - 0.055f * (abs(baseX) / w).coerceIn(0f, 1f)
                    // Enter "pour" (0 = thumbnail-sized, 1 = full) is read here, in the layer
                    // block, so the open animation stays in the draw phase.
                    val pv = pour.value
                    val imageScale = 0.74f + 0.26f * pv
                    scaleX = imageScale * zoom * swipeScale
                    scaleY = imageScale * zoom * swipeScale
                    translationX = if (zoom > 1f) panX else baseX
                    translationY = 90.dp.toPx() * (1f - pv) +
                        (if (zoom > 1f) panY else dragY * 0.25f)
                }
        ) {
            // Rotate: a quarter turn swaps the layout box (height x width) and spins it 90 degrees,
            // so the photo is re-fitted to the screen upright instead of being cropped by the spin.
            PhotoFrame(
                uri = photo.uri,
                title = photo.title,
                average = tone.average,
                quarterTurns = quarterTurns
            )
        }

        // Top chrome, as in the approved player preview: pin on the left (holds the chrome open),
        // the title centred between pin and the round Esc button on the right (no back arrow);
        // auto-hides. Cutout padding keeps it clear of the camera hole with the status bar hidden,
        // then the computed lift raises the row a few px - never into the cutout.
        AnimatedVisibility(
            visible = chromeVisible && !confirmDelete,
            enter = fadeIn(FluidMotion.standard<Float>()),
            exit = fadeOut(FluidMotion.standard<Float>()),
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            Row(
                modifier = Modifier
                    .displayCutoutPadding()
                    .statusBarsPadding()
                    .padding(top = 1.dp, start = 12.dp, end = 12.dp)
                    .offset { IntOffset(0, -topLiftPx) }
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
                                text = photo.title,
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

        // Zoom readout: a small glass pill under the top row that shows the live zoom level
        // whenever the photo is magnified past 1x, whether by pinch or by double-tap.
        AnimatedVisibility(
            visible = zoom > 1.02f && chromeVisible && !confirmDelete,
            enter = fadeIn(FluidMotion.standard<Float>()),
            exit = fadeOut(FluidMotion.standard<Float>()),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .displayCutoutPadding()
                .statusBarsPadding()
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

        // Bottom glass chrome, in the order of the approved player preview: rotate on the left
        // (turns the photo 90 degrees, a tap action so it stays light), the transport controls
        // centred (previous / slideshow play-pause / next) and trash on the right. Every control
        // is 25% larger than the old chrome: 43dp round buttons, 58dp play / pause.
        AnimatedVisibility(
            visible = chromeVisible && !confirmDelete,
            enter = fadeIn(FluidMotion.standard<Float>()),
            exit = fadeOut(FluidMotion.standard<Float>()),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(bottom = 14.dp)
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
            title = photo.title,
            meta = photo.album + "  \u00B7  " + photo.date.toString() + "  \u00B7  " + photo.sizeLabel,
            onCancel = { confirmDelete = false },
            onConfirm = {
                confirmDelete = false
                slideshow = false
                // Capture the reviewed photo: the sheet is keyed to photo.id, so this is the one
                // the user saw when they opened the confirmation.
                val target = photo
                onTrash(listOf(target.toFile()))
                goNext()
            },
            modifier = Modifier.fillMaxSize()
        ) {
            GalleryImage(
                model = photo.uri,
                contentDescription = null,
                modifier = it.squircle(16.dp),
                placeholder = tone.average
            )
        }
    }
}

/** One photo layer (current, leaving or peeking) with the same fit and rotation geometry. */
@Composable
private fun PhotoFrame(
    uri: Uri,
    title: String?,
    average: Color,
    quarterTurns: Int,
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
                placeholder = average
            )
        }
    }
}

/** "1.4x" style readout for the zoom pill; trims a trailing ".0" so 2x reads as "2x". */
internal fun zoomLabel(zoom: Float): String {
    val rounded = Math.round(zoom * 10f) / 10f
    return if (rounded == rounded.toInt().toFloat()) rounded.toInt().toString() + "x" else rounded.toString() + "x"
}
