package com.lovesick44.fluidlens.ui.glass

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.IntOffset
import com.lovesick44.fluidlens.theme.FluidMotion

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
        // The tab identity is the key: switching between tabs never reuses the other tab's state.
        contentKey = { it },
        label = "pourContent"
    ) { state ->
        // SaveableStateProvider needs a non-null key; the states poured here are never null.
        stateHolder.SaveableStateProvider(state as Any) {
            content(state)
        }
    }
}
