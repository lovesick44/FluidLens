@file:OptIn(ExperimentalFoundationApi::class)

package com.lovesick44.fluidlens.ui.screens

import android.net.Uri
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
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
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
import com.lovesick44.fluidlens.data.MediaThumb
import com.lovesick44.fluidlens.theme.FluidMotion
import com.lovesick44.fluidlens.theme.GlassSpec
import com.lovesick44.fluidlens.theme.LocalFluidColors
import com.lovesick44.fluidlens.ui.glass.BackdropDraw
import com.lovesick44.fluidlens.ui.glass.GlassIconButton
import com.lovesick44.fluidlens.ui.glass.LiquidSurface
import com.lovesick44.fluidlens.ui.glass.TILE_THUMB_PX
import com.lovesick44.fluidlens.ui.glass.squircle

/**
 * Pinch directly on a grid to change its density (1..5 columns): spreading two fingers grows the
 * tiles (fewer, larger columns) and pinching them together shrinks them (more, smaller columns).
 * The ratio is measured against the finger span captured when the pinch started, so it is stable
 * and reacts after a 14% spread instead of needing a long pull; a reversed pinch steps back.
 * Each full step of 1.14x changes the column count by one, and the gesture can step several times
 * before the fingers lift. It listens in the Initial pass and only consumes events while two
 * fingers are down, so scrolling, tap selection and long-press drag keep working untouched.
 */
fun Modifier.pinchColumns(
    current: () -> Int,
    onChange: (Int) -> Unit,
    min: Int = 1,
    max: Int = 5
): Modifier = this.pointerInput(Unit) {
    val step = 1.14f
    awaitEachGesture {
        awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        var baseSpan = 0f
        var baseCols = current()
        var event: PointerEvent
        do {
            event = awaitPointerEvent(PointerEventPass.Initial)
            val pressed = event.changes.filter { it.pressed }
            if (pressed.size >= 2) {
                val span = (pressed.last().position - pressed.first().position).getDistance()
                if (baseSpan == 0f) {
                    baseSpan = span
                    baseCols = current()
                } else if (span > 0f && baseSpan > 0f) {
                    var ratio = span / baseSpan
                    var want = baseCols
                    while (ratio >= step && want > min) {
                        want--
                        ratio /= step
                    }
                    while (ratio <= 1f / step && want < max) {
                        want++
                        ratio *= step
                    }
                    want = want.coerceIn(min, max)
                    if (want != current()) onChange(want)
                }
                event.changes.forEach { if (it.positionChanged()) it.consume() }
            } else {
                baseSpan = 0f
                baseCols = current()
            }
        } while (event.changes.any { it.pressed })
    }
}

/**
 * Single-row layout strip that swallows the top bar, exactly like the sort and filter strips:
 * view mode (Grid / List) and column presets (1 to 5) in one scrollable line, with the round
 * close button pinned on the right. The column count applies to both modes - 1 column is the
 * classic single row per line, 2 to 5 lay the same rows out in that many columns - so grid
 * cards and list rows both honour it.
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
    onClose: () -> Unit,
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
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(start = 10.dp, end = 10.dp, top = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LayoutChip("Grid", !listMode, spec, backdrop, contentAverage) { onMode(false) }
                LayoutChip("List", listMode, spec, backdrop, contentAverage) { onMode(true) }
                (1..5).forEach { n ->
                    LayoutChip(if (n == 1) "1 col" else n.toString() + " cols", columns == n, spec, backdrop, contentAverage) { onColumns(n) }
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
        contentPadding = PaddingValues(horizontal = 12.dp)
    ) {
        Row(Modifier.fillMaxHeight(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = (if (selected) "\u2713 " else "") + label,
                color = colors.ink,
                fontSize = 11.sp,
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
    // Gallery media (content Uris) goes through the system thumbnail pipeline via MediaThumb,
    // so list rows never decode a whole photo or run MediaMetadataRetriever on a video. Anything
    // else (File models from Trash) keeps the plain Coil decoders.
    val request = remember(model, isVideo, context) {
        val thumb = if (model is Uri) MediaThumb(model, TILE_THUMB_PX, isVideo) else null
        ImageRequest.Builder(context)
            .data(thumb ?: model)
            .apply { if (isVideo && thumb == null) videoFramePercent(0.25) }
            .crossfade(false)
            .build()
    }
    // The row adapts to the width it is given: a wide cell (1 or 2 columns) keeps the full
    // thumbnail-title-meta row, a narrow cell (3 to 5 columns) stacks the thumbnail above the
    // title so the text never gets squeezed out.
    BoxWithConstraints(modifier.fillMaxWidth()) {
        if (maxWidth < 148.dp) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        val s = if (selected) 0.94f else 1f
                        scaleX = s
                        scaleY = s
                    }
                    .squircle(16.dp)
                    .background(colors.ink.copy(alpha = 0.06f))
                    .combinedClickable(
                        interactionSource = interaction,
                        indication = null,
                        onClick = onClick,
                        onLongClick = onLongClick
                    )
                    .padding(5.dp)
            ) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .squircle(12.dp)
                        .background(placeholder)
                ) {
                    AsyncImage(
                        model = request,
                        contentDescription = title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.matchParentSize()
                    )
                    if (selected) {
                        Box(
                            Modifier
                                .align(Alignment.TopEnd)
                                .padding(4.dp)
                        ) {
                            GlassCheckBead(
                                spec = spec,
                                backdrop = backdrop,
                                contentAverage = contentAverage
                            )
                        }
                    }
                }
                Spacer(Modifier.height(5.dp))
                Text(
                    text = title,
                    color = colors.ink,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 2.dp)
                )
                Spacer(Modifier.height(1.dp))
                Text(
                    text = meta,
                    color = colors.inkSoft,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 2.dp)
                )
                Spacer(Modifier.height(2.dp))
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(66.dp)
                    .graphicsLayer {
                        val s = if (selected) 0.97f else 1f
                        scaleX = s
                        scaleY = s
                    }
                    .squircle(33.dp, 2f)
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
    }
}
