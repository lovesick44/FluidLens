@file:OptIn(ExperimentalFoundationApi::class)

package com.lovesick44.fluidlens.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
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
import com.lovesick44.fluidlens.ui.glass.drawPauseGlyph
import com.lovesick44.fluidlens.ui.glass.drawPlayGlyph
import com.lovesick44.fluidlens.ui.glass.sceneBackdrop
import com.lovesick44.fluidlens.ui.glass.squircle
import kotlinx.coroutines.delay

/**
 * Photo Detail for a real gallery photo. The image pours up out of its thumbnail (enter spring
 * on scale + corner radius; dismissing reverses), chrome is an auto-hiding glass pill, and swiping
 * up pours a glass info sheet up from the bottom. Swiping down (or the back chip) dismisses.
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
    // Enter "pour" progress: 0 = thumbnail-sized, 1 = full. Shared-element stand-in using the
    // pour spring on scale and corner radius (reverses when the screen leaves).
    val pour = remember(photo.id) { Animatable(0f) }
    LaunchedEffect(photo.id) {
        pour.animateTo(1f, FluidMotion.pour())
    }
    val p = pour.value
    val imageRadius = 30.dp + (6.dp * p)
    val imageScale = 0.74f + 0.26f * p
    val imageOffsetY = 90.dp * (1f - p)

    var chromeVisible by remember(photo.id) { mutableStateOf(true) }
    // Slideshow persists across photos (keyed to the overlay, not the photo id).
    var slideshow by remember { mutableStateOf(false) }
    // Chrome auto-hides after a moment, except while a slideshow is playing: controls stay up.
    LaunchedEffect(photo.id, slideshow) {
        chromeVisible = true
        if (!slideshow) {
            delay(2800)
            chromeVisible = false
        }
    }
    // Slideshow: advance to the next photo every 3 seconds; the overlay wraps around.
    LaunchedEffect(slideshow, photo.id) {
        if (slideshow) {
            delay(3000)
            onNext()
        }
    }

    var sheetOpen by remember(photo.id) { mutableStateOf(false) }
    var dragY by remember(photo.id) { mutableFloatStateOf(0f) }
    val sheetProgress by animateFloatAsState(
        targetValue = if (sheetOpen) 1f else 0f,
        animationSpec = FluidMotion.pour(),
        label = "sheetPour"
    )
    val backdrop = remember(tone) { sceneBackdrop(tone.brush()) }
    val tapInteraction = remember(photo.id) { MutableInteractionSource() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(colors.backdrop, colors.backdropDeep)
                )
            )
    ) {
        // Full-bleed real photo with pour-in scale/radius.
        Box(
            Modifier
                .fillMaxSize()
                .pointerInput(photo.id) {
                    detectVerticalDragGestures(
                        onDragStart = { dragY = 0f },
                        onDragEnd = {
                            if (dragY < -110f) sheetOpen = true
                            else if (dragY > 110f) {
                                if (sheetOpen) sheetOpen = false else onDismiss()
                            }
                            dragY = 0f
                        },
                        onDragCancel = { dragY = 0f },
                        onVerticalDrag = { change, amount ->
                            change.consume()
                            dragY = (dragY + amount).coerceIn(-420f, 260f)
                        }
                    )
                }
                .graphicsLayer {
                    scaleX = imageScale
                    scaleY = imageScale
                    translationY = with(density) { imageOffsetY.toPx() } + dragY * 0.25f
                }
                .padding(12.dp)
                .squircle(imageRadius)
                .combinedClickable(
                    interactionSource = tapInteraction,
                    indication = null,
                    onClick = {
                        chromeVisible = !chromeVisible
                    }
                )
        ) {
            GalleryImage(
                model = photo.uri,
                contentDescription = photo.title,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Fit,
                placeholder = tone.average
            )
        }

        // Top glass pill chrome: back chip + title; auto-hides.
        AnimatedVisibility(
            visible = chromeVisible,
            enter = fadeIn(FluidMotion.standard<Float>()) +
                slideInVertically(animationSpec = FluidMotion.pour<androidx.compose.ui.unit.IntOffset>()) { -it },
            exit = fadeOut(FluidMotion.standard<Float>()) +
                slideOutVertically(animationSpec = FluidMotion.standard<androidx.compose.ui.unit.IntOffset>()) { -it },
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            Row(
                modifier = Modifier
                    .statusBarsPadding()
                    .padding(top = 10.dp, start = 14.dp, end = 14.dp)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                LiquidSurface(
                    modifier = Modifier.height(44.dp),
                    radius = 22.dp,
                    spec = spec,
                    backdrop = backdrop,
                    contentAverage = tone.average,
                    castShadow = false,
                    onClick = onDismiss,
                    contentPadding = PaddingValues(horizontal = 16.dp)
                ) {
                    Row(Modifier.fillMaxHeight(), verticalAlignment = Alignment.CenterVertically) {
                        Text("\u2039", color = colors.ink, fontSize = 22.sp, fontWeight = FontWeight.Medium)
                        Spacer(Modifier.width(6.dp))
                        Text("Library", color = colors.ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                LiquidSurface(
                    modifier = Modifier.height(44.dp),
                    radius = 22.dp,
                    spec = spec,
                    backdrop = backdrop,
                    contentAverage = tone.average,
                    castShadow = false,
                    contentPadding = PaddingValues(horizontal = 16.dp)
                ) {
                    Row(Modifier.fillMaxHeight(), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = photo.title,
                            color = colors.ink,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // Bottom glass chrome: previous / slideshow play-pause / next; auto-hides with the top.
        AnimatedVisibility(
            visible = chromeVisible,
            enter = fadeIn(FluidMotion.standard<Float>()) +
                slideInVertically(animationSpec = FluidMotion.pour<androidx.compose.ui.unit.IntOffset>()) { it },
            exit = fadeOut(FluidMotion.standard<Float>()) +
                slideOutVertically(animationSpec = FluidMotion.standard<androidx.compose.ui.unit.IntOffset>()) { it },
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            Row(
                modifier = Modifier
                    .navigationBarsPadding()
                    .padding(bottom = 18.dp)
                    .padding(horizontal = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LiquidSurface(
                    modifier = Modifier.size(52.dp),
                    radius = 26.dp,
                    spec = spec,
                    backdrop = backdrop,
                    contentAverage = tone.average,
                    castShadow = false,
                    onClick = onPrev
                ) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("‹", color = colors.ink, fontSize = 24.sp, fontWeight = FontWeight.Medium)
                    }
                }
                LiquidSurface(
                    modifier = Modifier.height(56.dp),
                    radius = 28.dp,
                    spec = spec,
                    backdrop = backdrop,
                    contentAverage = tone.average,
                    castShadow = false,
                    onClick = { slideshow = !slideshow },
                    contentPadding = PaddingValues(horizontal = 18.dp)
                ) {
                    Row(Modifier.fillMaxHeight(), verticalAlignment = Alignment.CenterVertically) {
                        Canvas(Modifier.size(16.dp)) {
                            if (slideshow) drawPauseGlyph(colors.ink, 1.8.dp.toPx()) else drawPlayGlyph(colors.ink, 1.8.dp.toPx())
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (slideshow) "Slideshow on" else "Slideshow",
                            color = colors.ink,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
                LiquidSurface(
                    modifier = Modifier.size(52.dp),
                    radius = 26.dp,
                    spec = spec,
                    backdrop = backdrop,
                    contentAverage = tone.average,
                    castShadow = false,
                    onClick = onNext
                ) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("›", color = colors.ink, fontSize = 24.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }

        // Pour-up glass info sheet. Tracks sheetProgress; while dragging it follows the finger.
        val sheetHeight = 316.dp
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
                radius = 34.dp,
                spec = spec,
                backdrop = backdrop,
                contentAverage = tone.average,
                contentPadding = PaddingValues(horizontal = 22.dp, vertical = 20.dp)
            ) {
                Column(Modifier.fillMaxSize()) {
                    // Grabber
                    Box(
                        Modifier
                            .align(Alignment.CenterHorizontally)
                            .width(42.dp)
                            .height(5.dp)
                            .squircle(3.dp)
                            .background(colors.ink.copy(alpha = 0.22f))
                    )
                    Spacer(Modifier.height(18.dp))
                    Text(photo.title, color = colors.ink, fontSize = 22.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = photo.album + "  \u00B7  " + photo.date.toString() + "  \u00B7  " + photo.sizeLabel,
                        color = colors.inkSoft,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1
                    )
                    Spacer(Modifier.height(18.dp))
                    // Palette strip: the dominant colours Coil's palette found in this photo.
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        tone.swatches.forEach { col ->
                            Box(
                                Modifier
                                    .width(34.dp)
                                    .height(34.dp)
                                    .squircle(11.dp)
                                    .background(col)
                            )
                        }
                    }
                    Spacer(Modifier.height(18.dp))
                    Text(
                        text = "From your device gallery. The glass chrome above refracts this photo's own palette; the sheet pours up with the pour spring (0.72 / 260).",
                        color = colors.inkSoft,
                        fontSize = 12.sp,
                        lineHeight = 17.sp
                    )
                }
            }
        }
    }
}
