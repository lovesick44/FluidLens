@file:OptIn(ExperimentalFoundationApi::class)

package com.lovesick44.fluidlens.feature.videos

import android.graphics.Matrix
import android.graphics.SurfaceTexture
import android.media.MediaPlayer
import android.view.Surface
import android.view.TextureView
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.itemsIndexed as columnItemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.State
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.max
import com.lovesick44.fluidlens.data.FolderOption
import com.lovesick44.fluidlens.data.GalleryFile
import com.lovesick44.fluidlens.data.GalleryVideo
import com.lovesick44.fluidlens.data.MediaSort
import com.lovesick44.fluidlens.data.Prefs
import com.lovesick44.fluidlens.data.ToneStore
import com.lovesick44.fluidlens.data.brush
import com.lovesick44.fluidlens.data.formatDuration
import com.lovesick44.fluidlens.data.parentFolderOf
import com.lovesick44.fluidlens.data.sceneBrush
import com.lovesick44.fluidlens.data.toFile
import com.lovesick44.fluidlens.theme.FluidMotion
import com.lovesick44.fluidlens.theme.GlassSpec
import com.lovesick44.fluidlens.theme.LocalFluidColors
import com.lovesick44.fluidlens.theme.averageColors
import com.lovesick44.fluidlens.ui.glass.BackdropDraw
import com.lovesick44.fluidlens.ui.glass.LiquidSurface
import com.lovesick44.fluidlens.ui.glass.LocalBackdropAnchored
import com.lovesick44.fluidlens.ui.glass.ScreenTopBar
import com.lovesick44.fluidlens.ui.glass.SquircleShape
import com.lovesick44.fluidlens.ui.glass.SystemBarsWithChrome
import com.lovesick44.fluidlens.ui.glass.VideoPoster
import com.lovesick44.fluidlens.ui.glass.bottomContentInset
import com.lovesick44.fluidlens.ui.glass.drawBackGlyph
import com.lovesick44.fluidlens.ui.glass.drawCopyGlyph
import com.lovesick44.fluidlens.ui.glass.drawForwardGlyph
import com.lovesick44.fluidlens.ui.glass.drawLoopGlyph
import com.lovesick44.fluidlens.ui.glass.drawMoveGlyph
import com.lovesick44.fluidlens.ui.glass.drawPauseGlyph
import com.lovesick44.fluidlens.ui.glass.drawPinGlyph
import com.lovesick44.fluidlens.ui.glass.drawPlayGlyph
import com.lovesick44.fluidlens.ui.glass.drawRotateGlyph
import com.lovesick44.fluidlens.ui.glass.drawSelectAllGlyph
import com.lovesick44.fluidlens.ui.glass.drawSkipNextGlyph
import com.lovesick44.fluidlens.ui.glass.drawSkipPrevGlyph
import com.lovesick44.fluidlens.ui.glass.drawTrashGlyph
import com.lovesick44.fluidlens.ui.glass.sceneBackdrop
import com.lovesick44.fluidlens.ui.glass.squircle
import com.lovesick44.fluidlens.ui.glass.topContentInset
import com.lovesick44.fluidlens.ui.glass.viewerBottomInset
import com.lovesick44.fluidlens.ui.glass.viewerTopChrome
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
 * Videos: a stack of pill cards, each showing a real poster frame decoded from the device clip
 * through Coil, a centred glass play bead, a duration pill top-right and a refracting caption pill
 * along the bottom. Tapping opens the real player; long-pressing selects cards for Move / Copy.
 */
@Composable
fun VideosScreen(
    videos: List<GalleryVideo>,
    tones: ToneStore,
    spec: GlassSpec,
    onPlay: (GalleryVideo) -> Unit,
    albums: List<String>,
    defaultSort: MediaSort,
    defaultSortedVideos: Lazy<List<GalleryVideo>>,
    onAllowVideos: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    onOpenTrash: () -> Unit = {},
    folders: List<FolderOption> = emptyList(),
    allFilesGranted: Boolean = false,
    onRequestAllFiles: () -> Unit = {},
    onTransfer: (List<GalleryFile>, String, TransferMode) -> Unit = { _, _, _ -> },
    onTrash: (List<GalleryFile>) -> Unit = {}
) {
    val colors = LocalFluidColors.current
    // Layout: grid or list, and the column count (1..5) chosen in the layout sheet or by pinch;
    // the count applies to both modes, 1 column = classic single column of rows.
    var listMode by rememberSaveable { mutableStateOf(false) }
    var gridCols by rememberSaveable { mutableIntStateOf(3) }
    var layoutOpen by remember { mutableStateOf(false) }
    val topInset = topContentInset()
    val bottomInset = bottomContentInset()
    val backdropColors = videos.take(9).map { tones[it.key].average }
    val backdrop = remember(backdropColors, colors.dark) { sceneBackdrop(sceneBrush(backdropColors, colors.dark)) }
    val barAvg = backdropColors.firstOrNull() ?: colors.rimBase

    // Sort / filter (by album) state for the grid, driven by the two top-bar icon buttons.
    var filterAlbum by remember { mutableStateOf<String?>(null) }
    var filterOpen by remember { mutableStateOf(false) }
    var sortOrder by remember { mutableStateOf(Prefs.defaultMediaSort()) }
    var sortOpen by remember { mutableStateOf(false) }
    val shown = remember(videos, defaultSort, defaultSortedVideos, filterAlbum, sortOrder) {
        if (sortOrder == defaultSort) {
            val base = defaultSortedVideos.value
            if (filterAlbum == null) base else base.filter { it.album == filterAlbum }
        } else {
            val base = if (filterAlbum == null) videos else videos.filter { it.album == filterAlbum }
            when (sortOrder) {
                MediaSort.NEWEST -> base.sortedByDescending { it.date }
                MediaSort.OLDEST -> base.sortedBy { it.date }
                MediaSort.NAME -> base.sortedBy { it.title.lowercase() }
            }
        }
    }

    // Selection: long-press selects, tap toggles while anything is selected, tap plays otherwise.
    val selected = remember { mutableStateListOf<Long>() }
    var sheetMode by remember { mutableStateOf<TransferMode?>(null) }
    val selecting = selected.isNotEmpty()
    val selectedFiles = remember(selected.toList(), videos) {
        if (selected.isEmpty()) {
            emptyList()
        } else {
            val selectedIds = selected.toHashSet()
            videos.filter { it.id in selectedIds }.map { it.toFile() }
        }
    }
    // Back closes the open top-bar picker (filter / sort / layout) before it leaves the tab.
    BackHandler(enabled = (filterOpen || sortOpen || layoutOpen) && !selecting) {
        filterOpen = false
        sortOpen = false
        layoutOpen = false
    }

    Box(modifier.fillMaxSize()) {
        // Glass inside the scrolling grid samples its backdrop locally (LocalBackdropAnchored),
        // so selection beads never re-run AGSL / blur while the grid scrolls.
        CompositionLocalProvider(LocalBackdropAnchored provides false) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(gridCols),
            contentPadding = PaddingValues(
                start = if (listMode) 10.dp else 12.dp,
                end = if (listMode) 10.dp else 12.dp,
                top = topInset,
                bottom = bottomInset
            ),
            horizontalArrangement = Arrangement.spacedBy(if (listMode) 8.dp else 6.dp),
            verticalArrangement = Arrangement.spacedBy(if (listMode) 8.dp else 6.dp),
            modifier = Modifier
                .fillMaxSize()
                .pinchColumns(current = { gridCols }, onChange = { gridCols = it })
        ) {
            if (shown.isEmpty()) {
                item(key = "empty", span = { GridItemSpan(maxLineSpan) }) {
                    EmptyNote(
                        title = "No videos to pour",
                        body = if (onAllowVideos != null) {
                            "Video access is off, so clips on this device cannot be shown yet. Allow it and they will appear here as glass-framed posters."
                        } else {
                            "Videos recorded or saved on this device will appear here as glass-framed posters."
                        },
                        spec = spec,
                        backdrop = backdrop,
                        contentAverage = colors.rimBase,
                        actionLabel = if (onAllowVideos != null) "Allow video access" else null,
                        onAction = onAllowVideos
                    )
                }
            }
            items(shown, key = { it.id }, contentType = { if (listMode) "list" else "grid" }) { video ->
                val tone = tones[video.key]
                val isSelected = selected.contains(video.id)
                val toggle = {
                    if (isSelected) selected.remove(video.id)
                    else if (!selected.contains(video.id)) selected.add(video.id)
                }
                val activate = { if (selecting) toggle() else onPlay(video) }
                if (listMode) {
                    // List mode: compact rows laid out in gridCols columns (1 = classic single column).
                    MediaListRow(
                        model = video.uri,
                        isVideo = true,
                        title = video.title,
                        meta = video.album + "  \u00B7  " + video.durationLabel + "  \u00B7  " + video.date.toString(),
                        selected = isSelected,
                        placeholder = tone.average,
                        contentAverage = tone.average,
                        spec = spec,
                        backdrop = backdrop,
                        onClick = { activate() },
                        onLongClick = { toggle() }
                    )
                } else {
                    val interaction = remember(video.id) { MutableInteractionSource() }
                    Box(
                        Modifier
                            .aspectRatio(1f)
                            .fillMaxWidth()
                            // One layer for the selection scale and the squircle clip.
                            .graphicsLayer {
                                val s = if (isSelected) 0.93f else 1f
                                scaleX = s
                                scaleY = s
                                shape = SquircleShape(22.dp)
                                clip = true
                            }
                            .combinedClickable(
                                interactionSource = interaction,
                                indication = null,
                                onClick = { activate() },
                                onLongClick = { toggle() }
                            )
                    ) {
                        // Plain poster thumbnail: no play bead, duration pill or caption box.
                        VideoPoster(
                            video = video,
                            contentDescription = video.title,
                            modifier = Modifier.fillMaxSize(),
                            placeholder = tone.average
                        )
                        // Selection bead only, top-right.
                        if (isSelected) {
                            GlassCheckBead(
                                spec = spec,
                                backdrop = backdrop,
                                contentAverage = tone.average,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(6.dp)
                            )
                        }
                    }
                }
            }
        }
        }

        if (selecting) {
            val allSelected = shown.isNotEmpty() && shown.all { selected.contains(it.id) }
            SelectionTopBar(
                count = selected.size,
                actions = listOf(
                    SelectionAction("All", active = allSelected, icon = SelectionIcon.SELECT_ALL) {
                        if (allSelected) {
                            selected.clear()
                        } else {
                            shown.forEach { if (!selected.contains(it.id)) selected.add(it.id) }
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
            // Top bar: title + clip count, then only sort / filter / layout. Trash lives on Home.
            // Search and the gear live on Home alone.
            ScreenTopBar(
                title = filterAlbum ?: "Videos",
                subtitle = shown.size.toString() + " clips",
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

        // Album filter strip: swallows the top bar, close button on the right.
        val filterChips = remember(filterAlbum, albums, videos) {
            val chips = ArrayList<ChipOption>()
            chips += ChipOption("All", filterAlbum == null, colors.rimBase) {
                filterAlbum = null
                filterOpen = false
            }
            albums.forEach { album ->
                val avg = averageColors(videos.filter { it.album == album }.map { tones[it.key].average })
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

        // Sort chips: newest / oldest / name.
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

        // Build folder thumbnails only when the transfer sheet is requested, not on every tab entry.
        val folderThumbs = remember(videos) {
            lazy(LazyThreadSafetyMode.NONE) {
                videos.groupBy { parentFolderOf(it.path) }
                    .mapValues { FolderThumb(it.value.first().uri, isVideo = true) }
            }
        }
        val mode = sheetMode
        if (mode != null) {
            DestinationSheet(
                mode = mode,
                count = selectedFiles.size,
                folders = folders,
                thumbs = folderThumbs.value,
                unit = "videos",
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
