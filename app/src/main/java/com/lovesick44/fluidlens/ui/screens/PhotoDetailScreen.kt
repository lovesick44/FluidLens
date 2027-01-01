@file:OptIn(ExperimentalFoundationApi::class)

package com.lovesick44.fluidlens.ui.screens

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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lovesick44.fluidlens.data.GalleryPhoto
import com.lovesick44.fluidlens.data.ToneStore
import com.lovesick44.fluidlens.data.brush
import com.lovesick44.fluidlens.data.sceneBrush
import com.lovesick44.fluidlens.theme.FluidMotion
import com.lovesick44.fluidlens.theme.GlassSpec
import com.lovesick44.fluidlens.theme.LocalFluidColors
import com.lovesick44.fluidlens.ui.glass.GalleryImage
import com.lovesick44.fluidlens.ui.glass.LiquidSurface
import com.lovesick44.fluidlens.ui.glass.drawBackGlyph
import com.lovesick44.fluidlens.ui.glass.drawForwardGlyph
import com.lovesick44.fluidlens.ui.glass.drawPauseGlyph
import com.lovesick44.fluidlens.ui.glass.drawPlayGlyph
import com.lovesick44.fluidlens.ui.glass.sceneBackdrop
import com.lovesick44.fluidlens.ui.glass.squircle
import kotlinx.coroutines.delay
import kotlin.math.abs

/**
 * Full-screen Photo Detail for a real gallery photo. The image fills the screen edge to edge; the
 * chrome is an auto-hiding single row of floating glass circles top and bottom. Swipe left / right
 * to move to the next / previous photo, swipe up for the glass info sheet, swipe down to close it
 * (or dismiss when it is already closed). A tap toggles the chrome.
 */
@Composable
fun PhotoDetailScreen(
    photo: GalleryPhoto,
    tones: ToneStore,
    spec: GlassSpec,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    onNext: () -> Unit = {},
    onPrev: () -> Unit = {}
) {
    val colors = LocalFluidColors.current
    val tone = tones[photo.key]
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
    var slideshow by remember { mutableStateOf(false) }
    var chromeTick by remember { mutableIntStateOf(0) }
    // Chrome always auto-hides after a short moment, slideshow included; a tap brings it back.
    LaunchedEffect(chromeTick, slideshow) {
        if (chromeVisible) {
            delay(2600)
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

    // Slideshow: advance to the next photo every 3 seconds; the overlay wraps around.
    LaunchedEffect(slideshow, photo.id) {
        if (slideshow) {
            delay(3000)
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
        //  - tap toggles the auto-hiding chrome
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
                        var wasMulti = false
                        var pinchStartZoom = zoom
                        var event: PointerEvent
                        do {
                            event = awaitPointerEvent()
                            val pressed = event.changes.count { it.pressed }
                            if (pressed >= 2) {
                                multi = true
                                moved = true
                                if (!wasMulti) {
                                    wasMulti = true
                                    pinchStartZoom = zoom
                                }
                                val z = (pinchStartZoom * event.calculateZoom()).coerceIn(1f, 5f)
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
                                val change = event.changes.first { it.pressed }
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
                                chromeVisible = !chromeVisible
                                if (chromeVisible) chromeTick++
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
            GalleryImage(
                model = photo.uri,
                contentDescription = photo.title,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Fit,
                placeholder = tone.average
            )
        }

        // Top chrome: one floating round back circle + the title as plain text; auto-hides.
        AnimatedVisibility(
            visible = chromeVisible,
            enter = fadeIn(FluidMotion.standard<Float>()),
            exit = fadeOut(FluidMotion.standard<Float>()),
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            Row(
                modifier = Modifier
                    .statusBarsPadding()
                    .padding(top = 6.dp, start = 10.dp, end = 14.dp)
                    .fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RoundGlyphButton(
                    spec = spec,
                    backdrop = backdrop,
                    contentAverage = tone.average,
                    glyph = { tint, sw -> drawBackGlyph(tint, sw) },
                    onClick = onDismiss,
                    size = 40.dp
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = photo.title,
                    color = colors.ink,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Bottom glass chrome: previous / slideshow play-pause / next; single row, fades with the top.
        AnimatedVisibility(
            visible = chromeVisible,
            enter = fadeIn(FluidMotion.standard<Float>()),
            exit = fadeOut(FluidMotion.standard<Float>()),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            Row(
                modifier = Modifier
                    .navigationBarsPadding()
                    .padding(bottom = 12.dp)
                    .padding(horizontal = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RoundGlyphButton(
                    spec = spec,
                    backdrop = backdrop,
                    contentAverage = tone.average,
                    glyph = { tint, sw -> drawBackGlyph(tint, sw) },
                    onClick = goPrev,
                    size = 40.dp
                )
                // Slideshow toggle: play glyph when off, pause glyph when running (full ink while on).
                RoundGlyphButton(
                    spec = spec,
                    backdrop = backdrop,
                    contentAverage = tone.average,
                    glyph = { tint, sw -> if (slideshow) drawPauseGlyph(tint, sw) else drawPlayGlyph(tint, sw) },
                    onClick = { slideshow = !slideshow },
                    size = 42.dp,
                    active = slideshow
                )
                RoundGlyphButton(
                    spec = spec,
                    backdrop = backdrop,
                    contentAverage = tone.average,
                    glyph = { tint, sw -> drawForwardGlyph(tint, sw) },
                    onClick = goNext,
                    size = 40.dp
                )
            }
        }

        // Glass info sheet: grabber, title, real metadata tiles (album / date / size) and the
        // palette swatches Coil extracted. Pours up with sheetProgress and follows the finger.
        val sheetHeight = 224.dp
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .graphicsLayer {
                    val hidden = with(density) { sheetHeight.toPx() } * (1f - sheetProgress)
                    translationY = (hidden + if (dragY < 0f) dragY * 0.7f else 0f).coerceAtLeast(0f)
                }
        ) {
            LiquidSurface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(sheetHeight),
                radius = 30.dp,
                spec = spec,
                backdrop = backdrop,
                contentAverage = tone.average,
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp)
            ) {
                Column(Modifier.fillMaxSize()) {
                    // Grabber
                    Box(
                        Modifier
                            .align(Alignment.CenterHorizontally)
                            .width(38.dp)
                            .height(4.dp)
                            .squircle(2.dp)
                            .background(colors.ink.copy(alpha = 0.22f))
                    )
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = photo.title,
                        color = colors.ink,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(5.dp))
                    Text(
                        text = photo.album,
                        color = colors.inkSoft,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(14.dp))
                    // Metadata tiles: album / date / file size.
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MetaTile("Album", photo.album, Modifier.weight(1f))
                        MetaTile("Date", photo.date.toString(), Modifier.weight(0.9f))
                        MetaTile("Size", photo.sizeLabel, Modifier.weight(0.7f))
                    }
                    Spacer(Modifier.height(14.dp))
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
    }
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
