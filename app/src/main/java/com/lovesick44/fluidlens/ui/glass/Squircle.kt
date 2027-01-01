package com.lovesick44.fluidlens.ui.glass

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

/**
 * Superellipse corner path built clockwise: each corner is a quadrant of |x|^n + |y|^n = 1 with
 * n ~ 4.5 (a "squircle"), joined by straight edges. Token order matters: TL goes (0,r)->(r,0),
 * TR (w-r,0)->(w,r), BR (w,h-r)->(w-r,h), BL (r,h)->(0,h-r).
 */
fun squirclePath(size: Size, radius: Float, exponent: Float = 4.5f, steps: Int = 10): Path {
    val path = Path()
    val w = size.width
    val h = size.height
    if (w <= 0f || h <= 0f) return path
    val r = radius.coerceIn(0f, minOf(w, h) / 2f)
    if (r <= 0.01f) {
        path.addRect(androidx.compose.ui.geometry.Rect(Offset.Zero, size))
        return path
    }
    val k = 2f / exponent
    fun corner(cx: Float, cy: Float, sx: Float, sy: Float, reverse: Boolean) {
        for (i in 0..steps) {
            val idx = if (reverse) steps - i else i
            val t = (PI / 2.0) * idx / steps
            val c = cos(t).toFloat().coerceAtLeast(0f).pow(k)
            val s = sin(t).toFloat().coerceAtLeast(0f).pow(k)
            val px = cx + sx * r * c
            val py = cy + sy * r * s
            if (i == 0 && path.isEmpty) path.moveTo(px, py) else path.lineTo(px, py)
        }
    }
    corner(r, r, -1f, -1f, reverse = false)          // top-left
    corner(w - r, r, 1f, -1f, reverse = true)        // top-right
    corner(w - r, h - r, 1f, 1f, reverse = false)    // bottom-right
    corner(r, h - r, -1f, 1f, reverse = true)        // bottom-left
    path.close()
    return path
}

@Immutable
data class SquircleShape(val radius: Dp = 24.dp, val exponent: Float = 4.5f) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val r = with(density) { radius.toPx() }
        return Outline.Generic(squirclePath(size, r, exponent))
    }
}

/** GenericShape adapter (for clip()/background() call sites that prefer a Shape). */
fun squircleShape(radius: Dp, exponent: Float = 4.5f): Shape = SquircleShape(radius, exponent)

/** Reusable modifier: clips (and optionally rounds) any container with squircle corners. */
fun Modifier.squircle(radius: Dp, exponent: Float = 4.5f, clip: Boolean = true): Modifier =
    graphicsLayer(shape = SquircleShape(radius, exponent), clip = clip)

/** Zero-padding helper for liquid content slots. */
val NoPadding = PaddingValues(0.dp)

fun lerpColor(a: Color, b: Color, t: Float): Color = Color(
    red = a.red + (b.red - a.red) * t,
    green = a.green + (b.green - a.green) * t,
    blue = a.blue + (b.blue - a.blue) * t,
    alpha = a.alpha + (b.alpha - a.alpha) * t
)
