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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.lovesick44.fluidlens.ui.glass.DockTab
import com.lovesick44.fluidlens.ui.glass.GalleryImage
import com.lovesick44.fluidlens.ui.glass.LiquidSurface
import com.lovesick44.fluidlens.ui.glass.ScreenTopBar
import com.lovesick44.fluidlens.ui.glass.bottomContentInset
import com.lovesick44.fluidlens.ui.glass.drawForwardGlyph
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

/**
 * Home: "Fluid Lens" title + newest month, a wide hero card for this month's photos, a
 * horizontal RECENT strip, and MONTHS rows with photo / video counts. Month text and the
 * trash / search / gear buttons appear here only; the other tabs keep to their own pickers.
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
    onTrash: () -> Unit = {}
) {
    val colors = LocalFluidColors.current
    val topInset = topContentInset()
    val bottomInset = bottomContentInset()
    val backdropColors = photos.take(12).map { tones[it.key].average }
    val backdrop = remember(backdropColors) { sceneBackdrop(sceneBrush(backdropColors)) }
    val newest = photos.firstOrNull()
    val newestTone: PhotoTone? = if (newest != null) tones[newest.key] else null
    val newestBackdrop = remember(newestTone) {
        if (newest != null && newestTone != null) sceneBackdrop(newestTone.brush()) else null
    }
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

    Box(modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(top = topInset + 4.dp, start = 14.dp, end = 14.dp)
        ) {
            if (photos.isEmpty()) {
                EmptyNote(
                    title = "No photos yet",
                    body = "Photos saved on this device will pour in here as soon as the gallery has some.",
                    spec = spec,
                    backdrop = backdrop,
                    contentAverage = colors.rimBase,
                    modifier = Modifier.padding(top = 8.dp)
                )
            } else {
                // ---- This month hero card ----
                if (newest != null && newestTone != null && thisMonth != null) {
                    val heroInteraction = remember(newest.id) { MutableInteractionSource() }
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .aspectRatio(1.75f)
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
                            placeholder = newestTone.average
                        )
                        LiquidSurface(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(8.dp)
                                .widthIn(max = 260.dp)
                                .height(36.dp),
                            radius = 18.dp,
                            spec = spec,
                            backdrop = newestBackdrop,
                            contentAverage = newestTone.average,
                            castShadow = false,
                            contentPadding = PaddingValues(horizontal = 12.dp)
                        ) {
                            Row(Modifier.fillMaxHeight(), verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = thisMonth.label,
                                    color = colors.ink,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = thisMonth.photos.size.toString() +
                                        if (thisMonth.photos.size == 1) " photo" else " photos",
                                    color = colors.inkSoft,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                }

                // ---- Recent strip ----
                HomeNote("RECENT")
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    photos.take(12).forEachIndexed { index, photo ->
                        val interaction = remember(photo.id) { MutableInteractionSource() }
                        val tone = tones[photo.key]
                        Box(
                            Modifier
                                .size(86.dp)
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
                }
                Spacer(Modifier.height(6.dp))

                // ---- Month rows ----
                HomeNote("MONTHS")
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    homeMonths.forEach { m ->
                        val interaction = remember(m.key) { MutableInteractionSource() }
                        val cover = m.photos.firstOrNull()
                        val coverTone = if (cover != null) tones[cover.key] else null
                        val parts = ArrayList<String>()
                        if (m.photos.isNotEmpty()) {
                            parts += m.photos.size.toString() + if (m.photos.size == 1) " photo" else " photos"
                        }
                        if (m.videoCount > 0) {
                            parts += m.videoCount.toString() + if (m.videoCount == 1) " video" else " videos"
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(58.dp)
                                .squircle(20.dp)
                                .background(colors.ink.copy(alpha = 0.06f))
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
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.height(1.dp))
                                Text(
                                    text = parts.joinToString("  \u00B7  "),
                                    color = colors.inkSoft,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Canvas(Modifier.size(15.dp)) {
                                drawForwardGlyph(colors.ink.copy(alpha = 0.45f), 1.6.dp.toPx())
                            }
                            Spacer(Modifier.width(4.dp))
                        }
                    }
                }
            }
            Spacer(Modifier.height(bottomInset))
        }

        // Top bar: the app name + newest month, then bin / search / gear - the only place those live.
        ScreenTopBar(
            title = "Fluid Lens",
            subtitle = newest?.monthLabel,
            spec = spec,
            backdrop = backdrop,
            contentAverage = newestTone?.average ?: colors.rimBase,
            modifier = Modifier.align(Alignment.TopCenter),
            onSearch = onSearch,
            onTrash = onTrash,
            onSettings = onSettings
        )
    }
}

@Composable
private fun HomeNote(text: String) {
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
