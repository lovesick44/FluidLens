@file:OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)

package com.lovesick44.fluidlens.ui.glass

import android.content.Context
import android.content.res.Configuration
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
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsIgnoringVisibility
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsIgnoringVisibility
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.systemBarsIgnoringVisibility
import androidx.compose.foundation.layout.windowInsetsPadding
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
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
import kotlinx.coroutines.delay
import kotlin.math.max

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
 * Keeps the phone's status and navigation bars in step with the viewer chrome, the way the
 * system gallery does: while [visible] is true they are shown and while false they are hidden.
 * A tap reveals the chrome and the phone bars together, tapping again (or the auto-hide timer)
 * hides both, and pinning keeps both open. Leaving the composition restores the bars for the
 * screen underneath. ONE mechanism, used by BOTH the photo viewer and the video player.
 *
 * Hardened for OEM builds (the owner's POCO X7 Pro / HyperOS) whose window can draw the bar
 * back after an immersive hide while never re-dispatching its insets: show() is followed by
 * an inset re-request, a second show() once the behaviour switch has surely settled (some
 * builds turn a show() raced right after the switch into a fading transient peek), and one
 * more re-request after the bar animation. The chrome rows themselves pad from
 * [viewerTopChromePadding] / [viewerBottomChromePadding], which never depend on the shown
 * state being reported correctly.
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
                // Re-dispatch so the tab screens under the viewer get real insets back.
                ViewCompat.requestApplyInsets(view)
            }
        }
    }
    LaunchedEffect(controller, visible) {
        if (controller != null) {
            if (visible) {
                // Reveal the bars as real bars that own their layout space: with the transient
                // behaviour still set, show() only peeks them as an overlay that reports no
                // insets - the row then sat right on top of the status bar.
                controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_DEFAULT
                controller.show(WindowInsetsCompat.Type.systemBars())
                // Some devices never re-dispatch the shown insets after an immersive hide: ask.
                ViewCompat.requestApplyInsets(view)
                // The two nudges below cancel themselves when the state flips mid-wait.
                delay(120L)
                controller.show(WindowInsetsCompat.Type.systemBars())
                delay(280L)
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
 * The last heights the window really reported for the phone's status and navigation bars. While
 * the bars are hidden (immersive viewers) both insets are 0 — expected — but on some devices
 * a later show() brings the bar back WITHOUT ever re-dispatching its insets, so everything that
 * pads from the live insets alone collapses to zero and the chrome rows land under the clock.
 */
private var lastStatusBarTopPx by mutableIntStateOf(0)
private var lastNavBarBottomPx by mutableIntStateOf(0)

/**
 * Keeps [lastStatusBarTopPx] / [lastNavBarBottomPx] fresh whenever the system reports real
 * bars. Composed once at the app root; the values only change when the insets genuinely do.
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
 * The framework's own dimension for the status bar height, straight from the system resources:
 * independent of the window inset dispatch entirely, so it still knows the bar height even
 * when every inset the window reports is stale-zero. 0 when unavailable.
 */
private fun frameworkStatusBarPx(context: Context): Int = runCatching {
    val id = context.resources.getIdentifier("status_bar_height", "dimen", "android")
    if (id > 0) context.resources.getDimensionPixelSize(id) else 0
}.getOrDefault(0)

/**
 * Top padding for a viewer chrome row. [showing] is the viewer's own chrome state — the app
 * shows and hides the phone bars in step with it, so it is the one reliable source of truth.
 * While true the row pads below the greatest of: the live status bar inset, the last height
 * the bar really had, the framework's own dimension for the bar, and 24dp (the clock is never
 * shorter than that). Whatever the inset dispatch does — or forgets to do — the row lands
 * below the bar. While false the live insets are used as they are (0 when hidden).
 */
@Composable
fun viewerTopChromePadding(showing: Boolean): Dp {
    val density = LocalDensity.current
    val context = LocalContext.current
    val live = WindowInsets.statusBars.getTop(density)
    val res = remember(context) { frameworkStatusBarPx(context) }
    val floor = with(density) { 24.dp.roundToPx() }
    val px = if (showing) max(live, max(lastStatusBarTopPx, max(res, floor))) else live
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

/**
 * Bottom inset for viewer chrome, old signature. Kept only as a compile-compatible shim for
 * imports that have not migrated yet (nothing calls it); the viewers use
 * [viewerBottomChromePadding], which also knows the chrome state and falls back to the last
 * known real bar height when the inset dispatch goes stale.
 */
@Deprecated("Use viewerBottomChromePadding(showing)", ReplaceWith("viewerBottomChromePadding(showing)"))
@Composable
fun viewerBottomInset(): Dp = viewerBottomChromePadding(false)

/**
 * Top inset for the full-screen viewer chrome: the side insets (landscape side bars / cutout)
 * plus a top padding from [viewerTopChromePadding], which is stable across the bar show/hide
 * animation and immune to a stale inset dispatch. Applied with the chrome's own visibility,
 * because the chrome row only exists while the chrome is shown.
 */
@Composable
fun Modifier.viewerTopChrome(showing: Boolean): Modifier =
    windowInsetsPadding(
        WindowInsets.systemBarsIgnoringVisibility.only(WindowInsetsSides.Horizontal)
    )
        .padding(top = viewerTopChromePadding(showing))

/**
 * TEMPORARY on-phone diagnostic for the status-bar overlap investigation — remove once the
 * layout is confirmed right on the owner's phone. A tiny one-line readout, shown only while
 * the viewer chrome is shown, of the exact numbers the chrome padding is built from:
 *
 *   FL 0.8.10-z  S 0/96/126  N 0/63
 *
 *  - "FL <version>": proves which build is running — an old APK shows a different line.
 *  - "S live/remembered/framework" px: the three numbers behind viewerTopChromePadding.
 *  - "N live/remembered" px: the numbers behind viewerBottomChromePadding.
 */
@Composable
fun ViewerInsetDiagnostics(modifier: Modifier = Modifier) {
    val density = LocalDensity.current
    val context = LocalContext.current
    val liveStatus = WindowInsets.statusBars.getTop(density)
    val liveNav = WindowInsets.navigationBars.getBottom(density)
    val version = remember(context) {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "?"
        }.getOrNull() ?: "?"
    }
    val resStatus = remember(context) { frameworkStatusBarPx(context) }
    Text(
        text = "FL $version  S $liveStatus/$lastStatusBarTopPx/$resStatus  N $liveNav/$lastNavBarBottomPx",
        color = Color.White.copy(alpha = 0.78f),
        fontSize = 9.sp,
        style = TextStyle(shadow = Shadow(Color.Black.copy(alpha = 0.7f), Offset(0f, 1f), 3f)),
        maxLines = 1,
        softWrap = false,
        modifier = modifier
    )
}
