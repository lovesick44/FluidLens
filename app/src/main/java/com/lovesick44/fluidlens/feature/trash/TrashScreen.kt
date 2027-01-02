@file:OptIn(ExperimentalFoundationApi::class)

package com.lovesick44.fluidlens.feature.trash

import android.widget.Toast
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.request.videoFramePercent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.lovesick44.fluidlens.data.TrashItem
import com.lovesick44.fluidlens.data.TrashStore
import com.lovesick44.fluidlens.data.sceneBrush
import com.lovesick44.fluidlens.theme.FluidMotion
import com.lovesick44.fluidlens.theme.GlassSpec
import com.lovesick44.fluidlens.theme.LocalFluidColors
import com.lovesick44.fluidlens.ui.glass.BackdropDraw
import com.lovesick44.fluidlens.ui.glass.LiquidSurface
import com.lovesick44.fluidlens.ui.glass.bottomContentInset
import com.lovesick44.fluidlens.ui.glass.drawCheckGlyph
import com.lovesick44.fluidlens.ui.glass.drawGridGlyph
import com.lovesick44.fluidlens.ui.glass.drawListGlyph
import com.lovesick44.fluidlens.ui.glass.drawRestoreGlyph
import com.lovesick44.fluidlens.ui.glass.drawSelectAllGlyph
import com.lovesick44.fluidlens.ui.glass.drawTrashGlyph
import com.lovesick44.fluidlens.ui.glass.sceneBackdrop
import com.lovesick44.fluidlens.ui.glass.squircle
import com.lovesick44.fluidlens.ui.glass.topContentInset
import com.lovesick44.fluidlens.ui.kit.EscButton
import com.lovesick44.fluidlens.ui.kit.RoundGlyphButton
import com.lovesick44.fluidlens.ui.kit.TrashConfirmSheet

/** What the forever-delete sheet will remove: specific ids, or everything when [all] is true. */
private data class TrashPending(val ids: List<String>, val all: Boolean)

/**
 * Trash page (revamped): "Trash - N items" capsule on the left and a round Esc button on the
 * RIGHT. A toolbar offers list / grid view, select all, restore (round arrow glyph) and delete
 * (bin glyph) as icon buttons - no text pills, no notes, no hint paragraphs. Tap rows or tiles
 * to pick them; restore returns files to their folder, delete asks once in the solid light sheet
 * and then removes them from the phone. Select all + delete empties the trash.
 */
@Composable
fun TrashScreen(
    spec: GlassSpec,
    onBack: () -> Unit,
    onChanged: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalFluidColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    // The trash index is a file on disk: read it on IO and only show "Trash is empty" once the
    // first read has actually finished (so a slow disk never flashes an empty state).
    var items by remember { mutableStateOf(emptyList<TrashItem>()) }
    var loaded by remember { mutableStateOf(false) }
    var gridMode by rememberSaveable { mutableStateOf(false) }
    var selected by remember { mutableStateOf(setOf<String>()) }
    var pending by remember { mutableStateOf<TrashPending?>(null) }
    val backdropBrush = remember(colors.dark) {
        sceneBrush(listOf(Color(0xFFE7E0D5), Color(0xFFD2C7B8), Color(0xFFC6B8A8)), colors.dark)
    }
    val backdrop = remember(backdropBrush) { sceneBackdrop(backdropBrush) }
    val avg = colors.rimBase
    val topInset = topContentInset()
    val bottomInset = bottomContentInset()
    val allIds = items.map { it.id }
    val allSelected = items.isNotEmpty() && selected.size == items.size

    LaunchedEffect(Unit) {
        items = withContext(Dispatchers.IO) { TrashStore.list(context) }
        loaded = true
    }

    suspend fun refresh() {
        val listed = withContext(Dispatchers.IO) { TrashStore.list(context) }
        items = listed
        val alive = listed.map { it.id }.toSet()
        selected = selected.filter { it in alive }.toSet()
        onChanged()
    }

    fun restore(ids: List<String>) {
        if (ids.isEmpty()) return
        scope.launch {
            val restored = TrashStore.restore(context, ids)
            Toast.makeText(
                context,
                "Restored " + restored + (if (restored == 1) " item" else " items"),
                Toast.LENGTH_SHORT
            ).show()
            selected = emptySet()
            refresh()
        }
    }

    val toolbar: @Composable () -> Unit = {
        TrashToolbar(
            gridMode = gridMode,
            onList = { gridMode = false },
            onGrid = { gridMode = true },
            allSelected = allSelected,
            onSelectAll = { selected = if (allSelected) emptySet() else allIds.toSet() },
            hasSelection = selected.isNotEmpty(),
            onRestore = { restore(selected.toList()) },
            onDelete = {
                if (selected.isNotEmpty()) {
                    pending = TrashPending(selected.toList(), allSelected)
                }
            },
            spec = spec,
            backdrop = backdrop,
            average = avg
        )
    }

    // Opaque page background: Trash is an overlay on top of the tab content, so it must cover it.
    Box(
        modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(colors.backdrop, colors.backdropDeep)))
    ) {
        if (loaded && items.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = topInset + 48.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                LiquidSurface(
                    modifier = Modifier.size(64.dp),
                    radius = 32.dp,
                    spec = spec,
                    backdrop = backdrop,
                    contentAverage = avg,
                    castShadow = false
                ) {
                    // fillMaxSize + contentAlignment centres the glyph; align() on a wrap-content
                    // surface does nothing and pushed the icon into the top-left corner.
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Canvas(Modifier.size(26.dp)) {
                            drawTrashGlyph(colors.ink.copy(alpha = 0.68f), 1.9.dp.toPx())
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    text = "Trash is empty",
                    color = colors.ink,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        } else if (gridMode) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = topInset + 2.dp, bottom = bottomInset + 12.dp),
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                item(key = "toolbar", span = { GridItemSpan(3) }) { toolbar() }
                gridItems(items, key = { it.id }) { item ->
                    TrashTile(
                        item = item,
                        selected = item.id in selected,
                        onToggle = {
                            selected = if (item.id in selected) selected - item.id else selected + item.id
                        }
                    )
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = topInset + 2.dp, bottom = bottomInset + 12.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                item(key = "toolbar") { toolbar() }
                items(items, key = { it.id }) { item ->
                    TrashRow(
                        item = item,
                        selected = item.id in selected,
                        onToggle = {
                            selected = if (item.id in selected) selected - item.id else selected + item.id
                        }
                    )
                }
            }
        }

        // Header: "Trash - N items" capsule on the left, round Esc button on the RIGHT.
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(start = 10.dp, end = 10.dp, top = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LiquidSurface(
                modifier = Modifier
                    .weight(1f)
                    .height(40.dp),
                radius = 20.dp,
                spec = spec,
                backdrop = backdrop,
                contentAverage = avg,
                contentPadding = PaddingValues(horizontal = 14.dp)
            ) {
                Row(Modifier.fillMaxHeight(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Trash",
                        color = colors.ink,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        softWrap = false
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = items.size.toString() + " " + (if (items.size == 1) "item" else "items"),
                        color = colors.inkSoft,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
            EscButton(
                spec = spec,
                backdrop = backdrop,
                contentAverage = avg,
                onClick = onBack
            )
        }

        val p = pending
        val single = if (p != null && !p.all && p.ids.size == 1) items.firstOrNull { it.id == p.ids.first() } else null
        val count = p?.let { if (it.all) items.size else it.ids.size } ?: 0
        TrashConfirmSheet(
            visible = p != null,
            title = if (single != null) single.name else count.toString() + (if (count == 1) " item in Trash" else " items in Trash"),
            meta = if (single != null) trashMeta(single) else "",
            heading = if (p?.all == true) "Empty trash?" else "Delete forever?",
            body = if (p?.all == true) {
                "All " + count + (if (count == 1) " item" else " items") +
                    " will be permanently deleted from this device. This cannot be undone."
            } else if (single != null) {
                "It will be permanently deleted from this device. This cannot be undone."
            } else {
                "These " + count + " items will be permanently deleted from this device. This cannot be undone."
            },
            confirmLabel = if (p?.all == true) "Empty trash" else "Delete forever",
            onCancel = { pending = null },
            onConfirm = {
                val target = pending
                pending = null
                if (target != null) {
                    scope.launch {
                        val done = if (target.all) TrashStore.empty(context) else TrashStore.deleteForever(context, target.ids)
                        Toast.makeText(
                            context,
                            "Deleted " + done + (if (done == 1) " item" else " items"),
                            Toast.LENGTH_SHORT
                        ).show()
                        selected = emptySet()
                        refresh()
                    }
                }
            },
            thumb = if (single != null) {
                { m -> TrashThumb(single, m) }
            } else null,
            modifier = Modifier.fillMaxSize()
        )
    }
}

/** Toolbar: list / grid toggle on the left, then select all, restore and delete icon buttons. */
@Composable
private fun TrashToolbar(
    gridMode: Boolean,
    onList: () -> Unit,
    onGrid: () -> Unit,
    allSelected: Boolean,
    onSelectAll: () -> Unit,
    hasSelection: Boolean,
    onRestore: () -> Unit,
    onDelete: () -> Unit,
    spec: GlassSpec,
    backdrop: BackdropDraw?,
    average: Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        LiquidSurface(
            modifier = Modifier.height(40.dp),
            radius = 20.dp,
            spec = spec,
            backdrop = backdrop,
            contentAverage = average,
            castShadow = false,
            contentPadding = PaddingValues(3.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                ViewToggleButton(
                    active = !gridMode, spec = spec, backdrop = backdrop, average = average,
                    glyph = { t, sw -> drawListGlyph(t, sw) }, onClick = onList
                )
                ViewToggleButton(
                    active = gridMode, spec = spec, backdrop = backdrop, average = average,
                    glyph = { t, sw -> drawGridGlyph(t, sw) }, onClick = onGrid
                )
            }
        }
        Spacer(Modifier.weight(1f))
        RoundGlyphButton(
            spec = spec,
            backdrop = backdrop,
            contentAverage = average,
            label = "Select all",
            glyph = { tint, sw -> drawSelectAllGlyph(tint, sw) },
            onClick = onSelectAll,
            active = allSelected
        )
        Spacer(Modifier.width(6.dp))
        RoundGlyphButton(
            spec = spec,
            backdrop = backdrop,
            contentAverage = average,
            label = "Restore selected",
            glyph = { tint, sw -> drawRestoreGlyph(tint, sw) },
            onClick = onRestore,
            modifier = Modifier.alpha(if (hasSelection) 1f else 0.38f)
        )
        Spacer(Modifier.width(6.dp))
        RoundGlyphButton(
            spec = spec,
            backdrop = backdrop,
            contentAverage = average,
            label = "Delete selected permanently",
            glyph = { tint, sw -> drawTrashGlyph(tint, sw) },
            onClick = onDelete,
            active = hasSelection,
            modifier = Modifier.alpha(if (hasSelection) 1f else 0.38f)
        )
    }
}

/** One half of the list / grid toggle: a real refracting liquid button with an active ink disc. */
@Composable
private fun ViewToggleButton(
    active: Boolean,
    spec: GlassSpec,
    backdrop: BackdropDraw?,
    average: Color,
    glyph: androidx.compose.ui.graphics.drawscope.DrawScope.(Color, Float) -> Unit,
    onClick: () -> Unit
) {
    val colors = LocalFluidColors.current
    LiquidSurface(
        modifier = Modifier
            .size(34.dp),
        radius = 17.dp,
        spec = spec,
        backdrop = backdrop,
        contentAverage = average,
        castShadow = false,
        exponent = 2f,
        onClick = onClick
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            if (active) {
                Canvas(Modifier.matchParentSize()) {
                    drawCircle(colors.ink.copy(alpha = 0.9f))
                }
            }
            Canvas(Modifier.size(16.dp)) {
                glyph(if (active) colors.onInk else colors.ink.copy(alpha = 0.72f), 1.7.dp.toPx())
            }
        }
    }
}

/** Meta line for a trashed file: album - Photo/Video - how long ago it was trashed. */
private fun trashMeta(item: TrashItem): String {
    val album = item.album.ifBlank { "Gallery" }
    val kind = if (item.isVideo) "Video" else "Photo"
    return album + "  \u00B7  " + kind + "  \u00B7  Trashed " + trashAge(item.deletedAt).lowercase()
}

/** List row: thumb with a check bead when picked, name + meta. Tap toggles selection. */
@Composable
private fun TrashRow(
    item: TrashItem,
    selected: Boolean,
    onToggle: () -> Unit
) {
    val colors = LocalFluidColors.current
    val interaction = remember(item.id) { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .squircle(31.dp, 2f)
            .background(if (selected) colors.ink.copy(alpha = 0.12f) else colors.ink.copy(alpha = 0.05f))
            .combinedClickable(
                interactionSource = interaction,
                indication = null,
                onClick = onToggle
            )
            .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(46.dp)
                .squircle(13.dp)
        ) {
            TrashThumb(item = item, modifier = Modifier.fillMaxSize())
            if (selected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(19.dp)
                        .squircle(10.dp, 2f)
                        .background(colors.onInk)
                        .padding(4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(Modifier.fillMaxSize()) {
                        drawCheckGlyph(colors.ink, 2.dp.toPx())
                    }
                }
            }
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = item.name,
                color = colors.ink,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = trashMeta(item),
                color = colors.inkSoft,
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/** Grid tile: square thumb with a check disc top-right when picked. Tap toggles selection. */
@Composable
private fun TrashTile(
    item: TrashItem,
    selected: Boolean,
    onToggle: () -> Unit
) {
    val colors = LocalFluidColors.current
    val interaction = remember(item.id) { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .aspectRatio(1f)
            .squircle(19.dp)
            .combinedClickable(
                interactionSource = interaction,
                indication = null,
                onClick = onToggle
            )
    ) {
        TrashThumb(item = item, modifier = Modifier.fillMaxSize())
        if (selected) {
            Box(
                Modifier
                    .matchParentSize()
                    .background(colors.ink.copy(alpha = 0.20f))
            )
        }
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(6.dp)
                .size(22.dp)
                .squircle(11.dp, 2f)
                .background(if (selected) colors.ink else colors.onInk.copy(alpha = 0.6f)),
            contentAlignment = Alignment.Center
        ) {
            if (selected) {
                Canvas(Modifier.size(11.dp)) {
                    drawCheckGlyph(colors.onInk, 2.2.dp.toPx())
                }
            }
        }
    }
}

/** Short age caption for a trashed item: today, yesterday, 5d ago, 2mo ago. */
private fun trashAge(deletedAt: Long): String {
    val days = ((System.currentTimeMillis() - deletedAt) / 86_400_000L).toInt()
    return when {
        days <= 0 -> "today"
        days == 1 -> "yesterday"
        days < 30 -> days.toString() + "d ago"
        else -> (days / 30).toString() + "mo ago"
    }
}

/** Thumbnail of one trashed file, decoded straight from the app's trash folder. */
@Composable
private fun TrashThumb(item: TrashItem, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val colors = LocalFluidColors.current
    val request = remember(item.id, context) {
        ImageRequest.Builder(context)
            .data(java.io.File(item.trashedPath))
            .apply { if (item.isVideo) videoFramePercent(0.25) }
            .crossfade(false)
            .build()
    }
    Box(modifier.background(colors.backdropDeep)) {
        AsyncImage(
            model = request,
            contentDescription = item.name,
            contentScale = ContentScale.Crop,
            modifier = Modifier.matchParentSize()
        )
    }
}
