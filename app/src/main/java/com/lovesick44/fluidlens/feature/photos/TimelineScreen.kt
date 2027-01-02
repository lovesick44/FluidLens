@file:OptIn(ExperimentalFoundationApi::class)

package com.lovesick44.fluidlens.feature.photos

import androidx.activity.compose.BackHandler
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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.derivedStateOf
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import kotlin.math.abs
import com.lovesick44.fluidlens.data.FolderOption
import com.lovesick44.fluidlens.data.GalleryFile
import com.lovesick44.fluidlens.data.GalleryPhoto
import com.lovesick44.fluidlens.data.MediaSort
import com.lovesick44.fluidlens.data.Prefs
import com.lovesick44.fluidlens.data.ToneStore
import com.lovesick44.fluidlens.data.brush
import com.lovesick44.fluidlens.data.parentFolderOf
import com.lovesick44.fluidlens.data.sceneBrush
import com.lovesick44.fluidlens.data.toFile
import com.lovesick44.fluidlens.theme.FluidMotion
import com.lovesick44.fluidlens.theme.GlassSpec
import com.lovesick44.fluidlens.theme.LocalFluidColors
import com.lovesick44.fluidlens.theme.averageColors
import com.lovesick44.fluidlens.ui.glass.GalleryImage
import com.lovesick44.fluidlens.ui.glass.LiquidSurface
import com.lovesick44.fluidlens.ui.glass.LocalBackdropAnchored
import com.lovesick44.fluidlens.ui.glass.ScreenTopBar
import com.lovesick44.fluidlens.ui.glass.SquircleShape
import com.lovesick44.fluidlens.ui.glass.bottomContentInset
import com.lovesick44.fluidlens.ui.glass.drawCopyGlyph
import com.lovesick44.fluidlens.ui.glass.drawMoveGlyph
import com.lovesick44.fluidlens.ui.glass.drawSelectAllGlyph
import com.lovesick44.fluidlens.ui.glass.drawTrashGlyph
import com.lovesick44.fluidlens.ui.glass.sceneBackdrop
import com.lovesick44.fluidlens.ui.glass.squircle
import com.lovesick44.fluidlens.ui.glass.topContentInset
import com.lovesick44.fluidlens.ui.kit.ChipOption
import com.lovesick44.fluidlens.ui.kit.DestinationSheet
import com.lovesick44.fluidlens.ui.kit.EmptyNote
import com.lovesick44.fluidlens.ui.kit.FolderThumb
import com.lovesick44.fluidlens.ui.kit.GlassCheckBead
import com.lovesick44.fluidlens.ui.kit.MediaListRow
import com.lovesick44.fluidlens.ui.kit.SelectionAction
import com.lovesick44.fluidlens.ui.kit.SelectionIcon
import com.lovesick44.fluidlens.ui.kit.SelectionTopBar
import com.lovesick44.fluidlens.ui.kit.TopChipSheet
import com.lovesick44.fluidlens.ui.kit.TopLayoutSheet
import com.lovesick44.fluidlens.ui.kit.TransferMode
import com.lovesick44.fluidlens.ui.kit.pinchColumns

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
    albums: List<String>,
    defaultSort: MediaSort,
    defaultSortedPhotos: Lazy<List<GalleryPhoto>>,
    modifier: Modifier = Modifier,
    onOpenTrash: () -> Unit = {},
    folders: List<FolderOption> = emptyList(),
    allFilesGranted: Boolean = false,
    onRequestAllFiles: () -> Unit = {},
    onTransfer: (List<GalleryFile>, String, TransferMode) -> Unit = { _, _, _ -> },
    onTrash: (List<GalleryFile>) -> Unit = {}
) {
    val colors = LocalFluidColors.current
    // Layout: grid or list, and the column count (1..5) chosen in the layout strip or by pinch;
    // the count applies to both modes, 1 column = classic single column of rows.
    var listMode by rememberSaveable { mutableStateOf(false) }
    var gridCols by rememberSaveable { mutableIntStateOf(3) }
    var layoutOpen by remember { mutableStateOf(false) }
    var filterAlbum by remember { mutableStateOf<String?>(null) }
    var filterOpen by remember { mutableStateOf(false) }
    var sortOrder by remember { mutableStateOf(Prefs.defaultMediaSort()) }
    var sortOpen by remember { mutableStateOf(false) }
    // Selection: long-press selects, tap toggles while anything is selected, tap opens otherwise.
    val selected = remember { mutableStateListOf<Long>() }
    var sheetMode by remember { mutableStateOf<TransferMode?>(null) }
    val selecting = selected.isNotEmpty()
    // Back closes the open top-bar picker (filter / sort / layout) before it leaves the tab.
    BackHandler(enabled = (filterOpen || sortOpen || layoutOpen) && !selecting) {
        filterOpen = false
        sortOpen = false
        layoutOpen = false
    }
    val selectedFiles = remember(selected.toList(), photos) {
        photos.filter { selected.contains(it.id) }.map { it.toFile() }
    }
    val filtered = remember(photos, defaultSort, defaultSortedPhotos, filterAlbum, sortOrder) {
        if (sortOrder == defaultSort) {
            val base = defaultSortedPhotos.value
            if (filterAlbum == null) base else base.filter { it.album == filterAlbum }
        } else {
            val base = if (filterAlbum == null) photos else photos.filter { it.album == filterAlbum }
            when (sortOrder) {
                MediaSort.NEWEST -> base.sortedByDescending { it.date }
                MediaSort.OLDEST -> base.sortedBy { it.date }
                MediaSort.NAME -> base.sortedBy { it.title.lowercase() }
            }
        }
    }
    val gridState = rememberLazyGridState()
    val scope = rememberCoroutineScope()
    val tonesVersion = tones.version
    val backdropColors = remember(photos, tonesVersion) { photos.take(9).map { tones[it.key].average } }
    val backdrop = remember(backdropColors, colors.dark) { sceneBackdrop(sceneBrush(backdropColors, colors.dark)) }
    val topInset = topContentInset()
    val bottomInset = bottomContentInset()

    // Current month label = the month of the first photo on screen (only tints the bar). Derived,
    // so scrolling inside one month no longer recomposes the whole tab on every scroll frame.
    val visibleMonth: String by remember(gridState, filtered) {
        derivedStateOf {
            filtered.getOrNull(gridState.firstVisibleItemIndex)?.monthLabel
                ?: filtered.firstOrNull()?.monthLabel
                ?: ""
        }
    }
    // Refraction strength grows with scroll (both index and inner offset contribute). Derived and
    // capped, so it only changes when a step is crossed, not on every single scroll frame.
    val boostDp: Dp by remember(gridState) {
        derivedStateOf {
            val scrollAmount = gridState.firstVisibleItemIndex * 40f + gridState.firstVisibleItemScrollOffset
            (scrollAmount / 60f).coerceIn(0f, 12f).dp
        }
    }
    // Average colour of the visible month's photos: remembered, not recomputed per recomposition.
    val barAvg = remember(visibleMonth, filtered, tonesVersion) {
        averageColors(filtered.filter { it.monthLabel == visibleMonth }.map { tones[it.key].average })
    }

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
        // Glass inside the scrolling grid samples its backdrop locally (LocalBackdropAnchored),
        // so scrolling never re-runs AGSL / blur on every moving glass bead.
        CompositionLocalProvider(LocalBackdropAnchored provides false) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(gridCols),
            state = gridState,
            horizontalArrangement = Arrangement.spacedBy(if (listMode) 8.dp else 6.dp),
            verticalArrangement = Arrangement.spacedBy(if (listMode) 8.dp else 6.dp),
            contentPadding = PaddingValues(
                start = if (listMode) 10.dp else 12.dp,
                // Extra right gutter in grid mode so the last column never sits under the scrubber.
                end = if (listMode) 10.dp else 28.dp,
                top = topInset,
                bottom = bottomInset
            ),
            modifier = Modifier
                .fillMaxSize()
                .pinchColumns(current = { gridCols }, onChange = { gridCols = it })
        ) {
            if (filtered.isEmpty()) {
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
            // No month bands here: month text lives on Home only, so the Pics grid starts right
            // under the top bar as one continuous sheet of photos.
            itemsIndexed(
                items = filtered,
                key = { _, photo -> photo.id },
                contentType = { _, _ -> if (listMode) "list" else "grid" }
            ) { photoIndex, photo ->
                if (listMode) {
                    // List mode: real rows, laid out in gridCols columns (1 = classic single column).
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
                        onClick = { if (selecting) toggle() else onOpen(photo, photoIndex) },
                        onLongClick = { toggle() }
                    )
                } else {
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
                            // One layer for the selection scale and the squircle clip (two
                            // graphicsLayers per tile made every grid scroll frame dearer).
                            .graphicsLayer {
                                val s = if (isSelected) 0.93f else 1f
                                scaleX = s
                                scaleY = s
                                shape = SquircleShape(19.dp)
                                clip = true
                            }
                            .combinedClickable(
                                interactionSource = interaction,
                                indication = null,
                                onClick = {
                                    if (selecting) toggle() else onOpen(photo, photoIndex)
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
                    SelectionAction("All", active = allSelected, icon = SelectionIcon.SELECT_ALL) {
                        if (allSelected) {
                            val visibleIds = filtered.map { it.id }.toSet()
                            selected.removeAll { it in visibleIds }
                        } else {
                            filtered.forEach { if (!selected.contains(it.id)) selected.add(it.id) }
                        }
                    },
                    SelectionAction("Move", icon = SelectionIcon.MOVE) {
                        if (selected.isNotEmpty()) sheetMode = TransferMode.MOVE
                    },
                    SelectionAction("Copy", icon = SelectionIcon.COPY) {
                        if (selected.isNotEmpty()) sheetMode = TransferMode.COPY
                    },
                    SelectionAction("Trash", icon = SelectionIcon.DELETE) {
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
        } else if (!filterOpen && !sortOpen && !layoutOpen) {
            // The top bar steps aside while a picker is open: the picker takes over its slot.
            // Top bar: title + photo count, then only sort / filter / layout. Trash lives on Home.
            // Search and the gear live on Home alone.
            ScreenTopBar(
                title = filterAlbum ?: "Pics",
                subtitle = filtered.size.toString() + " photos",
                spec = spec,
                backdrop = backdrop,
                contentAverage = barAvg,
                modifier = Modifier.align(Alignment.TopCenter),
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
                },
            )
        }

        // Filter strip: swallows the top bar, one pill chip per album, close button on the right.
        val filterChips = remember(filterAlbum, albums, photos, tonesVersion) {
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
            contentAverage = barAvg,
            onClose = { filterOpen = false },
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
            contentAverage = barAvg,
            onClose = { sortOpen = false },
            modifier = Modifier.align(Alignment.TopCenter)
        )

        // Layout strip: Grid / List mode plus 1-5 column presets, all in one line.
        TopLayoutSheet(
            visible = layoutOpen && !selecting && !sortOpen && !filterOpen,
            listMode = listMode,
            columns = gridCols,
            spec = spec,
            backdrop = backdrop,
            contentAverage = barAvg,
            onMode = { listMode = it },
            onColumns = { gridCols = it },
            onClose = { layoutOpen = false },
            modifier = Modifier.align(Alignment.TopCenter)
        )

        // Right-edge glass rod scrubber: floats over the photos and only shows while scrubbing.
        val scrubColor = if (scrubIndex in filtered.indices) tones[filtered[scrubIndex].key].average else colors.rimBase
        Box(
            Modifier
                .align(Alignment.CenterEnd)
                .graphicsLayer { alpha = if (listMode) 0f else scrubVisible }
                .padding(top = topInset, bottom = bottomInset, end = 4.dp)
                // Narrower 20dp strip (was 30dp) that covers the rod and the thumb's swing, so
                // the right edge of the grid stays reachable; the gesture is only attached while
                // the scrubber is actually usable (grid mode, not selecting, something to scrub).
                .width(20.dp)
                .fillMaxSize()
                .then(
                    if (!listMode && !selecting && filtered.isNotEmpty()) {
                        Modifier.pointerInput(filtered) {
                            detectDragGestures(
                                onDragStart = { start ->
                                    val usable = size.height - 40
                                    val frac = ((start.y - 20f) / usable).coerceIn(0f, 1f)
                                    scrubProgress = frac
                                    scrubIndex = (frac * (filtered.size - 1)).toInt().coerceIn(0, filtered.lastIndex)
                                    scrubScale = 1f
                                    lastDragY = start.y
                                },
                                onDrag = { change, _ ->
                                    change.consume()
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
                                        val headerRow = filtered.indexOfFirst { it.monthLabel == filtered[scrubIndex].monthLabel }
                                        if (headerRow >= 0) {
                                            scope.launch { gridState.scrollToItem(headerRow) }
                                        }
                                    }
                                    scrubIndex = -1
                                    scrubScale = 1f
                                }
                            )
                        }
                    } else {
                        Modifier
                    }
                )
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
        val folderThumbs = remember(photos) {
            photos.groupBy { parentFolderOf(it.path) }.mapValues { FolderThumb(it.value.first().uri) }
        }
        val mode = sheetMode
        if (mode != null) {
            DestinationSheet(
                mode = mode,
                count = selectedFiles.size,
                folders = folders,
                thumbs = folderThumbs,
                unit = "photos",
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
