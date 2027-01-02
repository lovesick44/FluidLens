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
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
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
        val bitmap = if (req.video) videoPoster() else systemThumb() ?: fallback()
        bitmap?.let {
            DrawableResult(
                drawable = BitmapDrawable(context.resources, it),
                isSampled = true,
                dataSource = DataSource.DISK
            )
        }
    }

    /**
     * Video posters are produced one at a time, on a single dedicated lane shared with
     * [VideoPosterPrefetcher]. Extracting a frame from a clip is far heavier than a photo
     * thumbnail - it wakes a video decoder and encodes a bitmap - so a screenful of them running
     * together right as the Videos tab opens starved the interface and made the dock animation
     * stutter. Photo thumbnails are cheap and stay on the normal pool.
     */
    private suspend fun videoPoster(): Bitmap? =
        withContext(VIDEO_POSTER_LANE) { systemThumb() ?: fallback() }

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

    companion object {
        /** The single lane every video poster is generated on, app-wide. */
        @OptIn(ExperimentalCoroutinesApi::class)
        val VIDEO_POSTER_LANE: CoroutineDispatcher = Dispatchers.IO.limitedParallelism(1)
    }
}

/** Gives every [MediaThumb] request a stable memory-cache key so revisiting a tab is instant. */
class ThumbKeyer : Keyer<MediaThumb> {
    override fun key(data: MediaThumb, options: Options): String = data.cacheKey
}
