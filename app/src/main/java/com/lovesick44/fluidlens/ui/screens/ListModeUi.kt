@file:OptIn(ExperimentalFoundationApi::class)

package com.lovesick44.fluidlens.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.request.videoFramePercent
import com.lovesick44.fluidlens.theme.FluidMotion
import com.lovesick44.fluidlens.theme.GlassSpec
import com.lovesick44.fluidlens.theme.LocalFluidColors
import com.lovesick44.fluidlens.ui.glass.BackdropDraw
import com.lovesick44.fluidlens.ui.glass.LiquidSurface
import com.lovesick44.fluidlens.ui.glass.squircle
import com.lovesick44.fluidlens.ui.glass.topContentInset

/**
 * Pinch directly on the grid to change its density (2..5 columns), the gesture every modern
 * gallery has: spreading two fingers grows the thumbnails (fewer, larger columns) and pinching
 * them together shrinks them (more, smaller columns). It listens in the Initial pass and only
 * consumes events while two fingers are down, so scrolling, tap selection and long-press drag
 * all keep working untouched.
 */
fun Modifier.pinchColumns(
    current: () -> Int,
    onChange: (Int) -> Unit,
    min: Int = 2,
    max: Int = 5
): Modifier = this.pointerInput(Unit) {
    val step = 1.22f
    awaitEachGesture {
        awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        var acc = 1f
        var cols = current()
        var event: PointerEvent
        do {
            event = awaitPointerEvent(PointerEventPass.Initial)
            val pressed = event.changes.count { it.pressed }
            if (pressed >= 2) {
                val z = event.calculateZoom()
                if (z != 1f) {
                    acc *= z
                    if (acc > step && cols > min) {
                        cols -= 1
                        onChange(cols)
                        acc = 1f
                    } else if (acc < 1f / step && cols < max) {
                        cols += 1
                        onChange(cols)
                        acc = 1f
                    }
                }
                event.changes.forEach { if (it.positionChanged()) it.consume() }
            } else {
                acc = 1f
                cols = current()
            }
        } while (event.changes.any { it.pressed })
    }
}

/**
 * Two-row glass sheet under the top bar: view mode (Grid / List) and grid size presets
 * (2 to 5 columns). Slides out from under the bar like the sort / filter chip sheets.
 */
@Composable
fun TopLayoutSheet(
    visible: Boolean,
    listMode: Boolean,
    columns: Int,
    spec: GlassSpec,
    backdrop: BackdropDraw?,
    contentAverage: Color,
    onMode: (Boolean) -> Unit,
    onColumns: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(FluidMotion.standard<Float>()) +
            slideInVertically(animationSpec = FluidMotion.pour<IntOffset>()) { -it / 2 },
        exit = fadeOut(FluidMotion.standard<Float>()) +
            slideOutVertically(animationSpec = FluidMotion.standard<IntOffset>()) { -it / 2 },
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = topContentInset() - 6.dp)
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LayoutChip("Grid", !listMode, spec, backdrop, contentAverage) { onMode(false) }
                LayoutChip("List", listMode, spec, backdrop, contentAverage) { onMode(true) }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                (2..5).forEach { n ->
                    LayoutChip(n.toString() + " cols", columns == n, spec, backdrop, contentAverage) { onColumns(n) }
                }
            }
        }
    }
}

@Composable
private fun LayoutChip(
    label: String,
    selected: Boolean,
    spec: GlassSpec,
    backdrop: BackdropDraw?,
    contentAverage: Color,
    onClick: () -> Unit
) {
    val colors = LocalFluidColors.current
    LiquidSurface(
        modifier = Modifier.height(40.dp),
        radius = 20.dp,
        spec = spec,
        backdrop = backdrop,
        contentAverage = contentAverage,
        castShadow = false,
        onClick = onClick,
        contentPadding = PaddingValues(horizontal = 15.dp)
    ) {
        Row(Modifier.fillMaxHeight(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = (if (selected) "\u2713 " else "") + label,
                color = colors.ink,
                fontSize = 12.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

/**
 * One row of the List view shared by Pics, Videos and Albums: small rounded thumbnail, title and
 * a single meta line, with the glass check bead at the end while selected.
 */
@Composable
fun MediaListRow(
    model: Any?,
    isVideo: Boolean,
    title: String,
    meta: String,
    selected: Boolean,
    placeholder: Color,
    contentAverage: Color,
    spec: GlassSpec,
    backdrop: BackdropDraw?,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalFluidColors.current
    val context = LocalContext.current
    val interaction = remember { MutableInteractionSource() }
    val request = remember(model, isVideo, context) {
        ImageRequest.Builder(context)
            .data(model)
            .apply { if (isVideo) videoFramePercent(0.25) }
            .crossfade(false)
            .build()
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(66.dp)
            .graphicsLayer {
                val s = if (selected) 0.97f else 1f
                scaleX = s
                scaleY = s
            }
            .squircle(20.dp)
            .background(colors.ink.copy(alpha = 0.06f))
            .combinedClickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(50.dp)
                .squircle(15.dp)
                .background(placeholder)
        ) {
            AsyncImage(
                model = request,
                contentDescription = title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                color = colors.ink,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = meta,
                color = colors.inkSoft,
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (selected) {
            Spacer(Modifier.width(8.dp))
            GlassCheckBead(
                spec = spec,
                backdrop = backdrop,
                contentAverage = contentAverage
            )
        }
    }
}
