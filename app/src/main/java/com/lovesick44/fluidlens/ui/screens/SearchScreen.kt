@file:OptIn(ExperimentalFoundationApi::class)

package com.lovesick44.fluidlens.ui.screens

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lovesick44.fluidlens.data.GalleryPhoto
import com.lovesick44.fluidlens.data.ToneStore
import com.lovesick44.fluidlens.data.sceneBrush
import com.lovesick44.fluidlens.theme.FluidMotion
import com.lovesick44.fluidlens.theme.GlassSpec
import com.lovesick44.fluidlens.theme.LocalFluidColors
import com.lovesick44.fluidlens.theme.averageColors
import com.lovesick44.fluidlens.ui.glass.GalleryImage
import com.lovesick44.fluidlens.ui.glass.LiquidSurface
import com.lovesick44.fluidlens.ui.glass.ScreenTopBar
import com.lovesick44.fluidlens.ui.glass.drawSearchGlyph
import com.lovesick44.fluidlens.ui.glass.sceneBackdrop
import com.lovesick44.fluidlens.ui.glass.squircle
import com.lovesick44.fluidlens.ui.glass.topContentInset

/**
 * Search overlay: a back pill + "Search" top bar, then a glass capsule holding the field. As you
 * type, the capsule swells wider and grows downward into a glass results sheet using the pour
 * spring; results over the real gallery (title, album, date) narrow live with every keystroke.
 */
@Composable
fun SearchScreen(
    photos: List<GalleryPhoto>,
    tones: ToneStore,
    spec: GlassSpec,
    onOpen: (GalleryPhoto, Int) -> Unit,
    modifier: Modifier = Modifier,
    onBack: () -> Unit = {}
) {
    val colors = LocalFluidColors.current
    var query by remember { mutableStateOf("") }
    val results = remember(query, photos) {
        if (query.isBlank()) emptyList()
        else photos.filter {
            it.title.contains(query, ignoreCase = true) ||
                it.album.contains(query, ignoreCase = true) ||
                it.date.toString().contains(query)
        }
    }
    val typed = query.isNotEmpty()
    val sheetWidthFrac by animateFloatAsState(
        targetValue = if (typed) 0.94f else 0.72f,
        animationSpec = FluidMotion.pour(),
        label = "capsuleWidth"
    )
    val sheetHeight by animateDpAsState(
        targetValue = if (typed) 330.dp else 0.dp,
        animationSpec = FluidMotion.pour(),
        label = "sheetHeight"
    )
    val topInset = topContentInset()
    val backdropColors = photos.take(12).map { tones[it.key].average }
    val backdrop = remember(backdropColors) { sceneBackdrop(sceneBrush(backdropColors)) }
    val contentAvg = averageColors((if (results.isEmpty()) photos.take(6) else results).map { tones[it.key].average })

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(colors.backdrop, colors.backdropDeep)))
    ) {
        // Capsule + sheet. Both share the same backdrop scene; the sheet is the capsule grown down.
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = topInset + 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(sheetWidthFrac),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Capsule (search field)
                LiquidSurface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    radius = 28.dp,
                    spec = spec,
                    backdrop = backdrop,
                    contentAverage = contentAvg,
                    contentPadding = PaddingValues(horizontal = 20.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Canvas(Modifier.size(18.dp)) {
                            drawSearchGlyph(colors.ink.copy(alpha = 0.65f), 1.9.dp.toPx())
                        }
                        Spacer(Modifier.width(10.dp))
                        Box(Modifier.weight(1f)) {
                            if (query.isEmpty()) {
                                Text(
                                    text = "Search photos, albums, dates",
                                    color = colors.inkSoft,
                                    fontSize = 15.sp,
                                    maxLines = 1
                                )
                            }
                            BasicTextField(
                                value = query,
                                onValueChange = { query = it },
                                singleLine = true,
                                textStyle = TextStyle(
                                    color = colors.ink,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Medium
                                ),
                                cursorBrush = SolidColor(colors.ink),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        if (query.isNotEmpty()) {
                            Text(
                                text = "\u2715",
                                color = colors.inkSoft,
                                fontSize = 14.sp,
                                modifier = Modifier
                                    .combinedClickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        onClick = { query = "" }
                                    )
                                    .padding(start = 8.dp)
                            )
                        }
                    }
                }

                // Results sheet: starts attached under the capsule with a meniscus-like join.
                LiquidSurface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(sheetHeight),
                    radius = 30.dp,
                    spec = spec,
                    backdrop = backdrop,
                    contentAverage = contentAvg,
                    castShadow = false
                ) {
                    if (typed) {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (results.isEmpty()) {
                                item {
                                    Text(
                                        text = "Nothing in the fluid for \"" + query + "\"",
                                        color = colors.inkSoft,
                                        fontSize = 14.sp,
                                        modifier = Modifier.padding(14.dp)
                                    )
                                }
                            } else {
                                items(results, key = { it.id }) { photo ->
                                    val index = photos.indexOf(photo)
                                    val tone = tones[photo.key]
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .combinedClickable(
                                                interactionSource = remember(photo.id) { MutableInteractionSource() },
                                                indication = null,
                                                onClick = { onOpen(photo, index) }
                                            )
                                            .padding(vertical = 6.dp, horizontal = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            Modifier
                                                .size(46.dp)
                                                .squircle(16.dp)
                                        ) {
                                            GalleryImage(
                                                model = photo.uri,
                                                contentDescription = photo.title,
                                                modifier = Modifier.fillMaxSize(),
                                                placeholder = tone.average
                                            )
                                        }
                                        Spacer(Modifier.width(12.dp))
                                        Column {
                                            Text(
                                                text = photo.title,
                                                color = colors.ink,
                                                fontSize = 15.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1
                                            )
                                            Text(
                                                text = photo.album + "  \u00B7  " + photo.monthLabel,
                                                color = colors.inkSoft,
                                                fontSize = 12.sp,
                                                maxLines = 1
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

        // Top bar with a back pill, so Search reads as an overlay you can leave.
        ScreenTopBar(
            title = "Search",
            subtitle = if (typed) results.size.toString() + " found" else null,
            spec = spec,
            backdrop = backdrop,
            contentAverage = contentAvg,
            modifier = Modifier.align(Alignment.TopCenter),
            onBack = onBack
        )
    }
}
