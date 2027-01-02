package com.lovesick44.fluidlens.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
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
import com.caverock.androidsvg.SVG
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

/**
 * A MediaStore thumbnail request: the content [uri], the wanted edge in pixels and whether the
 * file is a video. Grid tiles, list rows, recent strips and album covers all load through this,
 * so instead of fully decoding every photo (or running MediaMetadataRetriever for every clip)
 * they ask Android's thumbnail service for a small pre-scaled bitmap.
 *
 * [svg] marks a vector file: the system thumbnail service and ImageDecoder cannot draw SVG, so
 * the request is rendered directly with AndroidSVG at [px] on the longest edge. Grid tiles leave
 * the flag off and still reach the SVG renderer as a fallback, so every tile type works unchanged.
 */
data class MediaThumb(val uri: Uri, val px: Int, val video: Boolean, val svg: Boolean = false) {
    /** Stable memory-cache key: one entry per file and thumbnail size. */
    val cacheKey: String get() = "thumb:" + uri + ":" + px + (if (svg) ":svg" else "")
}

/**
 * Coil fetcher for [MediaThumb]. On Android 10+ (Fluid Lens is 14+) the system thumbnail service
 * (ContentResolver.loadThumbnail) returns a cached, already downscaled bitmap in one quick call.
 * Only when that fails does it fall back to decoding a video frame or scaling the photo itself.
 * Vector files (.svg) are parsed and drawn with AndroidSVG, which is the only way to show them.
 */
class ThumbFetcher(private val context: Context, private val req: MediaThumb) : Fetcher {

    override suspend fun fetch(): FetchResult? = withContext(Dispatchers.IO) {
        val bitmap = when {
            req.video -> videoPoster()
            req.svg -> svgBitmap()
            else -> imageThumb()
        }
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

    /**
     * A photo thumbnail: the system service first, then a scaled ImageDecoder pass. A file the
     * photo decoder rejects may still be an SVG that MediaStore listed without a useful MIME
     * type, so the vector renderer is the last resort.
     */
    private fun imageThumb(): Bitmap? =
        systemThumb() ?: fallback() ?: svgBitmap()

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

    /**
     * Renders an SVG into an ARGB bitmap whose longest edge is [MediaThumb.px]. The document's
     * own width / height / viewBox give the aspect ratio; a document without a viewBox gets one
     * from its width and height so AndroidSVG scales the drawing to the requested pixel size
     * instead of leaving it at its authored coordinates. Returns null for a file that is not a
     * readable SVG, so the tile shows the broken badge like any other undecodable photo.
     */
    private fun svgBitmap(): Bitmap? = runCatching {
        context.contentResolver.openInputStream(req.uri)?.use { input ->
            val svg = SVG.getFromInputStream(input)
            val docW = svg.documentWidth
            val docH = svg.documentHeight
            val vb = svg.documentViewBox
            val boxW = if (vb != null && vb.width() > 0f && vb.height() > 0f) vb.width() else docW
            val boxH = if (vb != null && vb.width() > 0f && vb.height() > 0f) vb.height() else docH
            if (vb == null && docW > 0f && docH > 0f) {
                svg.setDocumentViewBox(0f, 0f, docW, docH)
            }
            // A document with no usable size at all (only percentages and no viewBox) is drawn
            // into a square so it is still visible instead of throwing.
            val aspectW = if (boxW > 0f) boxW else 1f
            val aspectH = if (boxH > 0f) boxH else 1f
            val px = req.px.coerceAtLeast(1)
            val scale = px.toFloat() / maxOf(aspectW, aspectH)
            val outW = (aspectW * scale).roundToInt().coerceAtLeast(1)
            val outH = (aspectH * scale).roundToInt().coerceAtLeast(1)
            svg.setDocumentWidth(outW.toFloat())
            svg.setDocumentHeight(outH.toFloat())
            val bitmap = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
            svg.renderToCanvas(Canvas(bitmap))
            bitmap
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
