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
import androidx.compose.foundation.layout.fillMaxHeight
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
import com.lovesick44.fluidlens.ui.glass.drawBackGlyph
import com.lovesick44.fluidlens.ui.glass.drawCloseGlyph
import com.lovesick44.fluidlens.ui.glass.drawSearchGlyph
import com.lovesick44.fluidlens.ui.glass.sceneBackdrop
import com.lovesick44.fluidlens.ui.glass.squircle
import com.lovesick44.fluidlens.ui.glass.topContentInset

/**
 * Search page in the style of the approved preview: a small back circle beside a compact glass
 * capsule field in the header, then - before anything is typed - a 4-column grid of recent
 * photos, album chips and a hint note. As soon as you type, the body switches to a live results
 * list over the real gallery (title, album, date).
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
    val albums = remember(photos) { photos.map { it.album }.filter { it.isNotBlank() }.distinct().sorted() }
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
            // ---- Header: back circle + compact glass capsule field ----
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RoundGlyphButton(
                    spec = spec,
                    backdrop = backdrop,
                    contentAverage = libraryAvg,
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
                    contentAverage = libraryAvg,
                    castShadow = false,
                    contentPadding = PaddingValues(horizontal = 14.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Canvas(Modifier.size(15.dp)) {
                            drawSearchGlyph(colors.ink.copy(alpha = 0.55f), this.size.width * 0.095f)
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
                                    .combinedClickable(
                                        interactionSource = clearInteraction,
                                        indication = null,
                                        onClick = { query = "" }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Canvas(Modifier.size(11.dp)) {
                                    drawCloseGlyph(colors.ink.copy(alpha = 0.72f), 2.dp.toPx())
                                }
                            }
                        }
                    }
                }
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
                    // 4-column grid of the newest photos, laid out as fixed rows so the whole
                    // page scrolls as one sheet (no nested scrolling containers).
                    val recent = photos.take(16)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        recent.chunked(4).forEach { rowPhotos ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                rowPhotos.forEach { photo ->
                                    val index = photos.indexOf(photo)
                                    val tone = tones[photo.key]
                                    val interaction = remember(photo.id) { MutableInteractionSource() }
                                    Box(
                                        Modifier
                                            .weight(1f)
                                            .aspectRatio(1f)
                                            .squircle(16.dp)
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
                                // Pad the last, short row so its tiles keep the same width.
                                repeat(4 - rowPhotos.size) {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }

                    if (albums.isNotEmpty()) {
                        SearchNote("ALBUMS")
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            albums.forEach { album ->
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
                                    Text(
                                        text = album,
                                        color = colors.ink.copy(alpha = 0.78f),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.align(Alignment.Center)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    EmptyNote(
                        title = if (photos.isEmpty()) "No photos to search yet" else
                            "Search across " + photos.size + if (photos.size == 1) " photo" else " photos",
                        body = "Matches by title, album name and date. Results appear as you type.",
                        spec = spec,
                        backdrop = backdrop,
                        contentAverage = libraryAvg
                    )
                    Spacer(Modifier.height(bottomInset))
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                ) {
                    SearchNote(
                        when (results.size) {
                            0 -> "NO RESULTS"
                            1 -> "1 RESULT"
                            else -> results.size.toString() + " RESULTS"
                        }
                    )
                    if (results.isEmpty()) {
                        EmptyNote(
                            title = "Nothing in the fluid for \"" + query + "\"",
                            body = "Try a photo name, an album, or a date like 2027 or Jan.",
                            spec = spec,
                            backdrop = backdrop,
                            contentAverage = libraryAvg
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            results.forEach { photo ->
                                val index = photos.indexOf(photo)
                                val tone = tones[photo.key]
                                val interaction = remember(photo.id) { MutableInteractionSource() }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .squircle(18.dp)
                                        .background(colors.ink.copy(alpha = 0.05f))
                                        .combinedClickable(
                                            interactionSource = interaction,
                                            indication = null,
                                            onClick = { onOpen(photo, index) }
                                        )
                                        .padding(horizontal = 7.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        Modifier
                                            .size(44.dp)
                                            .squircle(14.dp)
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
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(Modifier.height(1.dp))
                                        Text(
                                            text = photo.album + "  \u00B7  " + photo.monthLabel,
                                            color = colors.inkSoft,
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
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

@Composable
private fun SearchNote(text: String) {
    val colors = LocalFluidColors.current
    Text(
        text = text,
        color = colors.inkSoft,
        fontSize = 9.5.sp,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = 1.sp,
        modifier = Modifier.padding(start = 4.dp, top = 8.dp, bottom = 6.dp)
    )
}
