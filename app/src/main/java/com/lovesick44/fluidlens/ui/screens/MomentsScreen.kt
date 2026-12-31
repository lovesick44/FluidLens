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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lovesick44.fluidlens.data.MockPhoto
import com.lovesick44.fluidlens.data.drawMockPhoto
import com.lovesick44.fluidlens.data.sceneBrush
import com.lovesick44.fluidlens.theme.GlassSpec
import com.lovesick44.fluidlens.theme.LocalFluidColors
import com.lovesick44.fluidlens.theme.averageColors
import com.lovesick44.fluidlens.ui.glass.LiquidSurface
import com.lovesick44.fluidlens.ui.glass.ScreenTopBar
import com.lovesick44.fluidlens.ui.glass.bottomContentInset
import com.lovesick44.fluidlens.ui.glass.sceneBackdrop
import com.lovesick44.fluidlens.ui.glass.squircle
import com.lovesick44.fluidlens.ui.glass.topContentInset

/** One-line mood per album; the creative "moment" copy shown on each digest card. */
private val MomentCaptions = mapOf(
    "Coastline" to "Salt air and long light",
    "Night Bloom" to "After-dark glow",
    "Terracotta" to "Warm walls, slow afternoons",
    "Moss & Rain" to "Green hush after the storm",
    "Paper Skies" to "Quiet tones, soft edges"
)

/**
 * Moments — the creative fifth tab. A month pill picks the digest; the "This month in colour" card
 * distils that month's photos into up to five colour pills (one average per album), and below it
 * each album that has photos in the month gets a pill card with a refracting glass caption.
 */
@Composable
fun MomentsScreen(
    photos: List<MockPhoto>,
    spec: GlassSpec,
    onOpen: (MockPhoto, Int) -> Unit,
    modifier: Modifier = Modifier,
    onSearch: () -> Unit = {},
    onSettings: () -> Unit = {}
) {
    val colors = LocalFluidColors.current
    val topInset = topContentInset()
    val bottomInset = bottomContentInset()
    val backdrop = remember(photos) { sceneBackdrop(sceneBrush(photos.take(12))) }
    val months = remember(photos) { photos.map { it.monthLabel to it.monthKey }.distinct() }
    var selectedMonth by remember { mutableStateOf(months.firstOrNull()?.second ?: "") }
    val monthLabel = months.firstOrNull { it.second == selectedMonth }?.first ?: "This month"
    val monthPhotos = remember(photos, selectedMonth) { photos.filter { it.monthKey == selectedMonth } }
    val albumGroups = remember(monthPhotos) { monthPhotos.groupBy { it.album }.toList() }
    val swatches = remember(albumGroups) {
        albumGroups.take(5).map { entry -> averageColors(entry.second.flatMap { it.palette }) }
    }
    val monthAvg = remember(monthPhotos) { averageColors(monthPhotos.flatMap { it.palette }) }

    Box(modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(top = topInset + 6.dp, start = 14.dp, end = 14.dp)
        ) {
            // ---- Month pills ----
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                months.forEach { (label: String, key: String) ->
                    val isOn = key == selectedMonth
                    LiquidSurface(
                        modifier = Modifier.height(42.dp),
                        radius = 21.dp,
                        spec = spec,
                        backdrop = backdrop,
                        contentAverage = monthAvg,
                        castShadow = false,
                        onClick = { selectedMonth = key },
                        contentPadding = PaddingValues(horizontal = 16.dp)
                    ) {
                        Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = (if (isOn) "\u2713 " else "") + label,
                                color = colors.ink,
                                fontSize = 13.sp,
                                fontWeight = if (isOn) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(14.dp))

            // ---- "This month in colour" card ----
            LiquidSurface(
                modifier = Modifier.fillMaxWidth(),
                radius = 36.dp,
                spec = spec,
                backdrop = remember(monthPhotos) { sceneBackdrop(sceneBrush(monthPhotos.take(8))) },
                contentAverage = monthAvg,
                contentPadding = PaddingValues(20.dp)
            ) {
                Column(Modifier.fillMaxWidth()) {
                    Text(
                        text = "THIS MONTH IN COLOUR",
                        color = colors.inkSoft,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.6.sp
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = monthLabel,
                        color = colors.ink,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(14.dp))
                    // One colour pill per album that appears in the month.
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        swatches.forEach { col ->
                            Box(
                                Modifier
                                    .weight(1f)
                                    .height(54.dp)
                                    .squircle(27.dp)
                                    .background(col)
                            )
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = monthPhotos.size.toString() + " photos  \u00B7  " +
                            albumGroups.size.toString() + " albums  \u00B7  shades " +
                            swatches.size.toString(),
                        color = colors.inkSoft,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
            Spacer(Modifier.height(18.dp))

            // ---- One moment card per album in the month ----
            Text(
                text = "Moments",
                color = colors.ink,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(start = 6.dp, bottom = 10.dp)
            )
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
                    val interaction = remember(album, selectedMonth) { MutableInteractionSource() }
                    val cardBackdrop = remember(cover.id) { sceneBackdrop(sceneBrush(listOf(cover))) }
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(172.dp)
                            .squircle(34.dp)
                            .combinedClickable(
                                interactionSource = interaction,
                                indication = null,
                                onClick = { onOpen(cover, coverIndex) }
                            )
                    ) {
                        Canvas(Modifier.fillMaxSize()) { drawMockPhoto(cover) }
                        // Photo-count pill, top-right.
                        LiquidSurface(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(12.dp)
                                .height(32.dp),
                            radius = 16.dp,
                            spec = spec,
                            backdrop = cardBackdrop,
                            contentAverage = cover.average,
                            castShadow = false,
                            contentPadding = PaddingValues(horizontal = 12.dp)
                        ) {
                            Row(Modifier.fillMaxHeight(), verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = albumPhotos.size.toString() +
                                        (if (albumPhotos.size == 1) " photo" else " photos"),
                                    color = colors.ink,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                            }
                        }
                        // Moment caption pill, bottom-left, refracting the cover.
                        LiquidSurface(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(12.dp)
                                .height(62.dp),
                            radius = 31.dp,
                            spec = spec,
                            backdrop = cardBackdrop,
                            contentAverage = cover.average,
                            castShadow = false,
                            onClick = { onOpen(cover, coverIndex) },
                            contentPadding = PaddingValues(horizontal = 18.dp)
                        ) {
                            Column(Modifier.fillMaxHeight(), verticalArrangement = Arrangement.Center) {
                                Text(
                                    text = album,
                                    color = colors.ink,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                                Text(
                                    text = MomentCaptions[album] ?: "Collected this month",
                                    color = colors.inkSoft,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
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

        ScreenTopBar(
            title = "Moments",
            subtitle = monthLabel,
            spec = spec,
            backdrop = backdrop,
            contentAverage = monthAvg,
            modifier = Modifier.align(Alignment.TopCenter),
            onSearch = onSearch,
            onSettings = onSettings
        )
    }
}
