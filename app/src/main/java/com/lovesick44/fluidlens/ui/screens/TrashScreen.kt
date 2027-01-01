@file:OptIn(ExperimentalFoundationApi::class)

package com.lovesick44.fluidlens.ui.screens

import android.widget.Toast
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.request.videoFramePercent
import com.lovesick44.fluidlens.data.TrashItem
import com.lovesick44.fluidlens.data.TrashStore
import com.lovesick44.fluidlens.data.sceneBrush
import com.lovesick44.fluidlens.theme.GlassSpec
import com.lovesick44.fluidlens.theme.LocalFluidColors
import com.lovesick44.fluidlens.ui.glass.BackdropDraw
import com.lovesick44.fluidlens.ui.glass.LiquidSurface
import com.lovesick44.fluidlens.ui.glass.ScreenTopBar
import com.lovesick44.fluidlens.ui.glass.bottomContentInset
import com.lovesick44.fluidlens.ui.glass.drawRestoreGlyph
import com.lovesick44.fluidlens.ui.glass.drawTrashGlyph
import com.lovesick44.fluidlens.ui.glass.sceneBackdrop
import com.lovesick44.fluidlens.ui.glass.squircle
import com.lovesick44.fluidlens.ui.glass.topContentInset
import kotlinx.coroutines.launch

private enum class TrashConfirm { SELECTED, ALL }

/**
 * Trash viewer: every file moved to the app's trash appears here as a tile. Tap to select, then
 * restore the selected items to their original folder or delete them forever; the bin button in
 * the top bar empties the whole trash (with a confirmation card first).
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
    val selected = remember { mutableStateListOf<String>() }
    var confirm by remember { mutableStateOf<TrashConfirm?>(null) }
    val selecting = selected.isNotEmpty()
    val backdropBrush = remember { sceneBrush(listOf(Color(0xFFE7E0D5), Color(0xFFD2C7B8), Color(0xFFC6B8A8))) }
    val backdrop = remember(backdropBrush) { sceneBackdrop(backdropBrush) }
    val avg = remember { Color(0xFFB5A898) }
    val topInset = topContentInset()
    val bottomInset = bottomContentInset()

    fun refresh() {
        items = TrashStore.list(context)
        selected.clear()
        onChanged()
    }

    Box(modifier.fillMaxSize()) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = topInset, bottom = bottomInset),
            modifier = Modifier.fillMaxSize()
        ) {
            if (items.isEmpty()) {
                item(key = "empty", span = { GridItemSpan(maxLineSpan) }) {
                    EmptyNote(
                        title = "Trash is empty",
                        body = "Photos and videos you trash are kept here until you restore them or delete them forever.",
                        spec = spec,
                        backdrop = backdrop,
                        contentAverage = avg
                    )
                }
            }
            gridItems(items, key = { it.id }) { item ->
                val isSelected = selected.contains(item.id)
                Box(
                    Modifier
                        .height(112.dp)
                        .fillMaxWidth()
                        .graphicsLayer {
                            val s = if (isSelected) 0.93f else 1f
                            scaleX = s
                            scaleY = s
                        }
                        .squircle(22.dp)
                        .combinedClickable(
                            interactionSource = remember(item.id) { MutableInteractionSource() },
                            indication = null,
                            onClick = {
                                if (isSelected) selected.remove(item.id)
                                else if (!selected.contains(item.id)) selected.add(item.id)
                            },
                            onLongClick = {
                                if (isSelected) selected.remove(item.id)
                                else if (!selected.contains(item.id)) selected.add(item.id)
                            }
                        )
                ) {
                    TrashThumb(item = item, modifier = Modifier.fillMaxSize())
                    // Age caption: how long ago this file was trashed, like other galleries' Recently Deleted.
                    Text(
                        text = trashAge(item.deletedAt),
                        color = Color.White,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false,
                        style = TextStyle(
                            shadow = Shadow(Color.Black.copy(alpha = 0.65f), Offset(0f, 1f), 4f)
                        ),
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(start = 8.dp, bottom = 6.dp)
                    )
                    if (isSelected) {
                        Box(
                            Modifier
                                .align(Alignment.TopEnd)
                                .padding(6.dp)
                        ) {
                            GlassCheckBead(spec = spec, backdrop = backdrop, contentAverage = avg)
                        }
                    }
                }
            }
        }

        if (selecting) {
            SelectionTopBar(
                count = selected.size,
                actions = listOf(
                    SelectionAction({ tint, sw -> drawRestoreGlyph(tint, sw) }) {
                        val ids = selected.toList()
                        scope.launch {
                            val restored = TrashStore.restore(context, ids)
                            Toast.makeText(
                                context,
                                "Restored " + restored + (if (restored == 1) " item" else " items"),
                                Toast.LENGTH_SHORT
                            ).show()
                            refresh()
                        }
                    },
                    SelectionAction({ tint, sw -> drawTrashGlyph(tint, sw) }) {
                        confirm = TrashConfirm.SELECTED
                    }
                ),
                spec = spec,
                backdrop = backdrop,
                contentAverage = avg,
                modifier = Modifier.align(Alignment.TopCenter),
                onCancel = { selected.clear() }
            )
        } else {
            ScreenTopBar(
                title = "Trash",
                subtitle = items.size.toString(),
                spec = spec,
                backdrop = backdrop,
                contentAverage = avg,
                modifier = Modifier.align(Alignment.TopCenter),
                onBack = onBack,
                onTrash = if (items.isNotEmpty()) {
                    { confirm = TrashConfirm.ALL }
                } else null
            )
        }

        val pending = confirm
        if (pending != null) {
            val count = if (pending == TrashConfirm.ALL) items.size else selected.size
            Box(
                Modifier
                    .fillMaxSize()
                    .background(colors.scrim)
                    .combinedClickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { confirm = null }
                    )
            )
            LiquidSurface(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(start = 14.dp, end = 14.dp, bottom = 14.dp)
                    .fillMaxWidth(),
                radius = 30.dp,
                spec = spec,
                backdrop = backdrop,
                contentAverage = avg,
                contentPadding = PaddingValues(20.dp)
            ) {
                Column(Modifier.fillMaxWidth()) {
                    Text(
                        text = if (pending == TrashConfirm.ALL) "Empty trash?" else "Delete forever?",
                        color = colors.ink,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = count.toString() + (if (count == 1) " item" else " items") +
                            " will be permanently deleted from this device. This cannot be undone.",
                        color = colors.inkSoft,
                        fontSize = 12.sp,
                        lineHeight = 17.sp
                    )
                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LiquidSurface(
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp),
                            radius = 22.dp,
                            spec = spec,
                            backdrop = backdrop,
                            contentAverage = avg,
                            castShadow = false,
                            onClick = { confirm = null },
                            contentPadding = PaddingValues(horizontal = 16.dp)
                        ) {
                            Row(Modifier.fillMaxHeight(), verticalAlignment = Alignment.CenterVertically) {
                                Text("Cancel", color = colors.ink, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                        LiquidSurface(
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp),
                            radius = 22.dp,
                            spec = spec,
                            backdrop = backdrop,
                            contentAverage = avg,
                            castShadow = false,
                            onClick = {
                                val all = pending == TrashConfirm.ALL
                                val ids = selected.toList()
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
                            contentPadding = PaddingValues(horizontal = 16.dp)
                        ) {
                            Row(Modifier.fillMaxHeight(), verticalAlignment = Alignment.CenterVertically) {
                                Text("Delete forever", color = colors.ink, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Short age caption for a trashed item: Today, Yesterday, 5d ago, 2mo ago. */
private fun trashAge(deletedAt: Long): String {
    val days = ((System.currentTimeMillis() - deletedAt) / 86_400_000L).toInt()
    return when {
        days <= 0 -> "Today"
        days == 1 -> "Yesterday"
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
