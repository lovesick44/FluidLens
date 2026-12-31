package com.lovesick44.fluidlens

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.decode.VideoFrameDecoder

/**
 * Process-wide Coil image loader. Registers [VideoFrameDecoder.Factory] so video URIs can be loaded
 * as poster frames (video cards, Moments video tiles, and the 72px palette sampling requests).
 */
class FluidLensApp : Application(), ImageLoaderFactory {
    override fun newImageLoader(): ImageLoader =
        ImageLoader.Builder(this)
            .components { add(VideoFrameDecoder.Factory()) }
            .crossfade(false)
            .build()
}
