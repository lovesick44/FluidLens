package com.lovesick44.fluidlens.data

import android.content.Context
import coil.request.ImageRequest
import coil.request.imageLoader
import com.lovesick44.fluidlens.ui.glass.TILE_THUMB_PX
import kotlinx.coroutines.delay

/**
 * Warms the first screenful of video posters while the Videos tab is NOT on screen.
 *
 * Opening the Videos tab used to be the moment the phone started extracting poster frames for
 * every visible clip. Frame extraction runs a real video decoder and is the heaviest thumbnail
 * work in the app, so that burst competed with the bottom dock's slide animation and made
 * switching to Videos feel laggy while the other tabs were smooth.
 *
 * This prefetcher runs in the background after the gallery has settled, generates the posters
 * one after another through the same single lane the screen uses ([ThumbFetcher.VIDEO_POSTER_LANE]),
 * pauses briefly between clips so it never hogs the CPU, and stores each result in the same
 * Coil memory-cache entry the tile later asks for. By the time the user taps Videos the posters
 * are already there, so opening the tab does no thumbnail work at all.
 */
object VideoPosterPrefetcher {

    /** How many posters (the first grid screenful and a little more) are warmed ahead of time. */
    const val DEFAULT_COUNT: Int = 24

    /** Breathing room between two clips so background warming never saturates the device. */
    private const val GAP_MS: Long = 110L

    /**
     * Generates posters for the first [count] clips of [videos], sequentially. Safe to cancel at
     * any point (for example when the user opens the Videos tab): posters already finished stay
     * cached and the rest are picked up on demand by the grid.
     */
    suspend fun warm(context: Context, videos: List<GalleryVideo>, count: Int = DEFAULT_COUNT) {
        val loader = context.imageLoader
        for (video in videos.take(count)) {
            val request = ImageRequest.Builder(context)
                .data(MediaThumb(video.uri, TILE_THUMB_PX, video = true))
                .crossfade(false)
                .build()
            runCatching { loader.execute(request) }
            delay(GAP_MS)
        }
    }
}
