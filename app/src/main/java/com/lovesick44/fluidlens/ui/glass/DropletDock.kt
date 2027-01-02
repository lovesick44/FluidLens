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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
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
import com.lovesick44.fluidlens.theme.toGlassLight
import kotlin.math.abs

enum class DockTab(val label: String) {
    HOME("Home"),
    PICS("Pics"),
    VIDEOS("Videos"),
    ALBUMS("Albums"),
    MOMENTS("Moments")
}

/**
 * The droplet dock: five tabs in one suspended blob of liquid, heavier at the bottom with a
 * gravity gradient, specular highlight drifting +-3dp with device tilt, active tab swelling into a
 * pill and its label sliding THROUGH the fluid. Fits a 360dp-wide screen.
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
            // Smoothed tilt: a light low-pass removes hand shake and road vibration, and the
            // state is only published when the smoothed value actually moved, so the dock no
            // longer recomposes on every accelerometer sample.
            private var fx = 0f
            private var fy = 0f
            override fun onSensorChanged(event: SensorEvent) {
                val g = SensorManager.GRAVITY_EARTH
                val rawX = (-event.values[0] / g).coerceIn(-1f, 1f)
                val rawY = (event.values[1] / g).coerceIn(-1f, 1f)
                fx += (rawX - fx) * 0.12f
                fy += (rawY - fy) * 0.12f
                if (abs(fx - tiltX) > 0.02f || abs(fy - tiltY) > 0.02f) {
                    tiltX = fx
                    tiltY = fy
                }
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

    // ---- animated tab widths (the active tab swells into a pill) ----
    val widths: List<Dp> = DockTab.entries.map { tab ->
        val w by animateDpAsState(
            targetValue = if (tab == selected) 98.dp else 44.dp,
            animationSpec = FluidMotion.standard(),
            label = "dockW_" + tab.name
        )
        w
    }
    val totalW = widths.fold(0.dp) { acc, w -> acc + w } + 12.dp
    val pillW = widths[selected.ordinal]
    val pillX = widths.take(selected.ordinal).fold(0.dp) { acc, w -> acc + w }
    val interactions = DockTab.entries.associateWith { remember { MutableInteractionSource() } }
    val pillPathRadius = with(density) { 25.dp.toPx() }

    LiquidSurface(
        modifier = modifier.width(totalW).height(62.dp),
        radius = 31.dp,
        spec = spec,
        backdrop = backdrop,
        contentAverage = contentAverage,
        highlightTilt = highlightTilt,
        pillCaps = false
    ) {
        // Weight: gravity gradient pooling at the bottom of the drop.
        Canvas(Modifier.matchParentSize().squircle(27.dp, spec.exponent)) {
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        if (colors.dark) colors.ink.copy(alpha = 0.1f) else Color.Black.copy(alpha = 0.13f)
                    ),
                    startY = size.height * 0.36f,
                    endY = size.height
                )
            )
            drawMeniscus(contentAverage, spec, pillPathRadius * 0.42f, top = false)
        }

        // fluid lens under the active tab
        Canvas(
            Modifier
                .offset(x = pillX + 6.dp, y = 6.dp)
                .width(pillW)
                .height(50.dp)
        ) {
            val path = squirclePath(size, pillPathRadius, spec.exponent)
            val light = contentAverage.toGlassLight()
            val top = light.shiftHue(24f, satur = 1.25f, value = 1.02f).copy(alpha = 0.46f)
            val bottom = light.shiftHue(-18f, satur = 1.2f, value = 0.95f).copy(alpha = 0.30f)
            drawPath(path, Brush.verticalGradient(listOf(top, bottom)))
            drawLiquidOverlay(pillPathRadius, spec.exponent, contentAverage, spec, Offset.Zero)
        }

        // icons for every tab (selected tab is redrawn in ink inside the pill)
        Row(Modifier.fillMaxSize().padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            DockTab.entries.forEach { tab ->
                val isSel = tab == selected
                Box(
                    modifier = Modifier
                        .width(widths[tab.ordinal])
                        .fillMaxHeight()
                        .semantics {
                            contentDescription = tab.label
                            role = Role.Tab
                            // Explicit receiver: a bare "selected" here would resolve to the
                            // selected: DockTab parameter of DropletDock instead of the state.
                            this.selected = isSel
                        }
                        .combinedClickable(
                            interactionSource = interactions.getValue(tab),
                            indication = null,
                            onClick = { onSelect(tab) }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (!isSel) {
                        Canvas(Modifier.size(18.dp)) {
                            drawDockGlyph(tab, colors.inkSoft, 1.8.dp.toPx())
                        }
                    }
                }
            }
        }

        // selected tab: icon + label pouring through the fluid
        Row(
            modifier = Modifier
                .offset(x = pillX + 6.dp, y = 6.dp)
                .width(pillW)
                .height(50.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Canvas(Modifier.size(17.dp)) {
                drawDockGlyph(selected, colors.ink, 1.9.dp.toPx())
            }
            Spacer(Modifier.width(6.dp))
            AnimatedContent(
                targetState = selected,
                transitionSpec = {
                    (slideInVertically(animationSpec = FluidMotion.standard<IntOffset>()) { h -> h } + fadeIn(FluidMotion.standard<Float>())) togetherWith
                        (slideOutVertically(animationSpec = FluidMotion.standard<IntOffset>()) { h -> -h } + fadeOut(FluidMotion.standard<Float>()))
                },
                label = "labelFlow"
            ) { tab ->
                Text(
                    text = tab.label,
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
