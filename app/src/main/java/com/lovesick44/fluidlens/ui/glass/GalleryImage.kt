package com.lovesick44.fluidlens.ui.glass

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.request.videoFramePercent
import com.lovesick44.fluidlens.data.GalleryVideo

/**
 * A real photo or video frame loaded through Coil from a MediaStore content URI. The placeholder
 * colour is the photo's palette average, so a tile is tinted by its own picture even before the
 * bitmap arrives.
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
            modifier = Modifier.matchParentSize()
        )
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
            modifier = Modifier.matchParentSize()
        )
    }
}
