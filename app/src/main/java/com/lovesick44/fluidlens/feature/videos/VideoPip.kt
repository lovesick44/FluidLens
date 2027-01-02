package com.lovesick44.fluidlens.feature.videos

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Shared picture-in-picture state between the video player and [MainActivity].
 *
 * The player sets [open] while its overlay is on screen and keeps [aspectW] / [aspectH] in step
 * with the clip that is playing; pressing Home then asks the system to shrink the running
 * activity into a floating window with that aspect ratio. [inPip] flows back from the activity
 * so the player can hide every control while the clip floats above the Home screen.
 */
object VideoPip {
    /** True while the full-screen video player overlay is open. */
    var open by mutableStateOf(false)

    /** Display size of the clip on screen, used for the floating window's shape. */
    var aspectW by mutableIntStateOf(16)
    var aspectH by mutableIntStateOf(9)

    /** True while the activity is in picture-in-picture mode. */
    var inPip by mutableStateOf(false)

    /** Called when the player closes: nothing can enter PiP any more. */
    fun closed() {
        open = false
        inPip = false
    }
}
