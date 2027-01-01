package com.lovesick44.fluidlens.ui.glass

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** All icons are drawn in code so no Material icon set is pulled in. Each fills the DrawScope. */

fun DrawScope.drawDockGlyph(tab: DockTab, tint: Color, stroke: Float) {
    when (tab) {
        DockTab.HOME -> drawHomeGlyph(tint, stroke)
        DockTab.PICS -> drawPicsGlyph(tint, stroke)
        DockTab.VIDEOS -> drawVideoGlyph(tint, stroke)
        DockTab.ALBUMS -> drawAlbumsGlyph(tint, stroke)
        DockTab.MOMENTS -> drawSparkleGlyph(tint, stroke)
    }
}

fun DrawScope.drawHomeGlyph(tint: Color, stroke: Float) {
    val w = size.width
    val h = size.height
    val sw = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val roof = Path().apply {
        moveTo(w * 0.08f, h * 0.50f)
        lineTo(w * 0.50f, h * 0.10f)
        lineTo(w * 0.92f, h * 0.50f)
    }
    drawPath(roof, tint, style = sw)
    val body = Path().apply {
        moveTo(w * 0.20f, h * 0.44f)
        lineTo(w * 0.20f, h * 0.88f)
        lineTo(w * 0.80f, h * 0.88f)
        lineTo(w * 0.80f, h * 0.44f)
    }
    drawPath(body, tint, style = sw)
    drawLine(tint, Offset(w * 0.42f, h * 0.88f), Offset(w * 0.42f, h * 0.64f), strokeWidth = stroke, cap = StrokeCap.Round)
    drawLine(tint, Offset(w * 0.58f, h * 0.88f), Offset(w * 0.58f, h * 0.64f), strokeWidth = stroke, cap = StrokeCap.Round)
    drawLine(tint, Offset(w * 0.42f, h * 0.64f), Offset(w * 0.58f, h * 0.64f), strokeWidth = stroke, cap = StrokeCap.Round)
}

fun DrawScope.drawPicsGlyph(tint: Color, stroke: Float) {
    val w = size.width
    val h = size.height
    val sw = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
    drawRoundRect(
        color = tint,
        topLeft = Offset(w * 0.08f, h * 0.12f),
        size = Size(w * 0.84f, h * 0.76f),
        cornerRadius = CornerRadius(w * 0.26f, w * 0.26f),
        style = sw
    )
    drawCircle(tint, radius = w * 0.075f, center = Offset(w * 0.34f, h * 0.38f))
    val hills = Path().apply {
        moveTo(w * 0.16f, h * 0.76f)
        lineTo(w * 0.40f, h * 0.54f)
        lineTo(w * 0.56f, h * 0.68f)
        lineTo(w * 0.68f, h * 0.58f)
        lineTo(w * 0.86f, h * 0.74f)
    }
    drawPath(hills, tint, style = sw)
}

fun DrawScope.drawVideoGlyph(tint: Color, stroke: Float) {
    val w = size.width
    val h = size.height
    val sw = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
    drawRoundRect(
        color = tint,
        topLeft = Offset(w * 0.06f, h * 0.16f),
        size = Size(w * 0.88f, h * 0.68f),
        cornerRadius = CornerRadius(w * 0.26f, w * 0.26f),
        style = sw
    )
    val play = Path().apply {
        moveTo(w * 0.42f, h * 0.36f)
        lineTo(w * 0.64f, h * 0.50f)
        lineTo(w * 0.42f, h * 0.64f)
        close()
    }
    drawPath(play, tint)
}

fun DrawScope.drawAlbumsGlyph(tint: Color, stroke: Float) {
    val w = size.width
    val h = size.height
    val sw = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
    // back card peeking out top-right
    drawRoundRect(
        color = tint.copy(alpha = 0.55f),
        topLeft = Offset(w * 0.24f, h * 0.06f),
        size = Size(w * 0.70f, h * 0.70f),
        cornerRadius = CornerRadius(w * 0.20f, w * 0.20f),
        style = sw
    )
    // front card
    drawRoundRect(
        color = tint,
        topLeft = Offset(w * 0.06f, h * 0.24f),
        size = Size(w * 0.70f, h * 0.70f),
        cornerRadius = CornerRadius(w * 0.20f, w * 0.20f),
        style = sw
    )
    drawLine(tint, Offset(w * 0.24f, h * 0.62f), Offset(w * 0.38f, h * 0.48f), strokeWidth = stroke, cap = StrokeCap.Round)
    drawLine(tint, Offset(w * 0.38f, h * 0.48f), Offset(w * 0.58f, h * 0.70f), strokeWidth = stroke, cap = StrokeCap.Round)
}

fun DrawScope.drawSparkleGlyph(tint: Color, stroke: Float) {
    val w = size.width
    val h = size.height
    fun star(cx: Float, cy: Float, outer: Float, inner: Float) {
        val path = Path()
        for (i in 0 until 8) {
            val a = (-90.0 + i * 45.0) * PI / 180.0
            val r = if (i % 2 == 0) outer else inner
            val x = cx + cos(a).toFloat() * r
            val y = cy + sin(a).toFloat() * r
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        drawPath(path, tint)
    }
    star(w * 0.42f, h * 0.56f, w * 0.36f, w * 0.11f)
    star(w * 0.76f, h * 0.24f, w * 0.17f, w * 0.055f)
    drawCircle(tint.copy(alpha = 0.8f), radius = w * 0.05f, center = Offset(w * 0.80f, h * 0.72f))
}

fun DrawScope.drawGearGlyph(tint: Color, stroke: Float) {
    // A proper cog: thick outer ring with eight rounded teeth touching the ring and a hole in
    // the middle - the old thin tick marks read as a sun / brightness icon.
    val w = size.width
    val h = size.height
    val c = Offset(w / 2f, h / 2f)
    val rRing = w * 0.29f
    val rTooth = w * 0.43f
    drawCircle(tint.copy(alpha = 0.92f), radius = rRing, center = c, style = Stroke(width = stroke * 1.5f))
    for (i in 0 until 8) {
        val a = i * 45.0 * PI / 180.0
        val dx = cos(a).toFloat()
        val dy = sin(a).toFloat()
        drawLine(
            tint,
            Offset(c.x + dx * (rRing + stroke * 0.3f), c.y + dy * (rRing + stroke * 0.3f)),
            Offset(c.x + dx * rTooth, c.y + dy * rTooth),
            strokeWidth = stroke * 2.4f,
            cap = StrokeCap.Round
        )
    }
    drawCircle(tint.copy(alpha = 0.8f), radius = w * 0.10f, center = c, style = Stroke(width = stroke))
}

fun DrawScope.drawFilterGlyph(tint: Color, stroke: Float) {
    val w = size.width
    val h = size.height
    val sw = Stroke(width = stroke, cap = StrokeCap.Round)
    val ys = floatArrayOf(h * 0.24f, h * 0.50f, h * 0.76f)
    val knobs = floatArrayOf(w * 0.36f, w * 0.66f, w * 0.42f)
    for (i in 0..2) {
        drawLine(tint.copy(alpha = 0.55f), Offset(w * 0.08f, ys[i]), Offset(w * 0.92f, ys[i]), strokeWidth = stroke * 0.85f, cap = StrokeCap.Round)
        drawCircle(tint, radius = w * 0.115f, center = Offset(knobs[i], ys[i]))
        drawCircle(tint, radius = w * 0.115f, center = Offset(knobs[i], ys[i]), style = sw)
    }
}

fun DrawScope.drawSearchGlyph(tint: Color, stroke: Float) {
    val w = size.width
    val h = size.height
    val c = Offset(w * 0.44f, h * 0.44f)
    drawCircle(tint, radius = w * 0.29f, center = c, style = Stroke(width = stroke))
    drawLine(tint, Offset(w * 0.66f, h * 0.66f), Offset(w * 0.93f, h * 0.93f), strokeWidth = stroke, cap = StrokeCap.Round)
}

fun DrawScope.drawPlayGlyph(tint: Color, stroke: Float) {
    val w = size.width
    val h = size.height
    val path = Path().apply {
        moveTo(w * 0.28f, h * 0.16f)
        lineTo(w * 0.86f, h * 0.50f)
        lineTo(w * 0.28f, h * 0.84f)
        close()
    }
    drawPath(path, tint)
}

fun DrawScope.drawPauseGlyph(tint: Color, stroke: Float) {
    val w = size.width
    val h = size.height
    drawLine(tint, Offset(w * 0.36f, h * 0.22f), Offset(w * 0.36f, h * 0.78f), strokeWidth = stroke * 2.2f, cap = StrokeCap.Round)
    drawLine(tint, Offset(w * 0.64f, h * 0.22f), Offset(w * 0.64f, h * 0.78f), strokeWidth = stroke * 2.2f, cap = StrokeCap.Round)
}

fun DrawScope.drawBackGlyph(tint: Color, stroke: Float) {
    val w = size.width
    val h = size.height
    val sw = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val path = Path().apply {
        moveTo(w * 0.60f, h * 0.18f)
        lineTo(w * 0.30f, h * 0.50f)
        lineTo(w * 0.60f, h * 0.82f)
    }
    drawPath(path, tint, style = sw)
}

/** Forward chevron, mirror of [drawBackGlyph], used for the player's next and detail's next. */
fun DrawScope.drawForwardGlyph(tint: Color, stroke: Float) {
    val w = size.width
    val h = size.height
    val sw = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val path = Path().apply {
        moveTo(w * 0.40f, h * 0.18f)
        lineTo(w * 0.70f, h * 0.50f)
        lineTo(w * 0.40f, h * 0.82f)
    }
    drawPath(path, tint, style = sw)
}

fun DrawScope.drawCloseGlyph(tint: Color, stroke: Float) {
    val w = size.width
    val h = size.height
    val sw = Stroke(width = stroke, cap = StrokeCap.Round)
    drawLine(tint, Offset(w * 0.22f, h * 0.22f), Offset(w * 0.78f, h * 0.78f), strokeWidth = stroke, cap = StrokeCap.Round)
    drawLine(tint, Offset(w * 0.78f, h * 0.22f), Offset(w * 0.22f, h * 0.78f), strokeWidth = stroke, cap = StrokeCap.Round)
}

fun DrawScope.drawCheckGlyph(tint: Color, stroke: Float) {
    val w = size.width
    val h = size.height
    val path = Path().apply {
        moveTo(w * 0.24f, h * 0.52f)
        lineTo(w * 0.43f, h * 0.70f)
        lineTo(w * 0.78f, h * 0.30f)
    }
    drawPath(path, tint, style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

/** Select all: a bold check with a second lighter check peeking behind it. */
fun DrawScope.drawSelectAllGlyph(tint: Color, stroke: Float) {
    val w = size.width
    val h = size.height
    val sw = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val back = Path().apply {
        moveTo(w * 0.14f, h * 0.46f)
        lineTo(w * 0.30f, h * 0.62f)
        lineTo(w * 0.56f, h * 0.30f)
    }
    drawPath(back, tint.copy(alpha = 0.5f), style = sw)
    val front = Path().apply {
        moveTo(w * 0.32f, h * 0.62f)
        lineTo(w * 0.52f, h * 0.80f)
        lineTo(w * 0.90f, h * 0.30f)
    }
    drawPath(front, tint, style = sw)
}

/** Move: an arrow leaving a tray to the right. */
fun DrawScope.drawMoveGlyph(tint: Color, stroke: Float) {
    val w = size.width
    val h = size.height
    val sw = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val tray = Path().apply {
        moveTo(w * 0.34f, h * 0.14f)
        lineTo(w * 0.12f, h * 0.14f)
        lineTo(w * 0.12f, h * 0.86f)
        lineTo(w * 0.34f, h * 0.86f)
    }
    drawPath(tray, tint.copy(alpha = 0.6f), style = sw)
    drawLine(tint, Offset(w * 0.30f, h * 0.50f), Offset(w * 0.86f, h * 0.50f), strokeWidth = stroke, cap = StrokeCap.Round)
    val head = Path().apply {
        moveTo(w * 0.64f, h * 0.28f)
        lineTo(w * 0.86f, h * 0.50f)
        lineTo(w * 0.64f, h * 0.72f)
    }
    drawPath(head, tint, style = sw)
}

/** Copy: two overlapping rounded sheets, the front one solid, the one behind lighter. */
fun DrawScope.drawCopyGlyph(tint: Color, stroke: Float) {
    val w = size.width
    val h = size.height
    val sw = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
    drawRoundRect(
        color = tint.copy(alpha = 0.5f),
        topLeft = Offset(w * 0.32f, h * 0.08f),
        size = Size(w * 0.58f, h * 0.58f),
        cornerRadius = CornerRadius(w * 0.16f, w * 0.16f),
        style = sw
    )
    drawRoundRect(
        color = tint,
        topLeft = Offset(w * 0.10f, h * 0.34f),
        size = Size(w * 0.58f, h * 0.58f),
        cornerRadius = CornerRadius(w * 0.16f, w * 0.16f),
        style = sw
    )
}

/** Merge: two streams join into one and flow down with an arrow head. */
fun DrawScope.drawMergeGlyph(tint: Color, stroke: Float) {
    val w = size.width
    val h = size.height
    val sw = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val join = Path().apply {
        moveTo(w * 0.16f, h * 0.10f)
        lineTo(w * 0.50f, h * 0.52f)
        lineTo(w * 0.84f, h * 0.10f)
    }
    drawPath(join, tint.copy(alpha = 0.6f), style = sw)
    drawLine(tint, Offset(w * 0.50f, h * 0.52f), Offset(w * 0.50f, h * 0.88f), strokeWidth = stroke, cap = StrokeCap.Round)
    val head = Path().apply {
        moveTo(w * 0.34f, h * 0.72f)
        lineTo(w * 0.50f, h * 0.88f)
        lineTo(w * 0.66f, h * 0.72f)
    }
    drawPath(head, tint, style = sw)
}

/** Plus: used for "new folder". */
fun DrawScope.drawPlusGlyph(tint: Color, stroke: Float) {
    val w = size.width
    val h = size.height
    drawLine(tint, Offset(w * 0.50f, h * 0.16f), Offset(w * 0.50f, h * 0.84f), strokeWidth = stroke, cap = StrokeCap.Round)
    drawLine(tint, Offset(w * 0.16f, h * 0.50f), Offset(w * 0.84f, h * 0.50f), strokeWidth = stroke, cap = StrokeCap.Round)
}

/** Lock: used for the all-files-access button. */
fun DrawScope.drawLockGlyph(tint: Color, stroke: Float) {
    val w = size.width
    val h = size.height
    val sw = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val shackle = Path().apply {
        moveTo(w * 0.30f, h * 0.44f)
        lineTo(w * 0.30f, h * 0.30f)
        cubicTo(w * 0.30f, h * 0.06f, w * 0.70f, h * 0.06f, w * 0.70f, h * 0.30f)
        lineTo(w * 0.70f, h * 0.44f)
    }
    drawPath(shackle, tint, style = sw)
    drawRoundRect(
        color = tint,
        topLeft = Offset(w * 0.16f, h * 0.44f),
        size = Size(w * 0.68f, h * 0.46f),
        cornerRadius = CornerRadius(w * 0.14f, w * 0.14f),
        style = sw
    )
    drawCircle(tint, radius = w * 0.07f, center = Offset(w * 0.50f, h * 0.67f))
}

/** Skip next: a filled triangle pointing at a bar (auto-next). */
fun DrawScope.drawSkipNextGlyph(tint: Color, stroke: Float) {
    val w = size.width
    val h = size.height
    val tri = Path().apply {
        moveTo(w * 0.16f, h * 0.18f)
        lineTo(w * 0.62f, h * 0.50f)
        lineTo(w * 0.16f, h * 0.82f)
        close()
    }
    drawPath(tri, tint)
    drawLine(tint, Offset(w * 0.80f, h * 0.20f), Offset(w * 0.80f, h * 0.80f), strokeWidth = stroke * 2f, cap = StrokeCap.Round)
}

/** Skip previous: a filled triangle pointing back at a bar on the left (previous clip). */
fun DrawScope.drawSkipPrevGlyph(tint: Color, stroke: Float) {
    val w = size.width
    val h = size.height
    val tri = Path().apply {
        moveTo(w * 0.84f, h * 0.18f)
        lineTo(w * 0.38f, h * 0.50f)
        lineTo(w * 0.84f, h * 0.82f)
        close()
    }
    drawPath(tri, tint)
    drawLine(tint, Offset(w * 0.20f, h * 0.20f), Offset(w * 0.20f, h * 0.80f), strokeWidth = stroke * 2f, cap = StrokeCap.Round)
}

/** Loop: two circular arrows; [one] adds a centre dot so "loop one" reads differently. */
fun DrawScope.drawLoopGlyph(tint: Color, stroke: Float, one: Boolean = false) {
    val w = size.width
    val h = size.height
    val c = Offset(w * 0.50f, h * 0.52f)
    val r = w * 0.34f
    val sw = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
    // top arc sweeping right, with arrow head at the right end
    drawArc(
        color = tint,
        startAngle = 200f,
        sweepAngle = 130f,
        useCenter = false,
        topLeft = Offset(c.x - r, c.y - r),
        size = Size(r * 2f, r * 2f),
        style = sw
    )
    val topHead = Path().apply {
        moveTo(w * 0.90f, h * 0.34f)
        lineTo(w * 0.88f, h * 0.62f)
        lineTo(w * 0.64f, h * 0.48f)
    }
    drawPath(topHead, tint, style = sw)
    // bottom arc sweeping back left, with arrow head at the left end
    drawArc(
        color = tint,
        startAngle = 20f,
        sweepAngle = 130f,
        useCenter = false,
        topLeft = Offset(c.x - r, c.y - r),
        size = Size(r * 2f, r * 2f),
        style = sw
    )
    val bottomHead = Path().apply {
        moveTo(w * 0.10f, h * 0.70f)
        lineTo(w * 0.12f, h * 0.42f)
        lineTo(w * 0.36f, h * 0.56f)
    }
    drawPath(bottomHead, tint, style = sw)
    if (one) drawCircle(tint, radius = w * 0.075f, center = Offset(w * 0.50f, h * 0.52f))
}

/** Sort glyph: a down arrow beside an up arrow. */
fun DrawScope.drawSortGlyph(tint: Color, stroke: Float) {
    val w = size.width
    val h = size.height
    val sw = stroke * 0.95f
    // Down arrow (left).
    drawLine(tint, Offset(w * 0.32f, h * 0.14f), Offset(w * 0.32f, h * 0.86f), strokeWidth = sw, cap = StrokeCap.Round)
    drawLine(tint, Offset(w * 0.32f, h * 0.86f), Offset(w * 0.13f, h * 0.65f), strokeWidth = sw, cap = StrokeCap.Round)
    drawLine(tint, Offset(w * 0.32f, h * 0.86f), Offset(w * 0.51f, h * 0.65f), strokeWidth = sw, cap = StrokeCap.Round)
    // Up arrow (right).
    drawLine(tint, Offset(w * 0.70f, h * 0.86f), Offset(w * 0.70f, h * 0.14f), strokeWidth = sw, cap = StrokeCap.Round)
    drawLine(tint, Offset(w * 0.70f, h * 0.14f), Offset(w * 0.51f, h * 0.35f), strokeWidth = sw, cap = StrokeCap.Round)
    drawLine(tint, Offset(w * 0.70f, h * 0.14f), Offset(w * 0.89f, h * 0.35f), strokeWidth = sw, cap = StrokeCap.Round)
}

/** Trash glyph: a lidded bin with two slats. */
fun DrawScope.drawTrashGlyph(tint: Color, stroke: Float) {
    val w = size.width
    val h = size.height
    val sw = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
    drawLine(tint, Offset(w * 0.14f, h * 0.27f), Offset(w * 0.86f, h * 0.27f), strokeWidth = stroke, cap = StrokeCap.Round)
    drawLine(tint, Offset(w * 0.38f, h * 0.27f), Offset(w * 0.38f, h * 0.15f), strokeWidth = stroke, cap = StrokeCap.Round)
    drawLine(tint, Offset(w * 0.38f, h * 0.15f), Offset(w * 0.62f, h * 0.15f), strokeWidth = stroke, cap = StrokeCap.Round)
    drawLine(tint, Offset(w * 0.62f, h * 0.15f), Offset(w * 0.62f, h * 0.27f), strokeWidth = stroke, cap = StrokeCap.Round)
    val body = Path().apply {
        moveTo(w * 0.22f, h * 0.27f)
        lineTo(w * 0.27f, h * 0.86f)
        lineTo(w * 0.73f, h * 0.86f)
        lineTo(w * 0.78f, h * 0.27f)
    }
    drawPath(body, tint, style = sw)
    drawLine(tint, Offset(w * 0.42f, h * 0.43f), Offset(w * 0.44f, h * 0.72f), strokeWidth = stroke * 0.85f, cap = StrokeCap.Round)
    drawLine(tint, Offset(w * 0.58f, h * 0.43f), Offset(w * 0.56f, h * 0.72f), strokeWidth = stroke * 0.85f, cap = StrokeCap.Round)
}

/** Restore glyph: an up arrow rising out of an open tray. */
fun DrawScope.drawRestoreGlyph(tint: Color, stroke: Float) {
    val w = size.width
    val h = size.height
    val sw = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
    drawLine(tint, Offset(w * 0.50f, h * 0.70f), Offset(w * 0.50f, h * 0.16f), strokeWidth = stroke, cap = StrokeCap.Round)
    drawLine(tint, Offset(w * 0.50f, h * 0.16f), Offset(w * 0.28f, h * 0.38f), strokeWidth = stroke, cap = StrokeCap.Round)
    drawLine(tint, Offset(w * 0.50f, h * 0.16f), Offset(w * 0.72f, h * 0.38f), strokeWidth = stroke, cap = StrokeCap.Round)
    val tray = Path().apply {
        moveTo(w * 0.12f, h * 0.62f)
        lineTo(w * 0.12f, h * 0.86f)
        lineTo(w * 0.88f, h * 0.86f)
        lineTo(w * 0.88f, h * 0.62f)
    }
    drawPath(tray, tint, style = sw)
}

/** Pin glyph: a pushpin with a flat head bar, tapered body and needle pointing down. */
fun DrawScope.drawPinGlyph(tint: Color, stroke: Float) {
    val w = size.width
    val h = size.height
    val sw = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
    drawLine(tint, Offset(w * 0.26f, h * 0.16f), Offset(w * 0.74f, h * 0.16f), strokeWidth = stroke, cap = StrokeCap.Round)
    val body = Path().apply {
        moveTo(w * 0.32f, h * 0.16f)
        lineTo(w * 0.34f, h * 0.48f)
        lineTo(w * 0.50f, h * 0.64f)
        lineTo(w * 0.66f, h * 0.48f)
        lineTo(w * 0.68f, h * 0.16f)
    }
    drawPath(body, tint, style = sw)
    drawLine(tint, Offset(w * 0.50f, h * 0.64f), Offset(w * 0.50f, h * 0.90f), strokeWidth = stroke, cap = StrokeCap.Round)
}

/** Layout glyph: four rounded tiles in a 2 x 2 grid (grid / list / size picker). */
fun DrawScope.drawLayoutGlyph(tint: Color, stroke: Float) {
    val w = size.width
    val h = size.height
    val sw = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val s = w * 0.32f
    val r = CornerRadius(w * 0.09f, w * 0.09f)
    val cells = listOf(0.10f to 0.10f, 0.58f to 0.10f, 0.10f to 0.58f, 0.58f to 0.58f)
    cells.forEach { (x, y) ->
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * x, h * y),
            size = Size(s, s),
            cornerRadius = r,
            style = sw
        )
    }
}

