@file:OptIn(ExperimentalFoundationApi::class)

package com.lovesick44.fluidlens.feature.moments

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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lovesick44.fluidlens.data.GalleryPhoto
import com.lovesick44.fluidlens.data.ToneStore
import com.lovesick44.fluidlens.data.brush
import com.lovesick44.fluidlens.data.moodOf
import com.lovesick44.fluidlens.data.sceneBrush
import com.lovesick44.fluidlens.theme.GlassSpec
import com.lovesick44.fluidlens.theme.LocalFluidColors
import com.lovesick44.fluidlens.theme.averageColors
import com.lovesick44.fluidlens.ui.glass.GalleryImage
import com.lovesick44.fluidlens.ui.glass.LiquidSurface
import com.lovesick44.fluidlens.ui.glass.LocalBackdropAnchored
import com.lovesick44.fluidlens.ui.glass.ScreenTopBar
import com.lovesick44.fluidlens.ui.glass.bottomContentInset
import com.lovesick44.fluidlens.ui.glass.drawBackGlyph
import com.lovesick44.fluidlens.ui.glass.drawForwardGlyph
import com.lovesick44.fluidlens.ui.glass.drawOpenGlyph
import com.lovesick44.fluidlens.ui.glass.drawPlayGlyph
import com.lovesick44.fluidlens.ui.glass.drawShuffleGlyph
import com.lovesick44.fluidlens.ui.glass.sceneBackdrop
import com.lovesick44.fluidlens.ui.glass.squircle
import com.lovesick44.fluidlens.ui.glass.topContentInset
import com.lovesick44.fluidlens.ui.kit.EmptyNote
import com.lovesick44.fluidlens.ui.kit.RoundGlyphButton

/**
 * Moments — the creative fifth tab. A month pill picks the digest (stepped with the round
 * previous / next month arrows); the "This month in colour" card distils that month's real photos
 * into up to five colour pills (one palette average per album) and carries a slideshow button and
 * a shuffle button. Below it each album with photos in the month gets a pill card showing its
 * cover, a round open button and a glass caption whose mood word comes from the cover's palette.
 */
@Composable
fun MomentsScreen(
    photos: List<GalleryPhoto>,
    tones: ToneStore,
    spec: GlassSpec,
    onOpen: (GalleryPhoto, Int) -> Unit,
    modifier: Modifier = Modifier,
    onOpenSlideshow: (GalleryPhoto, Int) -> Unit = { _, _ -> },
    onOpenPics: () -> Unit = {},
    onSearch: () -> Unit = {},
    onSettings: () -> Unit = {}
) {
    val colors = LocalFluidColors.current
    val topInset = topContentInset()
    val bottomInset = bottomContentInset()
    val backdropColors = photos.take(12).map { tones[it.key].average }
    val backdrop = remember(backdropColors, colors.dark) { sceneBackdrop(sceneBrush(backdropColors, colors.dark)) }
    val months = remember(photos) { photos.map { it.monthLabel to it.monthKey }.distinct() }
    var selectedMonth by remember(photos) { mutableStateOf(months.firstOrNull()?.second ?: "") }
    val activeMonth = if (months.any { it.second == selectedMonth }) selectedMonth else (months.firstOrNull()?.second ?: "")
    val activeIndex = months.indexOfFirst { it.second == activeMonth }
    val monthPhotos = remember(photos, activeMonth) { photos.filter { it.monthKey == activeMonth } }
    val albumGroups = remember(monthPhotos) { monthPhotos.groupBy { it.album }.toList() }
    val swatches: List<Color> = albumGroups.take(5).map { entry ->
        averageColors(entry.second.map { tones[it.key].average })
    }
    val monthAvg = averageColors(monthPhotos.map { tones[it.key].average })
    val monthBackdropColors = monthPhotos.take(8).map { tones[it.key].average }
    val monthBackdrop = remember(monthBackdropColors, colors.dark) { sceneBackdrop(sceneBrush(monthBackdropColors, colors.dark)) }

    Box(modifier.fillMaxSize()) {
        // Glass inside the scrolling month feed samples its backdrop locally (LocalBackdropAnchored),
        // so month chips and album badges never re-run AGSL / blur while scrolling or scrolling the
        // month strip.
        CompositionLocalProvider(LocalBackdropAnchored provides false) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(top = topInset + 6.dp, start = 14.dp, end = 14.dp)
        ) {
            if (photos.isEmpty()) {
                EmptyNote(
                    title = "No moments yet",
                    body = "Once the gallery has photos, Moments distils each month into its colours and one highlight card per album.",
                    spec = spec,
                    backdrop = backdrop,
                    contentAverage = colors.rimBase,
                    actionLabel = "Open Pics",
                    onAction = onOpenPics
                )
            } else {
                // ---- Month strip: previous arrow, scrollable pills, next arrow ----
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RoundGlyphButton(
                        spec = spec,
                        backdrop = backdrop,
                        contentAverage = monthAvg,
                        label = "Previous month",
                        glyph = { tint, sw -> drawBackGlyph(tint, sw) },
                        onClick = {
                            months.getOrNull(activeIndex - 1)?.let { selectedMonth = it.second }
                        },
                        size = 32.dp
                    )
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        months.forEach { (label: String, key: String) ->
                            val isOn = key == activeMonth
                            LiquidSurface(
                                modifier = Modifier.height(34.dp),
                                radius = 17.dp,
                                spec = spec,
                                backdrop = backdrop,
                                contentAverage = monthAvg,
                                castShadow = false,
                                onClick = { selectedMonth = key },
                                contentPadding = PaddingValues(horizontal = 13.dp)
                            ) {
                                Row(Modifier.fillMaxHeight(), verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = (if (isOn) "\u2713 " else "") + label,
                                        color = colors.ink,
                                        fontSize = 12.sp,
                                        fontWeight = if (isOn) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                    RoundGlyphButton(
                        spec = spec,
                        backdrop = backdrop,
                        contentAverage = monthAvg,
                        label = "Next month",
                        glyph = { tint, sw -> drawForwardGlyph(tint, sw) },
                        onClick = {
                            months.getOrNull(activeIndex + 1)?.let { selectedMonth = it.second }
                        },
                        size = 32.dp
                    )
                }
                Spacer(Modifier.height(12.dp))

                // ---- "This month in colour" card ----
                LiquidSurface(
                    modifier = Modifier.fillMaxWidth(),
                    radius = 28.dp,
                    spec = spec,
                    backdrop = monthBackdrop,
                    contentAverage = monthAvg,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    Column(Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "THIS MONTH IN COLOUR",
                                color = colors.inkSoft,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.5.sp,
                                modifier = Modifier.weight(1f)
                            )
                            // Slideshow: open the month's first photo with auto-advance already on.
                            RoundGlyphButton(
                                spec = spec,
                                backdrop = monthBackdrop,
                                contentAverage = monthAvg,
                                label = "Play slideshow of this month",
                                glyph = { tint, sw -> drawPlayGlyph(tint, sw) },
                                onClick = {
                                    monthPhotos.firstOrNull()?.let { onOpenSlideshow(it, photos.indexOf(it)) }
                                },
                                size = 32.dp
                            )
                            // Shuffle: jump to the first photo of a random album in the month.
                            RoundGlyphButton(
                                spec = spec,
                                backdrop = monthBackdrop,
                                contentAverage = monthAvg,
                                label = "Shuffle photos of this month",
                                glyph = { tint, sw -> drawShuffleGlyph(tint, sw) },
                                onClick = {
                                    val pick = albumGroups.randomOrNull()?.second?.firstOrNull()
                                    if (pick != null) onOpen(pick, photos.indexOf(pick))
                                },
                                size = 32.dp
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        // One glossy colour droplet per album that appears in the month.
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            swatches.forEach { col ->
                                Box(
                                    Modifier
                                        .weight(1f)
                                        .height(30.dp)
                                        .squircle(15.dp)
                                        .background(col)
                                        .background(
                                            Brush.verticalGradient(
                                                listOf(
                                                    Color.White.copy(alpha = 0.45f),
                                                    Color.White.copy(alpha = 0.0f)
                                                )
                                            )
                                        )
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = monthPhotos.size.toString() + " photos  \u00B7  " +
                                albumGroups.size.toString() + " albums  \u00B7  shades " +
                                swatches.size.toString(),
                            color = colors.inkSoft,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))

                // ---- One moment card per album in the month ----
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 6.dp, end = 4.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    Text(
                        text = "Moments",
                        color = colors.ink,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = albumGroups.size.toString() +
                            (if (albumGroups.size == 1) " HIGHLIGHT" else " HIGHLIGHTS"),
                        color = colors.inkSoft,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.4.sp
                    )
                }
                if (monthPhotos.isEmpty()) {
                    Text(
                        text = "No moments this month yet.",
                        color = colors.inkSoft,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(start = 6.dp)
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    albumGroups.forEach { entry ->
                        val album = entry.first
                        val albumPhotos = entry.second
                        val cover = albumPhotos.first()
                        val coverIndex = photos.indexOf(cover)
                        val coverTone = tones[cover.key]
                        val interaction = remember(album, activeMonth) { MutableInteractionSource() }
                        val cardBackdrop = remember(coverTone) { sceneBackdrop(coverTone.brush()) }
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .height(156.dp)
                                .squircle(28.dp)
                                .combinedClickable(
                                    interactionSource = interaction,
                                    indication = null,
                                    onClick = { onOpen(cover, coverIndex) }
                                )
                        ) {
                            GalleryImage(
                                model = cover.uri,
                                contentDescription = cover.title,
                                modifier = Modifier.fillMaxSize(),
                                placeholder = coverTone.average,
                                // Full-width album cover card: a sharper system thumbnail than tiles.
                                thumbPx = 512
                            )
                            // Bottom shade so the caption pill and cover read clearly.
                            Box(
                                Modifier
                                    .matchParentSize()
                                    .background(
                                        Brush.verticalGradient(
                                            0f to Color.Transparent,
                                            0.52f to Color.Transparent,
                                            1f to Color(0x4D140E08)
                                        )
                                    )
                            )
                            // Round open button, top-right over the cover.
                            RoundGlyphButton(
                                spec = spec,
                                backdrop = cardBackdrop,
                                contentAverage = coverTone.average,
                                label = "Open photo",
                                glyph = { tint, sw -> drawOpenGlyph(tint, sw) },
                                onClick = { onOpen(cover, coverIndex) },
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(10.dp),
                                size = 32.dp
                            )
                            // Compact single-line caption pill, bottom-left, refracting the cover.
                            LiquidSurface(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(10.dp)
                                    .height(26.dp),
                                radius = 13.dp,
                                spec = spec,
                                backdrop = cardBackdrop,
                                contentAverage = coverTone.average,
                                castShadow = false,
                                onClick = { onOpen(cover, coverIndex) },
                                contentPadding = PaddingValues(horizontal = 11.dp)
                            ) {
                                Row(Modifier.fillMaxHeight(), verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = album,
                                        color = colors.ink,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        text = albumPhotos.size.toString() +
                                            (if (albumPhotos.size == 1) " photo" else " photos") +
                                            "  \u00B7  " + moodOf(coverTone.average),
                                        color = colors.inkSoft,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(bottomInset))
        }
        }

        ScreenTopBar(
            title = "Moments",
            spec = spec,
            backdrop = backdrop,
            contentAverage = monthAvg,
            modifier = Modifier.align(Alignment.TopCenter),
            subtitle = photos.size.toString() + " photos",
            onSearch = onSearch,
            onSettings = onSettings
        )
    }
}
