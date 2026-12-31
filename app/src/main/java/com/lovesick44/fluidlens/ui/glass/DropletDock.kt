@file:OptIn(ExperimentalFoundationApi::class)

package com.lovesick44.fluidlens.ui.glass

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lovesick44.fluidlens.theme.FluidMotion
import com.lovesick44.fluidlens.theme.GlassSpec
import com.lovesick44.fluidlens.theme.LocalFluidColors
import com.lovesick44.fluidlens.theme.LocalGlassSpec
import com.lovesick44.fluidlens.theme.shiftHue

enum class DockTab(val label: String) {
    TIMELINE("Timeline"),
    ALBUMS("Albums"),
    SEARCH("Search"),
    SETTINGS("Settings")
}

/**
 * The droplet dock: one suspended blob of liquid with weight (heavier at the bottom, dark inner
 * gravity gradient) and a specular highlight that drifts +-3dp with device tilt. The active tab
 * widens and its label slides THROUGH the fluid (vertical pour transition), never under a highlight.
 */
@Composable
fun DropletDock(
    selected: DockTab,
    onSelect: (DockTab) -> Unit,
    modifier: Modifier = Modifier,
    backdrop: BackdropDraw? = null,
    contentAverage: Color = LocalFluidColors.current.rimBase,
    spec: GlassSpec = LocalGlassSpec.current
) {
    val colors = LocalFluidColors.current
    val density = LocalDensity.current

    // ---- accelerometer tilt -> highlight offset (+-3dp) ----
    val context = LocalContext.current
    var tiltX by remember { mutableFloatStateOf(0f) }
    var tiltY by remember { mutableFloatStateOf(0f) }
    DisposableEffect(context) {
        val manager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val accel = manager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val g = SensorManager.GRAVITY_EARTH
                tiltX = (-event.values[0] / g).coerceIn(-1f, 1f)
                tiltY = (event.values[1] / g).coerceIn(-1f, 1f)
            }
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }
        if (manager != null && accel != null) {
            try {
                manager.registerListener(listener, accel, SensorManager.SENSOR_DELAY_UI)
            } catch (_: Exception) {
            }
        }
        onDispose {
            try {
                manager?.unregisterListener(listener)
            } catch (_: Exception) {
            }
        }
    }
    val tiltXs by animateFloatAsState(tiltX, FluidMotion.standard(), label = "tiltX")
    val tiltYs by animateFloatAsState(tiltY, FluidMotion.standard(), label = "tiltY")
    val maxTilt = with(density) { 3.dp.toPx() }
    val highlightTilt = Offset(tiltXs * maxTilt, tiltYs * maxTilt)

    // ---- animated tab widths (the active tab swells) ----
    val widths: List<Dp> = DockTab.entries.map { tab ->
        val w by animateDpAsState(
            targetValue = if (tab == selected) 122.dp else 64.dp,
            animationSpec = FluidMotion.standard(),
            label = "dockW_" + tab.name
        )
        w
    }
    val totalW = widths.fold(0.dp) { acc, w -> acc + w } + 12.dp
    val pillW = widths[selected.ordinal]
    val pillX = widths.take(selected.ordinal).fold(0.dp) { acc, w -> acc + w }
    val interactions = DockTab.entries.associateWith { remember { MutableInteractionSource() } }
    val pillPathRadius = with(density) { 30.dp.toPx() }

    LiquidSurface(
        modifier = modifier.width(totalW).height(74.dp),
        radius = 37.dp,
        spec = spec,
        backdrop = backdrop,
        contentAverage = contentAverage,
        highlightTilt = highlightTilt
    ) {
        // Weight: gravity gradient pooling at the bottom of the drop.
        Canvas(Modifier.matchParentSize().squircle(31.dp, spec.exponent)) {
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.13f)),
                    startY = size.height * 0.36f,
                    endY = size.height
                )
            )
            // meniscus joining the active pill to the pool floor
            drawMeniscus(contentAverage, spec, pillPathRadius * 0.42f, top = false)
        }

        // fluid lens under the active tab
        Canvas(
            Modifier
                .offset(x = pillX + 6.dp, y = 7.dp)
                .width(pillW)
                .height(60.dp)
        ) {
            val path = squirclePath(size, pillPathRadius, spec.exponent)
            val top = contentAverage.shiftHue(24f, satur = 1.55f, value = 1.06f).copy(alpha = 0.46f)
            val bottom = contentAverage.shiftHue(-18f, satur = 1.4f, value = 0.94f).copy(alpha = 0.30f)
            drawPath(path, Brush.verticalGradient(listOf(top, bottom)))
            drawLiquidOverlay(pillPathRadius, spec.exponent, contentAverage, spec, Offset.Zero)
        }

        // icons for every tab (selected tab is redrawn inside the pill with ink colour)
        Row(Modifier.fillMaxSize().padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            DockTab.entries.forEach { tab ->
                val isSel = tab == selected
                Box(
                    modifier = Modifier
                        .width(widths[tab.ordinal])
                        .fillMaxHeight()
                        .combinedClickable(
                            interactionSource = interactions.getValue(tab),
                            indication = null,
                            onClick = { onSelect(tab) }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (!isSel) {
                        Canvas(Modifier.size(22.dp)) {
                            drawDockGlyph(tab, colors.inkSoft, 1.8.dp.toPx())
                        }
                    }
                }
            }
        }

        // selected tab: icon + label pouring through the fluid
        Row(
            modifier = Modifier
                .offset(x = pillX + 6.dp, y = 7.dp)
                .width(pillW)
                .height(60.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Canvas(Modifier.size(20.dp)) {
                drawDockGlyph(selected, colors.ink, 1.9.dp.toPx())
            }
            Spacer(Modifier.width(7.dp))
            AnimatedContent(
                targetState = selected,
                transitionSpec = {
                    (slideInVertically(animationSpec = FluidMotion.standard<IntOffset>()) { h -> h } + fadeIn(FluidMotion.standard())) togetherWith
                        (slideOutVertically(animationSpec = FluidMotion.standard<IntOffset>()) { h -> -h } + fadeOut(FluidMotion.standard()))
                },
                label = "labelFlow"
            ) { tab ->
                Text(
                    text = tab.label,
                    color = colors.ink,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

/** Custom glyphs drawn in code instead of default Material icons. */
fun DrawScope.drawDockGlyph(tab: DockTab, tint: Color, stroke: Float) {
    val w = size.width
    val h = size.height
    val sw = Stroke(width = stroke)
    when (tab) {
        DockTab.TIMELINE -> {
            val gap = w * 0.10f
            val cell = (w - gap) / 2f
            val r = CornerRadius(cell * 0.32f, cell * 0.32f)
            drawRoundRect(tint, Offset(0f, 0f), Size(cell, cell), r)
            drawRoundRect(tint.copy(alpha = 0.72f), Offset(cell + gap, 0f), Size(cell, cell), r)
            drawRoundRect(tint.copy(alpha = 0.72f), Offset(0f, cell + gap), Size(cell, cell), r)
            drawRoundRect(tint, Offset(cell + gap, cell + gap), Size(cell, cell), r)
        }
        DockTab.ALBUMS -> {
            drawRoundRect(tint, Offset(0f, h * 0.16f), Size(w, h * 0.84f), CornerRadius(w * 0.26f, w * 0.26f), style = sw)
            drawLine(tint, Offset(w * 0.18f, h * 0.08f), Offset(w * 0.82f, h * 0.08f), strokeWidth = stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round)
        }
        DockTab.SEARCH -> {
            val c = Offset(w * 0.44f, h * 0.44f)
            drawCircle(tint, radius = w * 0.31f, center = c, style = sw)
            drawLine(tint, Offset(w * 0.68f, h * 0.68f), Offset(w * 0.95f, h * 0.95f), strokeWidth = stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round)
        }
        DockTab.SETTINGS -> {
            val ys = floatArrayOf(h * 0.26f, h * 0.5f, h * 0.74f)
            val knobs = floatArrayOf(w * 0.34f, w * 0.66f, w * 0.42f)
            for (i in 0..2) {
                drawLine(tint.copy(alpha = 0.55f), Offset(0f, ys[i]), Offset(w, ys[i]), strokeWidth = stroke * 0.8f, cap = androidx.compose.ui.graphics.StrokeCap.Round)
                drawCircle(tint, radius = w * 0.13f, center = Offset(knobs[i], ys[i]))
                drawCircle(tint, radius = w * 0.13f, center = Offset(knobs[i], ys[i]), style = sw)
            }
        }
    }
}
