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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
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
import com.lovesick44.fluidlens.data.FolderOption
import com.lovesick44.fluidlens.data.GalleryPhoto
import com.lovesick44.fluidlens.data.ToneStore
import com.lovesick44.fluidlens.data.brush
import com.lovesick44.fluidlens.data.parentFolderOf
import com.lovesick44.fluidlens.data.sceneBrush
import com.lovesick44.fluidlens.theme.GlassSpec
import com.lovesick44.fluidlens.theme.LocalFluidColors
import com.lovesick44.fluidlens.theme.averageColors
import com.lovesick44.fluidlens.ui.glass.GalleryImage
import com.lovesick44.fluidlens.ui.glass.LiquidSurface
import com.lovesick44.fluidlens.ui.glass.drawCopyGlyph
import com.lovesick44.fluidlens.ui.glass.drawMergeGlyph
import com.lovesick44.fluidlens.ui.glass.drawMoveGlyph
import com.lovesick44.fluidlens.ui.glass.drawSelectAllGlyph
import com.lovesick44.fluidlens.ui.glass.ScreenTopBar
import com.lovesick44.fluidlens.ui.glass.bottomContentInset
import com.lovesick44.fluidlens.ui.glass.sceneBackdrop
import com.lovesick44.fluidlens.ui.glass.squircle
import com.lovesick44.fluidlens.ui.glass.topContentInset
import kotlin.math.hypot

private data class AlbumCard(val name: String, val photos: List<GalleryPhoto>) {
    val cover: GalleryPhoto get() = photos.first()
    /** Real folder on disk for this album (parent of its cover photo's file path). */
    val folder: String get() = parentFolderOf(photos.first().path)
}

/**
 * Albums: 2-column cards built from the device's real gallery buckets, with a glass header
 * overlapping the cover's lower third and refracting it. Long-press selects cards; dragging a
 * selected card pulls a liquid bridge to its nearest selected neighbour, and releasing commits.
 */
@Composable
fun AlbumsScreen(
    photos: List<GalleryPhoto>,
    tones: ToneStore,
    spec: GlassSpec,
    modifier: Modifier = Modifier,
    onOpenAlbum: (String) -> Unit = {},
    onSearch: () -> Unit = {},
    onSettings: () -> Unit = {},
    folders: List<FolderOption> = emptyList(),
    allFilesGranted: Boolean = false,
    onRequestAllFiles: () -> Unit = {},
    onTransferFolders: (List<String>, String, TransferMode) -> Unit = { _, _, _ -> },
    onMerge: (List<String>, String) -> Unit = { _, _ -> }
) {
    val colors = LocalFluidColors.current
    val topInset = topContentInset()
    val bottomInset = bottomContentInset()
    val albums = remember(photos) {
        photos.groupBy { it.album }.map { (name, list) -> AlbumCard(name, list) }
    }
    val selected = remember { mutableStateListOf<Int>() }
    val centers = remember { mutableStateMapOf<Int, Offset>() }
    var dragId by remember { mutableStateOf<Int?>(null) }
    var dragPos by remember { mutableStateOf(Offset.Zero) }
    val backdropColors = albums.map { tones[it.cover.key].average }
    val backdrop = remember(backdropColors) { sceneBackdrop(sceneBrush(backdropColors)) }
    val libraryAvg = averageColors(albums.map { tones[it.cover.key].average })
    val selecting = selected.isNotEmpty()
    // Real folder paths of the selected albums (sources for Move / Copy, inputs for Merge).
    val selectedFolders = albums.filter { selected.contains(it.name.hashCode()) }.map { it.folder }.filter { it.isNotEmpty() }
    var sheetMode by remember { mutableStateOf<TransferMode?>(null) }
    var mergePrompt by remember { mutableStateOf(false) }

    Box(modifier.fillMaxSize()) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(
                start = 14.dp,
                end = 14.dp,
                top = topInset,
                bottom = bottomInset
            ),
            modifier = Modifier.fillMaxSize()
        ) {
            if (albums.isEmpty()) {
                item(key = "empty", span = { GridItemSpan(2) }) {
                    EmptyNote(
                        title = "No albums yet",
                        body = "Albums mirror the folders on this device. Once there are photos in the gallery, each folder shows up here as a glass-framed card.",
                        spec = spec,
                        backdrop = backdrop,
                        contentAverage = colors.rimBase
                    )
                }
            }
            items(albums, key = { it.name }) { album ->
                val id = album.name.hashCode()
                val isSelected = selected.contains(id)
                val interaction = remember(album.name) { MutableInteractionSource() }
                val coverTone = tones[album.cover.key]
                val albumAvg = averageColors(album.photos.map { tones[it.key].average })
                val headerBackdrop = remember(coverTone) { sceneBackdrop(coverTone.brush()) }
                // Only selected cards may be dragged (to merge with a neighbour); otherwise the
                // grid keeps the vertical drag so the album list actually scrolls.
                val dragModifier = if (isSelected) {
                    Modifier.pointerInput(album.name, selected.toList()) {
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
                            onDragEnd = { dragId = null },
                            onDragCancel = { dragId = null }
                        )
                    }
                } else Modifier
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(208.dp)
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
                        .then(dragModifier)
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
                            .squircle(32.dp)
                    ) {
                        GalleryImage(
                            model = album.cover.uri,
                            contentDescription = album.name,
                            modifier = Modifier.fillMaxSize(),
                            placeholder = coverTone.average
                        )
                    }
                    // Glass header overlapping the cover's lower third and refracting the cover.
                    LiquidSurface(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(start = 10.dp, end = 10.dp, bottom = 10.dp)
                            .fillMaxWidth()
                            .height(62.dp),
                        radius = 24.dp,
                        spec = spec,
                        backdrop = headerBackdrop,
                        contentAverage = albumAvg,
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
                            backdrop = headerBackdrop,
                            contentAverage = albumAvg,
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

        // Top bar: title pill + search / gear icon pills. While selecting, swaps to the
        // cancel-count pill plus floating round glyph buttons (all / merge / move / copy).
        if (selecting) {
            val ids = albums.map { it.name.hashCode() }
            val allSelected = ids.isNotEmpty() && ids.all { selected.contains(it) }
            val actions = ArrayList<SelectionAction>()
            actions += SelectionAction({ tint, sw -> drawSelectAllGlyph(tint, sw) }, active = allSelected) {
                if (allSelected) {
                    selected.clear()
                } else {
                    ids.forEach { if (!selected.contains(it)) selected.add(it) }
                }
            }
            if (selected.size >= 2) {
                actions += SelectionAction({ tint, sw -> drawMergeGlyph(tint, sw) }) { mergePrompt = true }
            }
            actions += SelectionAction({ tint, sw -> drawMoveGlyph(tint, sw) }) {
                if (selected.isNotEmpty()) sheetMode = TransferMode.MOVE
            }
            actions += SelectionAction({ tint, sw -> drawCopyGlyph(tint, sw) }) {
                if (selected.isNotEmpty()) sheetMode = TransferMode.COPY
            }
            SelectionTopBar(
                count = selected.size,
                actions = actions,
                spec = spec,
                backdrop = backdrop,
                contentAverage = libraryAvg,
                modifier = Modifier.align(Alignment.TopCenter),
                onCancel = {
                    selected.clear()
                    dragId = null
                }
            )
        } else {
            ScreenTopBar(
                title = "Albums",
                subtitle = albums.size.toString() + " albums",
                spec = spec,
                backdrop = backdrop,
                contentAverage = libraryAvg,
                modifier = Modifier.align(Alignment.TopCenter),
                onSearch = onSearch,
                onSettings = onSettings
            )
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
                    val avg = albums.firstOrNull { it.name.hashCode() == active }?.let { card ->
                        averageColors(card.photos.map { tones[it.key].average })
                    } ?: colors.rimBase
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

        // Destination picker for moving / copying the selected folders into another folder.
        val mode = sheetMode
        if (mode != null) {
            val sources = selectedFolders
            DestinationSheet(
                mode = mode,
                count = sources.size,
                folders = folders,
                excludedPaths = sources.toSet(),
                allFilesGranted = allFilesGranted,
                onRequestAllFiles = onRequestAllFiles,
                spec = spec,
                backdrop = backdrop,
                contentAverage = libraryAvg,
                onPick = { path ->
                    sheetMode = null
                    selected.clear()
                    onTransferFolders(sources, path, mode)
                },
                onDismiss = { sheetMode = null }
            )
        }

        // Merge prompt: name the destination folder, then move every file into it on disk.
        if (mergePrompt) {
            val chosen = albums.filter { selected.contains(it.name.hashCode()) }
            val defaultName = if (chosen.size >= 2) chosen.take(2).joinToString(" + ") { it.name } else "Merged"
            TextPromptSheet(
                glyph = { tint, sw -> drawMergeGlyph(tint, sw) },
                title = "Merge " + chosen.size,
                initial = defaultName,
                spec = spec,
                backdrop = backdrop,
                contentAverage = libraryAvg,
                onConfirm = { entered ->
                    val name = entered.trim().ifEmpty { defaultName }
                    val paths = chosen.map { it.folder }.filter { it.isNotEmpty() }
                    mergePrompt = false
                    selected.clear()
                    if (paths.isNotEmpty()) onMerge(paths, name)
                },
                onDismiss = { mergePrompt = false }
            )
        }
    }
}
