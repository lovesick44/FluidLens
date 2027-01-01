@file:OptIn(ExperimentalFoundationApi::class)

package com.lovesick44.fluidlens.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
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
import com.lovesick44.fluidlens.data.FolderOption
import com.lovesick44.fluidlens.data.GalleryFile
import com.lovesick44.fluidlens.data.GalleryVideo
import com.lovesick44.fluidlens.data.MediaSort
import com.lovesick44.fluidlens.data.parentFolderOf
import com.lovesick44.fluidlens.data.Prefs
import com.lovesick44.fluidlens.data.ToneStore
import com.lovesick44.fluidlens.data.brush
import com.lovesick44.fluidlens.data.formatDuration
import com.lovesick44.fluidlens.data.sceneBrush
import com.lovesick44.fluidlens.data.toFile
import com.lovesick44.fluidlens.theme.FluidMotion
import com.lovesick44.fluidlens.theme.GlassSpec
import com.lovesick44.fluidlens.theme.LocalFluidColors
import com.lovesick44.fluidlens.theme.averageColors
import com.lovesick44.fluidlens.ui.glass.BackdropDraw
import com.lovesick44.fluidlens.ui.glass.LiquidSurface
import com.lovesick44.fluidlens.ui.glass.ScreenTopBar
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
    val backdrop = remember(backdropColors) { sceneBackdrop(sceneBrush(backdropColors)) }
    val barAvg = backdropColors.firstOrNull() ?: colors.rimBase

    // Sort / filter (by album) state for the grid, driven by the two top-bar icon buttons.
    var filterAlbum by remember { mutableStateOf<String?>(null) }
    var filterOpen by remember { mutableStateOf(false) }
    var sortOrder by remember { mutableStateOf(Prefs.defaultMediaSort()) }
    var sortOpen by remember { mutableStateOf(false) }
    val albums = remember(videos) { videos.map { it.album }.distinct() }
    val shown = remember(videos, filterAlbum, sortOrder) {
        val base = if (filterAlbum == null) videos else videos.filter { it.album == filterAlbum }
        when (sortOrder) {
            MediaSort.NEWEST -> base.sortedByDescending { it.date }
            MediaSort.OLDEST -> base.sortedBy { it.date }
            MediaSort.NAME -> base.sortedBy { it.title.lowercase() }
        }
    }

    // Selection: long-press selects, tap toggles while anything is selected, tap plays otherwise.
    val selected = remember { mutableStateListOf<Long>() }
    var sheetMode by remember { mutableStateOf<TransferMode?>(null) }
    val selecting = selected.isNotEmpty()
    val selectedFiles = remember(selected.toList(), videos) {
        videos.filter { selected.contains(it.id) }.map { it.toFile() }
    }
    // Back closes the open top-bar picker (filter / sort / layout) before it leaves the tab.
    BackHandler(enabled = (filterOpen || sortOpen || layoutOpen) && !selecting) {
        filterOpen = false
        sortOpen = false
        layoutOpen = false
    }

    Box(modifier.fillMaxSize()) {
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
            items(shown, key = { it.id }) { video ->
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
                            .graphicsLayer {
                                val s = if (isSelected) 0.93f else 1f
                                scaleX = s
                                scaleY = s
                            }
                            .squircle(22.dp)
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

        // Destination picker for moving / copying the selected videos.
        val folderThumbs = remember(videos) {
            videos.groupBy { parentFolderOf(it.path) }.mapValues { FolderThumb(it.value.first().uri, isVideo = true) }
        }
        val mode = sheetMode
        if (mode != null) {
            DestinationSheet(
                mode = mode,
                count = selectedFiles.size,
                folders = folders,
                thumbs = folderThumbs,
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

/** Loop behaviour of the video playlist: play once, loop the whole playlist, or loop one clip. */
private enum class LoopMode {
    OFF,
    ALL,
    ONE;

    fun next(): LoopMode = when (this) {
        OFF -> ALL
        ALL -> ONE
        ONE -> OFF
    }
}

/**
 * Real video player overlay: plays through the videos of the current scope with auto-next, loop
 * Off / All / One, an auto-next toggle, previous / next controls and an "i / n" counter in the
 * title. A TextureView fed by a MediaPlayer prepared off the main thread draws the clip, scaled to
 * cover the whole screen edge to edge while the system bars stay hidden; pinch / double-tap zoom
 * and drag-to-pan work like the photo viewer. The bottom row holds prev, play/pause with a seek
 * ring, next, loop, auto-next and a trash circle that moves the current clip to Trash.
 */
@Composable
fun VideoPlayerScreen(
    video: GalleryVideo,
    playlist: List<GalleryVideo>,
    spec: GlassSpec,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    allFilesGranted: Boolean = false,
    onRequestAllFiles: () -> Unit = {},
    onTrash: (List<GalleryFile>) -> Unit = {},
    initialLoop: Int = 0,
    initialAutoNext: Boolean = true,
    hideSec: Int = 5
) {
    val colors = LocalFluidColors.current
    val context = LocalContext.current
    val density = LocalDensity.current
    // Top chrome padding is one combined inset (viewerTopChrome in ui/glass/TopBar.kt):
    // max(status bar ignoring visibility, display cutout), like the photo viewer.
    val chromeBrush = remember { sceneBrush(listOf(Color(0xFF3B332B), Color(0xFF1E1A16), Color(0xFF0E0C0A))) }
    val backdrop = remember(chromeBrush) { sceneBackdrop(chromeBrush) }
    val avg = remember { Color(0xFF6A5E52) }

    // The playlist is every video of the current scope; the tapped clip is the starting point.
    // It lives in a snapshot list so the trash button can remove the current clip and move on.
    val queue = remember(playlist, video.id) {
        mutableStateListOf<GalleryVideo>().apply {
            addAll(if (playlist.any { it.id == video.id }) playlist else listOf(video))
        }
    }
    var index by remember(video.id) {
        mutableIntStateOf(queue.indexOfFirst { it.id == video.id }.coerceAtLeast(0))
    }
    val safeIndex = index.coerceIn(0, queue.lastIndex)
    val current = queue[safeIndex]
    var playing by remember(video.id) { mutableStateOf(true) }
    var positionMs by remember(video.id) { mutableLongStateOf(0L) }
    var durationMs by remember(video.id) { mutableLongStateOf(current.durationSec * 1000L) }
    var loopMode by remember(video.id) {
        mutableStateOf(LoopMode.entries.getOrElse(initialLoop) { LoopMode.OFF })
    }
    var autoNext by remember(video.id) { mutableStateOf(initialAutoNext) }
    var player by remember { mutableStateOf<MediaPlayer?>(null) }
    var videoW by remember { mutableIntStateOf(0) }
    var videoH by remember { mutableIntStateOf(0) }
    var completionTick by remember { mutableIntStateOf(0) }
    var confirmDelete by remember { mutableStateOf(false) }
    // Unreadable / undecodable clip: a quiet note instead of a silent black screen.
    var playError by remember(current.id) { mutableStateOf(false) }
    // The running slide-out job of a clip change, so cancelling it (trash mid-transition) can
    // never leave a stale coroutine that writes index / inPlaceSwap after the queue changed.
    var transitionJob by remember { mutableStateOf<Job?>(null) }
    // Player chrome auto-hides after a moment; tapping the video toggles it back on. The pin
    // button keeps the chrome pinned open (no auto-hide) and a tap no longer hides it, which is
    // handy while working through a run of clips to trash.
    var chromeVisible by remember { mutableStateOf(true) }
    var chromeTick by remember { mutableIntStateOf(0) }
    var pinned by remember { mutableStateOf(false) }
    // Phone status / navigation bars follow the chrome, like the system gallery and the photo
    // viewer: a tap reveals the chrome and the phone bars together, tapping again (or the
    // auto-hide timer) hides both, and pin keeps both open.
    SystemBarsWithChrome(chromeVisible)
    // Orientation: each tap of the rotate button turns the clip a further 90 degrees.
    var quarterTurns by remember(video.id) { mutableIntStateOf(0) }
    // Info sheet: swipe up on the video opens the floating media info card; swipe down on the
    // card, swipe down on the video or Back closes it before the player itself is dismissed.
    var sheetOpen by remember(current.id) { mutableStateOf(false) }
    var sheetDrag by remember(current.id) { mutableFloatStateOf(0f) }
    val sheetProgress by animateFloatAsState(
        targetValue = if (sheetOpen) 1f else 0f,
        animationSpec = FluidMotion.pour(),
        label = "videoSheetPour"
    )
    BackHandler(enabled = sheetOpen) { sheetOpen = false }
    // Info sheet contents: clip facts pulled from MediaMetadataRetriever and the file on disk,
    // merged with the live dimensions and duration the player learns once the clip is prepared.
    var videoExtras by remember(current.id) { mutableStateOf(VideoExtras()) }
    LaunchedEffect(current.id) {
        videoExtras = withContext(Dispatchers.IO) { readVideoExtras(context, current) }
    }
    val mediaInfo = remember(current.id, videoExtras, videoW, videoH, durationMs) {
        buildVideoInfo(current, videoExtras, videoW, videoH, durationMs)
    }
    val poke: () -> Unit = {
        chromeVisible = true
        chromeTick++
    }
    // Paused while the trash confirmation or the info sheet is open (as in the photo viewer),
    // so the chrome and the phone bars stay put until the sheet closes.
    LaunchedEffect(chromeVisible, chromeTick, pinned, confirmDelete, sheetOpen) {
        if (chromeVisible && !pinned && !confirmDelete && !sheetOpen) {
            delay(hideSec * 1000L)
            chromeVisible = false
        }
    }
    // The ring's sweep is derived from the polled position and only read in the draw phase, so
    // the live position redraws the thin ring without recomposing the player tree.
    val progressState = remember {
        derivedStateOf {
            if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
        }
    }

    // Zoom: pinch with two fingers, double-tap toggles 1x / 2x, drag to pan while zoomed.
    var zoom by remember(video.id) { mutableFloatStateOf(1f) }
    var panX by remember(video.id) { mutableFloatStateOf(0f) }
    var panY by remember(video.id) { mutableFloatStateOf(0f) }
    var boxW by remember { mutableIntStateOf(0) }
    var boxH by remember { mutableIntStateOf(0) }
    var lastTapMs by remember(video.id) { mutableLongStateOf(0L) }
    // Swipe / transport navigation uses the same pager idea as the photo viewer, but the player
    // owns a single TextureView so the two layers are one live clip plus a poster peek:
    //  - while dragging at 1x the clip follows the finger (dragX) 1:1 and the neighbouring
    //    clips' posters peek in from both screen edges;
    //  - a commit animates the live clip out to the edge (-dir * width) on the standard spring,
    //    carrying the flick velocity, while the target poster is glued one screen ahead and
    //    arrives at the centre with it;
    //  - the swap happens once that poster is centred: a cover poster holds the frame while the
    //    live clip takes over in place (inPlaceSwap), so the hand-over never flashes;
    //  - auto-advance / loop still uses the incoming slide (enterDir: the new clip slides in
    //    from dir * width on the pour spring).
    var dragX by remember(video.id) { mutableFloatStateOf(0f) }
    var dragSpring by remember(video.id) { mutableStateOf<Job?>(null) }
    var enterDir by remember { mutableIntStateOf(0) }
    var transitioning by remember { mutableStateOf(false) }
    var inPlaceSwap by remember { mutableStateOf(false) }
    var handover by remember { mutableStateOf<GalleryVideo?>(null) }
    val scope = rememberCoroutineScope()
    // One offset (dragX) drives the whole carousel: the finger writes it while dragging, the
    // spring-back and every committed slide animate it by writing each frame (the same pattern
    // as dragSpring), and the layers simply read it. A finger that lands mid-slide takes the
    // carousel over from wherever the clip is on screen (see the gesture handler) instead of
    // the swipe being dropped while the slide runs.
    LaunchedEffect(current.id) {
        zoom = 1f
        panX = 0f
        panY = 0f
        dragSpring?.cancel()
        dragSpring = null
        dragX = 0f
        val dir = enterDir
        enterDir = 0
        if (inPlaceSwap) {
            // The carousel slide already played with the target poster glued ahead of the clip:
            // the live clip takes its place at the centre and the poster lingers for a beat so
            // the TextureView hand-over never shows a blank frame.
            inPlaceSwap = false
            transitioning = false
            delay(240)
            handover = null
        } else if (dir != 0 && boxW > 0) {
            // Auto-next / loop advance: the incoming clip slides in from the side on the pour
            // spring. It runs as transitionJob so a swipe during it can take the carousel over.
            handover = null
            transitioning = true
            val start = dir * boxW.toFloat()
            transitionJob?.cancel()
            transitionJob = scope.launch(start = CoroutineStart.UNDISPATCHED) {
                dragX = start
                Animatable(start).animateTo(0f, FluidMotion.pour()) { dragX = value }
                transitioning = false
            }
        } else {
            transitioning = false
            handover = null
        }
    }

    // TextureView renders the video inside the normal view hierarchy, so the surface can be
    // scaled to cover the screen edge to edge and transformed by the pinch zoom. A plain
    // SurfaceView (VideoView) cannot be scaled or centre-cropped reliably.
    var surfaceTexture by remember { mutableStateOf<SurfaceTexture?>(null) }
    var surfaceTick by remember { mutableIntStateOf(0) }
    val surfaceListener = remember {
        object : TextureView.SurfaceTextureListener {
            override fun onSurfaceTextureAvailable(st: SurfaceTexture, width: Int, height: Int) {
                surfaceTexture = st
                surfaceTick++
            }
            override fun onSurfaceTextureSizeChanged(st: SurfaceTexture, width: Int, height: Int) {}
            override fun onSurfaceTextureDestroyed(st: SurfaceTexture): Boolean {
                if (surfaceTexture === st) surfaceTexture = null
                return true
            }
            override fun onSurfaceTextureUpdated(st: SurfaceTexture) {}
        }
    }
    val textureView = remember(context) { TextureView(context) }
    DisposableEffect(textureView) {
        textureView.surfaceTextureListener = surfaceListener
        onDispose {
            textureView.surfaceTextureListener = null
        }
    }

    // One Surface per SurfaceTexture, shared by every clip's MediaPlayer and released only when
    // the texture itself changes or the player closes. v0.8.3 built a fresh Surface wrapper per
    // clip and released it in the previous clip's cleanup at the same moment the next player
    // called setSurface / prepareAsync on the same texture - a released producer underneath the
    // new player surfaced as "Can't play this clip" on almost every swipe.
    val playerSurface = remember(surfaceTexture) { surfaceTexture?.let { Surface(it) } }
    DisposableEffect(playerSurface) {
        onDispose { runCatching { playerSurface?.release() } }
    }

    // One MediaPlayer per clip: the data source is opened on an IO thread and prepared
    // asynchronously, so the main thread never waits on storage or the decoder. The shared
    // Surface is attached and detached (setSurface(null)) per player but never released here.
    LaunchedEffect(current.id, surfaceTick, playerSurface) {
        val surface = playerSurface ?: return@LaunchedEffect
        val mp = MediaPlayer()
        player = mp
        mp.setOnVideoSizeChangedListener { _, w, h ->
            if (w > 0 && h > 0) {
                videoW = w
                videoH = h
            }
        }
        mp.setOnPreparedListener { p ->
            if (p !== player) return@setOnPreparedListener
            if (p.videoWidth > 0 && p.videoHeight > 0) {
                videoW = p.videoWidth
                videoH = p.videoHeight
            }
            val d = runCatching { p.duration }.getOrDefault(0)
            if (d > 0) durationMs = d.toLong()
            runCatching { p.isLooping = loopMode == LoopMode.ONE }
            if (playing) runCatching { p.start() }
        }
        playError = false
        mp.setOnCompletionListener { completionTick++ }
        mp.setOnErrorListener { p, _, _ ->
            // Only the player that is still the current one may flag the note: a late error
            // from a previous clip's player while it is torn down must not mark the new clip.
            if (p === player) playError = true
            true
        }
        try {
            withContext(Dispatchers.IO) {
                mp.setDataSource(context, current.uri)
            }
            // Superseded while the file was being opened: the finally below releases this one.
            if (mp !== player) return@LaunchedEffect
            mp.setSurface(surface)
            mp.prepareAsync()
            awaitCancellation()
        } catch (_: CancellationException) {
            // Expected when the clip changes or the player closes; finally cleans up.
        } catch (_: Exception) {
            // Unreadable clip: keep the dark surface and the chrome usable, and say why it is blank.
            if (mp === player) playError = true
        } finally {
            runCatching { mp.setSurface(null) }
            runCatching { mp.release() }
            if (player === mp) player = null
        }
    }

    // Cover the whole screen: the video keeps its aspect ratio, is scaled to fill the view and
    // is centred, cropping the excess instead of letterboxing it with black bars. A quarter turn
    // swaps the view's width and height (the layout box is rotated 90 degrees), so the matrix
    // works on the swapped size.
    LaunchedEffect(videoW, videoH, boxW, boxH, quarterTurns) {
        val m = Matrix()
        val turned = quarterTurns % 2 == 1
        val tw = if (turned) boxH else boxW
        val th = if (turned) boxW else boxH
        if (videoW > 0 && videoH > 0 && tw > 0 && th > 0) {
            val cover = max(tw.toFloat() / videoW, th.toFloat() / videoH)
            m.setScale(videoW * cover / tw, videoH * cover / th, tw / 2f, th / 2f)
        }
        textureView.setTransform(m)
    }

    // Loop one: keep the MediaPlayer looping the current clip.
    LaunchedEffect(loopMode, player) {
        runCatching { player?.isLooping = loopMode == LoopMode.ONE }
    }
    // End of a clip: loop one restarts it, loop all advances (wrapping), loop off advances when
    // auto-next is on and stops at the last clip.
    LaunchedEffect(completionTick) {
        if (completionTick == 0) return@LaunchedEffect
        // A completion can fire while the previous clip's slide-out is still playing, or while the
        // trash confirmation is open. Remember which clip finished, wait until the motion is done,
        // then bail if the queue or the current clip moved on instead of acting on a stale index.
        val completedId = queue.getOrNull(index)?.id
        while (transitioning || confirmDelete) delay(50)
        val i = index
        if (completedId == null || i !in queue.indices || queue[i].id != completedId) {
            return@LaunchedEffect
        }
        when (loopMode) {
            LoopMode.ONE -> {
                runCatching {
                    player?.seekTo(0)
                    if (playing) player?.start()
                }
            }
            LoopMode.ALL -> {
                if (queue.isNotEmpty()) {
                    playing = true
                    if (queue.size > 1) enterDir = 1
                    index = (i + 1) % queue.size
                }
            }
            LoopMode.OFF -> {
                if (autoNext && i < queue.lastIndex) {
                    playing = true
                    enterDir = 1
                    index = i + 1
                } else {
                    playing = false
                    positionMs = durationMs
                }
            }
        }
    }
    // Poll the live position while playing (four times a second is plenty for the ring).
    LaunchedEffect(current.id, playing) {
        if (!playing) return@LaunchedEffect
        while (true) {
            val p = player
            if (p != null) {
                runCatching {
                    positionMs = p.currentPosition.toLong()
                    val d = p.duration
                    if (d > 0) durationMs = d.toLong()
                }
            }
            delay(250)
        }
    }

    val togglePlay: () -> Unit = {
        poke()
        if (playing) {
            playing = false
            runCatching { player?.pause() }
        } else {
            val p = player
            if (p != null) {
                if (durationMs > 0L && positionMs >= durationMs - 200L) {
                    positionMs = 0L
                    runCatching { p.seekTo(0) }
                }
                playing = true
                runCatching { p.start() }
            }
        }
    }
    // Move to a playlist position; dir is +1 when moving forward (next clip enters from the
    // right) and -1 when moving back. Wrapping past either end keeps the turn continuous.
    // With a measured screen the live clip slides out to the edge (-dir * width) on the standard
    // spring while the target poster rides in glued one screen ahead, then the live clip swaps in
    // place at the centre. flingVx is the flick velocity of a swipe commit (0 for buttons).
    val goTo: (Int, Int, Float) -> Unit = { target, dir, flingVx ->
        if (queue.isNotEmpty()) {
            poke()
            playing = true
            val next = ((target % queue.size) + queue.size) % queue.size
            if (next != safeIndex && !transitioning) {
                val w = boxW.toFloat()
                if (w <= 0f) {
                    enterDir = dir
                    index = next
                } else {
                    enterDir = dir
                    transitioning = true
                    sheetOpen = false
                    dragSpring?.cancel()
                    dragSpring = null
                    val from = dragX
                    dragX = 0f
                    val maxSpeed = with(density) { 9000.dp.toPx() }
                    // Only carry a flick that points the way the clip is leaving.
                    val speed = if (flingVx * dir < 0f) flingVx.coerceIn(-maxSpeed, maxSpeed) else 0f
                    val targetClip = queue[next]
                    transitionJob?.cancel()
                    transitionJob = scope.launch(start = CoroutineStart.UNDISPATCHED) {
                        dragX = from
                        Animatable(from).animateTo(
                            targetValue = -dir * w,
                            animationSpec = FluidMotion.standard(),
                            initialVelocity = speed
                        ) { dragX = value }
                        // The target poster is centred now: cover with it, swap the clip underneath,
                        // and keep the offset at zero so the live clip comes in exactly in place.
                        handover = targetClip
                        dragX = 0f
                        inPlaceSwap = true
                        index = next
                    }
                }
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.videoBackdrop)
    ) {
        // Neighbour posters peeking from the edges under a drag or an exit slide: the same glued
        // strip as the photo viewer (next at +width, previous at -width, both riding the live
        // offset and easing down slightly in scale), so swipes and transport presses read as one
        // continuous carousel instead of a hard cut. Composed whenever the carousel could move
        // (not while zoomed), not only once a drag has started: the posters are loaded up front
        // and dragX is read inside graphicsLayer only, so a drag never recomposes the player.
        if (boxW > 0 && zoom <= 1f && queue.size > 1) {
            val w = boxW.toFloat()
            val nextClip = queue[(safeIndex + 1) % queue.size]
            val prevClip = queue[(safeIndex - 1 + queue.size) % queue.size]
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
                VideoPoster(
                    video = nextClip,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    placeholder = avg
                )
            }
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
                VideoPoster(
                    video = prevClip,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    placeholder = avg
                )
            }
        }

        // Edge-to-edge video: fills the whole screen, centre-cropped by the cover matrix and
        // zoomed with the same pinch / double-tap / pan transform as the photo viewer. When the
        // clip is turned a quarter turn the view swaps its width and height and is rotated 90
        // degrees, so the video fills the frame upright.
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = zoom
                    scaleY = zoom
                    // Zoomed in: pan. At 1x: follow the swipe plus the slide-in of a new clip.
                    translationX = if (zoom > 1f) panX else dragX
                    translationY = panY
                },
            contentAlignment = Alignment.Center
        ) {
            val turned = quarterTurns % 2 == 1
            AndroidView(
                factory = {
                    textureView.apply { surfaceTextureListener = surfaceListener }
                },
                modifier = (if (turned) Modifier.requiredWidth(maxHeight).requiredHeight(maxWidth) else Modifier.fillMaxSize())
                    .graphicsLayer { rotationZ = 90f * quarterTurns }
            )
        }

        // Hand-over cover: the target poster sits over the TextureView for a beat after the
        // carousel swap so the live clip takes over without a blank frame.
        val cover = handover
        if (cover != null) {
            VideoPoster(
                video = cover,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                placeholder = avg
            )
        }

        // Unreadable clip: a quiet note over the dark backdrop so the screen is not silently black.
        if (playError) {
            Text(
                text = "Can't play this clip",
                color = colors.onInk.copy(alpha = 0.82f),
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.align(Alignment.Center)
            )
        }

        // Full-screen gesture layer: pinch to zoom, double-tap to toggle zoom, drag to pan while
        // zoomed, swipe left / right for the next / previous clip at 1x, tap to toggle the chrome.
        Box(
            Modifier
                .fillMaxSize()
                .onSizeChanged {
                    boxW = it.width
                    boxH = it.height
                }
                .pointerInput(current.id) {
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
                                // incremental zoom ratio since, clamped 1x..4x. Tracking the ratio
                                // explicitly keeps slow pinches steady - a small spread of 1.2x
                                // lands exactly on 1.2x instead of being lost.
                                if (!multi) {
                                    pinchStartZoom = zoom
                                    zoomAcc = 1f
                                }
                                multi = true
                                moved = true
                                dragSpring?.cancel()
                                dragSpring = null
                                dragX = 0f
                                zoomAcc *= event.calculateZoom()
                                val z = (pinchStartZoom * zoomAcc).coerceIn(1f, 4f)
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
                                } else if (moved) {
                                    // Axis lock on the first clear movement, so a diagonal pull
                                    // commits to either the carousel or the info sheet, never both.
                                    if (axis == 0) axis = if (abs(dx) > abs(dy)) 1 else 2
                                    if (axis == 1) {
                                        if (transitioning) {
                                            // Finger lands mid-slide: cancel the committed slide
                                            // and take the carousel over from wherever the clip is
                                            // on screen right now. v0.8.3 ignored the swipe here
                                            // until the slide finished, which made rapid swipes
                                            // feel stuck.
                                            transitionJob?.cancel()
                                            transitionJob = null
                                            transitioning = false
                                            handover = null
                                            inPlaceSwap = false
                                            enterDir = 0
                                        }
                                        // At 1x a horizontal drag pulls the clip 1:1 with the finger.
                                        dragSpring?.cancel()
                                        dragSpring = null
                                        dragX = (dragX + delta.x).coerceIn(-boxW.toFloat(), boxW.toFloat())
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
                                    zoom = 2f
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
                            val vx = runCatching { tracker.calculateVelocity().x }.getOrDefault(0f)
                            if (axis == 2) {
                                // Vertical swipe at 1x: up opens the floating info sheet, down
                                // closes it. Any horizontal offset springs back to centre.
                                dragSpring?.cancel()
                                dragSpring = null
                                if (dragX != 0f) {
                                    val start = dragX
                                    dragSpring = scope.launch {
                                        Animatable(start).animateTo(0f, FluidMotion.standard()) { dragX = value }
                                    }
                                }
                                if (dy < -110f) sheetOpen = true else if (dy > 110f && sheetOpen) sheetOpen = false
                            } else if (axis == 1) {
                                // Horizontal swipe: commit when the clip travelled a fifth of the
                                // screen (at least 64 dp) or was flicked faster than 600 dp/s; the
                                // flick velocity is carried into the exit slide so short, fast
                                // flicks still turn the page crisply. Otherwise spring back.
                                val commitDist = max(boxW * 0.20f, with(density) { 64.dp.toPx() })
                                val commitFling = with(density) { 600.dp.toPx() }
                                if (abs(dragX) > commitDist || abs(vx) > commitFling) {
                                    val dir = if (dragX < 0f || (dragX == 0f && vx < 0f)) 1 else -1
                                    val target = if (dir > 0) safeIndex + 1 else safeIndex - 1
                                    dragSpring?.cancel()
                                    dragSpring = null
                                    goTo(target, dir, vx)
                                } else {
                                    val start = dragX
                                    dragSpring?.cancel()
                                    dragSpring = scope.launch {
                                        Animatable(start).animateTo(0f, FluidMotion.standard()) {
                                            dragX = value
                                        }
                                    }
                                }
                            }
                        } else if (!transitioning) {
                            // A pinch or a pan while zoomed: drop any drag offset - but never
                            // while a slide is animating dragX, or the clip would flash to centre.
                            dragX = 0f
                        }
                    }
                }
        )

        // Top chrome, as in the approved player preview: pin on the left (holds the chrome open),
        // the clip name centred between pin and the round Esc button on the right (no back arrow).
        AnimatedVisibility(
            visible = chromeVisible && !confirmDelete,
            enter = fadeIn(FluidMotion.standard<Float>()),
            exit = fadeOut(FluidMotion.standard<Float>()),
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .viewerTopChrome()
                    .padding(start = 12.dp, end = 12.dp, top = 1.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RoundGlyphButton(
                    spec = spec,
                    backdrop = backdrop,
                    contentAverage = avg,
                    size = 43.dp,
                    active = pinned,
                    label = if (pinned) "Unpin controls" else "Pin controls",
                    glyph = { tint, sw -> drawPinGlyph(tint, sw, pinned) },
                    onClick = {
                        pinned = !pinned
                        chromeVisible = true
                        chromeTick++
                    }
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    // Clip name + counter/album in a glass pill: dark ink on the light glass stays
                    // readable over bright or dark video frames alike.
                    LiquidSurface(
                        modifier = Modifier.height(34.dp),
                        radius = 17.dp,
                        spec = spec,
                        backdrop = backdrop,
                        contentAverage = avg,
                        castShadow = false,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 2.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxHeight(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = current.title,
                                color = colors.ink,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = (safeIndex + 1).toString() + " / " + queue.size + "  \u00B7  " + current.album,
                                color = colors.inkSoft,
                                fontSize = 9.5.sp,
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
                    contentAverage = avg,
                    onClick = onDismiss,
                    size = 43.dp
                )
            }
        }

        // Zoom readout: the same small glass pill as the photo viewer, shown while zoomed past 1x.
        AnimatedVisibility(
            visible = zoom > 1.02f,
            enter = fadeIn(FluidMotion.standard<Float>()),
            exit = fadeOut(FluidMotion.standard<Float>()),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .viewerTopChrome()
                .padding(top = 52.dp)
        ) {
            LiquidSurface(
                modifier = Modifier.height(30.dp),
                radius = 15.dp,
                spec = spec,
                backdrop = backdrop,
                contentAverage = avg,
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

        // Player chrome, in the order of the approved player preview: controls live on a right
        // rail - rotate on top, the prev / play-pause / next transport capsule centred, the loop
        // toggle under it - and trash at the bottom just above the full-width scrub line, which
        // owns the bottom edge (elapsed time, played fill, draggable knob, clip length).
        val seekToFraction: (Float) -> Unit = { frac ->
            if (durationMs > 0L) {
                val target = (frac.coerceIn(0f, 1f) * durationMs).toLong()
                positionMs = target
                val p = player
                if (p != null) runCatching { p.seekTo(target.toInt()) }
            }
        }
        AnimatedVisibility(
            visible = chromeVisible && !confirmDelete,
            enter = fadeIn(FluidMotion.standard<Float>()),
            exit = fadeOut(FluidMotion.standard<Float>()),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .fillMaxHeight()
                        .viewerTopChrome()
                        .padding(top = 64.dp, bottom = 74.dp, end = 12.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Spacer balances the trash button so the middle group sits dead centre.
                    Spacer(Modifier.size(43.dp))
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Rotate: turns the clip a further 90 degrees (tap action, stays light).
                        RoundGlyphButton(
                            spec = spec,
                            backdrop = backdrop,
                            contentAverage = avg,
                            size = 43.dp,
                            label = "Rotate 90 degrees",
                            glyph = { tint, sw -> drawRotateGlyph(tint, sw) },
                            onClick = {
                                poke()
                                quarterTurns = (quarterTurns + 1) % 4
                            }
                        )
                        // Transport capsule: prev / play-pause / next grouped as one glass unit.
                        TransportCapsule(
                            spec = spec,
                            backdrop = backdrop,
                            contentAverage = avg,
                            playing = playing,
                            onPrev = { goTo(safeIndex - 1, -1, 0f) },
                            onPlay = togglePlay,
                            onNext = { goTo(safeIndex + 1, 1, 0f) }
                        )
                        // Loop: off -> all -> one.
                        RoundGlyphButton(
                            spec = spec,
                            backdrop = backdrop,
                            contentAverage = avg,
                            size = 43.dp,
                            active = loopMode != LoopMode.OFF,
                            label = "Loop",
                            glyph = { tint, sw -> drawLoopGlyph(tint, sw, one = loopMode == LoopMode.ONE) },
                            onClick = {
                                poke()
                                loopMode = loopMode.next()
                            }
                        )
                    }
                    // Trash: moves the current clip into FluidLens Trash (needs All files access).
                    RoundGlyphButton(
                        spec = spec,
                        backdrop = backdrop,
                        contentAverage = avg,
                        size = 43.dp,
                        label = "Move to trash",
                        glyph = { tint, sw -> drawTrashGlyph(tint, sw) },
                        onClick = {
                            poke()
                            if (allFilesGranted) confirmDelete = true else onRequestAllFiles()
                        }
                    )
                }
                // Bottom scrub line: elapsed | track + knob | length, full width under the rail.
                ScrubBar(
                    progressState = progressState,
                    positionMs = { positionMs },
                    durationMs = { durationMs },
                    onSeek = seekToFraction,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(bottom = viewerBottomInset() + 18.dp, start = 16.dp, end = 16.dp)
                )
            }
        }

        // Media info sheet: a floating glass card centred at the bottom, inset 10dp from the
        // screen edges and 75% of the screen tall, opened with a swipe up. It swallows touches
        // over its own area so the rail, transport capsule and scrub line behind the glass never
        // react, and a downward pull on the card closes it.
        MediaInfoSheet(
            info = mediaInfo,
            progress = sheetProgress,
            spec = spec,
            backdrop = backdrop,
            contentAverage = avg,
            onDragY = { dy -> sheetDrag = (sheetDrag + dy).coerceIn(0f, 260f) },
            onDragEnd = { dismiss ->
                sheetDrag = 0f
                if (dismiss) sheetOpen = false
            },
            onClose = {
                sheetDrag = 0f
                sheetOpen = false
            },
            dragY = { sheetDrag },
            modifier = Modifier.align(Alignment.BottomCenter)
        )

        // Trash confirmation: a solid light sheet over a dimmed scrim, never lost against the clip.
        TrashConfirmSheet(
            visible = confirmDelete,
            title = current.title,
            meta = current.album + "  \u00B7  " + current.durationLabel + "  \u00B7  " + current.date.toString(),
            onCancel = { confirmDelete = false },
            onConfirm = {
                val clip = current
                confirmDelete = false
                // Stop a slide-out in flight before the queue changes underneath it.
                transitionJob?.cancel()
                transitionJob = null
                transitioning = false
                runCatching { player?.pause() }
                playing = false
                enterDir = 0
                onTrash(listOf(clip.toFile()))
                queue.removeAll { it.id == clip.id }
                if (queue.isEmpty()) {
                    onDismiss()
                } else {
                    index = safeIndex.coerceAtMost(queue.lastIndex)
                    playing = true
                }
            },
            modifier = Modifier.fillMaxSize()
        ) {
            VideoPoster(
                video = current,
                contentDescription = null,
                modifier = it.squircle(16.dp),
                placeholder = avg
            )
        }
    }
}

/** Walks the context wrapper chain to find the Activity that owns the window. */
internal tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}


/** Transport capsule: previous, play / pause and next grouped as one vertical glass pill. */
@Composable
private fun TransportCapsule(
    spec: GlassSpec,
    backdrop: BackdropDraw?,
    contentAverage: Color,
    playing: Boolean,
    onPrev: () -> Unit,
    onPlay: () -> Unit,
    onNext: () -> Unit
) {
    LiquidSurface(
        modifier = Modifier.width(64.dp),
        radius = 32.dp,
        spec = spec,
        backdrop = backdrop,
        contentAverage = contentAverage,
        contentPadding = PaddingValues(5.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            CapsuleGlyphButton(glyph = { tint, sw -> drawBackGlyph(tint, sw) }, onClick = onPrev)
            RoundGlyphButton(
                spec = spec,
                backdrop = backdrop,
                contentAverage = contentAverage,
                size = 50.dp,
                label = if (playing) "Pause" else "Play",
                glyph = { tint, sw -> if (playing) drawPauseGlyph(tint, sw) else drawPlayGlyph(tint, sw) },
                onClick = onPlay
            )
            CapsuleGlyphButton(glyph = { tint, sw -> drawForwardGlyph(tint, sw) }, onClick = onNext)
        }
    }
}

/** Glyph-only tap target used inside the transport capsule (no second glass circle), spring press. */
@Composable
private fun CapsuleGlyphButton(
    glyph: DrawScope.(Color, Float) -> Unit,
    onClick: () -> Unit
) {
    val colors = LocalFluidColors.current
    val pop = remember { Animatable(1f) }
    val scope = rememberCoroutineScope()
    Box(
        modifier = Modifier
            .size(46.dp)
            .pointerInput(Unit) {
                detectTapGestures {
                    onClick()
                    scope.launch {
                        pop.snapTo(0.74f)
                        pop.animateTo(1f, spring(dampingRatio = 0.38f, stiffness = Spring.StiffnessMedium))
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            Modifier
                .size(46.dp * 0.44f)
                .graphicsLayer {
                    scaleX = pop.value
                    scaleY = pop.value
                }
        ) {
            glyph(colors.ink.copy(alpha = 0.72f), size.width * 0.095f)
        }
    }
}

/**
 * Bottom scrub line: elapsed time, the played fill with a draggable round knob, and the clip
 * length. The fill and knob read [progressState] in the draw phase only, so polling the player
 * never recomposes the bar; tap or drag anywhere on the track to seek.
 */
@Composable
private fun ScrubBar(
    progressState: State<Float>,
    positionMs: () -> Long,
    durationMs: () -> Long,
    onSeek: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val posText by remember { derivedStateOf { formatDuration((positionMs() / 1000L).toInt()) } }
    val durText by remember { derivedStateOf { formatDuration((durationMs() / 1000L).toInt()) } }
    var width by remember { mutableIntStateOf(0) }
    val labelStyle = TextStyle(
        color = Color.White,
        fontSize = 11.sp,
        fontWeight = FontWeight.ExtraBold,
        shadow = Shadow(Color.Black.copy(alpha = 0.6f), Offset(0f, 1f), 4f)
    )
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(text = posText, maxLines = 1, softWrap = false, style = labelStyle)
        Canvas(
            Modifier
                .weight(1f)
                .height(34.dp)
                .onSizeChanged { width = it.width }
                // TalkBack: announced as a progress bar; the range info is read when the
                // accessibility tree is built, so polling the player doesn't recompose the bar.
                .semantics {
                    contentDescription = "Playback position"
                    progressBarRangeInfo = ProgressBarRangeInfo(progressState.value.coerceIn(0f, 1f), 0f..1f)
                }
                .pointerInput(Unit) {
                    detectTapGestures { off -> if (width > 0) onSeek(off.x / width) }
                }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures(
                        onDragStart = { off -> if (width > 0) onSeek(off.x / width) },
                        onDragEnd = {},
                        onDragCancel = {}
                    ) { change, _ ->
                        if (width > 0) onSeek(change.position.x / width)
                        change.consume()
                    }
                }
        ) {
            val cy = size.height / 2f
            val trackH = 7.dp.toPx()
            val inset = trackH / 2f + 1.dp.toPx()
            val left = inset
            val right = size.width - inset
            // Base track.
            drawLine(
                color = Color.White.copy(alpha = 0.28f),
                start = Offset(left, cy),
                end = Offset(right, cy),
                strokeWidth = trackH,
                cap = StrokeCap.Round
            )
            val frac = progressState.value.coerceIn(0f, 1f)
            val x = left + (right - left) * frac
            // Played fill.
            if (x > left) {
                drawLine(
                    color = Color(0xFFFBF7F0),
                    start = Offset(left, cy),
                    end = Offset(x, cy),
                    strokeWidth = trackH,
                    cap = StrokeCap.Round
                )
            }
            // Knob.
            val kr = 12.dp.toPx()
            drawCircle(color = Color(0xFFBDB5AA), radius = kr, center = Offset(x, cy))
            drawCircle(color = Color(0xFFF3EDE4), radius = kr * 0.86f, center = Offset(x, cy))
        }
        Text(text = durText, maxLines = 1, softWrap = false, textAlign = TextAlign.End, style = labelStyle)
    }
}
