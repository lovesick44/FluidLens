package com.lovesick44.fluidlens.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lovesick44.fluidlens.data.sceneBrush
import com.lovesick44.fluidlens.theme.GlassQuality
import com.lovesick44.fluidlens.theme.GlassSpec
import com.lovesick44.fluidlens.theme.LocalFluidColors
import com.lovesick44.fluidlens.ui.glass.LiquidSurface
import com.lovesick44.fluidlens.ui.glass.ScreenTopBar
import com.lovesick44.fluidlens.ui.glass.drawLockGlyph
import com.lovesick44.fluidlens.ui.glass.sceneBackdrop
import com.lovesick44.fluidlens.ui.glass.topContentInset

/**
 * Settings overlay (opened from the gear icon in every top bar): a back pill + "Settings" title
 * pill, then the glass quality dial (LOW / MEDIUM / HIGH) selecting the GlassQuality presets that
 * scale refraction strength, disable blur on low-end devices and cut dispersion.
 */
@Composable
fun SettingsScreen(
    quality: GlassQuality,
    onQualityChange: (GlassQuality) -> Unit,
    spec: GlassSpec,
    modifier: Modifier = Modifier,
    onBack: () -> Unit = {},
    allFilesGranted: Boolean = false,
    onRequestAllFiles: () -> Unit = {}
) {
    val colors = LocalFluidColors.current
    val backdrop = remember {
        sceneBackdrop(sceneBrush(listOf(Color(0xFFE7C9A8), Color(0xFF9FB7C9), Color(0xFF3E5B77))))
    }
    val topInset = topContentInset()
    val labels = mapOf(
        GlassQuality.LOW to "Low - no blur, light refraction",
        GlassQuality.MEDIUM to "Medium - blur on, softer dispersion",
        GlassQuality.HIGH to "High - full lens + dispersion"
    )
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(colors.backdrop, colors.backdropDeep)))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(top = topInset + 8.dp, start = 16.dp, end = 16.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            LiquidSurface(
                modifier = Modifier.fillMaxWidth(),
                radius = 34.dp,
                spec = spec,
                backdrop = backdrop,
                contentAverage = colors.rimBase,
                contentPadding = PaddingValues(20.dp)
            ) {
                Column(Modifier.fillMaxWidth()) {
                    Text(
                        text = "Glass quality",
                        color = colors.ink,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Scales the per-frame cost of every LiquidSurface. Low is for budget GPUs.",
                        color = colors.inkSoft,
                        fontSize = 12.sp,
                        lineHeight = 17.sp
                    )
                    Spacer(Modifier.height(14.dp))
                    GlassQuality.entries.forEach { q ->
                        val active = q == quality
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Custom radio bead (no Material control)
                            Canvas(Modifier.padding(end = 12.dp).height(22.dp).width(22.dp)) {
                                val c = Offset(size.width / 2f, size.height / 2f)
                                val r = size.minDimension * 0.36f
                                drawCircle(
                                    color = colors.inkSoft,
                                    radius = r,
                                    center = c,
                                    style = Stroke(width = 1.6.dp.toPx())
                                )
                                if (active) {
                                    drawCircle(color = colors.ink, radius = r * 0.52f, center = c)
                                }
                            }
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = q.name,
                                    color = colors.ink,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = labels.getValue(q),
                                    color = colors.inkSoft,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    // Reusable full-width glass tap target for cycling quality.
                    LiquidSurface(
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        radius = 24.dp,
                        spec = spec,
                        backdrop = backdrop,
                        contentAverage = colors.rimBase,
                        castShadow = false,
                        onClick = {
                            val next = GlassQuality.entries[(quality.ordinal + 1) % GlassQuality.entries.size]
                            onQualityChange(next)
                        },
                        contentPadding = PaddingValues(horizontal = 18.dp)
                    ) {
                        Box(Modifier.fillMaxSize()) {
                            Text(
                                text = "Cycle glass quality",
                                color = colors.ink,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.align(Alignment.CenterStart)
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            LiquidSurface(
                modifier = Modifier.fillMaxWidth(),
                radius = 34.dp,
                spec = spec,
                backdrop = backdrop,
                contentAverage = colors.rimBase,
                contentPadding = PaddingValues(20.dp)
            ) {
                Column(Modifier.fillMaxWidth()) {
                    Text(
                        text = "Files and folders",
                        color = colors.ink,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (allFilesGranted) {
                            "All files access is on. Copy, move, merge, trash and restore write real files into your folders on disk and rescan them so every gallery app sees the change."
                        } else {
                            "Copy, move, merge, trash and restore need All files access so FluidLens can manage the media files on this device. Without it the library stays read-only."
                        },
                        color = colors.inkSoft,
                        fontSize = 12.sp,
                        lineHeight = 17.sp
                    )
                    if (!allFilesGranted) {
                        Spacer(Modifier.height(14.dp))
                        // Labeled glass pill: opens the All files access system screen.
                        LiquidSurface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp),
                            radius = 23.dp,
                            spec = spec,
                            backdrop = backdrop,
                            contentAverage = colors.rimBase,
                            castShadow = false,
                            onClick = onRequestAllFiles,
                            contentPadding = PaddingValues(horizontal = 16.dp)
                        ) {
                            Row(Modifier.fillMaxHeight(), verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "Allow all files access",
                                    color = colors.ink,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(18.dp))
            Text(
                text = "Fluid Lens 0.5.2 - reads your device gallery, debug build",
                color = colors.inkSoft,
                fontSize = 11.sp
            )
        }

        ScreenTopBar(
            title = "Settings",
            spec = spec,
            backdrop = backdrop,
            contentAverage = colors.rimBase,
            modifier = Modifier.align(Alignment.TopCenter),
            onBack = onBack
        )
    }
}
