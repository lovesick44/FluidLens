@file:OptIn(ExperimentalFoundationApi::class)

package com.lovesick44.fluidlens.ui.screens

import android.widget.Toast
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.request.videoFramePercent
import com.lovesick44.fluidlens.data.TrashItem
import com.lovesick44.fluidlens.data.TrashStore
import com.lovesick44.fluidlens.data.sceneBrush
import com.lovesick44.fluidlens.theme.FluidMotion
import com.lovesick44.fluidlens.theme.GlassSpec
import com.lovesick44.fluidlens.theme.LocalFluidColors
import com.lovesick44.fluidlens.ui.glass.LiquidSurface
import com.lovesick44.fluidlens.ui.glass.bottomContentInset
import com.lovesick44.fluidlens.ui.glass.drawBackGlyph
import com.lovesick44.fluidlens.ui.glass.sceneBackdrop
import com.lovesick44.fluidlens.ui.glass.squircle
import com.lovesick44.fluidlens.ui.glass.topContentInset
import kotlinx.coroutines.launch

private sealed interface TrashConfirm {
    data object All : TrashConfirm
    data class One(val id: String) : TrashConfirm
}

/**
 * Trash viewer, laid out like the approved preview: a back circle + wide "Trash · N items"
 * capsule, a note that nothing is auto-deleted, one row per trashed file (thumb, name,
 * album · kind · age, then labelled Restore / Delete pills), a full-width ink "Empty trash" pill
 * and a hint card. Restore puts the file back where it came from; Delete and Empty trash ask
 * first in the same solid light confirmation sheet the viewers use.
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
    var items by remember { mutableStateOf(TrashStore.list(context)) }
    var confirm by remember { mutableStateOf<TrashConfirm?>(null) }
    val backdropBrush = remember { sceneBrush(listOf(Color(0xFFE7E0D5), Color(0xFFD2C7B8), Color(0xFFC6B8A8))) }
    val backdrop = remember(backdropBrush) { sceneBackdrop(backdropBrush) }
    val avg = remember { Color(0xFFB5A898) }
    val topInset = topContentInset()
    val bottomInset = bottomContentInset()

    fun refresh() {
        items = TrashStore.list(context)
        onChanged()
    }

    fun restore(ids: List<String>) {
        scope.launch {
            val restored = TrashStore.restore(context, ids)
            Toast.makeText(
                context,
                "Restored " + restored + (if (restored == 1) " item" else " items"),
                Toast.LENGTH_SHORT
            ).show()
            refresh()
        }
    }

    Box(modifier.fillMaxSize()) {
        LazyColumn(
            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = topInset + 2.dp, bottom = bottomInset + 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            if (items.isEmpty()) {
                item(key = "empty") {
                    EmptyNote(
                        title = "Trash is empty",
                        body = "Photos and videos you trash are kept here until you restore them or delete them forever.",
                        spec = spec,
                        backdrop = backdrop,
                        contentAverage = avg
                    )
                }
            } else {
                item(key = "note") {
                    Text(
                        text = "MOVED TO FLUIDLENS TRASH - NOTHING IS AUTO-DELETED",
                        color = colors.inkSoft,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.6.sp,
                        modifier = Modifier.padding(start = 4.dp, top = 2.dp)
                    )
                }
                items(items, key = { it.id }) { item ->
                    TrashRow(
                        item = item,
                        onRestore = { restore(listOf(item.id)) },
                        onDelete = { confirm = TrashConfirm.One(item.id) }
                    )
                }
                item(key = "emptyAll") {
                    MiniPill(
                        label = "Empty trash",
                        filled = true,
                        height = 40.dp,
                        fontSize = 11.5.sp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 2.dp)
                    ) { confirm = TrashConfirm.All }
                }
                item(key = "hint") {
                    EmptyNote(
                        title = "Restore or delete forever",
                        body = "Restored items go back to the folder they came from. Delete forever removes the file from the phone.",
                        spec = spec,
                        backdrop = backdrop,
                        contentAverage = avg,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
            }
        }

        // Top bar: back circle + wide glass capsule "Trash · N items".
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(start = 10.dp, end = 10.dp, top = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RoundGlyphButton(
                spec = spec,
                backdrop = backdrop,
                contentAverage = avg,
                size = 38.dp,
                glyph = { tint, sw -> drawBackGlyph(tint, sw) },
                onClick = onBack
            )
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
        }

        val pending = confirm
        val pendingAll = pending == TrashConfirm.All
        val pendingItem = (pending as? TrashConfirm.One)?.let { p -> items.firstOrNull { it.id == p.id } }
        val count = items.size
        TrashConfirmSheet(
            visible = pending != null,
            title = if (pendingAll) {
                count.toString() + (if (count == 1) " item in Trash" else " items in Trash")
            } else {
                pendingItem?.name ?: ""
            },
            meta = if (pendingAll || pendingItem == null) "" else trashMeta(pendingItem),
            heading = if (pendingAll) "Empty trash?" else "Delete forever?",
            body = if (pendingAll) {
                "All " + count + (if (count == 1) " item" else " items") +
                    " will be permanently deleted from this device. This cannot be undone."
            } else {
                "It will be permanently deleted from this device. This cannot be undone."
            },
            confirmLabel = if (pendingAll) "Empty trash" else "Delete forever",
            onCancel = { confirm = null },
            onConfirm = {
                val all = pendingAll
                val ids = (pending as? TrashConfirm.One)?.let { listOf(it.id) } ?: emptyList()
                confirm = null
                scope.launch {
                    val done = if (all) TrashStore.empty(context) else TrashStore.deleteForever(context, ids)
                    Toast.makeText(
                        context,
                        "Deleted " + done + (if (done == 1) " item" else " items"),
                        Toast.LENGTH_SHORT
                    ).show()
                    refresh()
                }
            },
            thumb = if (pendingItem != null) {
                { m -> TrashThumb(pendingItem, m) }
            } else null,
            modifier = Modifier.fillMaxSize()
        )
    }
}

/** Meta line for a trashed file: album · Photo/Video · how long ago it was trashed. */
private fun trashMeta(item: TrashItem): String {
    val album = item.album.ifBlank { "Gallery" }
    val kind = if (item.isVideo) "Video" else "Photo"
    return album + "  \u00B7  " + kind + "  \u00B7  Trashed " + trashAge(item.deletedAt).lowercase()
}

/** One row: thumb, name + meta, then Restore (soft) and Delete (ink) pills. */
@Composable
private fun TrashRow(
    item: TrashItem,
    onRestore: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = LocalFluidColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .squircle(20.dp)
            .background(colors.ink.copy(alpha = 0.05f))
            .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(46.dp)
                .squircle(13.dp)
        ) {
            TrashThumb(item = item, modifier = Modifier.fillMaxSize())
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
        Spacer(Modifier.width(8.dp))
        MiniPill(label = "Restore", filled = false, onClick = onRestore)
        Spacer(Modifier.width(6.dp))
        MiniPill(label = "Delete", filled = true, onClick = onDelete)
    }
}

/**
 * Small labelled pill for the Trash page. Soft = ink at 8% with ink text; filled = solid ink with
 * light text. Springs on press, never a ripple.
 */
@Composable
private fun MiniPill(
    label: String,
    filled: Boolean,
    modifier: Modifier = Modifier,
    height: Dp = 34.dp,
    fontSize: TextUnit = 11.sp,
    onClick: () -> Unit
) {
    val colors = LocalFluidColors.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.93f else 1f,
        animationSpec = FluidMotion.press(),
        label = "miniPillScale"
    )
    Box(
        modifier = modifier
            .height(height)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .squircle(height / 2)
            .background(if (filled) colors.ink else colors.ink.copy(alpha = 0.08f))
            .combinedClickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = if (height > 36.dp) 14.dp else 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (filled) Color(0xFFF8F6F2) else colors.ink,
            fontSize = fontSize,
            fontWeight = if (filled) FontWeight.Bold else FontWeight.SemiBold,
            maxLines = 1,
            softWrap = false
        )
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
    val request = remember(item.id, context) {
        ImageRequest.Builder(context)
            .data(java.io.File(item.trashedPath))
            .apply { if (item.isVideo) videoFramePercent(0.25) }
            .crossfade(false)
            .build()
    }
    Box(modifier.background(Color(0xFFDCD4C8))) {
        AsyncImage(
            model = request,
            contentDescription = item.name,
            contentScale = ContentScale.Crop,
            modifier = Modifier.matchParentSize()
        )
    }
}
