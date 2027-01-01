@file:OptIn(ExperimentalFoundationApi::class)

package com.lovesick44.fluidlens.ui.screens

import android.content.Context
import android.media.ExifInterface
import android.net.Uri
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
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
import com.lovesick44.fluidlens.ui.glass.sceneBackdrop
import com.lovesick44.fluidlens.ui.glass.squircle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Full-screen Photo Detail for a real gallery photo. The image fills the screen edge to edge in
 * immersive mode (system bars hidden while open, restored on the way out); the chrome is an
 * auto-hiding single row of floating glass circles top and bottom. Swipe left / right to move to
 * the next / previous photo, swipe up for the glass info sheet (fully hidden until pulled up),
 * swipe down to close it (or dismiss when it is already closed). A tap toggles the chrome; the pin
 * circle keeps the chrome open while working through a run of photos, and the trash circle asks
 * before moving the photo into FluidLens Trash.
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
    val p = pour.value
    val imageScale = 0.74f + 0.26f * p
    val imageOffsetY = 90.dp * (1f - p)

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
    // Trash confirmation: the solid sheet is shown while this is true.
    var confirmDelete by remember { mutableStateOf(false) }
    // Chrome auto-hides after a short moment unless pinned; a tap brings it back.
    LaunchedEffect(chromeTick, slideshow, pinned) {
        if (chromeVisible && !pinned) {
            delay(hideSec * 1000L)
            chromeVisible = false
        }
    }

    // Swipe / arrow navigation: remember which way the new photo should slide in from
    // (+1 = from the right after Next, -1 = from the left after Prev).
    var enterDir by remember { mutableIntStateOf(0) }
    val goNext: () -> Unit = {
        enterDir = 1
        onNext()
    }
    val goPrev: () -> Unit = {
        enterDir = -1
        onPrev()
    }
    val slideX = remember(photo.id) { Animatable(0f) }
    LaunchedEffect(photo.id) {
        val dir = enterDir
        enterDir = 0
        if (dir != 0) {
            slideX.snapTo(dir * 240f)
            slideX.animateTo(0f, FluidMotion.standard())
        }
    }

    // Slideshow: advance to the next photo every slideshowSec seconds; the overlay wraps around.
    LaunchedEffect(slideshow, photo.id, slideshowSec) {
        if (slideshow) {
            delay(slideshowSec * 1000L)
            goNext()
        }
    }

    var sheetOpen by remember(photo.id) { mutableStateOf(false) }
    var dragX by remember(photo.id) { mutableFloatStateOf(0f) }
    var dragY by remember(photo.id) { mutableFloatStateOf(0f) }
    // Zoom: pinch with two fingers, double-tap to toggle 1x / 2.2x, drag to pan while zoomed.
    var zoom by remember(photo.id) { mutableFloatStateOf(1f) }
    var panX by remember(photo.id) { mutableFloatStateOf(0f) }
    var panY by remember(photo.id) { mutableFloatStateOf(0f) }
    var boxW by remember { mutableIntStateOf(0) }
    var boxH by remember { mutableIntStateOf(0) }
    var lastTapMs by remember(photo.id) { mutableLongStateOf(0L) }
    val sheetProgress by animateFloatAsState(
        targetValue = if (sheetOpen) 1f else 0f,
        animationSpec = FluidMotion.pour(),
        label = "sheetPour"
    )
    val backdrop = remember(tone) { sceneBackdrop(tone.brush()) }
    // Back closes the info sheet before it leaves the viewer.
    BackHandler(enabled = sheetOpen) { sheetOpen = false }

    // Real EXIF read straight from the file: camera body and the exposure triangle, when present.
    var cameraLine by remember(photo.id) { mutableStateOf("") }
    var exposureLine by remember(photo.id) { mutableStateOf("") }
    LaunchedEffect(photo.id) {
        val exif = withContext(Dispatchers.IO) { readPhotoExif(context, photo.uri) }
        cameraLine = exif.first
        exposureLine = exif.second
    }
    // Format pill / tile: the real file extension (JPG, PNG, WEBP ...), blank when unknown.
    val rawExt = if (photo.fileName.contains('.')) photo.fileName.substringAfterLast('.') else ""
    val formatLabel = if (rawExt.length in 1..5) rawExt.uppercase(Locale.US) else ""

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(colors.backdrop, colors.backdropDeep)
                )
            )
    ) {
        // Edge-to-edge photo with one unified gesture handler:
        //  - pinch with two fingers to zoom (1x..5x), drag to pan while zoomed
        //  - double-tap toggles 1x / 2.2x zoom
        //  - single-finger swipe left / right = next / previous photo (when at 1x)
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
                        var pinchStartZoom = zoom
                        var zoomAcc = 1f
                        var event: PointerEvent
                        do {
                            event = awaitPointerEvent()
                            val pressedChanges = event.changes.filter { it.pressed }
                            val pressed = pressedChanges.size
                            if (pressed >= 2) {
                                // Pinch: zoom is the zoom at pinch start times the product of every
                                // incremental zoom ratio since, clamped 1x..5x. Tracking the ratio
                                // explicitly keeps small slow pinches steady - a 1.2x spread lands
                                // exactly on 1.2x instead of being lost to rounding.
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
                                    dragX = (dragX + delta.x).coerceIn(-360f, 360f)
                                    dragY = (dragY + delta.y).coerceIn(-420f, 260f)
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
                        } else if (!multi && zoom <= 1f) {
                            if (abs(dragX) > abs(dragY) && abs(dragX) > 90f) {
                                if (dragX < 0f) goNext() else goPrev()
                            } else if (dragY < -110f) {
                                sheetOpen = true
                            } else if (dragY > 110f) {
                                if (sheetOpen) sheetOpen = false else onDismiss()
                            }
                            dragX = 0f
                            dragY = 0f
                        }
                        if (zoom <= 1f) {
                            dragX = 0f
                            dragY = 0f
                        }
                    }
                }
                .graphicsLayer {
                    scaleX = imageScale * zoom
                    scaleY = imageScale * zoom
                    translationX = if (zoom > 1f) panX else slideX.value + dragX * 0.4f
                    translationY = with(density) { imageOffsetY.toPx() } +
                        (if (zoom > 1f) panY else dragY * 0.25f)
                }
        ) {
            // Rotate: a quarter turn swaps the layout box (height x width) and spins it 90 degrees,
            // so the photo is re-fitted to the screen upright instead of being cropped by the spin.
            BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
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
                        model = photo.uri,
                        contentDescription = photo.title,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Fit,
                        placeholder = tone.average
                    )
                }
            }
        }

        // Top chrome, as in the approved player preview: pin on the left (holds the chrome open),
        // the title centred between pin and the round Esc button on the right (no back arrow);
        // auto-hides. Cutout padding keeps it clear of the camera hole with the status bar hidden.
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
                    .padding(top = 6.dp, start = 12.dp, end = 12.dp)
                    .fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RoundGlyphButton(
                    spec = spec,
                    backdrop = backdrop,
                    contentAverage = tone.average,
                    glyph = { tint, sw -> drawPinGlyph(tint, sw, pinned) },
                    onClick = {
                        pinned = !pinned
                        chromeVisible = true
                        chromeTick++
                    },
                    size = 43.dp,
                    active = pinned
                )
                Text(
                    text = photo.title,
                    color = colors.ink,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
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
                        glyph = { tint, sw -> drawBackGlyph(tint, sw) },
                        onClick = goPrev,
                        size = 43.dp
                    )
                    // Slideshow toggle: play glyph when off, pause glyph when running (full ink while on).
                    RoundGlyphButton(
                        spec = spec,
                        backdrop = backdrop,
                        contentAverage = tone.average,
                        glyph = { tint, sw -> if (slideshow) drawPauseGlyph(tint, sw) else drawPlayGlyph(tint, sw) },
                        onClick = { slideshow = !slideshow },
                        size = 58.dp,
                        active = slideshow
                    )
                    RoundGlyphButton(
                        spec = spec,
                        backdrop = backdrop,
                        contentAverage = tone.average,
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

        // Glass info sheet: fully hidden below the screen until pulled up with a swipe. It wraps
        // its content (no fixed height) so the redesigned info - title + format pill, album and
        // date, pixel / megapixel / format tiles, EXIF camera and exposure when present, and the
        // palette swatches Coil extracted - always fits without dead space.
        var sheetH by remember { mutableIntStateOf(0) }
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .onSizeChanged { sheetH = it.height }
                .graphicsLayer {
                    val h = if (sheetH > 0) sheetH.toFloat() else with(density) { 420.dp.toPx() }
                    val gap = with(density) { 40.dp.toPx() }
                    translationY = (h + gap) * (1f - sheetProgress) + min(dragY * 0.7f, 0f)
                }
        ) {
            LiquidSurface(
                modifier = Modifier.fillMaxWidth(),
                radius = 30.dp,
                spec = spec,
                backdrop = backdrop,
                contentAverage = tone.average,
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp)
            ) {
                Column(Modifier.fillMaxWidth()) {
                    // Grabber
                    Box(
                        Modifier
                            .align(Alignment.CenterHorizontally)
                            .width(38.dp)
                            .height(4.dp)
                            .squircle(2.dp)
                            .background(colors.ink.copy(alpha = 0.22f))
                    )
                    Spacer(Modifier.height(12.dp))
                    // Title with the file format pill beside it.
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = photo.title,
                            color = colors.ink,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (formatLabel.isNotEmpty()) {
                            Spacer(Modifier.width(8.dp))
                            Box(
                                Modifier
                                    .squircle(12.dp, 2f)
                                    .background(colors.ink.copy(alpha = 0.09f))
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = formatLabel,
                                    color = colors.ink,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.6.sp,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = photo.album + "  \u00B7  " + photo.date.toString(),
                        color = colors.inkSoft,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(12.dp))
                    // Metadata tiles: resolution, megapixels and format.
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val hasDims = photo.width > 0 && photo.height > 0
                        MetaTile(
                            "Pixels",
                            if (hasDims) photo.width.toString() + " \u00D7 " + photo.height else "Unknown",
                            Modifier.weight(1.15f)
                        )
                        MetaTile(
                            "Megapixels",
                            if (hasDims) String.format(Locale.US, "%.1f MP", photo.width * photo.height / 1_000_000f) else "-",
                            Modifier.weight(0.95f)
                        )
                        MetaTile("Format", formatLabel.ifEmpty { "-" }, Modifier.weight(0.6f))
                    }
                    if (cameraLine.isNotEmpty() || exposureLine.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        // Second row: camera body and exposure triangle, straight from the EXIF tags.
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            MetaTile("Camera", cameraLine.ifEmpty { "Unknown" }, Modifier.weight(1f))
                            MetaTile("Exposure", exposureLine.ifEmpty { "No EXIF" }, Modifier.weight(1.25f))
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    // Palette strip: the dominant colours Coil's palette found in this photo.
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "PALETTE",
                            color = colors.inkSoft,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 1.1.sp,
                            modifier = Modifier.weight(1f)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            tone.swatches.forEach { col ->
                                Box(
                                    Modifier
                                        .width(22.dp)
                                        .height(22.dp)
                                        .squircle(7.dp)
                                        .background(col)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Trash confirmation: a solid light sheet over a dimmed scrim, never lost against the photo.
        TrashConfirmSheet(
            visible = confirmDelete,
            title = photo.title,
            meta = photo.album + "  \u00B7  " + photo.date.toString() + "  \u00B7  " + photo.sizeLabel,
            onCancel = { confirmDelete = false },
            onConfirm = {
                confirmDelete = false
                slideshow = false
                onTrash(listOf(photo.toFile()))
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

/**
 * Reads the camera make / model and the exposure triangle (aperture, shutter, ISO) from the
 * photo's own EXIF tags. Returns empty strings when the file has none (screenshots, downloads).
 */
private fun readPhotoExif(context: Context, uri: Uri): Pair<String, String> {
    var camera = ""
    val parts = ArrayList<String>()
    runCatching {
        context.contentResolver.openInputStream(uri)?.use { stream ->
            val exif = ExifInterface(stream)
            val make = exif.getAttribute("Make")?.trim().orEmpty()
            val model = exif.getAttribute("Model")?.trim().orEmpty()
            camera = when {
                model.isEmpty() -> make
                make.isEmpty() || model.startsWith(make, ignoreCase = true) -> model
                else -> make + " " + model
            }
            val fNumber = exif.getAttribute("FNumber")?.toFloatOrNull()
            if (fNumber != null && fNumber > 0f) {
                val whole = fNumber == fNumber.toInt().toFloat()
                parts += "f/" + (if (whole) fNumber.toInt().toString() else String.format(Locale.US, "%.1f", fNumber))
            }
            val exposure = exif.getAttribute("ExposureTime")?.toFloatOrNull()
            if (exposure != null && exposure > 0f) {
                parts += if (exposure < 1f) "1/" + (1f / exposure).roundToInt() + "s"
                else String.format(Locale.US, "%.1f", exposure) + "s"
            }
            val iso = (exif.getAttribute("PhotographicSensitivity")
                ?: exif.getAttribute("ISOSpeedRatings"))?.toIntOrNull()
            if (iso != null && iso > 0) parts += "ISO " + iso
        }
    }
    return camera to parts.joinToString("  \u00B7  ")
}

/** "1.4x" style readout for the zoom pill; trims a trailing ".0" so 2x reads as "2x". */
internal fun zoomLabel(zoom: Float): String {
    val rounded = Math.round(zoom * 10f) / 10f
    return if (rounded == rounded.toInt().toFloat()) rounded.toInt().toString() + "x" else rounded.toString() + "x"
}

/** Small soft tile inside the info sheet: uppercase micro-label above a single-line value. */
@Composable
private fun MetaTile(label: String, value: String, modifier: Modifier = Modifier) {
    val colors = LocalFluidColors.current
    Column(
        modifier = modifier
            .squircle(14.dp)
            .background(colors.ink.copy(alpha = 0.07f))
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Text(
            text = label.uppercase(),
            color = colors.inkSoft,
            fontSize = 8.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.sp,
            maxLines = 1
        )
        Spacer(Modifier.height(3.dp))
        Text(
            text = value,
            color = colors.ink,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
