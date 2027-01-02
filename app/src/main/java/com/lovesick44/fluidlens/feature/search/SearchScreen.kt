@file:OptIn(ExperimentalFoundationApi::class)

package com.lovesick44.fluidlens.feature.search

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lovesick44.fluidlens.data.GalleryPhoto
import com.lovesick44.fluidlens.data.GalleryVideo
import com.lovesick44.fluidlens.data.SearchMatch
import com.lovesick44.fluidlens.data.ToneStore
import com.lovesick44.fluidlens.data.sceneBrush
import com.lovesick44.fluidlens.theme.GlassSpec
import com.lovesick44.fluidlens.theme.LocalFluidColors
import com.lovesick44.fluidlens.theme.averageColors
import com.lovesick44.fluidlens.ui.glass.GalleryImage
import com.lovesick44.fluidlens.ui.glass.LiquidSurface
import com.lovesick44.fluidlens.ui.glass.LocalBackdropAnchored
import com.lovesick44.fluidlens.ui.glass.VideoPoster
import com.lovesick44.fluidlens.ui.glass.bottomContentInset
import com.lovesick44.fluidlens.ui.glass.drawCloseGlyph
import com.lovesick44.fluidlens.ui.glass.drawSearchGlyph
import com.lovesick44.fluidlens.ui.glass.sceneBackdrop
import com.lovesick44.fluidlens.ui.glass.squircle
import com.lovesick44.fluidlens.ui.glass.topContentInset
import com.lovesick44.fluidlens.ui.kit.EmptyNote
import com.lovesick44.fluidlens.ui.kit.EscButton

/** Broad queries (e.g. one letter) are capped so typing never composes hundreds of image rows. */
private const val SEARCH_MAX_RESULTS = 60

/**
 * One search hit: a photo (with its index in the photo list, so the viewer opens on the right
 * photo) or a video. [key] is unique across both kinds so the lazy result list can key on it.
 */
private sealed interface SearchHit {
    val key: String

    data class Photo(val index: Int, val photo: GalleryPhoto) : SearchHit {
        override val key: String get() = "p" + photo.id
    }

    data class Video(val video: GalleryVideo) : SearchHit {
        override val key: String get() = "v" + video.id
    }
}

/**
 * Search page (revamped): a glass capsule field with the lens glyph, a round clear button and a
 * true-circle Esc button on the right. With an empty field it shows a 4-column RECENT grid and
 * ALBUMS chips carrying their photo counts; typing switches to a lazy result list (thumb, name,
 * album - month, PHOTO / VIDEO tag) that only composes the rows on screen and caps broad matches.
 * Matching is filename-first (SearchMatch): any piece of the real file name finds the item, and
 * photos and videos are both searched.
 */
@Composable
fun SearchScreen(
    photos: List<GalleryPhoto>,
    tones: ToneStore,
    spec: GlassSpec,
    onOpen: (GalleryPhoto, Int) -> Unit,
    modifier: Modifier = Modifier,
    onBack: () -> Unit = {},
    videos: List<GalleryVideo> = emptyList(),
    onOpenVideo: (GalleryVideo) -> Unit = {}
) {
    val colors = LocalFluidColors.current
    var query by remember { mutableStateOf("") }
    val typed = query.isNotBlank()
    // Only the matches that will be drawn are kept: photos first, then videos. SearchMatch works
    // on the RAW file name, so underscores, the extension and any middle fragment of a real file
    // name match, as well as the old title / album / month / date matches.
    val matches: List<SearchHit> = remember(query, photos, videos) {
        if (query.isBlank()) {
            emptyList()
        } else {
            val photoHits = photos.withIndex().filter { (_, p) ->
                SearchMatch.matches(query, p.fileName, p.title, p.album, p.monthLabel, p.date.toString())
            }.map { SearchHit.Photo(it.index, it.value) }
            val videoHits = videos.filter { v ->
                SearchMatch.matches(query, v.fileName, v.title, v.album, v.monthLabel, v.date.toString())
            }.map { SearchHit.Video(it) }
            photoHits + videoHits
        }
    }
    val shown = remember(matches) { matches.take(SEARCH_MAX_RESULTS) }
    val albumCounts = remember(photos) {
        photos.map { it.album }.filter { it.isNotBlank() }
            .groupingBy { it }.eachCount()
            .toList().sortedBy { it.first.lowercase() }
    }
    val recent = remember(photos) { photos.take(16).withIndex().toList() }
    val topInset = topContentInset()
    val bottomInset = bottomContentInset()
    val backdropColors = photos.take(12).map { tones[it.key].average }
    val backdrop = remember(backdropColors, colors.dark) { sceneBackdrop(sceneBrush(backdropColors, colors.dark)) }
    val libraryAvg = averageColors(
        if (backdropColors.isEmpty()) listOf(colors.rimBase) else backdropColors
    )
    val ink = colors.ink
    val inkSoft = colors.inkSoft
    val fieldStyle = remember(ink) {
        TextStyle(color = ink, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, lineHeight = 16.sp)
    }
    val hintStyle = remember(inkSoft) {
        TextStyle(color = inkSoft.copy(alpha = 0.82f), fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, lineHeight = 16.sp)
    }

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
                            drawSearchGlyph(ink.copy(alpha = 0.66f), this.size.width * 0.095f)
                        }
                        Spacer(Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (query.isEmpty()) {
                                Text(
                                    text = "Search photos, videos, albums",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = hintStyle
                                )
                            }
                            BasicTextField(
                                value = query,
                                onValueChange = { query = it },
                                singleLine = true,
                                textStyle = fieldStyle,
                                cursorBrush = SolidColor(ink),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .align(Alignment.CenterStart)
                            )
                        }
                        if (query.isNotEmpty()) {
                            val clearInteraction = remember { MutableInteractionSource() }
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .squircle(12.dp, 2f)
                                    .background(ink.copy(alpha = 0.09f))
                                    .combinedClickable(
                                        interactionSource = clearInteraction,
                                        indication = null,
                                        onClick = { query = "" }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Canvas(Modifier.size(11.dp)) {
                                    drawCloseGlyph(ink.copy(alpha = 0.78f), 2.dp.toPx())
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

            Spacer(Modifier.height(6.dp))

            // ---- Body ----
            if (!typed) {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    item(key = "recent-note") { SearchNote("RECENT") }
                    item(key = "recent-grid") {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            recent.chunked(4).forEach { rowItems ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    rowItems.forEach { entry ->
                                        val photo = entry.value
                                        val index = entry.index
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
                                    repeat(4 - rowItems.size) {
                                        Spacer(Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                    if (albumCounts.isNotEmpty()) {
                        item(key = "albums-note") { SearchNote("ALBUMS", trailing = albumCounts.size.toString()) }
                        item(key = "albums-chips") {
                            // Suggestion chips scroll sideways inside a lazy list: sample the backdrop
                            // locally (LocalBackdropAnchored) so the glass is not re-run per frame.
                            CompositionLocalProvider(LocalBackdropAnchored provides false) {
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
                                        Row(
                                            modifier = Modifier
                                                .fillMaxHeight()
                                                .padding(horizontal = 0.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = album,
                                                color = ink.copy(alpha = 0.86f),
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                            Spacer(Modifier.width(5.dp))
                                            Text(
                                                text = count.toString(),
                                                color = ink.copy(alpha = 0.5f),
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
                        }
                    }
                    item(key = "bottom-space") { Spacer(Modifier.height(bottomInset + 12.dp)) }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    item(key = "results-note") {
                        SearchNote(
                            text = when (matches.size) {
                                0 -> "NO RESULTS"
                                1 -> "1 RESULT"
                                else -> matches.size.toString() + " RESULTS"
                            }
                        )
                    }
                    if (matches.isEmpty()) {
                        item(key = "no-results") {
                            EmptyNote(
                                title = "No matches",
                                body = "Nothing matches \"" + query + "\". Try a piece of the file name like IMG_ or .jpg, an album, or a date like 2027.",
                                spec = spec,
                                backdrop = backdrop,
                                contentAverage = libraryAvg
                            )
                        }
                    } else {
                        items(shown, key = { it.key }) { hit ->
                            SearchResultRow(
                                hit = hit,
                                tones = tones,
                                ink = ink,
                                inkSoft = inkSoft,
                                placeholder = libraryAvg,
                                onOpen = onOpen,
                                onOpenVideo = onOpenVideo
                            )
                        }
                        if (matches.size > shown.size) {
                            item(key = "more") {
                                Text(
                                    text = "Showing the first " + shown.size + " of " + matches.size + " matches. Keep typing to narrow it down.",
                                    color = inkSoft,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.padding(start = 4.dp, top = 2.dp, end = 4.dp)
                                )
                            }
                        }
                    }
                    item(key = "bottom-space-2") { Spacer(Modifier.height(bottomInset + 12.dp)) }
                }
            }
        }
    }
}

/**
 * One result row: thumb (photo, or the clip's poster frame), name, album - month, and a small
 * PHOTO / VIDEO tag. Photos open in the photo viewer on their index; videos open the player.
 */
@Composable
private fun SearchResultRow(
    hit: SearchHit,
    tones: ToneStore,
    ink: Color,
    inkSoft: Color,
    placeholder: Color,
    onOpen: (GalleryPhoto, Int) -> Unit,
    onOpenVideo: (GalleryVideo) -> Unit
) {
    val title = when (hit) {
        is SearchHit.Photo -> hit.photo.title
        is SearchHit.Video -> hit.video.title
    }
    val meta = when (hit) {
        is SearchHit.Photo -> hit.photo.album + "  \u00B7  " + hit.photo.monthLabel
        is SearchHit.Video -> hit.video.album + "  \u00B7  " + hit.video.monthLabel
    }
    val tag = if (hit is SearchHit.Video) "VIDEO" else "PHOTO"
    val click: () -> Unit = when (hit) {
        is SearchHit.Photo -> {
            val photo = hit.photo
            val index = hit.index
            { onOpen(photo, index) }
        }
        is SearchHit.Video -> {
            val video = hit.video
            { onOpenVideo(video) }
        }
    }
    val interaction = remember(hit.key) { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .squircle(30.dp, 2f)
            .background(ink.copy(alpha = 0.05f))
            .combinedClickable(
                interactionSource = interaction,
                indication = null,
                onClick = click
            )
            .padding(start = 7.dp, end = 12.dp, top = 7.dp, bottom = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(46.dp)
                .squircle(13.dp)
        ) {
            when (hit) {
                is SearchHit.Photo -> GalleryImage(
                    model = hit.photo.uri,
                    contentDescription = hit.photo.title,
                    modifier = Modifier.fillMaxSize(),
                    placeholder = tones[hit.photo.key].average
                )
                is SearchHit.Video -> VideoPoster(
                    video = hit.video,
                    contentDescription = hit.video.title,
                    modifier = Modifier.fillMaxSize(),
                    placeholder = placeholder
                )
            }
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                color = ink,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = meta,
                color = inkSoft,
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(8.dp))
        Text(
            text = tag,
            color = inkSoft,
            fontSize = 8.5.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 0.8.sp,
            maxLines = 1,
            softWrap = false
        )
    }
}

/** Section header: small caps label, optional trailing text on the right. */
@Composable
private fun SearchNote(text: String, trailing: String? = null) {
    val colors = LocalFluidColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 4.dp, end = 4.dp, top = 8.dp, bottom = 4.dp),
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
