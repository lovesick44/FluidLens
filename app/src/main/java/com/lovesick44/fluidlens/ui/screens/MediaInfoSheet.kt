package com.lovesick44.fluidlens.ui.screens

import android.content.Context
import android.media.ExifInterface
import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lovesick44.fluidlens.data.GalleryPhoto
import com.lovesick44.fluidlens.data.GalleryVideo
import com.lovesick44.fluidlens.data.PhotoTone
import com.lovesick44.fluidlens.data.formatDuration
import com.lovesick44.fluidlens.theme.GlassSpec
import com.lovesick44.fluidlens.theme.LocalFluidColors
import com.lovesick44.fluidlens.ui.glass.BackdropDraw
import com.lovesick44.fluidlens.ui.glass.LiquidSurface
import com.lovesick44.fluidlens.ui.glass.drawEraseExifGlyph
import com.lovesick44.fluidlens.ui.glass.squircle
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt

/** One small metric tile inside the info sheet: uppercase label, bold value, optional caption. */
@Immutable
data class InfoTile(val label: String, val value: String, val sub: String = "")

/**
 * Everything the redesigned media info sheet shows about one photo or video, already formatted.
 * Built from the real file, MediaStore row and EXIF / MediaMetadataRetriever tags; optional parts
 * (EXIF camera, video frame rate, file size) are simply left empty when the file has none.
 */
@Immutable
data class MediaInfo(
    val title: String,
    val format: String,
    val subtitle: String,
    val width: Int,
    val height: Int,
    val resSub: String,
    val created: String,
    val createdSub: String = "",
    val formatSub: String = "",
    val size: String = "-",
    val sizeSub: String = "",
    /** Second tile row: camera / exposure for photos, duration / frame rate / codec for videos. */
    val tiles: List<InfoTile> = emptyList(),
    /** Quiet note shown instead of the second tile row when the file has no EXIF at all. */
    val note: String = "",
    val details: List<Pair<String, String>> = emptyList(),
    val swatches: List<Color> = emptyList()
)

/**
 * Redesigned media info sheet (photo viewer + video player): a floating glass card centred at the
 * bottom of the screen, inset 10dp from the edges and 75% of the screen tall. Content order is
 * the approved info mock: file name + format pill, album and date, a big resolution tile, the
 * created / format / size row, the camera / exposure (or duration / frame rate / codec) row or a
 * quiet "no EXIF" note, the details list (file name, folder, modified, path) and the palette
 * strip pinned to the bottom. Slides in with [progress] (0 hidden, 1 shown) and follows [dragY]
 * while the swipe is still under the finger. While open the sheet takes every touch over its own
 * area, so taps and drags never leak through to the chrome underneath: a downward drag calls
 * [onDragY] with each increment so the caller can let the card follow the finger, and releasing
 * calls [onDragEnd] (true when the pull passed the close threshold).
 *
 * The header row mirrors the viewer top bars: an erase-EXIF button on the left (shown only when
 * [onEraseExif] is set and kept dark once [exifErased] is true), the file name centred between
 * the two buttons and the round Esc button on the right (when [onClose] is set).
 */
@Composable
fun MediaInfoSheet(
    info: MediaInfo,
    progress: Float,
    spec: GlassSpec,
    backdrop: BackdropDraw?,
    contentAverage: Color,
    modifier: Modifier = Modifier,
    /** Current pull distance in px, read inside graphicsLayer: dragging never recomposes. */
    dragY: () -> Float = { 0f },
    onDragY: ((Float) -> Unit)? = null,
    onDragEnd: ((Boolean) -> Unit)? = null,
    onClose: (() -> Unit)? = null,
    onEraseExif: (() -> Unit)? = null,
    exifErased: Boolean = false
) {
    val colors = LocalFluidColors.current
    val density = LocalDensity.current
    var sheetH by remember { mutableIntStateOf(0) }
    val dragHandler by rememberUpdatedState(onDragY)
    val endHandler by rememberUpdatedState(onDragEnd)
    val interactive = progress > 0.05f && onDragY != null && onDragEnd != null
    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 10.dp, vertical = 10.dp)
            .onSizeChanged { sheetH = it.height }
            .graphicsLayer {
                val h = if (sheetH > 0) sheetH.toFloat() else with(density) { 520.dp.toPx() }
                val gap = with(density) { 24.dp.toPx() }
                translationY = (h + gap) * (1f - progress) + min(dragY() * 0.7f, 0f)
            }
            .pointerInput(interactive) {
                if (!interactive) return@pointerInput
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    var total = 0f
                    var event: PointerEvent
                    do {
                        event = awaitPointerEvent()
                        val pressedChanges = event.changes.filter { it.pressed }
                        if (pressedChanges.size == 1) {
                            val dy = pressedChanges.first().positionChange().y
                            total += dy
                            // Only downward pulls move the card; upward nudges are ignored.
                            if (dy > 0f) dragHandler?.invoke(dy)
                        }
                        // Swallow everything so the chrome behind the glass never reacts.
                        event.changes.forEach { it.consume() }
                    } while (event.changes.any { it.pressed })
                    endHandler?.invoke(total > 110f)
                }
            }
    ) {
        LiquidSurface(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.75f),
            radius = 32.dp,
            spec = spec,
            backdrop = backdrop,
            contentAverage = contentAverage,
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Column(Modifier.fillMaxSize()) {
                // Header row: erase-EXIF on the left, the file name centred between the two
                // round buttons, Esc on the right (same layout as the viewer top bars).
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (onEraseExif != null) {
                        RoundGlyphButton(
                            spec = spec,
                            backdrop = backdrop,
                            contentAverage = contentAverage,
                            size = 36.dp,
                            active = exifErased,
                            label = if (exifErased) "EXIF data erased" else "Erase EXIF data",
                            glyph = { tint, sw -> drawEraseExifGlyph(tint, sw) },
                            onClick = onEraseExif
                        )
                    } else {
                        // Keeps the file name dead centre when there is nothing to erase (video).
                        Spacer(Modifier.size(36.dp))
                    }
                    Text(
                        text = info.title,
                        color = colors.ink,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 8.dp)
                    )
                    if (onClose != null) {
                        EscButton(
                            spec = spec,
                            backdrop = backdrop,
                            contentAverage = contentAverage,
                            size = 36.dp,
                            onClick = onClose
                        )
                    } else {
                        Spacer(Modifier.size(36.dp))
                    }
                }
                Spacer(Modifier.height(9.dp))
                // Album, date and the format pill in one centred quiet line under the name.
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (info.format.isNotEmpty()) {
                        Box(
                            Modifier
                                .squircle(12.dp, 2f)
                                .background(colors.ink.copy(alpha = 0.09f))
                                .padding(horizontal = 9.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = info.format,
                                color = colors.ink,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.6.sp,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                        Spacer(Modifier.width(7.dp))
                    }
                    Text(
                        text = info.subtitle,
                        color = colors.inkSoft,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                }
                Spacer(Modifier.height(12.dp))
                // Big resolution tile: width x height, megapixels and aspect underneath.
                Column(
                    Modifier
                        .fillMaxWidth()
                        .squircle(16.dp)
                        .background(colors.ink.copy(alpha = 0.065f))
                        .padding(start = 13.dp, end = 13.dp, top = 10.dp, bottom = 11.dp)
                ) {
                    TileLabel("Resolution")
                    Spacer(Modifier.height(4.dp))
                    if (info.width > 0 && info.height > 0) {
                        Row {
                            Text(
                                text = info.width.toString(),
                                color = colors.ink,
                                fontSize = 25.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = (-0.6).sp,
                                maxLines = 1,
                                modifier = Modifier.alignByBaseline()
                            )
                            Text(
                                text = " \u00D7 ",
                                color = colors.ink.copy(alpha = 0.5f),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                modifier = Modifier.alignByBaseline()
                            )
                            Text(
                                text = info.height.toString(),
                                color = colors.ink,
                                fontSize = 25.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = (-0.6).sp,
                                maxLines = 1,
                                modifier = Modifier.alignByBaseline()
                            )
                        }
                    } else {
                        Text(
                            text = "Unknown",
                            color = colors.ink,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1
                        )
                    }
                    if (info.resSub.isNotEmpty()) {
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = info.resSub,
                            color = colors.inkSoft,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                // Created / format / size row.
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SheetTile("Created", info.created, info.createdSub, Modifier.weight(1.2f).fillMaxHeight())
                    SheetTile("Format", info.format.ifEmpty { "-" }, info.formatSub, Modifier.weight(0.9f).fillMaxHeight())
                    SheetTile("Size", info.size, info.sizeSub, Modifier.weight(0.9f).fillMaxHeight())
                }
                // Camera / exposure (photo) or duration / frame rate / codec (video), or the note.
                if (info.tiles.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        info.tiles.forEach { t ->
                            SheetTile(t.label, t.value, t.sub, Modifier.weight(1f).fillMaxHeight())
                        }
                    }
                } else if (info.note.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .squircle(16.dp)
                            .background(colors.ink.copy(alpha = 0.05f))
                            .padding(horizontal = 12.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        InfoDot(colors.inkSoft.copy(alpha = 0.6f))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = info.note,
                            color = colors.inkSoft,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                // Details list: file name, folder, modified, path.
                if (info.details.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    TileLabel("Details", Modifier.padding(start = 2.dp))
                    Spacer(Modifier.height(6.dp))
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .squircle(16.dp)
                            .background(colors.ink.copy(alpha = 0.05f))
                    ) {
                        info.details.forEachIndexed { i, row ->
                            if (i > 0) {
                                Box(
                                    Modifier
                                        .fillMaxWidth()
                                        .height(1.dp)
                                        .background(colors.ink.copy(alpha = 0.07f))
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 34.dp)
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = row.first,
                                    color = colors.inkSoft,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                                Spacer(Modifier.width(12.dp))
                                Text(
                                    text = row.second,
                                    color = colors.ink,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.End,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
                // Palette pinned to the bottom of the sheet.
                Spacer(Modifier.weight(1f).heightIn(min = 6.dp))
                if (info.swatches.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TileLabel("Palette", Modifier.weight(1f))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            info.swatches.take(5).forEach { col ->
                                Box(
                                    Modifier
                                        .size(24.dp)
                                        .squircle(8.dp)
                                        .background(col)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TileLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text.uppercase(Locale.US),
        color = LocalFluidColors.current.inkSoft,
        fontSize = 8.5.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.05.sp,
        maxLines = 1,
        modifier = modifier
    )
}

@Composable
private fun SheetTile(
    label: String,
    value: String,
    sub: String,
    modifier: Modifier = Modifier,
    valueSize: TextUnit = 12.5.sp
) {
    val colors = LocalFluidColors.current
    Column(
        modifier = modifier
            .squircle(16.dp)
            .background(colors.ink.copy(alpha = 0.065f))
            .padding(horizontal = 10.dp, vertical = 9.dp)
    ) {
        TileLabel(label)
        Spacer(Modifier.height(3.dp))
        Text(
            text = value,
            color = colors.ink,
            fontSize = valueSize,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = (-0.1).sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (sub.isNotEmpty()) {
            Spacer(Modifier.height(1.dp))
            Text(
                text = sub,
                color = colors.inkSoft,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/** Small drawn "i in a circle" used by the quiet no-EXIF note (glyphs are always drawn in code). */
@Composable
private fun InfoDot(tint: Color) {
    Canvas(Modifier.size(15.dp)) {
        val sw = 1.4.dp.toPx()
        drawCircle(color = tint, radius = size.minDimension / 2f - sw / 2f, style = Stroke(sw))
        drawCircle(color = tint, radius = sw * 0.85f, center = Offset(size.width / 2f, size.height * 0.33f))
        drawLine(
            color = tint,
            start = Offset(size.width / 2f, size.height * 0.47f),
            end = Offset(size.width / 2f, size.height * 0.71f),
            strokeWidth = sw * 1.15f,
            cap = androidx.compose.ui.graphics.StrokeCap.Round
        )
    }
}

// ---------------------------------------------------------------------------------------------
// Metadata formatting helpers
// ---------------------------------------------------------------------------------------------

/** EXIF facts read from a photo file: camera body, exposure triangle and capture time. */
@Immutable
internal data class PhotoExif(
    val camera: String = "",
    val exposure: String = "",
    val takenAt: LocalDateTime? = null
)

/** Facts pulled from a video clip with MediaMetadataRetriever plus the file on disk. */
@Immutable
internal data class VideoExtras(
    val width: Int = 0,
    val height: Int = 0,
    val frameRate: Float = 0f,
    val bitrate: Long = 0L,
    val mime: String = "",
    val takenAt: LocalDateTime? = null,
    val sizeBytes: Long = 0L,
    val modifiedMs: Long = 0L
)

private val DATE_TILE = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.US)
private val DATE_FULL = DateTimeFormatter.ofPattern("EEE d MMM yyyy", Locale.US)
private val DATE_TIME = DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm", Locale.US)
private val TIME_ONLY = DateTimeFormatter.ofPattern("HH:mm", Locale.US)
private val EXIF_DATETIME = DateTimeFormatter.ofPattern("yyyy:MM:dd HH:mm:ss", Locale.US)
private val META_DATETIME = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss", Locale.US)

/** Friendly file format name for the pill and the Format tile ("jpg" -> "JPEG"). */
internal fun prettyFormat(rawExt: String): String {
    val e = rawExt.trim().lowercase(Locale.US)
    return when (e) {
        "jpg", "jpeg" -> "JPEG"
        "heic", "heif" -> "HEIC"
        "png" -> "PNG"
        "webp" -> "WEBP"
        "gif" -> "GIF"
        "bmp" -> "BMP"
        "tif", "tiff" -> "TIFF"
        "mp4", "m4v" -> "MP4"
        "mkv" -> "MKV"
        "webm" -> "WEBM"
        "mov" -> "MOV"
        "3gp" -> "3GP"
        "avi" -> "AVI"
        else -> if (e.length in 1..5) e.uppercase(Locale.US) else ""
    }
}

/** Extension of a file name, or an empty string when it has none. */
internal fun extensionOf(name: String): String =
    if (name.contains('.')) name.substringAfterLast('.') else ""

/** Human readable byte size: "6.4 MB", "812 KB", "1.24 GB". Empty for an unknown size. */
internal fun formatSizeBytes(bytes: Long): String {
    if (bytes <= 0L) return ""
    val kb = 1024.0
    return when {
        bytes >= kb * kb * kb -> String.format(Locale.US, "%.2f GB", bytes / (kb * kb * kb))
        bytes >= kb * kb -> String.format(Locale.US, "%.1f MB", bytes / (kb * kb))
        bytes >= kb -> (bytes / kb).roundToInt().toString() + " KB"
        else -> bytes.toString() + " B"
    }
}

/** Exact byte count with thousands separators: "6,521,344 bytes". */
internal fun formatByteCount(bytes: Long): String =
    if (bytes > 0L) String.format(Locale.US, "%,d bytes", bytes) else ""

/** "12.5 megapixels" for a pixel count, or empty when the dimensions are unknown. */
internal fun megapixelLabel(width: Int, height: Int): String {
    if (width <= 0 || height <= 0) return ""
    return String.format(Locale.US, "%.1f megapixels", width.toLong() * height.toLong() / 1_000_000f)
}

/** Nearest common aspect ratio ("4:3", "16:9", ...) within 2.5%, else the exact reduced ratio. */
internal fun aspectLabel(width: Int, height: Int): String {
    if (width <= 0 || height <= 0) return ""
    val target = width.toDouble() / height.toDouble()
    val common = listOf(1 to 1, 5 to 4, 4 to 3, 3 to 2, 16 to 10, 16 to 9, 2 to 1, 21 to 9)
    var best = ""
    var bestErr = 0.025
    for ((a, b) in common) {
        for (pair in listOf(a to b, b to a)) {
            val r = pair.first.toDouble() / pair.second.toDouble()
            val err = abs(r - target) / target
            if (err < bestErr) {
                bestErr = err
                best = pair.first.toString() + ":" + pair.second
            }
        }
    }
    if (best.isNotEmpty()) return best
    var x = width
    var y = height
    while (y != 0) {
        val t = x % y
        x = y
        y = t
    }
    return if (x > 0) (width / x).toString() + ":" + (height / x) else ""
}

internal fun infoDateTime(millis: Long): LocalDateTime =
    Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDateTime()

internal fun tileDate(dt: LocalDateTime): String = DATE_TILE.format(dt)
internal fun tileDate(date: LocalDate): String = DATE_TILE.format(date)
internal fun fullDate(dt: LocalDateTime): String = DATE_FULL.format(dt)
internal fun fullDate(date: LocalDate): String = DATE_FULL.format(date)
internal fun timeOnly(dt: LocalDateTime): String = TIME_ONLY.format(dt)
internal fun dateTimeShort(dt: LocalDateTime): String = DATE_TIME.format(dt)

/** "12.5 megapixels · 4:3" style caption under the big resolution tile. */
internal fun resolutionCaption(width: Int, height: Int): String =
    listOf(megapixelLabel(width, height), aspectLabel(width, height)).filter { it.isNotEmpty() }.joinToString(" · ")

/** "60 fps" / "29.97 fps" from a frame rate, empty when unknown. */
private fun fpsLabel(fps: Float): String {
    if (fps <= 0f) return ""
    val rounded = fps.roundToInt().toFloat()
    return if (abs(fps - rounded) < 0.02f) rounded.toInt().toString() + " fps"
    else String.format(Locale.US, "%.1f fps", fps)
}

/** "HEVC", "H.264", "AV1" ... from an Android video MIME type, empty when unrecognised. */
internal fun codecLabel(mime: String): String {
    val m = mime.lowercase(Locale.US)
    return when {
        m.contains("hevc") || m.contains("h265") || m.contains("h.265") -> "HEVC"
        m.contains("avc") || m.contains("h264") || m.contains("h.264") -> "H.264"
        m.contains("av01") || m.contains("av1") -> "AV1"
        m.contains("vp9") -> "VP9"
        m.contains("vp8") -> "VP8"
        m.contains("mpeg4") -> "MPEG-4"
        else -> ""
    }
}

/** Short codec name for the Format tile caption: "MP4 · H.265" -> caption "H.265". */
private fun codecShort(label: String): String = when (label) {
    "HEVC" -> "H.265"
    "H.264" -> "H.264"
    else -> label
}

/**
 * File facts read off the disk: exact byte size and last-modified time, falling back to the
 * content resolver when the direct path is not readable. Runs on an IO thread.
 */
internal fun readFileFacts(context: Context, path: String, uri: Uri): Pair<Long, Long> {
    var size = 0L
    var modified = 0L
    if (path.isNotEmpty()) {
        runCatching {
            val f = File(path)
            if (f.exists()) {
                size = f.length()
                modified = f.lastModified()
            }
        }
    }
    if (size <= 0L) {
        runCatching {
            context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { afd ->
                if (afd.length >= 0L) size = afd.length
            }
        }
    }
    return size to modified
}

/** Reads camera body, exposure triangle and capture time from the photo's own EXIF tags. */
internal fun readPhotoExif(context: Context, uri: Uri): PhotoExif {
    var camera = ""
    val parts = ArrayList<String>()
    var takenAt: LocalDateTime? = null
    runCatching {
        context.contentResolver.openInputStream(uri)?.use { stream ->
            val exif = ExifInterface(stream)
            val make = exif.getAttribute("Make")?.trim().orEmpty()
            val model = exif.getAttribute("Model")?.trim().orEmpty()
            camera = when {
                model.isEmpty() -> make
                make.isEmpty() || model.startsWith(make, ignoreCase = true) -> model
                else -> make + " " + model
            }
            val fNumber = exif.getAttribute("FNumber")?.toFloatOrNull()
            if (fNumber != null && fNumber > 0f) {
                val whole = fNumber == fNumber.toInt().toFloat()
                parts += "f/" + (if (whole) fNumber.toInt().toString() else String.format(Locale.US, "%.1f", fNumber))
            }
            val exposure = exif.getAttribute("ExposureTime")?.toFloatOrNull()
            if (exposure != null && exposure > 0f) {
                parts += if (exposure < 1f) "1/" + (1f / exposure).roundToInt() + "s"
                else String.format(Locale.US, "%.1f", exposure) + "s"
            }
            val iso = (exif.getAttribute("PhotographicSensitivity")
                ?: exif.getAttribute("ISOSpeedRatings"))?.toIntOrNull()
            if (iso != null && iso > 0) parts += "ISO " + iso
            val raw = exif.getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL)?.trim().orEmpty()
            if (raw.isNotEmpty()) {
                takenAt = runCatching { LocalDateTime.parse(raw, EXIF_DATETIME) }.getOrNull()
            }
        }
    }
    return PhotoExif(camera, parts.joinToString("  ·  "), takenAt)
}

/**
 * Assembles the photo info sheet from the photo row, its Coil palette, EXIF and file facts.
 * [exif], [sizeBytes] and [modifiedMs] may be empty on the first frame before the IO read lands.
 */
internal fun buildPhotoInfo(
    photo: GalleryPhoto,
    tone: PhotoTone,
    exif: PhotoExif = PhotoExif(),
    sizeBytes: Long = 0L,
    modifiedMs: Long = 0L
): MediaInfo {
    val name = photo.fileName.ifEmpty { photo.title }
    val format = prettyFormat(extensionOf(name))
    val hasDims = photo.width > 0 && photo.height > 0
    // Created: EXIF capture time first, then the file's own write time, then the gallery date.
    val dt = exif.takenAt ?: if (modifiedMs > 0L) infoDateTime(modifiedMs) else null
    val created = if (dt != null) tileDate(dt) else tileDate(photo.date)
    val createdSub = if (dt != null) timeOnly(dt) else ""
    val subtitle = photo.album + "  ·  " + (if (dt != null) fullDate(dt) + ", " + timeOnly(dt) else fullDate(photo.date))

    // Camera / exposure row straight from EXIF; split into value + caption so it fits half width.
    val tiles = ArrayList<InfoTile>()
    if (exif.camera.isNotEmpty()) tiles += InfoTile("Camera", exif.camera)
    if (exif.exposure.isNotEmpty()) {
        val parts = exif.exposure.split("  ·  ").filter { it.isNotEmpty() }
        val aperture = parts.firstOrNull { it.startsWith("f/") } ?: ""
        val shutter = parts.firstOrNull { it.endsWith("s") && !it.startsWith("f/") } ?: ""
        val iso = parts.firstOrNull { it.startsWith("ISO ") } ?: ""
        val value = aperture.ifEmpty { shutter.ifEmpty { iso } }
        val caption = listOf(shutter, iso).filter { it.isNotEmpty() && it != value }.joinToString(" · ")
        if (value.isNotEmpty()) tiles += InfoTile("Exposure", value, caption)
    }
    val note = if (tiles.isEmpty()) "No camera or exposure data in this file" else ""

    val details = ArrayList<Pair<String, String>>()
    details += "File name" to name
    details += "Folder" to photo.album
    if (modifiedMs > 0L) details += "Modified" to dateTimeShort(infoDateTime(modifiedMs))
    if (photo.path.isNotEmpty()) details += "Path" to photo.path

    return MediaInfo(
        title = photo.title,
        format = format,
        subtitle = subtitle,
        width = photo.width,
        height = photo.height,
        resSub = if (hasDims) resolutionCaption(photo.width, photo.height) else "",
        created = created,
        createdSub = createdSub,
        formatSub = "",
        size = formatSizeBytes(sizeBytes).ifEmpty { "-" },
        sizeSub = formatByteCount(sizeBytes),
        tiles = tiles,
        note = note,
        details = details,
        swatches = tone.swatches
    )
}

/** Reads clip facts (dimensions, frame rate, bitrate, codec, record date) plus file facts. */
internal fun readVideoExtras(context: Context, video: GalleryVideo): VideoExtras {
    val (size, modified) = readFileFacts(context, video.path, video.uri)
    var w = 0
    var h = 0
    var fps = 0f
    var bitrate = 0L
    var mime = ""
    var takenAt: LocalDateTime? = null
    val mmr = MediaMetadataRetriever()
    try {
        mmr.setDataSource(context, video.uri)
        w = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
        h = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
        // A clip recorded in portrait is often stored landscape with a rotation tag.
        val rotation = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
        if (rotation % 180 != 0) {
            val t = w
            w = h
            h = t
        }
        fps = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_CAPTURE_FRAMERATE)?.toFloatOrNull() ?: 0f
        bitrate = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE)?.toLongOrNull() ?: 0L
        mime = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_MIMETYPE).orEmpty()
        val rawDate = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DATE).orEmpty()
        if (rawDate.length >= 15) {
            runCatching {
                val local = LocalDateTime.parse(rawDate.substring(0, 15), META_DATETIME)
                takenAt = LocalDateTime.ofInstant(local.toInstant(ZoneOffset.UTC), ZoneId.systemDefault())
            }
        }
    } catch (_: Exception) {
        // Unreadable or unusual clip: keep whatever was read (possibly nothing).
    } finally {
        runCatching { mmr.release() }
    }
    return VideoExtras(w, h, fps, bitrate, mime, takenAt, size, modified)
}

/**
 * Assembles the video info sheet from the clip row, the player's live dimensions / duration,
 * the MediaMetadataRetriever facts and the file on disk.
 */
internal fun buildVideoInfo(
    video: GalleryVideo,
    extras: VideoExtras,
    width: Int,
    height: Int,
    durationMs: Long
): MediaInfo {
    val name = video.fileName.ifEmpty { video.title }
    val format = prettyFormat(extensionOf(name))
    val w = if (width > 0) width else extras.width
    val h = if (height > 0) height else extras.height
    val hasDims = w > 0 && h > 0
    val codec = codecLabel(extras.mime)
    val fps = fpsLabel(extras.frameRate)
    val dt = extras.takenAt ?: if (extras.modifiedMs > 0L) infoDateTime(extras.modifiedMs) else null
    val created = if (dt != null) tileDate(dt) else tileDate(video.date)
    val createdSub = if (dt != null) timeOnly(dt) else ""
    val subtitle = video.album + "  ·  " + (if (dt != null) fullDate(dt) + ", " + timeOnly(dt) else fullDate(video.date))
    val totalMs = if (durationMs > 0L) durationMs else video.durationSec * 1000L
    val durSec = (totalMs / 1000L).toInt().coerceAtLeast(0)

    val tiles = ArrayList<InfoTile>()
    tiles += InfoTile("Duration", formatDuration(durSec), String.format(Locale.US, "%.1f s", totalMs / 1000f))
    if (fps.isNotEmpty()) tiles += InfoTile("Frame rate", fps)
    if (codec.isNotEmpty()) {
        val caption = if (extras.bitrate > 0L) String.format(Locale.US, "%.1f Mbps", extras.bitrate / 1_000_000f) else ""
        tiles += InfoTile("Codec", codec, caption)
    }

    val details = ArrayList<Pair<String, String>>()
    details += "File name" to name
    details += "Folder" to video.album
    if (extras.modifiedMs > 0L) details += "Modified" to dateTimeShort(infoDateTime(extras.modifiedMs))
    if (video.path.isNotEmpty()) details += "Path" to video.path

    return MediaInfo(
        title = video.title,
        format = format,
        subtitle = subtitle,
        width = w,
        height = h,
        resSub = if (hasDims) resolutionCaption(w, h) else "",
        created = created,
        createdSub = createdSub,
        formatSub = codecShort(codec),
        size = formatSizeBytes(extras.sizeBytes).ifEmpty { "-" },
        sizeSub = formatByteCount(extras.sizeBytes),
        tiles = tiles,
        details = details,
        swatches = emptyList()
    )
}
