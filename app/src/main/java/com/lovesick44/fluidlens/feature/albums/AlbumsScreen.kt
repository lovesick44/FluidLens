@file:OptIn(ExperimentalFoundationApi::class)

package com.lovesick44.fluidlens.feature.albums

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.itemsIndexed as columnItemsIndexed
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import kotlin.math.hypot
import com.lovesick44.fluidlens.data.FolderOption
import com.lovesick44.fluidlens.data.GalleryFile
import com.lovesick44.fluidlens.data.GalleryPhoto
import com.lovesick44.fluidlens.data.GalleryVideo
import com.lovesick44.fluidlens.data.ToneStore
import com.lovesick44.fluidlens.data.brush
import com.lovesick44.fluidlens.data.parentFolderOf
import com.lovesick44.fluidlens.data.sceneBrush
import com.lovesick44.fluidlens.data.toFile
import com.lovesick44.fluidlens.theme.GlassSpec
import com.lovesick44.fluidlens.theme.LocalFluidColors
import com.lovesick44.fluidlens.theme.averageColors
import com.lovesick44.fluidlens.ui.glass.GalleryImage
import com.lovesick44.fluidlens.ui.glass.LiquidSurface
import com.lovesick44.fluidlens.ui.glass.LocalBackdropAnchored
import com.lovesick44.fluidlens.ui.glass.ScreenTopBar
import com.lovesick44.fluidlens.ui.glass.VideoPoster
import com.lovesick44.fluidlens.ui.glass.bottomContentInset
import com.lovesick44.fluidlens.ui.glass.drawCopyGlyph
import com.lovesick44.fluidlens.ui.glass.drawMergeGlyph
import com.lovesick44.fluidlens.ui.glass.drawMoveGlyph
import com.lovesick44.fluidlens.ui.glass.drawSelectAllGlyph
import com.lovesick44.fluidlens.ui.glass.drawTrashGlyph
import com.lovesick44.fluidlens.ui.glass.sceneBackdrop
import com.lovesick44.fluidlens.ui.glass.squircle
import com.lovesick44.fluidlens.ui.glass.topContentInset
import com.lovesick44.fluidlens.ui.kit.DestinationSheet
import com.lovesick44.fluidlens.ui.kit.EmptyNote
import com.lovesick44.fluidlens.ui.kit.FolderThumb
import com.lovesick44.fluidlens.ui.kit.MediaListRow
import com.lovesick44.fluidlens.ui.kit.SelectionAction
import com.lovesick44.fluidlens.ui.kit.SelectionIcon
import com.lovesick44.fluidlens.ui.kit.SelectionTopBar
import com.lovesick44.fluidlens.ui.kit.TextPromptSheet
import com.lovesick44.fluidlens.ui.kit.TopLayoutSheet
import com.lovesick44.fluidlens.ui.kit.TransferMode
import com.lovesick44.fluidlens.ui.kit.pinchColumns

/**
 * One album card: every real photo and every real video whose MediaStore bucket carries this
 * name, so folders that only hold videos show up too instead of silently disappearing.
 */
private data class AlbumCard(
    val name: String,
    val photos: List<GalleryPhoto>,
    val videos: List<GalleryVideo>
) {
    val count: Int get() = photos.size + videos.size
    /** First photo of the album, or null when the album only holds videos. */
    val coverPhoto: GalleryPhoto? get() = photos.firstOrNull()
    val coverVideo: GalleryVideo? get() = videos.firstOrNull()
    /** Palette tone key for the cover: the cover photo's URI, or the cover video's. */
    val coverKey: String get() = coverPhoto?.key ?: coverVideo?.key.orEmpty()
    /** Real folder on disk for this album (parent of its cover's file path). */
    val folder: String get() = parentFolderOf(coverPhoto?.path ?: coverVideo?.path ?: "")
    /** "3 photos  ·  2 videos" count line; video-only albums read "4 videos". */
    val countLabel: String
        get() {
            val parts = ArrayList<String>()
            if (photos.isNotEmpty()) {
                parts += photos.size.toString() + if (photos.size == 1) " photo" else " photos"
            }
            if (videos.isNotEmpty()) {
                parts += videos.size.toString() + if (videos.size == 1) " video" else " videos"
            }
            return parts.joinToString("  \u00B7  ")
        }
}

/**
 * Albums: 2-column cards built from the device's real gallery buckets, with a glass header
 * overlapping the cover's lower third and refracting it. Long-press selects cards; dragging a
 * selected card pulls a liquid bridge to its nearest selected neighbour, and releasing commits.
 */
@Composable
fun AlbumsScreen(
    photos: List<GalleryPhoto>,
    videos: List<GalleryVideo> = emptyList(),
    tones: ToneStore,
    spec: GlassSpec,
    modifier: Modifier = Modifier,
    onOpenAlbum: (String) -> Unit = {},
    onOpenTrash: () -> Unit = {},
    folders: List<FolderOption> = emptyList(),
    allFilesGranted: Boolean = false,
    onRequestAllFiles: () -> Unit = {},
    onTransferFolders: (List<String>, String, TransferMode) -> Unit = { _, _, _ -> },
    onMerge: (List<String>, String) -> Unit = { _, _ -> },
    onTrash: (List<GalleryFile>) -> Unit = {}
) {
    val colors = LocalFluidColors.current
    // Layout: grid or list, and the column count (1..5) chosen in the layout strip or by pinch;
    // the count applies to both modes, 1 column = classic single column of rows.
    var listMode by rememberSaveable { mutableStateOf(false) }
    var gridCols by rememberSaveable { mutableIntStateOf(2) }
    var layoutOpen by remember { mutableStateOf(false) }
    val topInset = topContentInset()
    val bottomInset = bottomContentInset()
    // Every bucket that holds a photo OR a video becomes an album, newest activity first, so
    // folders holding only clips (screen recordings, downloads, WhatsApp video) are listed too.
    val albums = remember(photos, videos) {
        val photoGroups = photos.groupBy { it.album }
        val videoGroups = videos.groupBy { it.album }
        val names = LinkedHashSet<String>()
        names += photoGroups.keys
        names += videoGroups.keys
        val newest = HashMap<String, LocalDate>()
        photos.forEach { p ->
            val d = newest[p.album]
            if (d == null || p.date > d) newest[p.album] = p.date
        }
        videos.forEach { v ->
            val d = newest[v.album]
            if (d == null || v.date > d) newest[v.album] = v.date
        }
        names.sortedByDescending { newest[it] ?: LocalDate.MIN }.map { name ->
            AlbumCard(name, photoGroups[name].orEmpty(), videoGroups[name].orEmpty())
        }
    }
    // Content average of one album: every photo and video tone it holds.
    val toneAvg: (AlbumCard) -> Color = { card ->
        averageColors(card.photos.map { tones[it.key].average } + card.videos.map { tones[it.key].average })
    }
    val selected = remember { mutableStateListOf<Int>() }
    val centers = remember { mutableStateMapOf<Int, Offset>() }
    var dragId by remember { mutableStateOf<Int?>(null) }
    var dragPos by remember { mutableStateOf(Offset.Zero) }
    val backdropColors = albums.map { toneAvg(it) }
    val backdrop = remember(backdropColors, colors.dark) { sceneBackdrop(sceneBrush(backdropColors, colors.dark)) }
    val libraryAvg = averageColors(backdropColors)
    val selecting = selected.isNotEmpty()
    // Back closes the open layout strip before it leaves the tab.
    BackHandler(enabled = layoutOpen && !selecting) { layoutOpen = false }
    // Real folder paths of the selected albums (sources for Move / Copy, inputs for Merge).
    val selectedFolders = albums.filter { selected.contains(it.name.hashCode()) }.map { it.folder }.filter { it.isNotEmpty() }
    var sheetMode by remember { mutableStateOf<TransferMode?>(null) }
    var mergePrompt by remember { mutableStateOf(false) }

    Box(modifier.fillMaxSize()) {
        // One grid for both modes: list rows fill gridCols columns too (1 = classic single
        // column), so the 1-5 column choice applies equally to Grid and List. Pinching the grid
        // changes the column count in both modes. Glass inside the scrolling grid (album
        // header strips, selection beads) samples its backdrop locally (LocalBackdropAnchored),
        // so it never re-runs AGSL / blur per scroll frame.
        CompositionLocalProvider(LocalBackdropAnchored provides false) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(gridCols),
            horizontalArrangement = Arrangement.spacedBy(if (listMode) 8.dp else 12.dp),
            verticalArrangement = Arrangement.spacedBy(if (listMode) 8.dp else 12.dp),
            contentPadding = PaddingValues(
                start = if (listMode) 10.dp else 14.dp,
                end = if (listMode) 10.dp else 14.dp,
                top = topInset,
                bottom = bottomInset
            ),
            modifier = Modifier
                .fillMaxSize()
                .pinchColumns(current = { gridCols }, onChange = { gridCols = it })
        ) {
            if (albums.isEmpty()) {
                item(key = "empty", span = { GridItemSpan(maxLineSpan) }) {
                    EmptyNote(
                        title = "No albums yet",
                        body = "Albums mirror the folders on this device. Once there are photos or videos in the gallery, each folder shows up here as a glass-framed card.",
                        spec = spec,
                        backdrop = backdrop,
                        contentAverage = colors.rimBase
                    )
                }
            }
            items(albums, key = { it.name }) { album ->
                val id = album.name.hashCode()
                val isSelected = selected.contains(id)
                val coverTone = tones[album.coverKey]
                val albumAvg = toneAvg(album)
                val toggle = {
                    if (isSelected) selected.remove(id)
                    else if (!selected.contains(id)) selected.add(id)
                }
                if (listMode) {
                    // List mode: compact rows laid out in gridCols columns (1 = classic rows).
                    MediaListRow(
                        model = album.coverPhoto?.uri ?: album.coverVideo?.uri,
                        isVideo = album.coverPhoto == null,
                        title = album.name,
                        meta = album.countLabel,
                        selected = isSelected,
                        placeholder = coverTone.average,
                        contentAverage = albumAvg,
                        spec = spec,
                        backdrop = backdrop,
                        onClick = {
                            if (selected.isEmpty()) onOpenAlbum(album.name) else toggle()
                        },
                        onLongClick = { toggle() }
                    )
                } else {
                    val interaction = remember(album.name) { MutableInteractionSource() }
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
                    // Cards: tall in 2 columns, near-square in 3-4, wider in 1 or 5 columns so a
                    // single album never fills the whole screen.
                    val cardAspect = when {
                        gridCols == 1 -> 1.5f
                        gridCols == 2 -> 0.84f
                        gridCols == 5 -> 1.05f
                        else -> 1f
                    }
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .aspectRatio(cardAspect)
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
                                    else toggle()
                                },
                                onLongClick = { toggle() }
                            )
                    ) {
                        // Cover: the album's newest photo, or its newest clip's poster frame when
                        // the folder only holds videos.
                        Box(
                            Modifier
                                .fillMaxSize()
                                .squircle(32.dp)
                        ) {
                            val coverPhoto = album.coverPhoto
                            val coverVideo = album.coverVideo
                            if (coverPhoto != null) {
                                GalleryImage(
                                    model = coverPhoto.uri,
                                    contentDescription = album.name,
                                    modifier = Modifier.fillMaxSize(),
                                    placeholder = coverTone.average,
                                    // Large album cover card: a sharper system thumbnail.
                                    thumbPx = 512
                                )
                            } else if (coverVideo != null) {
                                VideoPoster(
                                    video = coverVideo,
                                    contentDescription = album.name,
                                    modifier = Modifier.fillMaxSize(),
                                    placeholder = coverTone.average,
                                    thumbPx = 512
                                )
                            }
                        }
                        // Glass header overlapping the cover's lower third and refracting the cover.
                        LiquidSurface(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(start = 10.dp, end = 10.dp, bottom = 10.dp)
                                .fillMaxWidth()
                                .height(18.dp),
                            radius = 9.dp,
                            spec = spec,
                            backdrop = headerBackdrop,
                            contentAverage = albumAvg,
                            castShadow = false,
                            contentPadding = PaddingValues(horizontal = 8.dp)
                        ) {
                            Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = album.name,
                                    color = colors.ink,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = album.count.toString(),
                                    color = colors.inkSoft,
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1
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
        }
        }

        // Top bar: title pill + search / gear icon pills. While selecting, swaps to the
        // cancel-count pill plus floating round glyph buttons (all / merge / move / copy).
        if (selecting) {
            val ids = albums.map { it.name.hashCode() }
            val allSelected = ids.isNotEmpty() && ids.all { selected.contains(it) }
            val actions = ArrayList<SelectionAction>()
            actions += SelectionAction("All", active = allSelected, icon = SelectionIcon.SELECT_ALL) {
                if (allSelected) {
                    selected.clear()
                } else {
                    ids.forEach { if (!selected.contains(it)) selected.add(it) }
                }
            }
            if (selected.size >= 2) {
                actions += SelectionAction("Merge", icon = SelectionIcon.MERGE) { mergePrompt = true }
            }
            actions += SelectionAction("Move", icon = SelectionIcon.MOVE) {
                if (selected.isNotEmpty()) sheetMode = TransferMode.MOVE
            }
            actions += SelectionAction("Copy", icon = SelectionIcon.COPY) {
                if (selected.isNotEmpty()) sheetMode = TransferMode.COPY
            }
            actions += SelectionAction("Trash", icon = SelectionIcon.DELETE) {
                val files = albums.filter { selected.contains(it.name.hashCode()) }
                    .flatMap { card -> card.photos.map { it.toFile() } + card.videos.map { it.toFile() } }
                if (files.isNotEmpty()) {
                    selected.clear()
                    if (allFilesGranted) onTrash(files) else onRequestAllFiles()
                }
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
        } else if (!layoutOpen) {
            // The top bar steps aside while the layout strip is open: the strip takes its slot.
            // Top bar: title + album count, then only the layout picker. Trash lives on Home.
            ScreenTopBar(
                title = "Albums",
                subtitle = albums.size.toString() + " albums",
                spec = spec,
                backdrop = backdrop,
                contentAverage = libraryAvg,
                modifier = Modifier.align(Alignment.TopCenter),
                layoutActive = listMode || gridCols != 2,
                onLayout = { layoutOpen = !layoutOpen }
            )
        }

        // Layout strip: Grid / List mode plus 1-5 column presets, all in one line.
        TopLayoutSheet(
            visible = layoutOpen && !selecting,
            listMode = listMode,
            columns = gridCols,
            spec = spec,
            backdrop = backdrop,
            contentAverage = libraryAvg,
            onMode = { listMode = it },
            onColumns = { gridCols = it },
            onClose = { layoutOpen = false },
            modifier = Modifier.align(Alignment.TopCenter)
        )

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
                    val avg = albums.firstOrNull { it.name.hashCode() == active }?.let { toneAvg(it) }
                        ?: colors.rimBase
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
        val folderThumbs = remember(albums) {
            albums.mapNotNull { card ->
                val cover = card.coverPhoto?.uri ?: card.coverVideo?.uri
                if (card.folder.isNotEmpty() && cover != null) {
                    card.folder to FolderThumb(cover, isVideo = card.coverPhoto == null && card.coverVideo != null)
                } else null
            }.toMap()
        }
        val mode = sheetMode
        if (mode != null) {
            val sources = selectedFolders
            DestinationSheet(
                mode = mode,
                count = sources.size,
                folders = folders,
                thumbs = folderThumbs,
                unit = "photos",
                countUnit = "albums",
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
