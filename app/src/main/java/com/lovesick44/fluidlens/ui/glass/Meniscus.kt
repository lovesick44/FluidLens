package com.lovesick44.fluidlens.ui.glass

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.lovesick44.fluidlens.theme.GlassSpec
import com.lovesick44.fluidlens.theme.LocalFluidColors
import com.lovesick44.fluidlens.theme.LocalGlassSpec
import com.lovesick44.fluidlens.theme.shiftHue
import com.lovesick44.fluidlens.theme.toGlassLight

/**
 * Concave fillet (meniscus) drawn where two glass surfaces meet, so the join reads as liquid
 * bridging the gap instead of two hard corners. [top] joins upward, otherwise downward.
 */
fun DrawScope.drawMeniscus(avg: Color, spec: GlassSpec, radiusPx: Float, top: Boolean) {
    val r = radiusPx
    val light = avg.toGlassLight()
    val warm = light.shiftHue(26f, 1.25f, 1.04f).copy(alpha = 0.8f)
    val cool = light.shiftHue(-34f, 1.2f, 0.98f).copy(alpha = 0.8f)
    val veil = if (LocalMeniscusDark) Color.Black.copy(alpha = spec.tintDark) else Color.White.copy(alpha = spec.tintLight + 0.06f)
    val w = size.width
    val h = size.height
    val left = Path().apply {
        if (top) {
            moveTo(0f, 0f); lineTo(0f, r); quadraticBezierTo(0f, 0f, r, 0f); close()
        } else {
            moveTo(0f, h); lineTo(0f, h - r); quadraticBezierTo(0f, h, r, h); close()
        }
    }
    val right = Path().apply {
        if (top) {
            moveTo(w, 0f); lineTo(w, r); quadraticBezierTo(w, 0f, w - r, 0f); close()
        } else {
            moveTo(w, h); lineTo(w, h - r); quadraticBezierTo(w, h, w - r, h); close()
        }
    }
    drawPath(left, veil); drawPath(right, veil)
    val curve = Brush.linearGradient(listOf(warm, cool), start = Offset.Zero, end = Offset(w, h))
    val sw = spec.rimWidth.toPx() * 0.8f
    val edge = Path().apply {
        if (top) {
            moveTo(0f, r); quadraticBezierTo(0f, 0f, r, 0f); moveTo(w, r); quadraticBezierTo(w, 0f, w - r, 0f)
        } else {
            moveTo(0f, h - r); quadraticBezierTo(0f, h, r, h); moveTo(w, h - r); quadraticBezierTo(w, h, w - r, h)
        }
    }
    drawPath(edge, curve, style = Stroke(width = sw))
}

// Set by Meniscus composable from the ambient theme (keeps the DrawScope helper pure enough).
internal var LocalMeniscusDark: Boolean = false

/** Small composable meniscus bar for jamming between overlapping glass elements. */
@Composable
fun Meniscus(
    avg: Color,
    modifier: Modifier = Modifier,
    radius: Dp = 14.dp,
    top: Boolean = true,
    spec: GlassSpec = LocalGlassSpec.current
) {
    LocalMeniscusDark = LocalFluidColors.current.dark
    Canvas(modifier) {
        drawMeniscus(avg, spec, radius.toPx(), top)
    }
}

/** Rounded-rect floor helper used by placeholder tiles when a squircle is not required. */
fun roundedRect(size: Size, radiusPx: Float): RoundRect =
    RoundRect(Rect(Offset.Zero, size), CornerRadius(radiusPx, radiusPx))
