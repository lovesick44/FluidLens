@file:OptIn(ExperimentalFoundationApi::class)

package com.lovesick44.fluidlens.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lovesick44.fluidlens.data.GalleryPhoto
import com.lovesick44.fluidlens.data.ToneStore
import com.lovesick44.fluidlens.data.sceneBrush
import com.lovesick44.fluidlens.theme.GlassSpec
import com.lovesick44.fluidlens.theme.LocalFluidColors
import com.lovesick44.fluidlens.theme.averageColors
import com.lovesick44.fluidlens.ui.glass.GalleryImage
import com.lovesick44.fluidlens.ui.glass.LiquidSurface
import com.lovesick44.fluidlens.ui.glass.bottomContentInset
import com.lovesick44.fluidlens.ui.glass.drawCloseGlyph
import com.lovesick44.fluidlens.ui.glass.drawSearchGlyph
import com.lovesick44.fluidlens.ui.glass.sceneBackdrop
import com.lovesick44.fluidlens.ui.glass.squircle
import com.lovesick44.fluidlens.ui.glass.topContentInset

/**
 * Search page (revamped): a compact glass capsule field with the new lens glyph and a round
 * clear button, plus the Esc button at the RIGHT end of the header. With an empty field it shows
 * a 4-column RECENT grid and ALBUMS chips carrying their photo counts; typing switches to a live
 * result list over the real gallery (thumb, name, album - month, PHOTO tag).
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
    val typed = query.isNotBlank()
    val results = remember(query, photos) {
        if (query.isBlank()) emptyList()
        else photos.filter {
            it.title.contains(query, ignoreCase = true) ||
                it.album.contains(query, ignoreCase = true) ||
                it.date.toString().contains(query) ||
                it.monthLabel.contains(query, ignoreCase = true)
        }
    }
    val albumCounts = remember(photos) {
        photos.map { it.album }.filter { it.isNotBlank() }
            .groupingBy { it }.eachCount()
            .toList().sortedBy { it.first.lowercase() }
    }
    val topInset = topContentInset()
    val bottomInset = bottomContentInset()
    val backdropColors = photos.take(12).map { tones[it.key].average }
    val backdrop = remember(backdropColors) { sceneBackdrop(sceneBrush(backdropColors)) }
    val libraryAvg = averageColors(
        if (backdropColors.isEmpty()) listOf(colors.rimBase) else backdropColors
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(colors.backdrop, colors.backdropDeep)))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = topInset + 2.dp, start = 12.dp, end = 12.dp)
        ) {
            // ---- Header: capsule field on the left, round Esc button on the right ----
            Row(
                modifier = Modifier.fillMaxWidth(),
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
                    contentAverage = libraryAvg,
                    castShadow = false,
                    contentPadding = PaddingValues(horizontal = 13.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Canvas(Modifier.size(16.dp)) {
                            drawSearchGlyph(colors.ink.copy(alpha = 0.66f), this.size.width * 0.095f)
                        }
                        Spacer(Modifier.width(8.dp))
                        Box(Modifier.weight(1f)) {
                            if (query.isEmpty()) {
                                Text(
                                    text = "Search photos, videos, albums",
                                    color = colors.inkSoft.copy(alpha = 0.82f),
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            BasicTextField(
                                value = query,
                                onValueChange = { query = it },
                                singleLine = true,
                                textStyle = TextStyle(
                                    color = colors.ink,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                cursorBrush = SolidColor(colors.ink),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        if (query.isNotEmpty()) {
                            val clearInteraction = remember { MutableInteractionSource() }
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .squircle(12.dp)
                                    .background(colors.ink.copy(alpha = 0.09f))
                                    .combinedClickable(
                                        interactionSource = clearInteraction,
                                        indication = null,
                                        onClick = { query = "" }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Canvas(Modifier.size(11.dp)) {
                                    drawCloseGlyph(colors.ink.copy(alpha = 0.78f), 2.dp.toPx())
                                }
                            }
                        }
                    }
                }
                EscButton(
                    spec = spec,
                    backdrop = backdrop,
                    contentAverage = libraryAvg,
                    onClick = onBack
                )
            }

            Spacer(Modifier.height(8.dp))

            // ---- Body ----
            if (!typed) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                ) {
                    SearchNote("RECENT")
                    val recent = photos.take(16)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        recent.chunked(4).forEach { rowPhotos ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                rowPhotos.forEach { photo ->
                                    val index = photos.indexOf(photo).coerceAtLeast(0)
                                    val tone = tones[photo.key]
                                    val interaction = remember(photo.id) { MutableInteractionSource() }
                                    Box(
                                        Modifier
                                            .weight(1f)
                                            .aspectRatio(1f)
                                            .squircle(17.dp)
                                            .combinedClickable(
                                                interactionSource = interaction,
                                                indication = null,
                                                onClick = { onOpen(photo, index) }
                                            )
                                    ) {
                                        GalleryImage(
                                            model = photo.uri,
                                            contentDescription = photo.title,
                                            modifier = Modifier.fillMaxSize(),
                                            placeholder = tone.average
                                        )
                                    }
                                }
                                repeat(4 - rowPhotos.size) {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }

                    if (albumCounts.isNotEmpty()) {
                        SearchNote("ALBUMS", trailing = albumCounts.size.toString())
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            albumCounts.forEach { (album, count) ->
                                LiquidSurface(
                                    modifier = Modifier.height(34.dp),
                                    radius = 17.dp,
                                    spec = spec,
                                    backdrop = backdrop,
                                    contentAverage = libraryAvg,
                                    castShadow = false,
                                    onClick = { query = album },
                                    contentPadding = PaddingValues(horizontal = 13.dp)
                                ) {
                                    Row(Modifier.align(Alignment.Center), verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = album,
                                            color = colors.ink.copy(alpha = 0.86f),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                        Spacer(Modifier.width(5.dp))
                                        Text(
                                            text = count.toString(),
                                            color = colors.ink.copy(alpha = 0.5f),
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(bottomInset))
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                ) {
                    SearchNote(
                        text = when (results.size) {
                            0 -> "NO RESULTS"
                            1 -> "1 RESULT"
                            else -> results.size.toString() + " RESULTS"
                        }
                    )
                    if (results.isEmpty()) {
                        EmptyNote(
                            title = "No matches",
                            body = "Nothing in your library matches \"" + query + "\". Try a photo name, an album, or a date like 2027 or Jan.",
                            spec = spec,
                            backdrop = backdrop,
                            contentAverage = libraryAvg
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            results.forEach { photo ->
                                val index = photos.indexOf(photo).coerceAtLeast(0)
                                val tone = tones[photo.key]
                                val interaction = remember(photo.id) { MutableInteractionSource() }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .squircle(20.dp)
                                        .background(colors.ink.copy(alpha = 0.05f))
                                        .combinedClickable(
                                            interactionSource = interaction,
                                            indication = null,
                                            onClick = { onOpen(photo, index) }
                                        )
                                        .padding(start = 7.dp, end = 12.dp, top = 7.dp, bottom = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        Modifier
                                            .size(46.dp)
                                            .squircle(13.dp)
                                    ) {
                                        GalleryImage(
                                            model = photo.uri,
                                            contentDescription = photo.title,
                                            modifier = Modifier.fillMaxSize(),
                                            placeholder = tone.average
                                        )
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            text = photo.title,
                                            color = colors.ink,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            text = photo.album + "  \u00B7  " + photo.monthLabel,
                                            color = colors.inkSoft,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "PHOTO",
                                        color = colors.inkSoft,
                                        fontSize = 8.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 0.8.sp,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(bottomInset))
                }
            }
        }
    }
}

/** Section header: small caps label, optional trailing text on the right. */
@Composable
private fun SearchNote(text: String, trailing: String? = null) {
    val colors = LocalFluidColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 4.dp, end = 4.dp, top = 10.dp, bottom = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = text,
            color = colors.inkSoft,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 1.sp,
            modifier = Modifier.weight(1f)
        )
        if (trailing != null) {
            Text(
                text = trailing,
                color = colors.ink.copy(alpha = 0.66f),
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}
