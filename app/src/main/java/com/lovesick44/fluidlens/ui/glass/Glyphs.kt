package com.lovesick44.fluidlens.ui.glass

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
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

/** Search: a lens with an inner highlight arc and a full-length handle (revamped). */
fun DrawScope.drawSearchGlyph(tint: Color, stroke: Float) {
    val w = size.width
    val h = size.height
    val c = Offset(w * 0.44f, h * 0.44f)
    drawCircle(tint, radius = w * 0.30f, center = c, style = Stroke(width = stroke))
    drawLine(tint, Offset(w * 0.66f, h * 0.66f), Offset(w * 0.94f, h * 0.94f), strokeWidth = stroke * 1.1f, cap = StrokeCap.Round)
    drawArc(
        color = tint.copy(alpha = 0.62f),
        startAngle = 195f,
        sweepAngle = 80f,
        useCenter = false,
        topLeft = Offset(c.x - w * 0.18f, c.y - h * 0.18f),
        size = Size(w * 0.36f, h * 0.36f),
        style = Stroke(width = stroke * 0.85f, cap = StrokeCap.Round)
    )
}

/** List glyph: three rows, each a dot and a line (Trash / layout switches). */
fun DrawScope.drawListGlyph(tint: Color, stroke: Float) {
    val w = size.width
    val h = size.height
    listOf(0.25f, 0.50f, 0.75f).forEach { y ->
        drawCircle(tint, radius = stroke * 0.62f, center = Offset(w * 0.20f, h * y))
        drawLine(tint, Offset(w * 0.38f, h * y), Offset(w * 0.86f, h * y), strokeWidth = stroke, cap = StrokeCap.Round)
    }
}

/** Grid glyph: four rounded tiles in a 2 x 2 grid, slightly tighter than [drawLayoutGlyph]. */
fun DrawScope.drawGridGlyph(tint: Color, stroke: Float) {
    val w = size.width
    val h = size.height
    val sw = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val s = w * 0.31f
    val r = CornerRadius(w * 0.09f, w * 0.09f)
    val cells = listOf(0.12f to 0.12f, 0.57f to 0.12f, 0.12f to 0.57f, 0.57f to 0.57f)
    cells.forEach { (x, y) ->
        drawRoundRect(color = tint, topLeft = Offset(w * x, h * y), size = Size(s, s), cornerRadius = r, style = sw)
    }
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

/** Select all: rounded square outline with one bold check inside (same 24-grid art as the mock). */
fun DrawScope.drawSelectAllGlyph(tint: Color, stroke: Float) {
    val u = size.width / 24f
    val v = size.height / 24f
    drawRoundRect(
        color = tint,
        topLeft = Offset(4f * u, 4f * v),
        size = Size(16f * u, 16f * v),
        cornerRadius = CornerRadius(4.6f * u, 4.6f * v),
        style = Stroke(width = stroke * 0.88f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
    val check = Path().apply {
        moveTo(8.2f * u, 12.4f * v)
        lineTo(11.1f * u, 15.3f * v)
        lineTo(16.1f * u, 9.9f * v)
    }
    drawPath(check, tint, style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

/** Move: folder outline with a right-pointing arrow inside (same 24-grid art as the mock). */
fun DrawScope.drawMoveGlyph(tint: Color, stroke: Float) {
    val u = size.width / 24f
    val v = size.height / 24f
    val sw = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val folder = Path().apply {
        moveTo(3.5f * u, 7.5f * v)
        arcTo(Rect(3.5f * u, 5.5f * v, 7.5f * u, 9.5f * v), 180f, 90f, false)
        lineTo(9.5f * u, 5.5f * v)
        lineTo(11.5f * u, 7.5f * v)
        lineTo(18.5f * u, 7.5f * v)
        arcTo(Rect(16.5f * u, 7.5f * v, 20.5f * u, 11.5f * v), 270f, 90f, false)
        lineTo(20.5f * u, 18f * v)
        arcTo(Rect(16.5f * u, 16f * v, 20.5f * u, 20f * v), 0f, 90f, false)
        lineTo(5.5f * u, 20f * v)
        arcTo(Rect(3.5f * u, 16f * v, 7.5f * u, 20f * v), 90f, 90f, false)
        close()
    }
    drawPath(folder, tint, style = sw)
    drawLine(tint, Offset(9f * u, 14f * v), Offset(15.5f * u, 14f * v), strokeWidth = stroke, cap = StrokeCap.Round)
    val head = Path().apply {
        moveTo(13f * u, 11.2f * v)
        lineTo(15.8f * u, 14f * v)
        lineTo(13f * u, 16.8f * v)
    }
    drawPath(head, tint, style = sw)
}

/** Copy: overlapping rounded sheets, front sheet bottom-right (same 24-grid art as the mock). */
fun DrawScope.drawCopyGlyph(tint: Color, stroke: Float) {
    val u = size.width / 24f
    val v = size.height / 24f
    val sw = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val back = Path().apply {
        moveTo(15.5f * u, 8.5f * v)
        lineTo(15.5f * u, 7f * v)
        arcTo(Rect(10.5f * u, 4.5f * v, 15.5f * u, 9.5f * v), 0f, -90f, false)
        lineTo(7f * u, 4.5f * v)
        arcTo(Rect(4.5f * u, 4.5f * v, 9.5f * u, 9.5f * v), 270f, -90f, false)
        lineTo(4.5f * u, 13f * v)
        arcTo(Rect(4.5f * u, 10.5f * v, 9.5f * u, 15.5f * v), 180f, -90f, false)
        lineTo(8.5f * u, 15.5f * v)
    }
    drawPath(back, tint, style = sw)
    drawRoundRect(
        color = tint,
        topLeft = Offset(8.5f * u, 8.5f * v),
        size = Size(11f * u, 11f * v),
        cornerRadius = CornerRadius(3f * u, 3f * v),
        style = sw
    )
}

/** Merge: two streams join into one and flow down with an arrow head (same 24-grid art as the mock). */
fun DrawScope.drawMergeGlyph(tint: Color, stroke: Float) {
    val u = size.width / 24f
    val v = size.height / 24f
    val sw = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val join = Path().apply {
        moveTo(5f * u, 3.8f * v)
        lineTo(12f * u, 11f * v)
        lineTo(19f * u, 3.8f * v)
    }
    drawPath(join, tint.copy(alpha = 0.55f), style = sw)
    drawLine(tint, Offset(12f * u, 11f * v), Offset(12f * u, 20.4f * v), strokeWidth = stroke, cap = StrokeCap.Round)
    val head = Path().apply {
        moveTo(7.9f * u, 16.4f * v)
        lineTo(12f * u, 20.6f * v)
        lineTo(16.1f * u, 16.4f * v)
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

/**
 * Loop / repeat: two rounded arrows chasing each other round a rounded rectangle - the top lane
 * points right, the bottom lane points left. [one] puts a small "1" in the middle for loop-one.
 */
fun DrawScope.drawLoopGlyph(tint: Color, stroke: Float, one: Boolean = false) {
    val w = size.width
    val h = size.height
    val sw = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
    // Top lane: arrow head pointing right, then the line runs left into a rounded corner that
    // turns down (top-left corner).
    val topHead = Path().apply {
        moveTo(w * 0.72f, h * 0.13f)
        lineTo(w * 0.855f, h * 0.27f)
        lineTo(w * 0.72f, h * 0.41f)
    }
    drawPath(topHead, tint, style = sw)
    val topLane = Path().apply {
        moveTo(w * 0.845f, h * 0.27f)
        lineTo(w * 0.335f, h * 0.27f)
        arcTo(Rect(w * 0.185f, h * 0.27f, w * 0.48f, h * 0.565f), 270f, -90f, false)
        lineTo(w * 0.185f, h * 0.47f)
    }
    drawPath(topLane, tint, style = sw)
    // Bottom lane: arrow head pointing left, then the line runs right into a rounded corner that
    // turns up (bottom-right corner).
    val bottomHead = Path().apply {
        moveTo(w * 0.28f, h * 0.59f)
        lineTo(w * 0.145f, h * 0.73f)
        lineTo(w * 0.28f, h * 0.87f)
    }
    drawPath(bottomHead, tint, style = sw)
    val bottomLane = Path().apply {
        moveTo(w * 0.155f, h * 0.73f)
        lineTo(w * 0.665f, h * 0.73f)
        arcTo(Rect(w * 0.52f, h * 0.435f, w * 0.815f, h * 0.73f), 90f, -90f, false)
        lineTo(w * 0.815f, h * 0.53f)
    }
    drawPath(bottomLane, tint, style = sw)
    if (one) {
        // A small "1" between the two lanes.
        val swOne = stroke * 0.82f
        drawLine(tint, Offset(w * 0.44f, h * 0.44f), Offset(w * 0.515f, h * 0.375f), strokeWidth = swOne, cap = StrokeCap.Round)
        drawLine(tint, Offset(w * 0.515f, h * 0.375f), Offset(w * 0.515f, h * 0.625f), strokeWidth = swOne, cap = StrokeCap.Round)
        drawLine(tint, Offset(w * 0.42f, h * 0.625f), Offset(w * 0.61f, h * 0.625f), strokeWidth = swOne, cap = StrokeCap.Round)
    }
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
/**
 * Pin: a push-pin. Idle is a thin outline; [pinned] fills the head, thickens the needle and tilts
 * the whole pin so "pinned" reads at a glance (the button also springs on toggle).
 */
fun DrawScope.drawPinGlyph(tint: Color, stroke: Float, pinned: Boolean = false) {
    val w = size.width
    val h = size.height
    if (!pinned) {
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
    } else {
        rotate(degrees = 32f, pivot = Offset(w * 0.50f, h * 0.50f)) {
            // Cap bar + solid filled head.
            drawLine(tint, Offset(w * 0.20f, h * 0.14f), Offset(w * 0.80f, h * 0.14f), strokeWidth = stroke * 1.1f, cap = StrokeCap.Round)
            val head = Path().apply {
                moveTo(w * 0.28f, h * 0.14f)
                lineTo(w * 0.32f, h * 0.50f)
                lineTo(w * 0.50f, h * 0.70f)
                lineTo(w * 0.68f, h * 0.50f)
                lineTo(w * 0.72f, h * 0.14f)
                close()
            }
            drawPath(head, tint, style = Fill)
            // Thick needle descending from the point.
            drawLine(tint, Offset(w * 0.50f, h * 0.66f), Offset(w * 0.50f, h * 0.94f), strokeWidth = stroke * 1.25f, cap = StrokeCap.Round)
        }
    }
}

/**
 * Rotate glyph: a portrait phone with one open sweep arrow curving over it to the right - a
 * tap-to-rotate action. Drawn on a 24-grid (same as the player mock); the open arc and arrow
 * head keep it distinct from the closed loop ring.
 */
fun DrawScope.drawRotateGlyph(tint: Color, stroke: Float) {
    val u = size.width / 24f
    val v = size.height / 24f
    val sw = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
    // Phone body: rect 7.8,6.2 6.8 x 11.6, rx 2.
    drawRoundRect(
        color = tint,
        topLeft = Offset(7.8f * u, 6.2f * v),
        size = Size(6.8f * u, 11.6f * v),
        cornerRadius = CornerRadius(2f * u, 2f * v),
        style = sw
    )
    // Sweep arc: centre (11.2, 12.2), r 9.2, from 199.8 deg clockwise through 105.4 deg.
    val cx = 11.2f * u
    val cy = 12.2f * v
    val r = 9.2f * u
    val arc = Path().apply {
        arcTo(Rect(cx - r, cy - r, cx + r, cy + r), 199.8f, 105.4f, true)
    }
    drawPath(arc, tint, style = sw)
    // Arrow head at the end of the sweep (tip 16.5,4.7).
    drawLine(tint, Offset(15.5f * u, 1.5f * v), Offset(16.5f * u, 4.7f * v), strokeWidth = stroke, cap = StrokeCap.Round)
    drawLine(tint, Offset(13.1f * u, 4.9f * v), Offset(16.5f * u, 4.7f * v), strokeWidth = stroke, cap = StrokeCap.Round)
}

/** Layout glyph: four rounded tiles in a 2 x 2 grid (grid / list / size picker). */
fun DrawScope.drawOpenGlyph(tint: Color, stroke: Float) {
    val w = size.width
    val h = size.height
    val sw = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
    drawLine(
        color = tint,
        start = Offset(w * 0.26f, h * 0.74f),
        end = Offset(w * 0.74f, h * 0.26f),
        strokeWidth = stroke,
        cap = StrokeCap.Round
    )
    val head = Path().apply {
        moveTo(w * 0.38f, h * 0.26f)
        lineTo(w * 0.74f, h * 0.26f)
        lineTo(w * 0.74f, h * 0.62f)
    }
    drawPath(head, tint, style = sw)
}

fun DrawScope.drawShuffleGlyph(tint: Color, stroke: Float) {
    val w = size.width
    val h = size.height
    val sw = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val laneA = Path().apply {
        moveTo(w * 0.08f, h * 0.26f)
        lineTo(w * 0.24f, h * 0.26f)
        lineTo(w * 0.64f, h * 0.74f)
        lineTo(w * 0.82f, h * 0.74f)
    }
    val laneB = Path().apply {
        moveTo(w * 0.08f, h * 0.74f)
        lineTo(w * 0.24f, h * 0.74f)
        lineTo(w * 0.64f, h * 0.26f)
        lineTo(w * 0.82f, h * 0.26f)
    }
    drawPath(laneA, tint, style = sw)
    drawPath(laneB, tint, style = sw)
    val headTop = Path().apply {
        moveTo(w * 0.70f, h * 0.12f)
        lineTo(w * 0.86f, h * 0.26f)
        lineTo(w * 0.70f, h * 0.40f)
    }
    val headBottom = Path().apply {
        moveTo(w * 0.70f, h * 0.60f)
        lineTo(w * 0.86f, h * 0.74f)
        lineTo(w * 0.70f, h * 0.88f)
    }
    drawPath(headTop, tint, style = sw)
    drawPath(headBottom, tint, style = sw)
}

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

/**
 * Erase metadata (EXIF) glyph: a small data card with two rows, crossed out by a diagonal
 * slash from the bottom-left corner to the top-right, so "strip the tags" reads at a glance.
 */
fun DrawScope.drawEraseExifGlyph(tint: Color, stroke: Float) {
    val w = size.width
    val h = size.height
    val body = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val left = w * 0.14f
    val top = h * 0.22f
    val right = w * 0.86f
    val bottom = h * 0.78f
    drawRoundRect(
        color = tint,
        topLeft = Offset(left, top),
        size = Size(right - left, bottom - top),
        cornerRadius = CornerRadius(w * 0.14f, w * 0.14f),
        style = body
    )
    drawLine(tint, Offset(w * 0.30f, h * 0.43f), Offset(w * 0.70f, h * 0.43f), strokeWidth = stroke * 0.85f, cap = StrokeCap.Round)
    drawLine(tint, Offset(w * 0.30f, h * 0.59f), Offset(w * 0.52f, h * 0.59f), strokeWidth = stroke * 0.85f, cap = StrokeCap.Round)
    drawLine(tint, Offset(w * 0.16f, h * 0.88f), Offset(w * 0.84f, h * 0.12f), strokeWidth = stroke * 1.1f, cap = StrokeCap.Round)
}

/** Tune: three slider lanes with a knob on each (opens the Speed / Aspect / Subtitles chips). */
fun DrawScope.drawSlidersGlyph(tint: Color, stroke: Float) {
    val w = size.width
    val h = size.height
    val lanes = listOf(0.24f, 0.50f, 0.76f)
    val knobs = listOf(0.36f, 0.68f, 0.44f)
    lanes.forEachIndexed { i, y ->
        drawLine(
            color = tint,
            start = Offset(w * 0.14f, h * y),
            end = Offset(w * 0.86f, h * y),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
        drawCircle(color = tint, radius = stroke * 1.9f, center = Offset(w * knobs[i], h * y))
    }
}

/**
 * Skip ten seconds: a round arrow around the digits "10". Drawn on a 24-grid so the two
 * skip glyphs match the rotate and loop icons. [forward] sweeps clockwise, the mirror image
 * sweeps the other way.
 */
private fun DrawScope.drawSkipTenGlyph(tint: Color, stroke: Float, forward: Boolean) {
    val u = size.width / 24f
    val v = size.height / 24f
    val sw = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
    // Ring with an opening at the top where the arrow head sits.
    drawArc(
        color = tint,
        startAngle = if (forward) -50f else 230f,
        sweepAngle = if (forward) 290f else -290f,
        useCenter = false,
        topLeft = Offset(3f * u, 3f * v),
        size = Size(18f * u, 18f * v),
        style = sw
    )
    // Arrow head at the end of the sweep, pointing along the direction of travel.
    if (forward) {
        drawLine(tint, Offset(7.5f * u, 4.2f * v), Offset(5.0f * u, 8.2f * v), strokeWidth = stroke, cap = StrokeCap.Round)
        drawLine(tint, Offset(7.5f * u, 4.2f * v), Offset(2.8f * u, 4.4f * v), strokeWidth = stroke, cap = StrokeCap.Round)
    } else {
        drawLine(tint, Offset(16.5f * u, 4.2f * v), Offset(19.0f * u, 8.2f * v), strokeWidth = stroke, cap = StrokeCap.Round)
        drawLine(tint, Offset(16.5f * u, 4.2f * v), Offset(21.2f * u, 4.4f * v), strokeWidth = stroke, cap = StrokeCap.Round)
    }
    // "10" in the middle.
    val digit = Stroke(width = stroke * 0.85f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val one = Path().apply {
        moveTo(8.8f * u, 10.4f * v)
        lineTo(10.3f * u, 8.9f * v)
        lineTo(10.3f * u, 15.3f * v)
    }
    drawPath(one, tint, style = digit)
    drawRoundRect(
        color = tint,
        topLeft = Offset(11.9f * u, 8.9f * v),
        size = Size(3.4f * u, 6.4f * v),
        cornerRadius = CornerRadius(1.7f * u, 1.7f * v),
        style = digit
    )
}

/** Skip back ten seconds (counter-clockwise "10" ring). */
fun DrawScope.drawSkipBack10Glyph(tint: Color, stroke: Float) {
    drawSkipTenGlyph(tint, stroke, forward = false)
}

/** Skip forward ten seconds (clockwise "10" ring). */
fun DrawScope.drawSkipForward10Glyph(tint: Color, stroke: Float) {
    drawSkipTenGlyph(tint, stroke, forward = true)
}


/**
 * Subtitles: a rounded caption screen with two short caption lines inside. Drawn on the same
 * stroke weight as the other rail glyphs; used by the subtitle chips in the player's tune strip.
 */
fun DrawScope.drawSubtitlesGlyph(tint: Color, stroke: Float) {
    val w = size.width
    val h = size.height
    val sw = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
    drawRoundRect(
        color = tint,
        topLeft = Offset(w * 0.08f, h * 0.16f),
        size = Size(w * 0.84f, h * 0.68f),
        cornerRadius = CornerRadius(w * 0.16f, w * 0.16f),
        style = sw
    )
    drawLine(tint, Offset(w * 0.24f, h * 0.54f), Offset(w * 0.60f, h * 0.54f), strokeWidth = stroke, cap = StrokeCap.Round)
    drawLine(tint, Offset(w * 0.24f, h * 0.68f), Offset(w * 0.44f, h * 0.68f), strokeWidth = stroke, cap = StrokeCap.Round)
    drawLine(tint, Offset(w * 0.66f, h * 0.68f), Offset(w * 0.76f, h * 0.68f), strokeWidth = stroke, cap = StrokeCap.Round)
}

/** Subtitles off: the caption screen with a slash across it (the "off" chip is icon-only). */
fun DrawScope.drawSubtitlesOffGlyph(tint: Color, stroke: Float) {
    val w = size.width
    val h = size.height
    val sw = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
    drawRoundRect(
        color = tint,
        topLeft = Offset(w * 0.08f, h * 0.16f),
        size = Size(w * 0.84f, h * 0.68f),
        cornerRadius = CornerRadius(w * 0.16f, w * 0.16f),
        style = sw
    )
    drawLine(tint, Offset(w * 0.24f, h * 0.54f), Offset(w * 0.60f, h * 0.54f), strokeWidth = stroke, cap = StrokeCap.Round)
    drawLine(tint, Offset(w * 0.14f, h * 0.86f), Offset(w * 0.86f, h * 0.14f), strokeWidth = stroke, cap = StrokeCap.Round)
}

/** Picture in picture: a screen with a small filled window docked in its bottom-right corner. */
fun DrawScope.drawPipGlyph(tint: Color, stroke: Float) {
    val w = size.width
    val h = size.height
    val sw = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
    drawRoundRect(
        color = tint,
        topLeft = Offset(w * 0.08f, h * 0.16f),
        size = Size(w * 0.84f, h * 0.68f),
        cornerRadius = CornerRadius(w * 0.16f, w * 0.16f),
        style = sw
    )
    drawRoundRect(
        color = tint,
        topLeft = Offset(w * 0.46f, h * 0.46f),
        size = Size(w * 0.34f, h * 0.26f),
        cornerRadius = CornerRadius(w * 0.08f, w * 0.08f),
        style = Fill
    )
}
