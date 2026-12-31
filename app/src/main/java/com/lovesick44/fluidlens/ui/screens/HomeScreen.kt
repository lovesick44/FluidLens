@file:OptIn(ExperimentalFoundationApi::class)

package com.lovesick44.fluidlens.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lovesick44.fluidlens.data.MockPhoto
import com.lovesick44.fluidlens.data.MockVideo
import com.lovesick44.fluidlens.data.drawMockPhoto
import com.lovesick44.fluidlens.data.sceneBrush
import com.lovesick44.fluidlens.theme.GlassSpec
import com.lovesick44.fluidlens.theme.LocalFluidColors
import com.lovesick44.fluidlens.ui.glass.DockTab
import com.lovesick44.fluidlens.ui.glass.LiquidSurface
import com.lovesick44.fluidlens.ui.glass.ScreenTopBar
import com.lovesick44.fluidlens.ui.glass.bottomContentInset
import com.lovesick44.fluidlens.ui.glass.drawDockGlyph
import com.lovesick44.fluidlens.ui.glass.sceneBackdrop
import com.lovesick44.fluidlens.ui.glass.squircle
import com.lovesick44.fluidlens.ui.glass.topContentInset

private data class QuickLink(val tab: DockTab, val label: String, val sub: String)

/**
 * Home: a hero memory card, liquid stat pills, a scroll of recent photo pills and quick links into
 * the other four tabs. Search and the gear-only settings pill live in the top bar.
 */
@Composable
fun HomeScreen(
    photos: List<MockPhoto>,
    videos: List<MockVideo>,
    spec: GlassSpec,
    onOpen: (MockPhoto, Int) -> Unit,
    onNavigate: (DockTab) -> Unit,
    modifier: Modifier = Modifier,
    onSearch: () -> Unit = {},
    onSettings: () -> Unit = {}
) {
    val colors = LocalFluidColors.current
    val topInset = topContentInset()
    val bottomInset = bottomContentInset()
    val backdrop = remember(photos) { sceneBackdrop(sceneBrush(photos.take(12))) }
    val featured = photos.firstOrNull()
    val featuredBackdrop = remember(featured) {
        if (featured != null) sceneBackdrop(sceneBrush(listOf(featured))) else null
    }
    val albumCount = remember(photos) { photos.map { it.album }.distinct().size }
    val links = listOf(
        QuickLink(DockTab.PICS, "Pics", photos.size.toString() + " photos"),
        QuickLink(DockTab.VIDEOS, "Videos", videos.size.toString() + " clips"),
        QuickLink(DockTab.ALBUMS, "Albums", albumCount.toString() + " albums"),
        QuickLink(DockTab.MOMENTS, "Moments", "This month in colour")
    )

    Box(modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(top = topInset + 6.dp, start = 14.dp, end = 14.dp)
        ) {
            // ---- Hero memory card ----
            if (featured != null) {
                val heroInteraction = remember(featured.id) { MutableInteractionSource() }
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(228.dp)
                        .squircle(36.dp)
                        .combinedClickable(
                            interactionSource = heroInteraction,
                            indication = null,
                            onClick = { onOpen(featured, 0) }
                        )
                ) {
                    Canvas(Modifier.fillMaxSize()) { drawMockPhoto(featured) }
                    // "On this day" bead, top-left.
                    LiquidSurface(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(12.dp)
                            .height(38.dp),
                        radius = 19.dp,
                        spec = spec,
                        backdrop = featuredBackdrop,
                        contentAverage = featured.average,
                        castShadow = false,
                        contentPadding = PaddingValues(horizontal = 14.dp)
                    ) {
                        Row(Modifier.fillMaxHeight(), verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "On this day",
                                color = colors.ink,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                    }
                    // Glass caption pill pouring over the bottom-left of the photo.
                    LiquidSurface(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(12.dp)
                            .height(64.dp),
                        radius = 32.dp,
                        spec = spec,
                        backdrop = featuredBackdrop,
                        contentAverage = featured.average,
                        castShadow = false,
                        onClick = { onOpen(featured, 0) },
                        contentPadding = PaddingValues(horizontal = 18.dp)
                    ) {
                        Column(Modifier.fillMaxHeight(), verticalArrangement = Arrangement.Center) {
                            Text(
                                text = featured.title,
                                color = colors.ink,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false
                            )
                            Text(
                                text = featured.album + "  \u00B7  " + featured.date,
                                color = colors.inkSoft,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
            }

            // ---- Stat pills ----
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val stats: List<Pair<String, String>> = listOf(
                    Pair("Photos", photos.size.toString()),
                    Pair("Albums", albumCount.toString()),
                    Pair("Videos", videos.size.toString())
                )
                stats.forEach { stat ->
                    val label = stat.first
                    val value = stat.second
                    LiquidSurface(
                        modifier = Modifier.weight(1f).height(80.dp),
                        radius = 28.dp,
                        spec = spec,
                        backdrop = backdrop,
                        contentAverage = colors.rimBase,
                        castShadow = false,
                        contentPadding = PaddingValues(8.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = value,
                                color = colors.ink,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = label,
                                color = colors.inkSoft,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(18.dp))

            // ---- Recent pills (horizontal scroll) ----
            Text(
                text = "Recent pours",
                color = colors.ink,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(start = 6.dp, bottom = 10.dp)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                photos.take(8).forEachIndexed { index, photo ->
                    val interaction = remember(photo.id) { MutableInteractionSource() }
                    val cardBackdrop = remember(photo.id) { sceneBackdrop(sceneBrush(listOf(photo))) }
                    Box(
                        Modifier
                            .width(128.dp)
                            .height(164.dp)
                            .squircle(30.dp)
                            .combinedClickable(
                                interactionSource = interaction,
                                indication = null,
                                onClick = { onOpen(photo, index) }
                            )
                    ) {
                        Canvas(Modifier.fillMaxSize()) { drawMockPhoto(photo) }
                        LiquidSurface(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(8.dp)
                                .fillMaxWidth()
                                .height(36.dp),
                            radius = 18.dp,
                            spec = spec,
                            backdrop = cardBackdrop,
                            contentAverage = photo.average,
                            castShadow = false,
                            contentPadding = PaddingValues(horizontal = 10.dp)
                        ) {
                            Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = photo.title,
                                    color = colors.ink,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(18.dp))

            // ---- Quick links into the other tabs ----
            Text(
                text = "Jump back in",
                color = colors.ink,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(start = 6.dp, bottom = 10.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                links.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEach { link ->
                            LiquidSurface(
                                modifier = Modifier.weight(1f).height(58.dp),
                                radius = 29.dp,
                                spec = spec,
                                backdrop = backdrop,
                                contentAverage = colors.rimBase,
                                castShadow = false,
                                onClick = { onNavigate(link.tab) },
                                contentPadding = PaddingValues(horizontal = 14.dp)
                            ) {
                                Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                                    Canvas(Modifier.size(20.dp)) {
                                        drawDockGlyph(link.tab, colors.ink, 1.8.dp.toPx())
                                    }
                                    Spacer(Modifier.width(9.dp))
                                    Column {
                                        Text(
                                            text = link.label,
                                            color = colors.ink,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1
                                        )
                                        Text(
                                            text = link.sub,
                                            color = colors.inkSoft,
                                            fontSize = 10.sp,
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
            Spacer(Modifier.height(bottomInset))
        }

        // Top bar: "Home" title pill + search + gear-only settings.
        ScreenTopBar(
            title = "Home",
            subtitle = featured?.monthLabel,
            spec = spec,
            backdrop = backdrop,
            contentAverage = featured?.average ?: colors.rimBase,
            modifier = Modifier.align(Alignment.TopCenter),
            onSearch = onSearch,
            onSettings = onSettings
        )
    }
}
