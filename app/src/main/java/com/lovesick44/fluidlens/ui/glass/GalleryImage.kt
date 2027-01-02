package com.lovesick44.fluidlens.ui.glass

import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.lovesick44.fluidlens.data.GalleryVideo
import com.lovesick44.fluidlens.data.MediaThumb
import com.lovesick44.fluidlens.theme.LocalFluidColors

/** Edge in pixels of the small system thumbnails used by grids, rows and strips. */
const val TILE_THUMB_PX: Int = 256

/** Longest edge in pixels an SVG is rasterised to for the full-size viewer. */
const val SVG_FULL_PX: Int = 2048

/**
 * A real photo loaded through Coil from a MediaStore content URI. By default it asks Android's
 * thumbnail service for a small bitmap ([TILE_THUMB_PX] px) through [MediaThumb], which is what
 * makes grids and rows scroll smoothly; the full-screen viewer passes [thumbPx] = null to decode
 * the photo itself at up to 3072 px for zooming. The placeholder colour is the photo's palette
 * average, so a tile is tinted by its own picture even before the bitmap arrives. A file that
 * cannot be decoded shows a small cross badge instead of an empty tile.
 *
 * GIFs animate in the full-size viewer (the coil-gif decoder is registered app-wide); tiles show
 * the first frame. [svg] marks a vector file: it is rendered by [MediaThumb]'s SVG path at both
 * tile and viewer size, because ImageDecoder cannot draw SVG.
 */
@Composable
fun GalleryImage(
    model: Any?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    placeholder: Color = Color(0xFFDCD4C8),
    /** Thumbnail edge in px, or null to load the full-size photo (the zoomable viewer). */
    thumbPx: Int? = TILE_THUMB_PX,
    /** Optional explicit memory-cache key for full-size loads. */
    memoryKey: String? = null,
    /** True for an .svg file: render it as a vector instead of passing the raw URI to Coil. */
    svg: Boolean = false
) {
    val context = LocalContext.current
    var failed by remember(model, thumbPx, memoryKey, svg) { mutableStateOf(false) }
    val request = remember(model, context, thumbPx, memoryKey, svg) {
        ImageRequest.Builder(context)
            .data(
                when {
                    model !is Uri -> model
                    svg -> MediaThumb(model, thumbPx ?: SVG_FULL_PX, video = false, svg = true)
                    thumbPx != null -> MediaThumb(model, thumbPx, video = false)
                    else -> model
                }
            )
            .apply {
                if (thumbPx == null && !(model is Uri && svg)) size(3072)
                if (memoryKey != null) memoryCacheKey(memoryKey)
            }
            .crossfade(false)
            .build()
    }
    Box(modifier.background(placeholder)) {
        AsyncImage(
            model = request,
            contentDescription = contentDescription,
            contentScale = contentScale,
            onError = { failed = true },
            modifier = Modifier.matchParentSize()
        )
        if (failed) BrokenBadge(Modifier.align(Alignment.Center))
    }
}

/**
 * Fast poster frame for a real device video: the same system thumbnail service as photo tiles
 * (no per-tile MediaMetadataRetriever decode), falling back to a video frame only when the
 * thumbnail service has nothing. [thumbPx] lets the full-screen player ask for a larger poster.
 */
@Composable
fun VideoPoster(
    video: GalleryVideo,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    placeholder: Color = Color(0xFFDCD4C8),
    thumbPx: Int = TILE_THUMB_PX
) {
    val context = LocalContext.current
    var failed by remember(video.id, thumbPx) { mutableStateOf(false) }
    val request = remember(video.id, video.uri, context, thumbPx) {
        ImageRequest.Builder(context)
            .data(MediaThumb(video.uri, thumbPx, video = true))
            .crossfade(false)
            .build()
    }
    Box(modifier.background(placeholder)) {
        AsyncImage(
            model = request,
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            onError = { failed = true },
            modifier = Modifier.matchParentSize()
        )
        if (failed) BrokenBadge(Modifier.align(Alignment.Center))
    }
}

/** Small drawn cross shown over a tile whose file could not be decoded. */
@Composable
private fun BrokenBadge(modifier: Modifier = Modifier) {
    val tint = LocalFluidColors.current.ink.copy(alpha = 0.42f)
    Canvas(modifier.size(20.dp)) {
        drawCloseGlyph(tint, 1.8.dp.toPx())
    }
}
