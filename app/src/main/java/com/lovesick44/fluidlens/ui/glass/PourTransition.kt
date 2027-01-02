package com.lovesick44.fluidlens.ui.glass

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.SpringSpec
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.IntOffset
import com.lovesick44.fluidlens.theme.FluidMotion

/** Where visited-but-hidden tabs are parked (px): far outside any screen, but a safe int. */
private const val OFF_SCREEN_X = 1 shl 20

/**
 * Keep-alive tab host with the same "pour" feel as the old AnimatedContent version. The first
 * time a tab is shown it composes from scratch; after that its composition STAYS ALIVE, parked
 * off screen, so switching back to a visited tab is instant instead of re-building (and
 * re-measuring, and re-loading) a whole glass-heavy screen on every dock tap. The incoming
 * tab still pours in: it drifts up a small distance ([slideDistance], ~2% of the height) on the
 * standard spring, fully opaque, over the tab being left, which stays put and opaque behind it.
 * Deliberately light — no alpha cross-fade, no scale, no full-height slide: a fading tab needs a
 * full-screen offscreen buffer and both glass-heavy tabs were being resampled with alpha every
 * frame, which is what made tab switching feel slow. With opaque layers the surface underneath
 * simply waits until the incoming tab has covered it.
 *
 * The pour progress and the hidden-tab parking are read only inside [Modifier.graphicsLayer] /
 * [Modifier.offset] lambdas, so a running pour animates in the draw / placement phase with zero
 * recomposition per frame, like the rest of the app's motion.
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
    // The tab on screen right now, the one fading out behind it (null once the pour settles),
    // and every tab that has ever been shown — their compositions are all kept alive.
    var current by remember { mutableStateOf(targetState) }
    var leaving by remember { mutableStateOf<S?>(null) }
    val visited = remember { mutableStateListOf(targetState) }
    // 0 = the incoming tab has just been tapped, 1 = the pour has settled.
    val progress = remember { Animatable(1f) }

    LaunchedEffect(targetState) {
        if (targetState != current) {
            // A rapid re-tap while a pour is still running snaps the running one shut first, so
            // the tab that was half-way in pours back out from fully visible, exactly like the
            // old AnimatedContent retarget.
            if (leaving != null) progress.snapTo(1f)
            leaving = current
            current = targetState
            if (targetState !in visited) visited += targetState
            progress.snapTo(0f)
            progress.animateTo(1f, spring)
            leaving = null
        }
    }

    Box(modifier) {
        // The current tab is placed last so it draws (and receives taps) above the one fading
        // out; hidden tabs are neither drawn nor hit-tested.
        visited.sortedBy { it == current }.forEach { state ->
            key(state) {
                Box(
                    Modifier
                        .fillMaxSize()
                        // Tabs that are not on screen are parked far off screen: still composed
                        // and measured (so coming back is instant), but never drawn and never
                        // hit-tested.
                        .offset { IntOffset(if (state == current || state == leaving) 0 else OFF_SCREEN_X, 0) }
                        .graphicsLayer {
                            // Only two layers: the opaque incoming tab sliding up (a pure
                            // translation, no offscreen alpha buffer) and the opaque tab it
                            // covers. Hidden tabs get alpha 0 (they are parked off screen
                            // anyway). No animated alpha on the two visible tabs: an alpha
                            // layer over AGSL / blur glass was the tab-switch cost.
                            when (state) {
                                current -> {
                                    alpha = 1f
                                    translationY = (1f - progress.value) * slideDistance(size.height.toInt())
                                }
                                leaving -> {
                                    alpha = 1f
                                    translationY = 0f
                                }
                                else -> alpha = 0f
                            }
                        }
                ) {
                    // SaveableStateProvider needs a non-null key; the states poured here are
                    // never null.
                    stateHolder.SaveableStateProvider(state as Any) {
                        content(state)
                    }
                }
            }
        }
    }
}
