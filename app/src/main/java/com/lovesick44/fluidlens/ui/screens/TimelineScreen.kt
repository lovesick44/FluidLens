@file:OptIn(ExperimentalFoundationApi::class)

package com.lovesick44.fluidlens.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.itemsIndexed as columnItemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lovesick44.fluidlens.data.FolderOption
import com.lovesick44.fluidlens.data.GalleryFile
import com.lovesick44.fluidlens.data.GalleryPhoto
import com.lovesick44.fluidlens.data.MediaSort
import com.lovesick44.fluidlens.data.ToneStore
import com.lovesick44.fluidlens.data.brush
import com.lovesick44.fluidlens.data.sceneBrush
import com.lovesick44.fluidlens.data.toFile
import com.lovesick44.fluidlens.theme.FluidMotion
import com.lovesick44.fluidlens.theme.GlassSpec
import com.lovesick44.fluidlens.theme.LocalFluidColors
import com.lovesick44.fluidlens.theme.averageColors
import com.lovesick44.fluidlens.ui.glass.GalleryImage
import com.lovesick44.fluidlens.ui.glass.LiquidSurface
import com.lovesick44.fluidlens.ui.glass.drawCopyGlyph
import com.lovesick44.fluidlens.ui.glass.drawMoveGlyph
import com.lovesick44.fluidlens.ui.glass.drawSelectAllGlyph
import com.lovesick44.fluidlens.ui.glass.drawTrashGlyph
import com.lovesick44.fluidlens.ui.glass.ScreenTopBar
import com.lovesick44.fluidlens.ui.glass.bottomContentInset
import com.lovesick44.fluidlens.ui.glass.sceneBackdrop
import com.lovesick44.fluidlens.ui.glass.squircle
import com.lovesick44.fluidlens.ui.glass.topContentInset
import kotlinx.coroutines.launch
import kotlin.math.abs

private data class TimelineRow(val month: String? = null, val photo: GalleryPhoto? = null, val photoIndex: Int = -1)

/**
 * Pics (the timeline): 3-column pill-tile grid of real gallery photos with 6dp gutters, a top bar
 * whose title pill follows the visible month and carries filter / search / gear icon pills, a
 * filter chip sheet, and a glass rod scrubber on the right edge that magnifies the photo under
 * the finger.
 */
@Composable
fun TimelineScreen(
    photos: List<GalleryPhoto>,
    tones: ToneStore,
    spec: GlassSpec,
    onOpen: (GalleryPhoto, Int) -> Unit,
    modifier: Modifier = Modifier,
    onSearch: () -> Unit = {},
    onSettings: () -> Unit = {},
    folders: List<FolderOption> = emptyList(),
    allFilesGranted: Boolean = false,
    onRequestAllFiles: () -> Unit = {},
    onTransfer: (List<GalleryFile>, String, TransferMode) -> Unit = { _, _, _ -> },
    onTrash: (List<GalleryFile>) -> Unit = {}
) {
    val colors = LocalFluidColors.current
    // Layout: grid or list, and the grid column count (2..5) chosen in the layout sheet.
    var listMode by rememberSaveable { mutableStateOf(false) }
    var gridCols by rememberSaveable { mutableIntStateOf(3) }
    var layoutOpen by remember { mutableStateOf(false) }
    var filterAlbum by remember { mutableStateOf<String?>(null) }
    var filterOpen by remember { mutableStateOf(false) }
    var sortOrder by remember { mutableStateOf(MediaSort.NEWEST) }
    var sortOpen by remember { mutableStateOf(false) }
    // Selection: long-press selects, tap toggles while anything is selected, tap opens otherwise.
    val selected = remember { mutableStateListOf<Long>() }
    var sheetMode by remember { mutableStateOf<TransferMode?>(null) }
    val selecting = selected.isNotEmpty()
    val selectedFiles = remember(selected.toList(), photos) {
        photos.filter { selected.contains(it.id) }.map { it.toFile() }
    }
    val albums = remember(photos) { photos.map { it.album }.distinct() }
    val filtered = remember(photos, filterAlbum, sortOrder) {
        val base = if (filterAlbum == null) photos else photos.filter { it.album == filterAlbum }
        when (sortOrder) {
            MediaSort.NEWEST -> base.sortedByDescending { it.date }
            MediaSort.OLDEST -> base.sortedBy { it.date }
            MediaSort.NAME -> base.sortedBy { it.title.lowercase() }
        }
    }
    val rows = remember(filtered) {
        val out = mutableListOf<TimelineRow>()
        var lastMonth = ""
        filtered.forEachIndexed { index, p ->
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
    val backdropColors = photos.take(9).map { tones[it.key].average }
    val backdrop = remember(backdropColors) { sceneBackdrop(sceneBrush(backdropColors)) }
    val topInset = topContentInset()
    val bottomInset = bottomContentInset()

    // Current month label = the month header most recently passed.
    val visibleMonth: String = remember(gridState.firstVisibleItemIndex, filtered) {
        var label = filtered.firstOrNull()?.monthLabel ?: ""
        for (i in 0..gridState.firstVisibleItemIndex.coerceAtMost(rows.lastIndex)) {
            if (i >= 0) rows[i].month?.let { label = it }
        }
        label
    }
    // Refraction strength grows with scroll (both index and inner offset contribute).
    val scrollAmount = gridState.firstVisibleItemIndex * 40f + gridState.firstVisibleItemScrollOffset
    val boostDp = (scrollAmount / 60f).coerceIn(0f, 12f).dp
    val barAvg = averageColors(filtered.filter { it.monthLabel == visibleMonth }.map { tones[it.key].average })

    var scrubIndex by remember { mutableIntStateOf(-1) }
    var scrubProgress by remember { mutableFloatStateOf(0f) }
    var scrubScale by remember { mutableFloatStateOf(1f) }
    var lastDragY by remember { mutableFloatStateOf(0f) }
    // The edge scrubber stays hidden until a scrub is in progress, then fades out again.
    val scrubVisible by animateFloatAsState(
        targetValue = if (scrubIndex in filtered.indices && !selecting) 1f else 0f,
        animationSpec = FluidMotion.standard(),
        label = "scrubRod"
    )

    BoxWithConstraints(modifier.fillMaxSize()) {
        val areaHeight = maxHeight
        if (listMode) {
            LazyColumn(
                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = topInset, bottom = bottomInset),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                if (filtered.isEmpty()) {
                    item(key = "empty") {
                        EmptyNote(
                            title = if (photos.isEmpty()) "No photos yet" else "Nothing in this album",
                            body = if (photos.isEmpty()) {
                                "Photos on this device will appear here, tinted glass and all, as soon as the gallery has some."
                            } else {
                                "This album is empty right now. Pick another filter to see the rest of the gallery."
                            },
                            spec = spec,
                            backdrop = backdrop,
                            contentAverage = colors.rimBase,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                }
                columnItemsIndexed(filtered, key = { _, photo -> photo.id }) { _, photo ->
                    val tone = tones[photo.key]
                    val isSelected = selected.contains(photo.id)
                    val toggle = {
                        if (isSelected) selected.remove(photo.id)
                        else if (!selected.contains(photo.id)) selected.add(photo.id)
                    }
                    MediaListRow(
                        model = photo.uri,
                        isVideo = false,
                        title = photo.title,
                        meta = photo.album + "  \u00B7  " + photo.date.toString() + "  \u00B7  " + photo.sizeLabel,
                        selected = isSelected,
                        placeholder = tone.average,
                        contentAverage = tone.average,
                        spec = spec,
                        backdrop = backdrop,
                        onClick = { if (selecting) toggle() else onOpen(photo, filtered.indexOf(photo)) },
                        onLongClick = { toggle() }
                    )
                }
            }
        } else {
        LazyVerticalGrid(
            columns = GridCells.Fixed(gridCols),
            state = gridState,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            contentPadding = PaddingValues(
                start = 12.dp,
                end = 12.dp,
                top = topInset,
                bottom = bottomInset
            ),
            modifier = Modifier
                .fillMaxSize()
                .pinchColumns(current = { gridCols }, onChange = { gridCols = it })
        ) {
            if (rows.isEmpty()) {
                item(key = "empty", span = { GridItemSpan(maxLineSpan) }) {
                    EmptyNote(
                        title = if (photos.isEmpty()) "No photos yet" else "Nothing in this album",
                        body = if (photos.isEmpty()) {
                            "Photos on this device will appear here, tinted glass and all, as soon as the gallery has some."
                        } else {
                            "This album is empty right now. Pick another filter to see the rest of the gallery."
                        },
                        spec = spec,
                        backdrop = backdrop,
                        contentAverage = colors.rimBase,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
            }
            itemsIndexed(rows, span = { _, row -> if (row.month != null) GridItemSpan(maxLineSpan) else GridItemSpan(1) }) { _, row ->
                if (row.month != null) {
                    // Month band: the floating glass title pill above names the month.
                    Box(Modifier.fillMaxWidth().height(26.dp))
                } else {
                    val photo = row.photo ?: return@itemsIndexed
                    val interaction = remember(photo.id) { MutableInteractionSource() }
                    val tone = tones[photo.key]
                    val isSelected = selected.contains(photo.id)
                    val toggle = {
                        if (isSelected) selected.remove(photo.id)
                        else if (!selected.contains(photo.id)) selected.add(photo.id)
                    }
                    Box(
                        Modifier
                            .aspectRatio(1f)
                            .fillMaxWidth()
                            .graphicsLayer {
                                val s = if (isSelected) 0.93f else 1f
                                scaleX = s
                                scaleY = s
                            }
                            .squircle(22.dp)
                            .combinedClickable(
                                interactionSource = interaction,
                                indication = null,
                                onClick = {
                                    if (selecting) toggle() else onOpen(photo, row.photoIndex)
                                },
                                onLongClick = {
                                    filterOpen = false
                                    toggle()
                                }
                            )
                    ) {
                        GalleryImage(
                            model = photo.uri,
                            contentDescription = photo.title,
                            modifier = Modifier.fillMaxSize(),
                            placeholder = tone.average
                        )
                        if (isSelected) {
                            Box(
                                Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(6.dp)
                            ) {
                                GlassCheckBead(
                                    spec = spec,
                                    backdrop = backdrop,
                                    contentAverage = tone.average
                                )
                            }
                        }
                    }
                }
            }
        }
        }

        // Top bar: month title pill + filter / search / gear icon pills. While selecting, the
        // bar swaps to the cancel-count pill plus floating round glyph buttons (all / move / copy).
        if (selecting) {
            val allSelected = filtered.isNotEmpty() && filtered.all { selected.contains(it.id) }
            SelectionTopBar(
                count = selected.size,
                actions = listOf(
                    SelectionAction({ tint, sw -> drawSelectAllGlyph(tint, sw) }, active = allSelected) {
                        if (allSelected) {
                            val visibleIds = filtered.map { it.id }.toSet()
                            selected.removeAll { it in visibleIds }
                        } else {
                            filtered.forEach { if (!selected.contains(it.id)) selected.add(it.id) }
                        }
                    },
                    SelectionAction({ tint, sw -> drawMoveGlyph(tint, sw) }) {
                        if (selected.isNotEmpty()) sheetMode = TransferMode.MOVE
                    },
                    SelectionAction({ tint, sw -> drawCopyGlyph(tint, sw) }) {
                        if (selected.isNotEmpty()) sheetMode = TransferMode.COPY
                    },
                    SelectionAction({ tint, sw -> drawTrashGlyph(tint, sw) }) {
                        val files = selectedFiles
                        if (files.isNotEmpty()) {
                            selected.clear()
                            if (allFilesGranted) onTrash(files) else onRequestAllFiles()
                        }
                    }
                ),
                spec = spec,
                backdrop = backdrop,
                contentAverage = barAvg,
                modifier = Modifier.align(Alignment.TopCenter),
                onCancel = { selected.clear() }
            )
        } else {
            ScreenTopBar(
                title = "Pics",
                subtitle = filtered.size.toString(),
                spec = spec,
                backdrop = backdrop,
                contentAverage = barAvg,
                modifier = Modifier.align(Alignment.TopCenter),
                onSearch = onSearch,
                sortActive = sortOrder != MediaSort.NEWEST,
                onSort = {
                    sortOpen = !sortOpen
                    filterOpen = false
                    layoutOpen = false
                },
                filterActive = filterAlbum != null,
                onFilter = {
                    filterOpen = !filterOpen
                    sortOpen = false
                    layoutOpen = false
                },
                layoutActive = listMode || gridCols != 3,
                onLayout = {
                    layoutOpen = !layoutOpen
                    sortOpen = false
                    filterOpen = false
                }
            )
        }

        // Filter chip sheet: slides out from under the top bar, one pill chip per album.
        val filterChips = remember(filterAlbum, albums, photos) {
            val chips = ArrayList<ChipOption>()
            chips += ChipOption("All", filterAlbum == null, colors.rimBase) {
                filterAlbum = null
                filterOpen = false
            }
            albums.forEach { album ->
                val avg = averageColors(photos.filter { it.album == album }.map { tones[it.key].average })
                chips += ChipOption(album, filterAlbum == album, avg) {
                    filterAlbum = album
                    filterOpen = false
                }
            }
            chips
        }
        TopChipSheet(
            visible = filterOpen && !selecting && !sortOpen && !layoutOpen,
            chips = filterChips,
            spec = spec,
            backdrop = backdrop,
            modifier = Modifier.align(Alignment.TopCenter)
        )

        // Sort chip sheet: newest / oldest / name.
        val sortChips = remember(sortOrder) {
            MediaSort.entries.map { order ->
                ChipOption(order.label, sortOrder == order, colors.rimBase) {
                    sortOrder = order
                    sortOpen = false
                }
            }
        }
        TopChipSheet(
            visible = sortOpen && !selecting && !filterOpen && !layoutOpen,
            chips = sortChips,
            spec = spec,
            backdrop = backdrop,
            modifier = Modifier.align(Alignment.TopCenter)
        )

        // Layout sheet: Grid / List mode plus 2-5 column grid size presets.
        TopLayoutSheet(
            visible = layoutOpen && !selecting && !sortOpen && !filterOpen,
            listMode = listMode,
            columns = gridCols,
            spec = spec,
            backdrop = backdrop,
            contentAverage = barAvg,
            onMode = { listMode = it },
            onColumns = { gridCols = it },
            modifier = Modifier.align(Alignment.TopCenter)
        )

        // Right-edge glass rod scrubber: floats over the photos and only shows while scrubbing.
        val scrubColor = if (scrubIndex in filtered.indices) tones[filtered[scrubIndex].key].average else colors.rimBase
        Box(
            Modifier
                .align(Alignment.CenterEnd)
                .graphicsLayer { alpha = if (listMode) 0f else scrubVisible }
                .padding(top = topInset, bottom = bottomInset, end = 8.dp)
                .width(30.dp)
                .fillMaxSize()
                .pointerInput(filtered) {
                    detectDragGestures(
                        onDragStart = { start ->
                            if (selecting || listMode || filtered.isEmpty()) return@detectDragGestures
                            val usable = size.height - 40
                            val frac = ((start.y - 20f) / usable).coerceIn(0f, 1f)
                            scrubProgress = frac
                            scrubIndex = (frac * (filtered.size - 1)).toInt().coerceIn(0, filtered.lastIndex)
                            scrubScale = 1f
                            lastDragY = start.y
                        },
                        onDrag = { change, _ ->
                            change.consume()
                            if (selecting || listMode || filtered.isEmpty()) return@detectDragGestures
                            val usable = size.height - 40
                            val frac = ((change.position.y - 20f) / usable).coerceIn(0f, 1f)
                            scrubProgress = frac
                            scrubIndex = (frac * (filtered.size - 1)).toInt().coerceIn(0, filtered.lastIndex)
                            val dy = abs(change.position.y - lastDragY)
                            // Velocity-ish magnitude from per-event travel: magnify with speed.
                            scrubScale = (1f + (dy / 60f).coerceIn(0f, 0.22f))
                            lastDragY = change.position.y
                        },
                        onDragEnd = {
                            // Commit: jump the grid to the scrubbed photo's month header.
                            if (scrubIndex in filtered.indices) {
                                val headerRow = rows.indexOfFirst { it.month == filtered[scrubIndex].monthLabel }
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
                val rad = CornerRadius(rodW / 2f, rodW / 2f)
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
                    cornerRadius = rad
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
                    cornerRadius = rad,
                    style = Stroke(width = 1.5.dp.toPx())
                )
                // Thumb
                val thumbY = top + 8.dp.toPx() + scrubProgress * (rodH - 16.dp.toPx())
                val thumbR = 7.dp.toPx() * scrubScale
                drawCircle(color = Color.White.copy(alpha = 0.9f), radius = thumbR, center = Offset(x + rodW / 2f, thumbY))
                drawCircle(color = scrubColor.copy(alpha = 0.9f), radius = thumbR * 0.58f, center = Offset(x + rodW / 2f, thumbY))
            }
        }

        // Magnifier bubble: shows the photo under the finger, scaled by drag velocity.
        if (!selecting && !listMode && scrubIndex in filtered.indices) {
            val photo = filtered[scrubIndex]
            val tone = tones[photo.key]
            val bubbleBackdrop = remember(tone) { sceneBackdrop(tone.brush()) }
            val bubbleSize = 96.dp
            val usable = (areaHeight - topInset - bottomInset - bubbleSize).coerceAtLeast(0.dp)
            val minY = topInset
            val maxY = maxOf(minY, areaHeight - bottomInset - bubbleSize)
            val y = (topInset + usable * scrubProgress).coerceIn(minY, maxY)
            LiquidSurface(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(end = 50.dp)
                    .graphicsLayer {
                        translationY = with(density) { y.toPx() }
                        scaleX = scrubScale
                        scaleY = scrubScale
                    }
                    .size(bubbleSize),
                radius = 32.dp,
                spec = spec,
                backdrop = bubbleBackdrop,
                contentAverage = tone.average,
                castShadow = false
            ) {
                Box(Modifier.padding(7.dp).fillMaxSize().squircle(26.dp)) {
                    GalleryImage(
                        model = photo.uri,
                        contentDescription = photo.title,
                        modifier = Modifier.fillMaxSize(),
                        placeholder = tone.average
                    )
                }
            }
        }

        // Destination picker for real copy / move of the selected photos.
        val mode = sheetMode
        if (mode != null) {
            DestinationSheet(
                mode = mode,
                count = selectedFiles.size,
                folders = folders,
                excludedPaths = emptySet(),
                allFilesGranted = allFilesGranted,
                onRequestAllFiles = onRequestAllFiles,
                spec = spec,
                backdrop = backdrop,
                contentAverage = barAvg,
                onPick = { path ->
                    val files = selectedFiles
                    sheetMode = null
                    selected.clear()
                    onTransfer(files, path, mode)
                },
                onDismiss = { sheetMode = null }
            )
        }
    }
}
