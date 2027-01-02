@file:OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)

package com.lovesick44.fluidlens.ui.glass

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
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
 * screen underneath.
 *
 * Same shape as the MIT gallery-android's ImmersiveMode: one effect keyed on the flag, the
 * transient-swipe behaviour always set, show() when the chrome is up and hide() when it is not.
 * The viewer chrome is hidden whenever the bars are hidden, so the live `systemBars` insets
 * (used by viewerTopChrome below) always describe the bar state the chrome is drawn in.
 */
@Composable
fun SystemBarsWithChrome(visible: Boolean) {
    SystemBarsEffect(visible)
}

/**
 * Plan B for the photo viewer: the phone's status and navigation bars stay HIDDEN for as long as
 * this is in composition (the v0.6.9 behaviour), and are restored when the viewer closes. The
 * bars never compete with the pin / title / Esc row over a tall photo or screenshot; the row
 * itself still reserves the cutout strip permanently (see [viewerTopChrome]).
 */
@Composable
fun SystemBarsAlwaysHidden() {
    SystemBarsEffect(false)
}

@Composable
private fun SystemBarsEffect(visible: Boolean) {
    val view = LocalView.current
    DisposableEffect(view, visible) {
        val controller = view.context.findActivity()?.window?.let { WindowCompat.getInsetsController(it, view) }
        if (controller != null) {
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            if (visible) {
                controller.show(WindowInsetsCompat.Type.systemBars())
            } else {
                controller.hide(WindowInsetsCompat.Type.systemBars())
            }
        }
        onDispose {
            // Leaving the composition (or flipping the flag) puts the bars back for whatever
            // comes next; the next effect run hides them again if the chrome stays hidden.
            controller?.show(WindowInsetsCompat.Type.systemBars())
        }
    }
}

/**
 * Top inset for the full-screen viewer chrome: the phone's status bar merged with any display
 * cutout, reserved ALL THE TIME from `systemBarsIgnoringVisibility` (top + sides), applied once.
 * The row therefore never moves: it sits clear of the status bar when the phone bars are shown
 * and keeps the same reserved strip when they are hidden. The old live `systemBars` inset was 0
 * while the bars were hidden and grew as they animated in, so on a full-screen or tall photo the
 * pin / title / Esc row visibly dropped and re-flowed over the picture. Do NOT add a separate
 * display-cutout padding on top of it: on punch-hole phones the cutout and the status bar are
 * the same strip.
 */
@Composable
fun Modifier.viewerTopChrome(): Modifier =
    // Status bar / cutout height plus the horizontal cutout/side insets, applied once, whether or
    // not the phone bars are currently visible. SystemBarsWithChrome still shows / hides the
    // actual bars with the chrome; only the space reserved for them stays constant.
    windowInsetsPadding(
        WindowInsets.systemBarsIgnoringVisibility.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top)
    )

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

/**
 * Walks the context wrapper chain to find the Activity that owns the window.
 */
internal tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
