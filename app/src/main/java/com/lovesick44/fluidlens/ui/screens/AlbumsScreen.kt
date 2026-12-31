@file:OptIn(ExperimentalFoundationApi::class)

package com.lovesick44.fluidlens.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lovesick44.fluidlens.data.MockPhoto
import com.lovesick44.fluidlens.data.brush
import com.lovesick44.fluidlens.data.drawMockPhoto
import com.lovesick44.fluidlens.data.sceneBrush
import com.lovesick44.fluidlens.theme.GlassSpec
import com.lovesick44.fluidlens.theme.LocalFluidColors
import com.lovesick44.fluidlens.theme.averageColors
import com.lovesick44.fluidlens.ui.glass.LiquidSurface
import com.lovesick44.fluidlens.ui.glass.squircle
import com.lovesick44.fluidlens.ui.glass.sceneBackdrop
import kotlin.math.hypot

private data class AlbumCard(val name: String, val photos: List<MockPhoto>) {
    val cover: MockPhoto get() = photos.first()
    val average: Color get() = averageColors(photos.flatMap { it.palette })
}

/**
 * Albums: 2-column cards whose glass header overlaps the cover's lower third and refracts it.
 * Long-press selects cards into a set shown with glass beads; dragging a selected card pulls a
 * liquid bridge to its nearest selected neighbour, and releasing commits the selection.
 */
@Composable
fun AlbumsScreen(
    photos: List<MockPhoto>,
    spec: GlassSpec,
    modifier: Modifier = Modifier,
    onOpenAlbum: (String) -> Unit = {}
) {
    val colors = LocalFluidColors.current
    val albums = remember(photos) {
        photos.groupBy { it.album }.map { (name, list) -> AlbumCard(name, list) }
    }
    val selected = remember { mutableStateListOf<Int>() }
    val centers = remember { mutableStateMapOf<Int, Offset>() }
    var dragId by remember { mutableStateOf<Int?>(null) }
    var dragPos by remember { mutableStateOf(Offset.Zero) }
    val backdrop = remember(albums) { sceneBackdrop(sceneBrush(albums.map { it.cover })) }

    Box(modifier.fillMaxSize()) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 104.dp, bottom = 132.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(albums, key = { it.name }) { album ->
                val id = album.name.hashCode()
                val isSelected = selected.contains(id)
                val interaction = remember(album.name) { MutableInteractionSource() }
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(212.dp)
                        .onGloballyPositioned { coords ->
                            val pos = coords.positionInRoot()
                            centers[id] = Offset(
                                pos.x + coords.size.width / 2f,
                                pos.y + coords.size.height / 2f
                            )
                        }
                        .graphicsLayer {
                            if (dragId == id) {
                                val base = centers[id] ?: Offset.Zero
                                translationX = dragPos.x - base.x
                                translationY = dragPos.y - base.y
                                scaleX = 1.04f
                                scaleY = 1.04f
                            }
                        }
                        .pointerInput(album.name, selected.toList()) {
                            detectDragGestures(
                                onDragStart = {
                                    if (selected.contains(id)) {
                                        dragId = id
                                        dragPos = centers[id] ?: Offset.Zero
                                    }
                                },
                                onDrag = { change, amount ->
                                    if (dragId == id) {
                                        change.consume()
                                        dragPos += amount
                                    }
                                },
                                onDragEnd = {
                                    // Release commits: the selection set stays as is.
                                    dragId = null
                                },
                                onDragCancel = { dragId = null }
                            )
                        }
                        .combinedClickable(
                            interactionSource = interaction,
                            indication = null,
                            onClick = {
                                if (selected.isEmpty()) onOpenAlbum(album.name)
                                else if (isSelected) selected.remove(id) else selected.add(id)
                            },
                            onLongClick = {
                                if (isSelected) selected.remove(id) else selected.add(id)
                            }
                        )
                ) {
                    // Cover photo filling the card.
                    Box(
                        Modifier
                            .fillMaxSize()
                            .squircle(26.dp)
                    ) {
                        Canvas(Modifier.fillMaxSize()) { drawMockPhoto(album.cover) }
                    }
                    // Glass header overlapping the cover's lower third and refracting the cover.
                    LiquidSurface(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(start = 10.dp, end = 10.dp, bottom = 10.dp)
                            .fillMaxWidth()
                            .height(62.dp),
                        radius = 20.dp,
                        spec = spec,
                        backdrop = remember(album.name) { sceneBackdrop(album.cover.brush()) },
                        contentAverage = album.average,
                        castShadow = false,
                        contentPadding = PaddingValues(horizontal = 14.dp)
                    ) {
                        Box(Modifier.fillMaxSize()) {
                            Text(
                                text = album.name,
                                color = colors.ink,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                modifier = Modifier.align(Alignment.CenterStart)
                            )
                            Text(
                                text = album.photos.size.toString(),
                                color = colors.inkSoft,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.align(Alignment.BottomStart).padding(bottom = 8.dp)
                            )
                        }
                    }
                    // Selection bead: small glass drop with a check mark.
                    if (isSelected) {
                        LiquidSurface(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(10.dp)
                                .size(30.dp),
                            radius = 15.dp,
                            spec = spec,
                            backdrop = remember(album.name) { sceneBackdrop(album.cover.brush()) },
                            contentAverage = album.average,
                            castShadow = false
                        ) {
                            Canvas(Modifier.fillMaxSize()) {
                                val w = size.width
                                val h = size.height
                                val path = Path().apply {
                                    moveTo(w * 0.28f, h * 0.52f)
                                    lineTo(w * 0.44f, h * 0.68f)
                                    lineTo(w * 0.74f, h * 0.34f)
                                }
                                drawPath(
                                    path,
                                    colors.ink,
                                    style = Stroke(width = 2.2.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Top title (glass header bar, same family as Timeline's month header).
        LiquidSurface(
            modifier = Modifier
                .align(Alignment.TopStart)
                .statusBarsPadding()
                .padding(start = 16.dp, top = 10.dp)
                .height(46.dp),
            radius = 23.dp,
            spec = spec,
            backdrop = backdrop,
            contentAverage = remember(albums) { averageColors(albums.map { it.cover.average }) },
            contentPadding = PaddingValues(horizontal = 20.dp)
        ) {
            Box(Modifier.fillMaxHeight()) {
                Text(
                    text = if (selected.isEmpty()) "Albums" else selected.size.toString() + " selected",
                    color = colors.ink,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.align(Alignment.CenterStart)
                )
            }
        }

        // Liquid bridge between the dragged thumbnail and its nearest selected neighbour.
        Canvas(Modifier.fillMaxSize()) {
            val active = dragId
            if (active != null) {
                val from = dragPos
                var nearest: Offset? = null
                var best = Float.MAX_VALUE
                selected.forEach { otherId ->
                    if (otherId != active) {
                        val c = centers[otherId] ?: return@forEach
                        val d = hypot(c.x - from.x, c.y - from.y)
                        if (d < best) {
                            best = d
                            nearest = c
                        }
                    }
                }
                val to = nearest
                if (to != null && best > 1f) {
                    val neck = (best * 0.22f).coerceIn(6.dp.toPx(), 26.dp.toPx())
                    val dx = (to.x - from.x) / best
                    val dy = (to.y - from.y) / best
                    val px = -dy * neck
                    val py = dx * neck
                    val mx = (from.x + to.x) / 2f
                    val my = (from.y + to.y) / 2f
                    val path = Path().apply {
                        moveTo(from.x + px, from.y + py)
                        quadraticBezierTo(mx + px * 0.35f, my + py * 0.35f, to.x + px, to.y + py)
                        lineTo(to.x - px, to.y - py)
                        quadraticBezierTo(mx - px * 0.35f, my - py * 0.35f, from.x - px, from.y - py)
                        close()
                    }
                    val avg = albums.firstOrNull { it.name.hashCode() == active }?.average ?: colors.rimBase
                    drawPath(
                        path,
                        Brush.linearGradient(
                            listOf(
                                avg.copy(alpha = 0.55f),
                                Color.White.copy(alpha = 0.5f),
                                avg.copy(alpha = 0.55f)
                            ),
                            start = from,
                            end = to
                        )
                    )
                    drawPath(
                        path,
                        Brush.linearGradient(
                            listOf(Color.White.copy(alpha = 0.7f), avg.copy(alpha = 0.8f)),
                            start = Offset(from.x + px, from.y + py),
                            end = Offset(from.x - px, from.y - py)
                        ),
                        style = Stroke(width = 1.2.dp.toPx())
                    )
                }
            }
        }
    }
}
