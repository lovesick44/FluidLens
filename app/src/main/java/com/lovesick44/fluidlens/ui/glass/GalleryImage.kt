package com.lovesick44.fluidlens.ui.glass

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
import coil.request.videoFramePercent
import com.lovesick44.fluidlens.data.GalleryVideo
import com.lovesick44.fluidlens.theme.LocalFluidColors

/**
 * A real photo or video frame loaded through Coil from a MediaStore content URI. The placeholder
 * colour is the photo's palette average, so a tile is tinted by its own picture even before the
 * bitmap arrives. A file that cannot be decoded shows a small cross badge instead of an empty tile.
 */
@Composable
fun GalleryImage(
    model: Any?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    placeholder: Color = Color(0xFFDCD4C8)
) {
    val context = LocalContext.current
    var failed by remember(model) { mutableStateOf(false) }
    val request = remember(model, context) {
        ImageRequest.Builder(context)
            .data(model)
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

/** Poster frame for a real device video (Coil + VideoFrameDecoder, frame at 25% of the clip). */
@Composable
fun VideoPoster(
    video: GalleryVideo,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    placeholder: Color = Color(0xFFDCD4C8)
) {
    val context = LocalContext.current
    var failed by remember(video.id) { mutableStateOf(false) }
    val request = remember(video.id, context) {
        ImageRequest.Builder(context)
            .data(video.uri)
            .videoFramePercent(0.25)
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
