package com.lovesick44.fluidlens.feature.videos

import android.app.Activity
import android.app.PictureInPictureParams
import android.util.Rational
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Shared picture-in-picture state between the video player and [MainActivity].
 *
 * The player sets [open] while its overlay is on screen and keeps [aspectW] / [aspectH] in step
 * with the selected framing mode and current clip. Pressing Home, or the PiP button on the
 * player's rail, asks the system to shrink the running activity into a floating window with that
 * frame ratio. [inPip] flows back from the activity so the player can hide every control while
 * the clip floats above the Home screen.
 */
object VideoPip {
    /** True while the full-screen video player overlay is open. */
    var open by mutableStateOf(false)

    /** Selected player frame size, used for the floating window's shape. */
    var aspectW by mutableIntStateOf(16)
    var aspectH by mutableIntStateOf(9)

    /** True while the activity is in picture-in-picture mode. */
    var inPip by mutableStateOf(false)

    /**
     * The floating-window request for the clip on screen. Android only accepts windows between
     * roughly 1:2.39 and 2.39:1, so an extreme aspect ratio is clamped instead of letting the
     * request fail.
     */
    fun requestParams(): PictureInPictureParams {
        val w = aspectW.coerceAtLeast(1)
        val h = aspectH.coerceAtLeast(1)
        val ratio = w.toFloat() / h.toFloat()
        val rational = when {
            ratio < 0.42f -> Rational(42, 100)
            ratio > 2.39f -> Rational(239, 100)
            else -> Rational(w, h)
        }
        return PictureInPictureParams.Builder()
            .setAspectRatio(rational)
            .build()
    }

    /**
     * Shrink the running player into the floating window right now. Returns false when the
     * system refused (picture-in-picture turned off in the phone's settings, or the window is
     * not in a state that can float), so the caller can say so instead of vanishing silently.
     */
    fun enter(activity: Activity): Boolean =
        runCatching { activity.enterPictureInPictureMode(requestParams()) }.getOrDefault(false)

    /** Called when the player closes: nothing can enter PiP any more. */
    fun closed() {
        open = false
        inPip = false
    }
}
