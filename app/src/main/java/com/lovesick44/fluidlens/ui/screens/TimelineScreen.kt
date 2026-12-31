@file:OptIn(ExperimentalFoundationApi::class)

package com.lovesick44.fluidlens.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lovesick44.fluidlens.data.MockPhoto
import com.lovesick44.fluidlens.data.drawMockPhoto
import com.lovesick44.fluidlens.data.sceneBrush
import com.lovesick44.fluidlens.theme.FluidMotion
import com.lovesick44.fluidlens.theme.GlassSpec
import com.lovesick44.fluidlens.theme.LocalFluidColors
import com.lovesick44.fluidlens.ui.glass.LiquidSurface
import com.lovesick44.fluidlens.ui.glass.SquircleShape
import com.lovesick44.fluidlens.ui.glass.sceneBackdrop
import com.lovesick44.fluidlens.ui.glass.squircle
import kotlinx.coroutines.launch
import kotlin.math.abs

private data class TimelineRow(val month: String? = null, val photo: MockPhoto? = null, val photoIndex: Int = -1)

/**
 * Timeline: edge-to-edge 3-column grid with 2dp gutters, a sticky glass month header whose
 * refraction strength grows with scroll, and a glass rod scrubber on the right edge that magnifies
 * the row under the finger with a scale that grows with drag velocity.
 */
@Composable
fun TimelineScreen(
    photos: List<MockPhoto>,
    spec: GlassSpec,
    onOpen: (MockPhoto, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalFluidColors.current
    val rows = remember(photos) {
        val out = mutableListOf<TimelineRow>()
        var lastMonth = ""
        photos.forEachIndexed { index, p ->
            if (p.monthKey != lastMonth) {
                out += TimelineRow(month = p.monthLabel)
                lastMonth = p.monthKey
            }
            out += TimelineRow(photo = p, photoIndex = index)
        }
        out
    }
    val gridState = rememberLazyGridState()
    val scope = rememberCoroutineScope()
    val backdrop = remember(photos) { sceneBackdrop(sceneBrush(photos.take(9))) }

    // Current month label = the month header most recently passed.
    val visibleMonth: String = remember(gridState.firstVisibleItemIndex) {
        var label = photos.firstOrNull()?.monthLabel ?: ""
        for (i in 0..gridState.firstVisibleItemIndex.coerceAtMost(rows.lastIndex)) {
            rows[i].month?.let { label = it }
        }
        label
    }
    // Refraction strength grows with scroll (both index and inner offset contribute).
    val scrollAmount = gridState.firstVisibleItemIndex * 40f + gridState.firstVisibleItemScrollOffset
    val boostDp = (scrollAmount / 60f).coerceIn(0f, 14f).dp

    var scrubIndex by remember { mutableIntStateOf(-1) }
    var scrubProgress by remember { mutableFloatStateOf(0f) }
    var scrubScale by remember { mutableFloatStateOf(1f) }
    var lastDragY by remember { mutableFloatStateOf(0f) }
    var lastDragTime by remember { mutableFloatStateOf(0f) }

    BoxWithConstraints(modifier.fillMaxSize()) {
        val areaHeight = maxHeight
        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            state = gridState,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
            contentPadding = PaddingValues(top = 96.dp, bottom = 132.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            itemsIndexed(rows, span = { _, row -> if (row.month != null) GridItemSpan(3) else GridItemSpan(1) }) { _, row ->
                if (row.month != null) {
                    // Month band: content tint from the photos around it; the floating header above
                    // is the sticky glass piece.
                    Box(Modifier.fillMaxWidth().height(34.dp))
                } else {
                    val photo = row.photo ?: return@itemsIndexed
                    val interaction = remember(photo.id) { MutableInteractionSource() }
                    Box(
                        Modifier
                            .height(124.dp)
                            .fillMaxWidth()
                            .squircle(14.dp)
                            .combinedClickable(
                                interactionSource = interaction,
                                indication = null,
                                onClick = { onOpen(photo, row.photoIndex) }
                            )
                    ) {
                        Canvas(Modifier.fillMaxSize()) { drawMockPhoto(photo) }
                    }
                }
            }
        }

        // Sticky glass month header. Refraction grows as the grid scrolls.
        LiquidSurface(
            modifier = Modifier
                .align(Alignment.TopStart)
                .statusBarsPadding()
                .padding(start = 16.dp, top = 10.dp)
                .height(46.dp),
            radius = 23.dp,
            spec = spec,
            backdrop = backdrop,
            contentAverage = remember(visibleMonth) {
                val monthPhotos = photos.filter { it.monthLabel == visibleMonth }.flatMap { it.palette }
                com.lovesick44.fluidlens.theme.averageColors(monthPhotos)
            },
            refractionBoost = boostDp,
            castShadow = true,
            contentPadding = PaddingValues(horizontal = 20.dp)
        ) {
            Column(Modifier.fillMaxHeight(), verticalArrangement = Arrangement.Center) {
                Text(
                    text = visibleMonth,
                    color = colors.ink,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
            }
        }

        // Right-edge glass rod scrubber.
        val scrubColor = if (scrubIndex in photos.indices) photos[scrubIndex].average else colors.rimBase
        Box(
            Modifier
                .align(Alignment.CenterEnd)
                .padding(top = 96.dp, bottom = 132.dp, end = 6.dp)
                .width(30.dp)
                .fillMaxSize()
                .pointerInput(photos) {
                    detectDragGestures(
                        onDragStart = { start ->
                            val usable = size.height - 40
                            val frac = ((start.y - 20f) / usable).coerceIn(0f, 1f)
                            scrubProgress = frac
                            scrubIndex = (frac * (photos.size - 1)).toInt().coerceIn(0, photos.lastIndex)
                            scrubScale = 1f
                            lastDragY = start.y
                            lastDragTime = 0f
                        },
                        onDrag = { change, _ ->
                            change.consume()
                            val usable = size.height - 40
                            val frac = ((change.position.y - 20f) / usable).coerceIn(0f, 1f)
                            scrubProgress = frac
                            scrubIndex = (frac * (photos.size - 1)).toInt().coerceIn(0, photos.lastIndex)
                            val dy = abs(change.position.y - lastDragY)
                            // Velocity-ish magnitude from per-event travel: magnify with speed.
                            scrubScale = (1f + (dy / 60f).coerceIn(0f, 0.22f))
                            lastDragY = change.position.y
                            lastDragTime += 1f
                        },
                        onDragEnd = {
                            // Commit: jump the grid to the scrubbed photo's month header.
                            if (scrubIndex in photos.indices) {
                                val headerRow = rows.indexOfFirst { it.month == photos[scrubIndex].monthLabel }
                                if (headerRow >= 0) {
                                    scope.launch { gridState.scrollToItem(headerRow) }
                                }
                            }
                            scrubIndex = -1
                            scrubScale = 1f
                        }
                    )
                }
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val rodW = 10.dp.toPx()
                val x = size.width - rodW - 2.dp.toPx()
                val rodH = size.height * 0.5f
                val top = (size.height - rodH) / 2f
                // Rod glass body
                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        listOf(
                            Color.White.copy(alpha = 0.34f),
                            scrubColor.copy(alpha = 0.30f),
                            Color.White.copy(alpha = 0.16f)
                        )
                    ),
                    topLeft = Offset(x, top),
                    size = Size(rodW, rodH),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(rodW / 2f, rodW / 2f)
                )
                // Prismatic rim
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        listOf(
                            scrubColor.copy(alpha = 0.85f),
                            Color.White.copy(alpha = 0.5f),
                            scrubColor.copy(alpha = 0.85f)
                        )
                    ),
                    topLeft = Offset(x, top),
                    size = Size(rodW, rodH),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(rodW / 2f, rodW / 2f),
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.5.dp.toPx())
                )
                // Thumb
                val thumbY = top + 8.dp.toPx() + scrubProgress * (rodH - 16.dp.toPx())
                val thumbR = 7.dp.toPx() * scrubScale
                drawCircle(color = Color.White.copy(alpha = 0.9f), radius = thumbR, center = Offset(x + rodW / 2f, thumbY))
                drawCircle(color = scrubColor.copy(alpha = 0.9f), radius = thumbR * 0.58f, center = Offset(x + rodW / 2f, thumbY))
            }
        }

        // Magnifier bubble: shows the photo under the finger, scaled by drag velocity.
        if (scrubIndex in photos.indices) {
            val photo = photos[scrubIndex]
            val bubbleSize = 96.dp
            val usable = (areaHeight - 96.dp - 132.dp).coerceAtLeast(0.dp)
            val maxY = maxOf(96.dp, areaHeight - 132.dp - bubbleSize)
            val y = (96.dp + usable * scrubProgress - bubbleSize / 2f).coerceIn(96.dp, maxY)
            LiquidSurface(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(end = 44.dp)
                    .graphicsLayer {
                        translationY = with(density) { y.toPx() }
                        scaleX = scrubScale
                        scaleY = scrubScale
                    }
                    .size(bubbleSize),
                radius = 26.dp,
                spec = spec,
                backdrop = backdrop,
                contentAverage = photo.average,
                castShadow = false
            ) {
                Box(Modifier.padding(7.dp).fillMaxSize().squircle(19.dp)) {
                    Canvas(Modifier.fillMaxSize()) { drawMockPhoto(photo) }
                }
            }
        }
    }
}
