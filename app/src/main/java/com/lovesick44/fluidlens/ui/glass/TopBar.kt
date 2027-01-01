@file:OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)

package com.lovesick44.fluidlens.ui.glass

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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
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
                // Reveal the bars as real bars. BEHAVIOR_DEFAULT makes show() show them
                // properly (with the transient swipe behavior still set, show() only peeks them
                // as an overlay). Ask for a fresh inset dispatch too, so everything that pads
                // from WindowInsets (the viewer chrome uses viewerTopChrome / viewerBottomInset)
                // gets the bar heights immediately.
                controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_DEFAULT
                controller.show(WindowInsetsCompat.Type.systemBars())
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
 * Top inset for the full-screen viewer chrome: the phone's status bar, merged with the display
 * cutout, whichever is taller. ONE value, applied once.
 *
 * The bar height comes from the framework's "ignoring visibility" variant
 * (`statusBarsIgnoringVisibility`): it keeps reporting the real height while the bar is hidden,
 * so the chrome never jumps when the bars fade in and out. That is the same inset type the
 * MIT-licensed gallery-android uses for its video-player controls, and it replaces the
 * remembered-height fallback v0.8.3 tried.
 *
 * Do NOT pair this with displayCutoutPadding(): on punch-hole phones the cutout and the status
 * bar are the same strip, and adding both (v0.8.3) pushed the pin / title / Esc row a whole bar
 * height too low.
 */
@Composable
fun Modifier.viewerTopChrome(): Modifier {
    val density = LocalDensity.current
    val topPx = max(
        WindowInsets.statusBarsIgnoringVisibility.getTop(density),
        WindowInsets.displayCutout.getTop(density)
    )
    return this
        .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal))
        .padding(top = with(density) { topPx.toDp() })
}

/**
 * Bottom inset for the viewer chrome: the navigation bar (also ignoring visibility, so it holds
 * steady while the bar is hidden) merged with any cutout at the bottom edge.
 */
@Composable
fun viewerBottomInset(): Dp {
    val density = LocalDensity.current
    val bottomPx = max(
        WindowInsets.navigationBarsIgnoringVisibility.getBottom(density),
        WindowInsets.displayCutout.getBottom(density)
    )
    return with(density) { bottomPx.toDp() }
}