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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lovesick44.fluidlens.data.GalleryPhoto
import com.lovesick44.fluidlens.data.GalleryVideo
import com.lovesick44.fluidlens.data.PhotoTone
import com.lovesick44.fluidlens.data.ToneStore
import com.lovesick44.fluidlens.data.brush
import com.lovesick44.fluidlens.data.sceneBrush
import com.lovesick44.fluidlens.theme.GlassSpec
import com.lovesick44.fluidlens.theme.LocalFluidColors
import com.lovesick44.fluidlens.ui.glass.BackdropDraw
import com.lovesick44.fluidlens.ui.glass.DockTab
import com.lovesick44.fluidlens.ui.glass.GalleryImage
import com.lovesick44.fluidlens.ui.glass.LiquidSurface
import com.lovesick44.fluidlens.ui.glass.LocalBackdropAnchored
import com.lovesick44.fluidlens.ui.glass.ScreenTopBar
import com.lovesick44.fluidlens.ui.glass.VideoPoster
import com.lovesick44.fluidlens.ui.glass.bottomContentInset
import com.lovesick44.fluidlens.ui.glass.drawForwardGlyph
import com.lovesick44.fluidlens.ui.glass.drawPlayGlyph
import com.lovesick44.fluidlens.ui.glass.sceneBackdrop
import com.lovesick44.fluidlens.ui.glass.squircle
import com.lovesick44.fluidlens.ui.glass.topContentInset
import java.time.LocalDate

private data class HomeMonth(
    val key: String,
    val label: String,
    val photos: List<GalleryPhoto>,
    val videoCount: Int
)

private fun monthKeyOf(d: LocalDate): String = "%04d-%02d".format(d.year, d.monthValue)

private fun monthLabelOf(d: LocalDate): String =
    d.month.name.lowercase().replaceFirstChar { it.uppercase() } + " " + d.year

/** "38 photos  ·  5 videos" for a month card or row. */
private fun monthCounts(photosCount: Int, videosCount: Int): String {
    val parts = ArrayList<String>()
    if (photosCount > 0) parts += photosCount.toString() + if (photosCount == 1) " photo" else " photos"
    if (videosCount > 0) parts += videosCount.toString() + if (videosCount == 1) " video" else " videos"
    return if (parts.isEmpty()) "empty" else parts.joinToString("  \u00B7  ")
}

/**
 * Home (refined): "Fluid Lens" + newest month on the left with bin / search / gear on the right.
 * Then the THIS MONTH hero card (wide squircle with a glass caption bar), the PHOTOS / VIDEOS /
 * ALBUMS counts strip, a RECENT strip that mixes photos and videos (videos get a play + duration
 * badge and open the player), and MONTHS rows with a cover, counts and a forward glyph.
 */
@Composable
fun HomeScreen(
    photos: List<GalleryPhoto>,
    videos: List<GalleryVideo>,
    tones: ToneStore,
    spec: GlassSpec,
    onOpen: (GalleryPhoto, Int) -> Unit,
    onNavigate: (DockTab) -> Unit,
    modifier: Modifier = Modifier,
    onSearch: () -> Unit = {},
    onSettings: () -> Unit = {},
    onTrash: () -> Unit = {},
    showCounts: Boolean = true,
    recentVideos: Boolean = true,
    onPlayVideo: (GalleryVideo) -> Unit = {}
) {
    val colors = LocalFluidColors.current
    val topInset = topContentInset()
    val bottomInset = bottomContentInset()
    val tonesVersion = tones.version
    val backdropColors = remember(photos, tonesVersion) { photos.take(12).map { tones[it.key].average } }
    val backdrop = remember(backdropColors) { sceneBackdrop(sceneBrush(backdropColors)) }
    val newest = photos.firstOrNull()
    val newestTone: PhotoTone? = if (newest != null) tones[newest.key] else null
    val newestBackdrop = remember(newestTone) {
        if (newest != null && newestTone != null) sceneBackdrop(newestTone.brush()) else null
    }
    val libraryAvg = newestTone?.average ?: colors.rimBase
    val homeMonths = remember(photos, videos) {
        val photosByKey = LinkedHashMap<String, MutableList<GalleryPhoto>>()
        photos.forEach { p -> photosByKey.getOrPut(p.monthKey) { ArrayList() }.add(p) }
        val videoCounts = HashMap<String, Int>()
        videos.forEach { v ->
            val k = monthKeyOf(v.date)
            videoCounts[k] = (videoCounts[k] ?: 0) + 1
        }
        val labels = HashMap<String, String>()
        photos.forEach { p -> labels[p.monthKey] = p.monthLabel }
        videos.forEach { v ->
            val k = monthKeyOf(v.date)
            if (k !in labels) labels[k] = monthLabelOf(v.date)
        }
        val keys = (photosByKey.keys + videoCounts.keys).distinct().sortedDescending()
        keys.map { k -> HomeMonth(k, labels[k] ?: k, photosByKey[k] ?: emptyList(), videoCounts[k] ?: 0) }
    }
    val thisMonth = homeMonths.firstOrNull()
    val albumCount = remember(photos, videos) {
        (photos.map { it.album } + videos.map { it.album }).filter { it.isNotBlank() }.distinct().size
    }
    // RECENT: newest photos plus, when enabled, newest videos, merged by date.
    val recent = remember(photos, videos, recentVideos) {
        if (!recentVideos) {
            photos.take(12).map { it as Any }
        } else {
            val merged = ArrayList<Pair<Any, Long>>()
            photos.take(12).forEach { merged += (it as Any) to it.date.toEpochDay() }
            videos.take(12).forEach { merged += (it as Any) to it.date.toEpochDay() * 2 + 1 }
            merged.sortedByDescending { it.second }.take(12).map { it.first }
        }
    }

    Box(modifier.fillMaxSize()) {
        // Glass inside the scrolling feed samples its backdrop locally (LocalBackdropAnchored),
        // so the stat pills, month chips and hero badges never re-run AGSL / blur while scrolling.
        // The feed itself is lazy: hero / strip / recent / each month row are separate items, so
        // a library with years of months only composes the rows on screen instead of all of them
        // on every entry to Home.
        CompositionLocalProvider(LocalBackdropAnchored provides false) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = topInset + 4.dp,
                start = 12.dp,
                end = 12.dp,
                bottom = bottomInset + 12.dp
            )
        ) {
            if (photos.isEmpty() && videos.isEmpty()) {
                item(key = "empty") {
                    EmptyNote(
                        title = "No photos yet",
                        body = "Photos saved on this device will pour in here as soon as the gallery has some.",
                        spec = spec,
                        backdrop = backdrop,
                        contentAverage = colors.rimBase,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
            } else {
                // ---- THIS MONTH hero card ----
                if (newest != null && newestTone != null && thisMonth != null) {
                    item(key = "hero") {
                    val heroInteraction = remember(newest.id) { MutableInteractionSource() }
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .aspectRatio(1.55f)
                            .squircle(30.dp)
                            .combinedClickable(
                                interactionSource = heroInteraction,
                                indication = null,
                                onClick = { onNavigate(DockTab.PICS) }
                            )
                    ) {
                        GalleryImage(
                            model = newest.uri,
                            contentDescription = newest.title,
                            modifier = Modifier.fillMaxSize(),
                            placeholder = newestTone.average,
                            // Large hero card: a sharper system thumbnail than the small tiles.
                            thumbPx = 512
                        )
                        Box(
                            Modifier
                                .matchParentSize()
                                .background(
                                    Brush.verticalGradient(
                                        0.48f to Color.Transparent,
                                        1f to Color(0x66201410)
                                    )
                                )
                        )
                        LiquidSurface(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(10.dp)
                                .height(26.dp),
                            radius = 13.dp,
                            spec = spec,
                            backdrop = newestBackdrop,
                            contentAverage = newestTone.average,
                            castShadow = false,
                            contentPadding = PaddingValues(horizontal = 11.dp)
                        ) {
                            // Fill the pill height so the label centres inside it (a bare align() on a
                            // wrap-content surface is ignored and leaves the text stuck at the top).
                            Box(Modifier.fillMaxHeight(), contentAlignment = Alignment.Center) {
                                Text(
                                    text = "THIS MONTH",
                                    color = colors.ink,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.8.sp,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                        LiquidSurface(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(10.dp)
                                .fillMaxWidth()
                                .height(48.dp),
                            radius = 22.dp,
                            spec = spec,
                            backdrop = newestBackdrop,
                            contentAverage = newestTone.average,
                            castShadow = false,
                            contentPadding = PaddingValues(horizontal = 14.dp)
                        ) {
                            Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = thisMonth.label,
                                    color = colors.ink,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = monthCounts(thisMonth.photos.size, thisMonth.videoCount),
                                    color = colors.inkSoft,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    }
                }

                // ---- Counts strip: PHOTOS / VIDEOS / ALBUMS ----
                if (showCounts) {
                    item(key = "counts") {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StatPill("PHOTOS", photos.size, spec, backdrop, libraryAvg, Modifier.weight(1f))
                            StatPill("VIDEOS", videos.size, spec, backdrop, libraryAvg, Modifier.weight(1f))
                            StatPill("ALBUMS", albumCount, spec, backdrop, libraryAvg, Modifier.weight(1f))
                        }
                    }
                }

                // ---- Recent strip: photos + videos mixed ----
                item(key = "recent-note") {
                    HomeNote("RECENT", trailing = "See all \u203A", onTrailing = { onNavigate(DockTab.PICS) })
                }
                item(key = "recent") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    recent.forEach { entry ->
                        when (entry) {
                            is GalleryPhoto -> {
                                val interaction = remember(entry.id) { MutableInteractionSource() }
                                val tone = tones[entry.key]
                                Box(
                                    Modifier
                                        .size(84.dp)
                                        .squircle(22.dp)
                                        .combinedClickable(
                                            interactionSource = interaction,
                                            indication = null,
                                            onClick = {
                                                val index = photos.indexOf(entry).coerceAtLeast(0)
                                                onOpen(entry, index)
                                            }
                                        )
                                ) {
                                    GalleryImage(
                                        model = entry.uri,
                                        contentDescription = entry.title,
                                        modifier = Modifier.fillMaxSize(),
                                        placeholder = tone.average
                                    )
                                }
                            }
                            is GalleryVideo -> {
                                val interaction = remember(entry.id) { MutableInteractionSource() }
                                val tone = tones[entry.key]
                                Box(
                                    Modifier
                                        .size(84.dp)
                                        .squircle(22.dp)
                                        .combinedClickable(
                                            interactionSource = interaction,
                                            indication = null,
                                            onClick = { onPlayVideo(entry) }
                                        )
                                ) {
                                    VideoPoster(
                                        video = entry,
                                        contentDescription = entry.title,
                                        modifier = Modifier.fillMaxSize(),
                                        placeholder = tone.average
                                    )
                                    LiquidSurface(
                                        modifier = Modifier
                                            .align(Alignment.BottomStart)
                                            .padding(5.dp)
                                            .height(20.dp),
                                        radius = 10.dp,
                                        spec = spec,
                                        backdrop = null,
                                        contentAverage = tone.average,
                                        castShadow = false,
                                        contentPadding = PaddingValues(start = 4.dp, end = 6.dp)
                                    ) {
                                        Row(Modifier.fillMaxHeight(), verticalAlignment = Alignment.CenterVertically) {
                                            Canvas(Modifier.size(9.dp)) {
                                                drawPlayGlyph(colors.ink, 1.dp.toPx())
                                            }
                                            Spacer(Modifier.width(2.dp))
                                            Text(
                                                text = entry.durationLabel,
                                                color = colors.ink,
                                                fontSize = 8.5.sp,
                                                fontWeight = FontWeight.ExtraBold,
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
                }

                // ---- Month rows ----
                item(key = "months-note") {
                    HomeNote("MONTHS", trailing = homeMonths.size.toString() + if (homeMonths.size == 1) " month" else " months")
                }
                itemsIndexed(homeMonths, key = { _, m -> m.key }) { index, m ->
                        val interaction = remember(m.key) { MutableInteractionSource() }
                        val cover = m.photos.firstOrNull()
                        val coverTone = if (cover != null) tones[cover.key] else null
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(58.dp)
                                .squircle(29.dp, 2f)
                                .background(colors.ink.copy(alpha = 0.05f))
                                .combinedClickable(
                                    interactionSource = interaction,
                                    indication = null,
                                    onClick = { onNavigate(DockTab.PICS) }
                                )
                                .padding(horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                Modifier
                                    .size(42.dp)
                                    .squircle(13.dp)
                                    .background(colors.ink.copy(alpha = 0.07f))
                            ) {
                                if (cover != null && coverTone != null) {
                                    GalleryImage(
                                        model = cover.uri,
                                        contentDescription = cover.title,
                                        modifier = Modifier.fillMaxSize(),
                                        placeholder = coverTone.average
                                    )
                                }
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = m.label,
                                    color = colors.ink,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = monthCounts(m.photos.size, m.videoCount),
                                    color = colors.inkSoft,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Box(
                                Modifier
                                    .size(26.dp)
                                    .squircle(13.dp)
                                    .background(colors.ink.copy(alpha = 0.06f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Canvas(Modifier.size(11.dp)) {
                                    drawForwardGlyph(colors.ink.copy(alpha = 0.62f), 1.7.dp.toPx())
                                }
                            }
                        }
                    if (index < homeMonths.lastIndex) Spacer(Modifier.height(7.dp))
                    }
                }
            }
        }

        // Top bar: the app name + newest month, then bin / search / gear - the only place those live.
        ScreenTopBar(
            title = "Fluid Lens",
            subtitle = newest?.monthLabel,
            spec = spec,
            backdrop = backdrop,
            contentAverage = libraryAvg,
            modifier = Modifier.align(Alignment.TopCenter),
            onSearch = onSearch,
            onTrash = onTrash,
            onSettings = onSettings
        )
    }
}

/** One glass cell of the Home counts strip: bold count over a small uppercase label. */
@Composable
private fun StatPill(
    label: String,
    count: Int,
    spec: GlassSpec,
    backdrop: BackdropDraw?,
    average: Color,
    modifier: Modifier = Modifier
) {
    val colors = LocalFluidColors.current
    LiquidSurface(
        modifier = modifier.height(58.dp),
        radius = 29.dp,
        spec = spec,
        backdrop = backdrop,
        contentAverage = average,
        castShadow = false
    ) {
        // Center inside the fixed-size pill: the surface body wraps its content, so a bare
        // align() would do nothing and the count/label would sit in the top-left corner.
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = count.toString(),
                    color = colors.ink,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = label,
                    color = colors.inkSoft,
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.sp,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

/** Section header: small caps label on the left and optional trailing text ("See all >", "6 months"). */
@Composable
private fun HomeNote(text: String, trailing: String? = null, onTrailing: (() -> Unit)? = null) {
    val colors = LocalFluidColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 4.dp, end = 4.dp, top = 14.dp, bottom = 8.dp),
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
            val interaction = remember { MutableInteractionSource() }
            Text(
                text = trailing,
                color = colors.ink.copy(alpha = 0.66f),
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                modifier = if (onTrailing != null) {
                    Modifier.combinedClickable(
                        interactionSource = interaction,
                        indication = null,
                        onClick = onTrailing
                    ).padding(start = 10.dp, top = 2.dp, bottom = 2.dp)
                } else Modifier
            )
        }
    }
}
