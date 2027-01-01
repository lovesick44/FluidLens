@file:OptIn(ExperimentalFoundationApi::class)

package com.lovesick44.fluidlens.ui.glass

import android.view.WindowManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.ViewCompat
import com.lovesick44.fluidlens.theme.GlassSpec
import com.lovesick44.fluidlens.theme.LocalFluidColors
import com.lovesick44.fluidlens.theme.toGlassLight
import kotlin.math.max
import kotlin.math.min

/** A round glass icon button: circle pill, glyph drawn in code, press deformation, no ripple. */
@Composable
fun GlassIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 38.dp,
    active: Boolean = false,
    spec: GlassSpec,
    backdrop: BackdropDraw?,
    contentAverage: Color,
    glyph: DrawScope.(Color, Float) -> Unit
) {
    val colors = LocalFluidColors.current
    val tint = if (active) colors.ink else colors.ink.copy(alpha = 0.72f)
    val interaction = remember { MutableInteractionSource() }
    LiquidSurface(
        modifier = modifier.size(size),
        radius = size / 2,
        spec = spec,
        backdrop = backdrop,
        contentAverage = contentAverage,
        castShadow = false
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .combinedClickable(
                    interactionSource = interaction,
                    indication = null,
                    onClick = onClick
                ),
            contentAlignment = Alignment.Center
        ) {
            if (active) {
                Canvas(Modifier.matchParentSize().squircle(size / 2, spec.exponent)) {
                    drawRect(
                        brush = androidx.compose.ui.graphics.Brush.verticalGradient(
                            listOf(
                                contentAverage.toGlassLight().copy(alpha = 0.34f),
                                contentAverage.toGlassLight().copy(alpha = 0.18f)
                            )
                        )
                    )
                }
            }
            Canvas(Modifier.size(size * 0.46f)) {
                glyph(tint, this.size.width * 0.085f)
            }
        }
    }
}

/**
 * Shared top bar: title pill on the left, optional icon-only pills on the right (search, filter,
 * settings gear). Sits below the status bar; screens pad their content by [TOP_BAR_ALLOWANCE].
 */
@Composable
fun ScreenTopBar(
    title: String,
    spec: GlassSpec,
    backdrop: BackdropDraw?,
    contentAverage: Color,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    onSearch: (() -> Unit)? = null,
    sortActive: Boolean = false,
    onSort: (() -> Unit)? = null,
    filterActive: Boolean = false,
    onFilter: (() -> Unit)? = null,
    layoutActive: Boolean = false,
    onLayout: (() -> Unit)? = null,
    onTrash: (() -> Unit)? = null,
    onSettings: (() -> Unit)? = null,
    searchActive: Boolean = false,
    settingsActive: Boolean = false
) {
    val colors = LocalFluidColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = 10.dp, end = 10.dp, top = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Start
    ) {
        // Title pill (wrap-content width)
        LiquidSurface(
            modifier = Modifier.height(40.dp),
            radius = 20.dp,
            spec = spec,
            backdrop = backdrop,
            contentAverage = contentAverage,
            contentPadding = PaddingValues(horizontal = 14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxHeight(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (onBack != null) {
                    Canvas(
                        Modifier
                            .size(22.dp)
                            .combinedClickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = onBack
                            )
                    ) {
                        drawBackGlyph(colors.ink, 2.dp.toPx())
                    }
                    Spacer(Modifier.width(6.dp))
                }
                Text(
                    text = title,
                    color = colors.ink,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    softWrap = false
                )
                if (subtitle != null) {
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = subtitle,
                        color = colors.inkSoft,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
        Spacer(Modifier.weight(1f))
        if (onSearch != null) {
            GlassIconButton(
                onClick = onSearch,
                active = searchActive,
                spec = spec,
                backdrop = backdrop,
                contentAverage = contentAverage,
                glyph = { tint, sw -> drawSearchGlyph(tint, sw) }
            )
            Spacer(Modifier.width(6.dp))
        }
        if (onSort != null) {
            GlassIconButton(
                onClick = onSort,
                active = sortActive,
                spec = spec,
                backdrop = backdrop,
                contentAverage = contentAverage,
                glyph = { tint, sw -> drawSortGlyph(tint, sw) }
            )
            Spacer(Modifier.width(6.dp))
        }
        if (onFilter != null) {
            GlassIconButton(
                onClick = onFilter,
                active = filterActive,
                spec = spec,
                backdrop = backdrop,
                contentAverage = contentAverage,
                glyph = { tint, sw -> drawFilterGlyph(tint, sw) }
            )
            Spacer(Modifier.width(6.dp))
        }
        if (onLayout != null) {
            GlassIconButton(
                onClick = onLayout,
                active = layoutActive,
                spec = spec,
                backdrop = backdrop,
                contentAverage = contentAverage,
                glyph = { tint, sw -> drawLayoutGlyph(tint, sw) }
            )
            Spacer(Modifier.width(6.dp))
        }
        if (onTrash != null) {
            GlassIconButton(
                onClick = onTrash,
                spec = spec,
                backdrop = backdrop,
                contentAverage = contentAverage,
                glyph = { tint, sw -> drawTrashGlyph(tint, sw) }
            )
            if (onSettings != null) Spacer(Modifier.width(6.dp))
        }
        if (onSettings != null) {
            GlassIconButton(
                onClick = onSettings,
                active = settingsActive,
                spec = spec,
                backdrop = backdrop,
                contentAverage = contentAverage,
                glyph = { tint, sw -> drawGearGlyph(tint, sw) }
            )
        }
    }
}

/** Vertical space screens reserve at the top so content starts below the top bar pills. */
val TopBarAllowance: Dp = 60.dp

/** Top content padding: status bar + top bar pills, so nothing ever slides under the bar. */
@Composable
fun topContentInset(): Dp =
    WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + TopBarAllowance

/** Bottom content padding: navigation bar + the floating dock + a breathing gap. */
@Composable
fun bottomContentInset(): Dp =
    WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 90.dp

/**
 * Dynamic upward lift for the full-screen viewer top bars (pin / name / Esc in the photo viewer
 * and the video player), computed from the device's own screen and camera-cutout geometry so it
 * adapts to every phone instead of a fixed dp value.
 *
 * The row already sits below the camera cutout safe inset (displayCutoutPadding), so the only
 * room to rise without touching the camera is the dead margin some punch-hole phones reserve
 * between the physical hole and the safe inset. The maths, calibrated on the POCO X7 Pro
 * (1220 x 2712 px, ~446 ppi -> 407 x 904 dp at density 3.0):
 *
 *   longEdge   = max(screen width, screen height) px        2712 px on the POCO
 *   safeTop    = display cutout safe inset top (px)         hole bottom + OEM margin
 *   holeBottom = lowest edge of the real cutout bounds (px) physical camera hole bottom
 *   clearance  = max(1 dp, longEdge * 0.0022)               ~ 2 dp kept free under the hole
 *   allowed    = baseGap + safeTop - holeBottom - clearance margin that can be reclaimed
 *   lift       = allowed clamped to 0 .. min(safeTop * 0.5, longEdge * 0.010)
 *
 * On the POCO X7 Pro the cap is ~27 px (~9 dp): the bar rises by that margin - always keeping
 * the clearance under the hole - and never more. Wide notches (holeBottom == safeTop), devices
 * without a cutout and landscape with side cutouts compute 0, so nothing moves there. The
 * values scale with the long edge of the screen, so bigger panels lift proportionally more and
 * small ones barely move.
 */
@Composable
fun rememberViewerTopLift(baseGap: Dp = 1.dp): Dp {
    val view = LocalView.current
    val context = LocalContext.current
    val density = LocalDensity.current
    // Reading the cutout inset subscribes this composable to window inset changes, so the lift
    // recomputes whenever the cutout moves (rotation, transient bars, foldables).
    val safeTopPx = WindowInsets.displayCutout.getTop(density)
    val longEdge = remember(context) {
        runCatching {
            val bounds = context.getSystemService(WindowManager::class.java).currentWindowMetrics.bounds
            max(bounds.width(), bounds.height())
        }.getOrDefault(0)
    }
    return remember(safeTopPx, longEdge, view, density, baseGap) {
        if (longEdge <= 0 || safeTopPx <= 0) return@remember 0.dp
        val rects = runCatching { ViewCompat.getRootWindowInsets(view)?.displayCutout?.boundingRects }
            .getOrNull().orEmpty()
        // No real cutout bounds to measure against (not attached yet, or a device that reports
        // none): keep the plain safe inset, never guess into the camera area.
        if (rects.isEmpty()) return@remember 0.dp
        val holeBottom = rects.maxOf { it.bottom }
        val baseGapPx = with(density) { baseGap.toPx() }
        val clearance = max(with(density) { 1.dp.toPx() }, longEdge * 0.0022f)
        val allowed = baseGapPx + safeTopPx - holeBottom - clearance
        val cap = min(safeTopPx * 0.5f, longEdge * 0.010f)
        val liftPx = allowed.coerceIn(0f, max(0f, cap))
        with(density) { liftPx.toDp() }
    }
}
