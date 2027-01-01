@file:OptIn(ExperimentalFoundationApi::class)

package com.lovesick44.fluidlens.ui.glass

import android.content.res.Configuration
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.lovesick44.fluidlens.theme.GlassSpec
import com.lovesick44.fluidlens.theme.LocalFluidColors
import com.lovesick44.fluidlens.theme.toGlassLight
import com.lovesick44.fluidlens.ui.screens.findActivity
import kotlin.math.max
import kotlin.math.min

/** A round glass icon button: circle pill, glyph drawn in code, press deformation, no ripple. */
@Composable
fun GlassIconButton(
    onClick: () -> Unit,
    /** Spoken label for TalkBack ("Search", "Sort", "Trash" ...); the button has no text. */
    label: String,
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
                .semantics {
                    contentDescription = label
                    role = Role.Button
                }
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
                    // Full pill-height (40dp) touch target around the 22dp glyph, labelled for TalkBack.
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .semantics {
                                contentDescription = "Back"
                                role = Role.Button
                            }
                            .combinedClickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = onBack
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(Modifier.size(22.dp)) {
                            drawBackGlyph(colors.ink, 2.dp.toPx())
                        }
                    }
                    Spacer(Modifier.width(2.dp))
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
                label = "Search",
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
                label = "Sort",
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
                label = "Filter",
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
                label = "Layout",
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
                label = "Trash",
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
                label = "Settings",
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
 * Dynamic upward lift for the full-screen viewer top bars (pin / name pill / Esc in the photo
 * viewer and the video player), computed from the device's own screen and camera-cutout geometry
 * so it adapts to every phone instead of a fixed dp value.
 *
 * The row is laid out below the display cutout safe inset (displayCutoutPadding) and is 43dp
 * tall, while the media title pill centred in it is only [titleHeight] tall. The camera hole is
 * centred horizontally too, but the pin and Esc buttons sit at the far left and right, away
 * from it: only the title pill can ever come near the hole. So the row can rise until the TOP
 * of the title pill reaches the hole bottom, which is half the difference between the row and
 * the pill plus any spare margin the OEM left between the physical hole and the safe inset.
 *
 * The maths, calibrated on the POCO X7 Pro (1220 x 2712 px, ~446 ppi -> 443 x 986 dp at
 * density 2.75, long edge 2712 px):
 *
 *   longEdge    = max(screen width, screen height) px        2712 px on the POCO
 *   safeTop     = display cutout safe inset top px           where the row sits today
 *   holeBottom  = lowest edge of the real cutout bounds px   physical camera hole bottom
 *   gap         = max(0, safeTop - holeBottom) px            spare OEM margin above the row
 *   titleSlack  = (43dp - titleHeight) / 2                   ~ 6.5dp for a 30dp pill
 *   clearance   = max(1dp, longEdge * 0.0014)                ~ 1.4dp kept free under the hole
 *   lift        = (gap + titleSlack - clearance) clamped 0 .. min(safeTop * 0.75, longEdge * 0.016)
 *
 * On the POCO that is ~4.5 to 11 dp of lift depending on how much OEM margin the hole reports
 * (the cap is ~15dp), always leaving the clearance under the hole, so the title pill rises a
 * few px while staying clear of the camera. Wide notches and devices without a cutout compute
 * 0, and every value scales with the long edge of the screen, so bigger panels lift
 * proportionally more and smaller ones barely move. When the platform reports no cutout bounds
 * the safe inset is treated as the hole bottom (the conservative case), which still lifts by
 * the title slack.
 */
@Composable
fun rememberViewerTopLift(titleHeight: Dp = 30.dp): Dp {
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
    return remember(safeTopPx, longEdge, view, density, titleHeight) {
        if (longEdge <= 0 || safeTopPx <= 0) return@remember 0.dp
        val rects = runCatching { ViewCompat.getRootWindowInsets(view)?.displayCutout?.boundingRects }
            .getOrNull().orEmpty()
        // Trust the reported hole bounds; with none reported, take the safe inset as the hole
        // bottom so the lift never guesses past the camera.
        val holeBottom = if (rects.isEmpty()) safeTopPx else rects.maxOf { it.bottom }
        val gap = (safeTopPx - holeBottom).coerceAtLeast(0).toFloat()
        // Row is 43dp tall, the centred title pill is [titleHeight] tall: this is how far the
        // pill's top edge sits below the row's top edge on each side.
        val rowHeightPx = with(density) { 43.dp.toPx() }
        val titlePx = with(density) { titleHeight.toPx() }
        val titleSlack = ((rowHeightPx - titlePx) / 2f).coerceAtLeast(0f)
        val clearance = max(with(density) { 1.dp.toPx() }, longEdge * 0.0014f)
        val allowed = gap + titleSlack - clearance
        val cap = min(safeTopPx * 0.75f, longEdge * 0.016f)
        val liftPx = allowed.coerceIn(0f, max(0f, cap))
        with(density) { liftPx.toDp() }
    }
}

/**
 * Keeps the phone's status and navigation bars in step with the viewer chrome, the way the
 * system gallery does: while [visible] is true they are shown and while false they are hidden.
 * A tap reveals the chrome and the phone bars together, tapping again (or the auto-hide timer)
 * hides both, and pinning keeps both open. Bars shown this way take their real layout space, so
 * content padded with statusBarsPadding / navigationBarsPadding moves clear of them. Leaving the
 * composition restores the bars for the screen underneath.
 */
@Composable
fun SystemBarsWithChrome(visible: Boolean) {
    val view = LocalView.current
    val controller = remember(view) {
        view.context.findActivity()?.window?.let { WindowCompat.getInsetsController(it, view) }
    }
    DisposableEffect(view) {
        val previousBehavior = controller?.systemBarsBehavior
        onDispose {
            if (controller != null) {
                if (previousBehavior != null) controller.systemBarsBehavior = previousBehavior
                controller.show(WindowInsetsCompat.Type.systemBars())
                // Re-dispatch here too, so the tab screens under the viewer get real insets back.
                ViewCompat.requestApplyInsets(view)
            }
        }
    }
    LaunchedEffect(controller, visible) {
        if (controller != null) {
            if (visible) {
                // Reveal the bars as real bars that own their layout space. With the transient
                // swipe behavior still set, show() only peeks them as an overlay that reports no
                // insets - so statusBarsPadding() added nothing, the viewer kept its notch lift
                // and its top row sat right on top of the status bar. BEHAVIOR_DEFAULT makes
                // show() show them properly, and the insets then push the content clear.
                controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_DEFAULT
                controller.show(WindowInsetsCompat.Type.systemBars())
                // Some devices (seen on the owner's phone) still never re-dispatch the shown
                // insets after an immersive hide: the clock comes back on screen but the window
                // keeps reporting a 0 status bar inset. Ask for a fresh dispatch so the live
                // insets catch up; the viewers also pad by the last known bar height as a
                // safety net (see viewerTopChromePadding below).
                ViewCompat.requestApplyInsets(view)
            } else {
                controller.hide(WindowInsetsCompat.Type.systemBars())
                // While hidden the bars can still be peeked with an edge swipe; taps drive the rest.
                controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            }
        }
    }
}

/**
 * True while the phone's status bar is actually on screen. Viewers use this to drop their
 * camera-notch lift while the status bar owns the top strip, so the top chrome sits below the
 * status bar instead of sliding up into its area.
 */
@Composable
fun rememberStatusBarVisible(): Boolean {
    val density = LocalDensity.current
    return WindowInsets.statusBars.getTop(density) > 0
}

/**
 * The last heights the window really reported for the phone's status and navigation bars. While
 * the bars are hidden (immersive viewers) both insets are 0 — that is expected — but on some
 * devices a later show() also brings the bar back WITHOUT ever re-dispatching its insets, so
 * for the rest of the viewer's life everything that pads from the live insets alone collapses
 * to zero and the chrome rows land under the clock. The viewers pad from these remembered
 * heights instead (see [viewerTopChromePadding] / [viewerBottomChromePadding]).
 */
private var lastStatusBarTopPx by mutableIntStateOf(0)
private var lastNavBarBottomPx by mutableIntStateOf(0)

/**
 * Keeps [lastStatusBarTopPx] / [lastNavBarBottomPx] fresh whenever the system reports real
 * bars. Composed once at the app root; the values only ever change when the insets genuinely do
 * (bar heights are constant for a given device / orientation).
 */
@Composable
fun TrackSystemBars() {
    val density = LocalDensity.current
    val statusTop = WindowInsets.statusBars.getTop(density)
    val navBottom = WindowInsets.navigationBars.getBottom(density)
    SideEffect {
        if (statusTop > 0) lastStatusBarTopPx = statusTop
        if (navBottom > 0) lastNavBarBottomPx = navBottom
    }
}

/**
 * Top padding for a viewer chrome row. [showing] is the viewer's own chrome state — the app
 * shows and hides the phone bars in step with it, so it is the one reliable source of truth.
 * While true the row pads below the greater of the live status bar inset and the last height
 * the bar really had, so it stays under the clock even when the shown-state insets never
 * arrive. While false the live insets are used as they are (a hidden bar insets 0 anyway).
 */
@Composable
fun viewerTopChromePadding(showing: Boolean): Dp {
    val density = LocalDensity.current
    val live = WindowInsets.statusBars.getTop(density)
    val px = if (showing) max(live, lastStatusBarTopPx) else live
    return with(density) { px.toDp() }
}

/**
 * Bottom padding for a viewer chrome row: the live navigation bar inset, with the same
 * last-known fallback while the chrome is shown. Portrait only — in landscape the navigation
 * bar sits at the side of the screen, where the remembered portrait height must not pad the
 * bottom row.
 */
@Composable
fun viewerBottomChromePadding(showing: Boolean): Dp {
    val density = LocalDensity.current
    val live = WindowInsets.navigationBars.getBottom(density)
    val portrait = LocalConfiguration.current.orientation == Configuration.ORIENTATION_PORTRAIT
    val px = if (showing && portrait) max(live, lastNavBarBottomPx) else live
    return with(density) { px.toDp() }
}
