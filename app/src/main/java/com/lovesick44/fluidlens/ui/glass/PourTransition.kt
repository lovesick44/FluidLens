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
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.IntOffset
import com.lovesick44.fluidlens.theme.FluidMotion

/** Where visited-but-hidden tabs are parked (px): far outside any screen, but a safe int. */
private const val OFF_SCREEN_X = 1 shl 20

/**
 * Keep-alive tab host. The first time a tab is shown it composes from scratch; after that its
 * composition STAYS ALIVE, parked off screen, so switching back to a visited tab is instant
 * instead of re-building (and re-measuring, and re-loading) a whole glass-heavy screen on every
 * dock tap.
 *
 * The switch itself is a clean top-down REVEAL (the "pour"): the incoming tab is drawn at its
 * exact, final position and is revealed from the top edge downwards by a clip that grows with
 * [progress], over the tab being left, which stays put and fully opaque underneath. Nothing
 * moves, scales or fades:
 *  - a sliding incoming tab used to uncover a strip of the old tab along its edge (and a spring
 *    overshoot made that strip flip from the top edge to the bottom edge - the "previous tab
 *    blinking behind" glitch);
 *  - an alpha cross-fade needed an offscreen layer per tab and resampled two glass-heavy tabs
 *    with alpha every frame (slow).
 * With a clip, the old tab is simply covered top to bottom by the new one, and because the clip
 * can never exceed the tab's bounds, spring overshoot is harmless (it just means "fully shown").
 *
 * The pour progress and the hidden-tab parking are read only inside [Modifier.drawWithContent]
 * / [Modifier.offset] lambdas, so a running pour animates in the draw / placement phase with
 * zero recomposition per frame, like the rest of the app's motion.
 */
@Composable
fun <S> PourAnimatedContent(
    targetState: S,
    modifier: Modifier = Modifier,
    spring: SpringSpec<Float> = FluidMotion.pour(),
    content: @Composable (S) -> Unit
) {
    // Each tab gets its own savable state bucket, so its scroll position, filter, sort and layout
    // survive the switch away and come straight back when the tab is selected again.
    val stateHolder = rememberSaveableStateHolder()
    // The tab on screen right now, the one still fully visible behind it until the reveal
    // finishes (null once settled), and every tab that has ever been shown.
    var current by remember { mutableStateOf(targetState) }
    var leaving by remember { mutableStateOf<S?>(null) }
    val visited = remember { mutableStateListOf(targetState) }
    // 0 = the reveal has just started (old tab fully visible), 1 = the new tab fully covers it.
    val progress = remember { Animatable(1f) }

    LaunchedEffect(targetState) {
        if (targetState != current) {
            // A rapid re-tap while a reveal is still running snaps the running one shut first, so
            // the tab that was half-way in becomes the fully shown "leaving" tab for the new pour.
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
        // The current tab is placed last so it draws (and receives taps) above the one being
        // covered; parked tabs are neither drawn nor hit-tested.
        visited.sortedBy { it == current }.forEach { state ->
            key(state) {
                val visible = state == current || state == leaving
                Box(
                    Modifier
                        .fillMaxSize()
                        // Tabs that are not on screen are parked far off screen: still composed
                        // and measured (so coming back is instant), but never drawn and never
                        // hit-tested.
                        .offset { IntOffset(if (visible) 0 else OFF_SCREEN_X, 0) }
                        .then(if (visible) Modifier else Modifier.graphicsLayer { alpha = 0f })
                        .then(
                            if (state == current) {
                                Modifier.drawWithContent {
                                    // Reveal the incoming tab from the top edge down. While the
                                    // pour runs, only the part above the growing clip line is
                                    // drawn; the opaque old tab underneath shows below it until
                                    // it is covered. Never any movement, so no strip of the old
                                    // tab can peek along an edge.
                                    val p = progress.value
                                    if (p >= 1f) {
                                        drawContent()
                                    } else if (p > 0f) {
                                        clipRect(right = size.width, bottom = size.height * p) {
                                            this@drawWithContent.drawContent()
                                        }
                                    }
                                }
                            } else Modifier
                        )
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
