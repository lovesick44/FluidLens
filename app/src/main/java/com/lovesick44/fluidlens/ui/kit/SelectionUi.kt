@file:OptIn(ExperimentalFoundationApi::class)

package com.lovesick44.fluidlens.ui.kit

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.request.videoFramePercent
import com.lovesick44.fluidlens.data.FolderOption
import com.lovesick44.fluidlens.data.GalleryOps
import com.lovesick44.fluidlens.data.MediaThumb
import com.lovesick44.fluidlens.theme.FluidMotion
import com.lovesick44.fluidlens.theme.GlassSpec
import com.lovesick44.fluidlens.theme.LocalFluidColors
import com.lovesick44.fluidlens.ui.glass.BackdropDraw
import com.lovesick44.fluidlens.ui.glass.GlassIconButton
import com.lovesick44.fluidlens.ui.glass.LiquidSurface
import com.lovesick44.fluidlens.ui.glass.LocalBackdropAnchored
import com.lovesick44.fluidlens.ui.glass.TILE_THUMB_PX
import com.lovesick44.fluidlens.ui.glass.drawAlbumsGlyph
import com.lovesick44.fluidlens.ui.glass.drawCheckGlyph
import com.lovesick44.fluidlens.ui.glass.drawCopyGlyph
import com.lovesick44.fluidlens.ui.glass.drawLockGlyph
import com.lovesick44.fluidlens.ui.glass.drawMergeGlyph
import com.lovesick44.fluidlens.ui.glass.drawMoveGlyph
import com.lovesick44.fluidlens.ui.glass.drawPlusGlyph
import com.lovesick44.fluidlens.ui.glass.drawSearchGlyph
import com.lovesick44.fluidlens.ui.glass.drawSelectAllGlyph
import com.lovesick44.fluidlens.ui.glass.drawTrashGlyph
import com.lovesick44.fluidlens.ui.glass.squircle
import com.lovesick44.fluidlens.ui.glass.squirclePath
import com.lovesick44.fluidlens.ui.glass.topContentInset
import kotlinx.coroutines.launch

/**
 * Round glass "Esc" button that closes Trash, Search and Settings. It sits at the RIGHT end of
 * those headers (plain word instead of a back chevron); the system Back gesture still works too.
 */
@Composable
fun EscButton(
    spec: GlassSpec,
    backdrop: BackdropDraw?,
    contentAverage: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp
) {
    val colors = LocalFluidColors.current
    // exponent = 2 turns the superellipse into an exact circle, so the Esc button is truly round;
    // the label fills the surface and centres on its line box (no font padding offset).
    LiquidSurface(
        modifier = modifier
            .size(size)
            .semantics {
                contentDescription = "Close"
                role = Role.Button
            },
        radius = size / 2,
        spec = spec,
        backdrop = backdrop,
        contentAverage = contentAverage,
        surfaceTint = colors.backdropDeep.copy(alpha = 0.68f),
        castShadow = false,
        onClick = onClick,
        contentPadding = PaddingValues(0.dp),
        exponent = 2f
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                text = "Esc",
                maxLines = 1,
                softWrap = false,
                style = TextStyle(
                    color = colors.ink,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    lineHeight = 11.sp,
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                    lineHeightStyle = LineHeightStyle(
                        alignment = LineHeightStyle.Alignment.Center,
                        trim = LineHeightStyle.Trim.Both
                    )
                )
            )
        }
    }
}


/** Which real disk operation the destination picker will run. */
enum class TransferMode { MOVE, COPY }

/**
 * One action pill in [SelectionTopBar]: a short readable label ("All", "Merge", "Move", "Copy",
 * "Trash" ...) and its tap handler. Labelled instead of glyph-only so the action is obvious
 * before tapping; [active] marks a toggle that is currently on (e.g. All when everything is
 * selected).
 */
/** Draw glyph used by an icon-only selection-bar action (no text label in the bar). */
enum class SelectionIcon { SELECT_ALL, MOVE, COPY, MERGE, DELETE }

class SelectionAction(
    val label: String,
    val active: Boolean = false,
    val icon: SelectionIcon? = null,
    val onClick: () -> Unit
)

/**
 * Round floating glass button with a single drawn glyph and no text label. Used for selection
 * actions, sheet controls, the slideshow toggle and the player's playlist buttons.
 */
@Composable
fun RoundGlyphButton(
    spec: GlassSpec,
    backdrop: BackdropDraw?,
    contentAverage: Color,
    glyph: DrawScope.(Color, Float) -> Unit,
    onClick: () -> Unit,
    /** Spoken label for TalkBack; these buttons are glyph-only. */
    label: String,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    active: Boolean = false
) {
    val colors = LocalFluidColors.current
    // Selected controls keep a dark, readable fill in both themes; inactive controls get a quiet frost.
    val tint = if (active) colors.onControlFill else colors.ink
    val surfaceTintTarget = if (active) {
        colors.controlFill.copy(alpha = 0.92f)
    } else {
        colors.backdropDeep.copy(alpha = 0.72f)
    }
    // Feedback that works on every platform: the glyph springs on every press, and springs harder
    // with a smooth ink change whenever "active" flips (pin, loop, auto-next, slideshow).
    val pop = remember { Animatable(1f) }
    val scope = rememberCoroutineScope()
    var firstToggle by remember { mutableStateOf(true) }
    LaunchedEffect(active) {
        if (firstToggle) {
            firstToggle = false
        } else {
            pop.snapTo(0.55f)
            pop.animateTo(1f, FluidMotion.pop())
        }
    }
    val tintAnim by animateColorAsState(
        targetValue = tint,
        animationSpec = FluidMotion.standard<Color>(),
        label = "glyphTint"
    )
    val surfaceTint by animateColorAsState(
        targetValue = surfaceTintTarget,
        animationSpec = FluidMotion.standard<Color>(),
        label = "glyphSurfaceTint"
    )
    LiquidSurface(
        modifier = modifier
            .size(size)
            .semantics {
                contentDescription = label
                if (active) stateDescription = "On" else stateDescription = "Off"
                role = Role.Button
            },
        radius = size / 2,
        spec = spec,
        backdrop = backdrop,
        contentAverage = contentAverage,
        surfaceTint = surfaceTint,
        castShadow = false,
        onClick = {
            onClick()
            scope.launch {
                pop.snapTo(0.78f)
                pop.animateTo(1f, FluidMotion.pop())
            }
        }
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Canvas(
                Modifier
                    .size(size * 0.44f)
                    .graphicsLayer {
                        scaleX = pop.value
                        scaleY = pop.value
                    }
            ) {
                glyph(tintAnim, this.size.width * 0.095f)
            }
        }
    }
}

/**
 * Replaces [com.lovesick44.fluidlens.ui.glass.ScreenTopBar] while items are selected: a small
 * glass pill on the left with a cross glyph and the count (tap to clear the selection), then
 * labelled glass action pills on the right (All / Merge / Move / Copy / Trash ...), so it is
 * clear which button does what. The action row scrolls horizontally if a narrow screen needs it,
 * so it always stays a single line.
 */
@Composable
fun SelectionTopBar(
    count: Int,
    actions: List<SelectionAction>,
    spec: GlassSpec,
    backdrop: BackdropDraw?,
    contentAverage: Color,
    modifier: Modifier = Modifier,
    onCancel: () -> Unit
) {
    val colors = LocalFluidColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = 10.dp, end = 10.dp, top = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Check-count pill: check glyph + number. Every control in this bar is 36dp tall so the
        // pill, the round icon buttons and Esc read as one equal row.
        LiquidSurface(
            modifier = Modifier.height(36.dp),
            radius = 18.dp,
            spec = spec,
            backdrop = backdrop,
            contentAverage = contentAverage,
            surfaceTint = colors.backdropDeep.copy(alpha = 0.72f),
            castShadow = false,
            contentPadding = PaddingValues(horizontal = 12.dp)
        ) {
            Row(Modifier.fillMaxHeight(), verticalAlignment = Alignment.CenterVertically) {
                Canvas(Modifier.size(13.dp)) {
                    drawCheckGlyph(colors.ink, 2.1.dp.toPx())
                }
                Spacer(Modifier.width(5.dp))
                Text(
                    text = count.toString(),
                    color = colors.ink,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
        Spacer(Modifier.weight(1f))
        // The action strip scrolls sideways: keep its glass local (LocalBackdropAnchored) so the
        // lens is not re-run per frame while scrolling it.
        CompositionLocalProvider(LocalBackdropAnchored provides false) {
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            actions.forEach { action ->
                val icon = action.icon
                if (icon != null) {
                    val glyph: DrawScope.(Color, Float) -> Unit = when (icon) {
                        SelectionIcon.SELECT_ALL -> { tint, sw -> drawSelectAllGlyph(tint, sw) }
                        SelectionIcon.MOVE -> { tint, sw -> drawMoveGlyph(tint, sw) }
                        SelectionIcon.COPY -> { tint, sw -> drawCopyGlyph(tint, sw) }
                        SelectionIcon.MERGE -> { tint, sw -> drawMergeGlyph(tint, sw) }
                        SelectionIcon.DELETE -> { tint, sw -> drawTrashGlyph(tint, sw) }
                    }
                    RoundGlyphButton(
                        spec = spec,
                        backdrop = backdrop,
                        contentAverage = contentAverage,
                        glyph = glyph,
                        onClick = action.onClick,
                        label = action.label,
                        size = 36.dp,
                        active = action.active
                    )
                } else {
                    LiquidSurface(
                        modifier = Modifier.height(36.dp),
                        radius = 18.dp,
                        spec = spec,
                        backdrop = backdrop,
                        contentAverage = contentAverage,
                        surfaceTint = if (action.active) {
                            colors.controlFill.copy(alpha = 0.92f)
                        } else {
                            colors.backdropDeep.copy(alpha = 0.72f)
                        },
                        castShadow = false,
                        onClick = action.onClick,
                        contentPadding = PaddingValues(horizontal = 12.dp)
                    ) {
                        Box(Modifier.fillMaxHeight(), contentAlignment = Alignment.Center) {
                            Text(
                                text = action.label,
                                color = if (action.active) colors.onControlFill else colors.ink,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }
        }
        // Esc is always pinned to the far right, same 36dp as the icon buttons.
        EscButton(
            spec = spec,
            backdrop = backdrop,
            contentAverage = contentAverage,
            onClick = onCancel,
            size = 36.dp
        )
    }
}

/** Small glass drop with a check stroke, shown on selected tiles / cards. */
@Composable
fun GlassCheckBead(
    spec: GlassSpec,
    backdrop: BackdropDraw?,
    contentAverage: Color,
    modifier: Modifier = Modifier
) {
    val colors = LocalFluidColors.current
    LiquidSurface(
        modifier = modifier.size(26.dp),
        radius = 13.dp,
        spec = spec,
        backdrop = backdrop,
        contentAverage = contentAverage,
        castShadow = false
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Canvas(Modifier.size(13.dp)) {
                drawCheckGlyph(colors.ink, 2.2.dp.toPx())
            }
        }
    }
}

/** Full-screen dim behind a bottom sheet. */
@Composable
private fun SheetScrim(onDismiss: () -> Unit) {
    val colors = LocalFluidColors.current
    Box(
        Modifier
            .fillMaxSize()
            .background(colors.scrim)
            .combinedClickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
    )
}

/**
 * Destination folder picker for real copy / move: dim scrim, then a glass sheet with a folder
 * search capsule, an inline "new folder under Pictures" field, the all-files-access note when
 * that permission is still off, and the list of destination folders.
 */
/** Cover thumbnail (photo uri or video frame) for a destination folder tile. */
data class FolderThumb(val model: Any?, val isVideo: Boolean = false)

@Composable
fun DestinationSheet(
    mode: TransferMode,
    count: Int,
    folders: List<FolderOption>,
    excludedPaths: Set<String>,
    unit: String = "photos",
    countUnit: String = unit,
    thumbs: Map<String, FolderThumb> = emptyMap(),
    allFilesGranted: Boolean,
    onRequestAllFiles: () -> Unit,
    spec: GlassSpec,
    backdrop: BackdropDraw?,
    contentAverage: Color,
    onPick: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalFluidColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    var creating by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }

    BackHandler(onBack = onDismiss)

    val options = remember(folders, excludedPaths) { folders.filter { it.path !in excludedPaths } }
    val filtered = remember(options, query) {
        val t = query.trim().lowercase()
        if (t.isEmpty()) options else options.filter {
            it.name.lowercase().contains(t) || it.path.lowercase().contains(t)
        }
    }
    Box(Modifier.fillMaxSize()) {
        SheetScrim(onDismiss)
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                // Sit clear of the floating dock (72dp tall + 14dp gap above the navigation bar).
                .padding(bottom = 92.dp)
                .padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            LiquidSurface(
                modifier = Modifier.fillMaxWidth(),
                radius = 34.dp,
                spec = spec,
                backdrop = backdrop,
                contentAverage = contentAverage,
                contentPadding = PaddingValues(18.dp)
            ) {
                Column(Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Canvas(Modifier.size(20.dp)) {
                            val sw = this.size.width * 0.095f
                            if (mode == TransferMode.MOVE) drawMoveGlyph(colors.ink, sw) else drawCopyGlyph(colors.ink, sw)
                        }
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = if (mode == TransferMode.MOVE) "Move to" else "Copy to",
                            color = colors.ink,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = count.toString() + " " + countUnit,
                            color = colors.inkSoft,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            modifier = Modifier.weight(1f)
                        )
                        EscButton(
                            spec = spec,
                            backdrop = backdrop,
                            contentAverage = contentAverage,
                            onClick = onDismiss,
                            size = 36.dp
                        )
                    }

                    if (!allFilesGranted) {
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Turn on All files access so FluidLens can write into your folders.",
                                color = colors.inkSoft,
                                fontSize = 11.sp,
                                lineHeight = 15.sp,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(10.dp))
                            RoundGlyphButton(
                                spec = spec,
                                backdrop = backdrop,
                                contentAverage = contentAverage,
                                size = 44.dp,
                                label = "Allow all files access",
                                glyph = { tint, sw -> drawLockGlyph(tint, sw) },
                                onClick = onRequestAllFiles
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    // Search capsule over the folder list, with a round "+" button for a new folder.
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        LiquidSurface(
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp),
                            radius = 23.dp,
                            spec = spec,
                            backdrop = backdrop,
                            contentAverage = contentAverage,
                            castShadow = false,
                            contentPadding = PaddingValues(horizontal = 16.dp)
                        ) {
                            Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                                Canvas(Modifier.size(16.dp)) {
                                    drawSearchGlyph(colors.ink.copy(alpha = 0.65f), 1.8.dp.toPx())
                                }
                                Spacer(Modifier.width(9.dp))
                                Box(Modifier.weight(1f)) {
                                    if (query.isEmpty()) {
                                        Text(
                                            text = "Search folders",
                                            color = colors.inkSoft,
                                            fontSize = 14.sp,
                                            maxLines = 1
                                        )
                                    }
                                    BasicTextField(
                                        value = query,
                                        onValueChange = { query = it },
                                        singleLine = true,
                                        textStyle = TextStyle(
                                            color = colors.ink,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Medium
                                        ),
                                        cursorBrush = SolidColor(colors.ink),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                        RoundGlyphButton(
                            spec = spec,
                            backdrop = backdrop,
                            contentAverage = contentAverage,
                            active = creating,
                            label = if (creating) "Cancel new folder" else "New folder",
                            glyph = { tint, sw -> drawPlusGlyph(tint, sw) },
                            onClick = {
                                if (creating) {
                                    creating = false
                                    newName = ""
                                } else {
                                    creating = true
                                }
                            }
                        )
                    }

                    Spacer(Modifier.height(10.dp))
                    // New folder under Pictures, inline: name field with round tick / cross buttons.
                    if (creating) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            LiquidSurface(
                                modifier = Modifier.weight(1f).height(46.dp),
                                radius = 23.dp,
                                spec = spec,
                                backdrop = backdrop,
                                contentAverage = contentAverage,
                                castShadow = false,
                                contentPadding = PaddingValues(horizontal = 16.dp)
                            ) {
                                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.CenterStart) {
                                    if (newName.isEmpty()) {
                                        Text(
                                            text = "Folder name",
                                            color = colors.inkSoft,
                                            fontSize = 14.sp,
                                            maxLines = 1
                                        )
                                    }
                                    BasicTextField(
                                        value = newName,
                                        onValueChange = { newName = it },
                                        singleLine = true,
                                        textStyle = TextStyle(
                                            color = colors.ink,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Medium
                                        ),
                                        cursorBrush = SolidColor(colors.ink),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                            Spacer(Modifier.width(8.dp))
                            RoundGlyphButton(
                                spec = spec,
                                backdrop = backdrop,
                                contentAverage = contentAverage,
                                active = newName.isNotBlank() && !busy,
                                label = "Create folder",
                                glyph = { tint, sw -> drawCheckGlyph(tint, sw) },
                                onClick = {
                                    if (newName.isNotBlank() && !busy) {
                                        busy = true
                                        val wanted = newName
                                        scope.launch {
                                            val path = GalleryOps.createFolderUnderPictures(wanted)
                                            busy = false
                                            if (path == null) {
                                                Toast.makeText(context, "Could not create folder", Toast.LENGTH_SHORT).show()
                                            } else {
                                                newName = ""
                                                creating = false
                                                onPick(path)
                                            }
                                        }
                                    }
                                }
                            )
                            Spacer(Modifier.width(8.dp))
                            EscButton(
                                spec = spec,
                                backdrop = backdrop,
                                contentAverage = contentAverage,
                                onClick = { creating = false; newName = "" }
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    // 3x3 folder grid by default: cover thumbnail, name, count. Each tile is a
                    // glass bead, so the scrolling grid samples its backdrop locally
                    // (LocalBackdropAnchored) instead of re-running the lens per frame.
                    CompositionLocalProvider(LocalBackdropAnchored provides false) {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 300.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (filtered.isEmpty()) {
                            item(key = "none", span = { GridItemSpan(3) }) {
                                Text(
                                    text = if (options.isEmpty()) "No folders yet. Create one under Pictures." else "No folders match \"" + query + "\"",
                                    color = colors.inkSoft,
                                    fontSize = 13.sp,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp)
                                )
                            }
                        }
                        gridItems(filtered, key = { it.path }) { folder ->
                            val thumb = thumbs[folder.path]
                            LiquidSurface(
                                modifier = Modifier.fillMaxWidth(),
                                radius = 16.dp,
                                spec = spec,
                                backdrop = backdrop,
                                contentAverage = contentAverage,
                                castShadow = false,
                                onClick = { onPick(folder.path) },
                                contentPadding = PaddingValues(5.dp)
                            ) {
                                Column(Modifier.fillMaxWidth()) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(1f)
                                            .squircle(12.dp)
                                            .background(colors.ink.copy(alpha = 0.06f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (thumb != null && thumb.model != null) {
                                            // Content Uris load a small system thumbnail via MediaThumb;
                                            // File models keep the plain Coil decoders.
                                            val m = thumb.model
                                            val fast = if (m is Uri) MediaThumb(m, TILE_THUMB_PX, thumb.isVideo) else null
                                            val request = ImageRequest.Builder(context)
                                                .data(fast ?: m)
                                                .apply { if (thumb.isVideo && fast == null) videoFramePercent(0.25) }
                                                .crossfade(false)
                                                .build()
                                            AsyncImage(
                                                model = request,
                                                contentDescription = folder.name,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize().squircle(12.dp)
                                            )
                                        } else {
                                            Canvas(Modifier.size(28.dp)) {
                                                drawAlbumsGlyph(colors.inkSoft, this.size.width * 0.09f)
                                            }
                                        }
                                    }
                                    Spacer(Modifier.height(5.dp))
                                    Text(
                                        text = folder.name,
                                        color = colors.ink,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 2.dp)
                                    )
                                    Text(
                                        text = if (folder.count == 0) "empty" else folder.count.toString() + " " + unit,
                                        color = colors.inkSoft,
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                    }
                }
            }
        }
    }
}

/**
 * Small glass prompt sheet with one text field (used for the merge folder name): a glyph and a
 * short title, the name capsule, then two floating round buttons (cross = cancel, tick = go).
 */
@Composable
fun TextPromptSheet(
    glyph: DrawScope.(Color, Float) -> Unit,
    title: String,
    initial: String,
    spec: GlassSpec,
    backdrop: BackdropDraw?,
    contentAverage: Color,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalFluidColors.current
    var text by remember { mutableStateOf(initial) }

    BackHandler(onBack = onDismiss)

    Box(Modifier.fillMaxSize()) {
        SheetScrim(onDismiss)
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                // Sit clear of the floating dock (72dp tall + 14dp gap above the navigation bar).
                .padding(bottom = 92.dp)
                .padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            LiquidSurface(
                modifier = Modifier.fillMaxWidth(),
                radius = 34.dp,
                spec = spec,
                backdrop = backdrop,
                contentAverage = contentAverage,
                contentPadding = PaddingValues(18.dp)
            ) {
                Column(Modifier.fillMaxWidth()) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Canvas(Modifier.size(20.dp)) {
                            glyph(colors.ink, this.size.width * 0.095f)
                        }
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = title,
                            color = colors.ink,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            modifier = Modifier.weight(1f)
                        )
                        EscButton(
                            spec = spec,
                            backdrop = backdrop,
                            contentAverage = contentAverage,
                            onClick = onDismiss,
                            size = 36.dp
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    LiquidSurface(
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                        radius = 25.dp,
                        spec = spec,
                        backdrop = backdrop,
                        contentAverage = contentAverage,
                        castShadow = false,
                        contentPadding = PaddingValues(horizontal = 18.dp)
                    ) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.CenterStart) {
                            BasicTextField(
                                value = text,
                                onValueChange = { text = it },
                                singleLine = true,
                                textStyle = TextStyle(
                                    color = colors.ink,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                cursorBrush = SolidColor(colors.ink),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        EscButton(
                            spec = spec,
                            backdrop = backdrop,
                            contentAverage = contentAverage,
                            onClick = onDismiss,
                            size = 48.dp
                        )
                        RoundGlyphButton(
                            spec = spec,
                            backdrop = backdrop,
                            contentAverage = contentAverage,
                            size = 48.dp,
                            label = "Confirm",
                            glyph = { tint, sw -> drawCheckGlyph(tint, sw) },
                            onClick = { onConfirm(text) }
                        )
                    }
                }
            }
        }
    }
}

/**
 * One option in a [TopChipSheet]: a glass pill chip tinted with [average]. The tap handler stays
 * the last parameter so callers can keep passing it as a trailing lambda.
 *
 * [glyph] draws a small code-drawn icon inside the chip: before the label when there is one
 * (subtitle tracks), or on its own when [label] is blank (the subtitles-off chip). [description]
 * is the spoken name when the chip is icon-only or its label is too short to say what it does
 * on its own (speeds, aspect ratios); when null the chip is read through its label.
 */
class ChipOption(
    val label: String,
    val selected: Boolean,
    val average: Color,
    val glyph: (DrawScope.(Color, Float) -> Unit)? = null,
    val description: String? = null,
    val onClick: () -> Unit
)

/**
 * Single-row option strip that swallows the top bar while a picker is open: the top bar hides,
 * these glass pills slide into its slot (one line only, never a second row under the bar) and
 * the round close button pinned on the right brings the bar back. Used by the sort and filter
 * pickers on Pics, Videos and Albums and by the player's Speed / Aspect / Subtitles strip; the
 * chosen chip carries a tick. The chips scroll sideways when there are more than fit, the close
 * button always stays in reach.
 */
@Composable
fun TopChipSheet(
    visible: Boolean,
    chips: List<ChipOption>,
    spec: GlassSpec,
    backdrop: BackdropDraw?,
    contentAverage: Color,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalFluidColors.current
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(FluidMotion.standard<Float>()) +
            slideInVertically(animationSpec = FluidMotion.pour<IntOffset>()) { -it / 2 },
        exit = fadeOut(FluidMotion.standard<Float>()) +
            slideOutVertically(animationSpec = FluidMotion.standard<IntOffset>()) { -it / 2 },
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(start = 10.dp, end = 10.dp, top = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Chips scroll sideways as glass beads: keep their backdrop local (LocalBackdropAnchored).
            CompositionLocalProvider(LocalBackdropAnchored provides false) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                chips.forEach { chip ->
                    val iconOnly = chip.label.isEmpty()
                    val spoken = chip.description
                    LiquidSurface(
                        modifier = Modifier
                            .height(40.dp)
                            .then(
                                if (spoken != null) {
                                    Modifier.semantics {
                                        contentDescription = spoken
                                        stateDescription = if (chip.selected) "Selected" else "Not selected"
                                    }
                                } else Modifier
                            ),
                        radius = 20.dp,
                        spec = spec,
                        backdrop = backdrop,
                        contentAverage = chip.average,
                        surfaceTint = if (chip.selected) {
                            colors.controlFill.copy(alpha = 0.92f)
                        } else {
                            colors.backdropDeep.copy(alpha = 0.72f)
                        },
                        castShadow = false,
                        onClick = chip.onClick,
                        contentPadding = PaddingValues(horizontal = if (iconOnly) 10.dp else 12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxHeight(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            val chipInk = if (chip.selected) colors.onControlFill else colors.ink
                            if (chip.selected) {
                                Canvas(Modifier.size(10.dp)) {
                                    drawCheckGlyph(chipInk, this.size.width * 0.16f)
                                }
                            }
                            val glyph = chip.glyph
                            if (glyph != null) {
                                Canvas(Modifier.size(if (iconOnly) 18.dp else 15.dp)) {
                                    glyph(chipInk, this.size.width * (if (iconOnly) 0.085f else 0.10f))
                                }
                            }
                            if (!iconOnly) {
                                Text(
                                    text = chip.label,
                                    color = chipInk,
                                    fontSize = 11.5.sp,
                                    fontWeight = if (chip.selected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }
            }
            Spacer(Modifier.width(6.dp))
            EscButton(
                spec = spec,
                backdrop = backdrop,
                contentAverage = contentAverage,
                onClick = onClose
            )
        }
    }
}

/**
 * Solid theme-matched confirmation sheet shown after tapping the trash circle in a viewer. Unlike
 * the floating glass chrome around it, the sheet itself is opaque - a squircle card with crisp
 * text sitting on a dimmed scrim - so the destructive choice is unmistakable and never lost
 * against the photo or clip underneath. [thumb] draws the item preview inside the rounded slot,
 * [title] names the item and [meta] is one supporting line. Cancel keeps the item; Move to trash
 * moves it into FluidLens Trash, from where it can be restored from the bin on Home.
 */
@Composable
fun TrashConfirmSheet(
    visible: Boolean,
    title: String,
    meta: String,
    onCancel: () -> Unit,
    onConfirm: () -> Unit,
    heading: String = "Move to trash?",
    body: String = "It moves to FluidLens Trash. Nothing is erased from the phone, and you can restore it any time from the bin on Home.",
    confirmLabel: String = "Move to trash",
    modifier: Modifier = Modifier,
    thumb: (@Composable (Modifier) -> Unit)? = null
) {
    val colors = LocalFluidColors.current
    val ink = colors.ink
    val inkSoft = colors.inkSoft
    val sheetBrush = remember(colors.backdrop, colors.backdropDeep) {
        Brush.verticalGradient(listOf(colors.backdrop, colors.backdropDeep))
    }
    // Back closes the sheet instead of leaving the viewer behind it.
    BackHandler(enabled = visible) { onCancel() }
    Box(modifier) {
        // Dimmed scrim: swallows every touch so the viewer underneath stays put while deciding.
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(FluidMotion.standard<Float>()),
            exit = fadeOut(FluidMotion.standard<Float>())
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(colors.scrim)
                    .combinedClickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onCancel
                    )
            )
        }
        AnimatedVisibility(
            visible = visible,
            enter = slideInVertically(animationSpec = FluidMotion.pour<IntOffset>()) { it } +
                fadeIn(FluidMotion.standard<Float>()),
            exit = slideOutVertically(animationSpec = FluidMotion.standard<IntOffset>()) { it } +
                fadeOut(FluidMotion.standard<Float>()),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 12.dp)
                    .padding(bottom = 12.dp)
                    .squircle(32.dp)
                    .background(sheetBrush)
                    .padding(horizontal = 20.dp)
                    .padding(top = 12.dp, bottom = 18.dp)
            ) {
                // Grabber.
                Box(
                    Modifier
                        .align(Alignment.CenterHorizontally)
                        .width(38.dp)
                        .height(4.dp)
                        .squircle(2.dp)
                        .background(ink.copy(alpha = 0.20f))
                )
                Spacer(Modifier.height(16.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (thumb != null) {
                        Box(
                            Modifier
                                .size(58.dp)
                                .squircle(16.dp)
                                .background(ink.copy(alpha = 0.08f))
                        ) {
                            thumb(Modifier.fillMaxSize())
                        }
                        Spacer(Modifier.width(12.dp))
                    }
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = heading,
                            color = ink,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = title,
                            color = ink,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (meta.isNotEmpty()) {
                            Spacer(Modifier.height(1.dp))
                            Text(
                                text = meta,
                                color = inkSoft,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    text = body,
                    color = inkSoft,
                    fontSize = 11.5.sp,
                    lineHeight = 16.sp
                )
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LiquidSurface(
                        modifier = Modifier.weight(1f).height(44.dp),
                        radius = 22.dp,
                        exponent = 2f,
                        castShadow = false,
                        onClick = onCancel
                    ) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("Cancel", color = ink, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                        }
                    }
                    LiquidSurface(
                        modifier = Modifier.weight(1f).height(44.dp),
                        radius = 22.dp,
                        exponent = 2f,
                        castShadow = false,
                        contentAverage = ink,
                        onClick = onConfirm
                    ) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Canvas(Modifier.matchParentSize()) {
                                drawPath(
                                    squirclePath(size, size.height / 2f, 2f),
                                    ink.copy(alpha = 0.82f)
                                )
                            }
                            Text(
                                text = confirmLabel,
                                color = colors.onInk,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}
