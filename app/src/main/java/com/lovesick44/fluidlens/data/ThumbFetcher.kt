package com.lovesick44.fluidlens.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.graphics.drawable.BitmapDrawable
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.util.Size
import coil.ImageLoader
import coil.decode.DataSource
import coil.fetch.DrawableResult
import coil.fetch.FetchResult
import coil.fetch.Fetcher
import coil.key.Keyer
import coil.request.Options
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext

/**
 * A MediaStore thumbnail request: the content [uri], the wanted edge in pixels and whether the
 * file is a video. Grid tiles, list rows, recent strips and album covers all load through this,
 * so instead of fully decoding every photo (or running MediaMetadataRetriever for every clip)
 * they ask Android's thumbnail service for a small pre-scaled bitmap.
 */
data class MediaThumb(val uri: Uri, val px: Int, val video: Boolean) {
    /** Stable memory-cache key: one entry per file and thumbnail size. */
    val cacheKey: String get() = "thumb:" + uri + ":" + px
}

/**
 * Coil fetcher for [MediaThumb]. On Android 10+ (Fluid Lens is 14+) the system thumbnail service
 * (ContentResolver.loadThumbnail) returns a cached, already downscaled bitmap in one quick call.
 * Only when that fails does it fall back to decoding a video frame or scaling the photo itself.
 */
class ThumbFetcher(private val context: Context, private val req: MediaThumb) : Fetcher {

    override suspend fun fetch(): FetchResult? = withContext(Dispatchers.IO) {
        // Video posters are much heavier to produce than photo thumbnails. When the Videos tab
        // opens, a whole screenful of them is requested at once; letting them all run in parallel
        // hogged the CPU long enough to stall the bottom dock's slide animation. Only two video
        // posters are generated at a time, so the rest of the device stays responsive while they
        // fill in one after another. Photos are not limited.
        val bitmap = if (req.video) videoGate.withPermit { systemThumb() ?: fallback() } else systemThumb() ?: fallback()
        bitmap?.let {
            DrawableResult(
                drawable = BitmapDrawable(context.resources, it),
                isSampled = true,
                dataSource = DataSource.DISK
            )
        }
    }

    private fun systemThumb(): Bitmap? = runCatching {
        context.contentResolver.loadThumbnail(req.uri, Size(req.px, req.px), null)
    }.getOrNull()

    /** Rare fallback for files the thumbnail service has no entry for. */
    private fun fallback(): Bitmap? = runCatching {
        if (req.video) {
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(context, req.uri)
                retriever.getScaledFrameAtTime(
                    0L,
                    MediaMetadataRetriever.OPTION_CLOSEST_SYNC,
                    req.px * 2,
                    req.px * 2
                )
            } finally {
                runCatching { retriever.release() }
            }
        } else {
            val source = ImageDecoder.createSource(context.contentResolver, req.uri)
            ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                val w = info.size.width
                val h = info.size.height
                if (w > 0 && h > 0) {
                    val edge = minOf(w, h)
                    if (edge > req.px) {
                        val scale = req.px.toFloat() / edge.toFloat()
                        decoder.setTargetSize(
                            (w * scale).toInt().coerceAtLeast(1),
                            (h * scale).toInt().coerceAtLeast(1)
                        )
                    }
                }
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            }
        }
    }.getOrNull()

    class Factory : Fetcher.Factory<MediaThumb> {
        override fun create(data: MediaThumb, options: Options, imageLoader: ImageLoader): Fetcher =
            ThumbFetcher(options.context, data)
    }

    private companion object {
        /** At most two video posters are generated at the same time. */
        val videoGate = Semaphore(2)
    }
}

/** Gives every [MediaThumb] request a stable memory-cache key so revisiting a tab is instant. */
class ThumbKeyer : Keyer<MediaThumb> {
    override fun key(data: MediaThumb, options: Options): String = data.cacheKey
}
