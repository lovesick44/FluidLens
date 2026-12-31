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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lovesick44.fluidlens.data.MockPhotos
import com.lovesick44.fluidlens.data.sceneBrush
import com.lovesick44.fluidlens.theme.GlassQuality
import com.lovesick44.fluidlens.theme.GlassSpec
import com.lovesick44.fluidlens.theme.LocalFluidColors
import com.lovesick44.fluidlens.ui.glass.LiquidSurface
import com.lovesick44.fluidlens.ui.glass.sceneBackdrop
import com.lovesick44.fluidlens.ui.glass.squircle

/**
 * Settings: glass quality dial (LOW / MEDIUM / HIGH) selecting the GlassQuality presets that scale
 * refraction strength, disable blur on low-end devices and cut dispersion.
 */
@Composable
fun SettingsScreen(
    quality: GlassQuality,
    onQualityChange: (GlassQuality) -> Unit,
    spec: GlassSpec,
    modifier: Modifier = Modifier
) {
    val colors = LocalFluidColors.current
    val backdrop = sceneBackdrop(sceneBrush(MockPhotos.take(6)))
    val labels = mapOf(
        GlassQuality.LOW to "Low - no blur, light refraction",
        GlassQuality.MEDIUM to "Medium - blur on, softer dispersion",
        GlassQuality.HIGH to "High - full lens + dispersion"
    )
    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(top = 10.dp, start = 16.dp, end = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        LiquidSurface(
            modifier = Modifier.height(46.dp),
            radius = 23.dp,
            spec = spec,
            backdrop = backdrop,
            contentAverage = colors.rimBase,
            contentPadding = PaddingValues(horizontal = 20.dp)
        ) {
            Box(Modifier.fillMaxHeight()) {
                Text(
                    text = "Settings",
                    color = colors.ink,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.align(Alignment.CenterStart)
                )
            }
        }
        Spacer(Modifier.height(22.dp))
        LiquidSurface(
            modifier = Modifier.fillMaxWidth(),
            radius = 30.dp,
            spec = spec,
            backdrop = backdrop,
            contentAverage = colors.rimBase,
            contentPadding = PaddingValues(18.dp)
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
                        Canvas(Modifier.padding(end = 12.dp).height(22.dp).fillMaxWidth(0.08f)) {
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
                        Column(Modifier.fillMaxWidth()) {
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
        Spacer(Modifier.height(16.dp))
        Text(
            text = "Fluid Lens 0.1.0 - mock procedural photos, debug build",
            color = colors.inkSoft,
            fontSize = 11.sp
        )
    }
}
