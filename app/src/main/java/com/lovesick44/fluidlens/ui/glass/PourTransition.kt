package com.lovesick44.fluidlens.ui.glass

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.lovesick44.fluidlens.theme.FluidMotion

/**
 * Pour / drain transition primitives. Entering content is "poured": it starts smaller, slightly
 * below and softer, then springs into place. Leaving content drains: it sinks, softens and
 * shrinks. Everything uses the pour spring (0.72 / 260) — no tween interpolators.
 */

/** Spring-animated 0..1 presence driven by [visible]. */
@Composable
fun rememberPourProgress(visible: Boolean, spec: SpringSpec<Float> = FluidMotion.pour()): Float {
    val progress by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = spec,
        label = "pourProgress"
    )
    return progress
}

/**
 * Modifier that applies a pour transform for a 0..1 [progress] value:
 * alpha, vertical offset ([offsetY] * (1 - progress)), scale from [fromScale], and squircle clip
 * whose corner radius swells with progress.
 */
fun Modifier.pourLayer(
    progress: Float,
    radius: Dp,
    fromScale: Float = 0.92f,
    offsetY: Dp = 28.dp,
    fade: Boolean = true
): Modifier {
    val scale = fromScale + (1f - fromScale) * progress
    return graphicsLayer {
        val s = scale
        scaleX = s
        scaleY = s
        translationY = offsetY.toPx() * (1f - progress)
        alpha = if (fade) progress.coerceIn(0f, 1f) else 1f
        shape = SquircleShape(radius * (0.6f + 0.4f * progress), 4.5f)
        clip = false
    }
}

/**
 * Wraps content in a pour-in / drain-out presence animation. When [visible] is false the content
 * stays composed (so it can drain) with alpha 0 and is not clickable.
 */
@Composable
fun PourTransition(
    visible: Boolean,
    modifier: Modifier = Modifier,
    radius: Dp = 28.dp,
    fromScale: Float = 0.92f,
    offsetY: Dp = 28.dp,
    content: @Composable () -> Unit
) {
    val progress = rememberPourProgress(visible)
    Box(
        modifier = modifier
            .graphicsLayer { alpha = progress.coerceIn(0f, 1f) }
            .then(if (progress > 0.01f) Modifier else Modifier.graphicsLayer { alpha = 0f })
    ) {
        Box(Modifier.pourLayer(progress, radius, fromScale, offsetY)) {
            content()
        }
    }
}

/**
 * AnimatedContent variant for full-screen tab content. The incoming screen "pours" in: it fades
 * in and drifts up a small distance ([slideDistance], ~2% of the height) on the standard spring,
 * while the outgoing screen fades and drifts the other way. Deliberately light — no scale, no
 * full-height slide and no SizeTransform: scaling or sliding two glass-heavy full-screen tabs
 * resamples the whole screen every frame, which is what made tab switching feel slow.
 */
@Composable
fun <S> PourAnimatedContent(
    targetState: S,
    modifier: Modifier = Modifier,
    spring: SpringSpec<Float> = FluidMotion.standard(),
    slideDistance: (Int) -> Int = { it / 40 },
    content: @Composable (S) -> Unit
) {
    // Each tab gets its own savable state bucket, so its scroll position, filter, sort and layout
    // survive the switch away and come straight back when the tab is selected again.
    val stateHolder = rememberSaveableStateHolder()
    AnimatedContent(
        targetState = targetState,
        modifier = modifier,
        transitionSpec = {
            (
                fadeIn(spring) +
                    slideInVertically(
                        animationSpec = FluidMotion.standard<IntOffset>(),
                        initialOffsetY = { h -> slideDistance(h) }
                    )
                ) togetherWith (
                fadeOut(spring) +
                    slideOutVertically(
                        animationSpec = FluidMotion.standard<IntOffset>(),
                        targetOffsetY = { h -> -slideDistance(h) / 2 }
                    )
                )
        },
        label = "pourContent"
    ) { state ->
        // SaveableStateProvider needs a non-null key; the states poured here are never null.
        stateHolder.SaveableStateProvider(state as Any) {
            content(state)
        }
    }
}

/**
 * Shared-element style transform used when a thumbnail pours into the detail view (and reverses on
 * dismiss). [progress] 0 = at the thumbnail's position/size fraction, 1 = fully expanded.
 * Applies scale + corner radius + translation so the glass seems to overflow upward out of the card.
 */
fun Modifier.pourSharedElement(
    progress: Float,
    radius: Dp,
    originDelta: androidx.compose.ui.geometry.Offset,
    scaleFrom: Float
): Modifier = graphicsLayer {
    val p = progress.coerceIn(0f, 1f)
    val s = scaleFrom + (1f - scaleFrom) * p
    scaleX = s
    scaleY = s
    translationX = originDelta.x * (1f - p)
    translationY = originDelta.y * (1f - p)
    shape = SquircleShape(radius, 4.5f)
    clip = false
}
