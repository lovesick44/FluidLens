package com.lovesick44.fluidlens

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.decode.ImageDecoderDecoder
import coil.decode.SvgDecoder
import coil.decode.VideoFrameDecoder
import com.lovesick44.fluidlens.data.ThumbFetcher
import com.lovesick44.fluidlens.data.ThumbKeyer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi

/**
 * Process-wide Coil image loader. Registers [ThumbFetcher.Factory] so grid tiles, list rows and
 * video posters load small system thumbnails (MediaThumb) instead of decoding whole files, and
 * [VideoFrameDecoder.Factory] so any request that still passes a raw video URI can load a poster
 * frame (the 72px palette sampling requests).
 *
 * [ImageDecoderDecoder.Factory] is the coil-gif decoder: full-size GIFs animate in the viewer
 * (tile thumbnails stay a single still frame, which is all a grid needs). [SvgDecoder.Factory]
 * lets Coil read an .svg for palette sampling; the picture itself is rendered by ThumbFetcher.
 */
class FluidLensApp : Application(), ImageLoaderFactory {
    @OptIn(ExperimentalCoroutinesApi::class)
    override fun newImageLoader(): ImageLoader =
        ImageLoader.Builder(this)
            .components {
                add(ThumbFetcher.Factory())
                add(ThumbKeyer())
                add(VideoFrameDecoder.Factory())
                add(ImageDecoderDecoder.Factory())
                add(SvgDecoder.Factory())
            }
            // Fetches and decodes share one pool. Thumbnails are quick system queries now, while
            // full-size viewer photos still decode in software, so eight lanes let a screenful of
            // tiles fill in quickly without flooding every core (the old cap of four starved the
            // grid while scrolling). The palette sampler keeps its own smaller 4-at-a-time pace.
            .dispatcher(Dispatchers.IO.limitedParallelism(8))
            .crossfade(false)
            .build()
}
