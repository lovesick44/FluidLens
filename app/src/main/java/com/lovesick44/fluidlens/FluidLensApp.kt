package com.lovesick44.fluidlens

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.decode.VideoFrameDecoder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi

/**
 * Process-wide Coil image loader. Registers [VideoFrameDecoder.Factory] so video URIs can be loaded
 * as poster frames (video cards, Moments video tiles, and the 72px palette sampling requests).
 */
class FluidLensApp : Application(), ImageLoaderFactory {
    @OptIn(ExperimentalCoroutinesApi::class)
    override fun newImageLoader(): ImageLoader =
        ImageLoader.Builder(this)
            .components { add(VideoFrameDecoder.Factory()) }
            // Video posters decode through MediaMetadataRetriever: one full-frame software decode
            // per clip. Without a cap, a freshly opened Videos tab fires one request per visible
            // tile at once (the default IO pool runs up to 64 in parallel), saturating every core
            // so the tab switch itself crawls. Four lanes keep switches responsive while posters
            // still fill in quickly — and it matches the palette sampler's own 4-at-a-time pace.
            .dispatcher(Dispatchers.IO.limitedParallelism(4))
            .crossfade(false)
            .build()
}
