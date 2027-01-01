package com.lovesick44.fluidlens.data

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.MediaStore
import android.util.Log
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
import com.lovesick44.fluidlens.theme.toGlassLight
import androidx.palette.graphics.Palette
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import coil.request.videoFrameMillis
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** A real device photo read from MediaStore. No bitmaps are bundled in the APK. */
@Immutable
data class GalleryPhoto(
    val id: Long,
    val uri: Uri,
    val title: String,
    val date: LocalDate,
    val album: String,
    val width: Int,
    val height: Int,
    val path: String = "",
    val fileName: String = ""
) {
    val monthKey: String get() = "%04d-%02d".format(date.year, date.monthValue)
    val monthLabel: String get() = date.month.name.lowercase().replaceFirstChar { it.uppercase() } + " " + date.year
    val key: String get() = uri.toString()
    val sizeLabel: String get() = if (width > 0 && height > 0) width.toString() + " x " + height + " px" else "Photo"
}

/** A real device video read from MediaStore. */
@Immutable
data class GalleryVideo(
    val id: Long,
    val uri: Uri,
    val title: String,
    val album: String,
    val date: LocalDate,
    val durationSec: Int,
    val path: String = "",
    val fileName: String = ""
) {
    val durationLabel: String get() = formatDuration(durationSec)
    val monthLabel: String get() = date.month.name.lowercase().replaceFirstChar { it.uppercase() } + " " + date.year
    val key: String get() = uri.toString()
}

/**
 * One real file on disk selected for a copy / move operation: its MediaStore [uri], its absolute
 * file [path] and original [name] on disk (so clash renaming can keep the extension).
 */
@Immutable
data class GalleryFile(
    val id: Long,
    val uri: Uri,
    val path: String,
    val name: String,
    val album: String,
    val isVideo: Boolean
)

fun GalleryPhoto.toFile(): GalleryFile =
    GalleryFile(id, uri, path, fileName.ifEmpty { title }, album, isVideo = false)

fun GalleryVideo.toFile(): GalleryFile =
    GalleryFile(id, uri, path, fileName.ifEmpty { title }, album, isVideo = true)

/** A destination folder shown in the move / copy picker. */
@Immutable
data class FolderOption(val path: String, val name: String, val count: Int)

/** Parent folder path of a file path, or an empty string when unknown. */
fun parentFolderOf(path: String): String {
    val i = path.lastIndexOf('/')
    return if (i > 0) path.substring(0, i) else ""
}

/** Sort orders offered by the Pics and Videos tabs. */
enum class MediaSort(val label: String) {
    NEWEST("Newest first"),
    OLDEST("Oldest first"),
    NAME("Name A-Z")
}

/** Formats seconds as m:ss. */
fun formatDuration(totalSec: Int): String {
    val s = totalSec.coerceAtLeast(0)
    return (s / 60).toString() + ":" + (s % 60).toString().padStart(2, '0')
}

/**
 * Colours that glass chrome learns from a real photo: [average] is the population-weighted mean of
 * Coil's palette swatches (drives rim hue / tints), [swatches] are the most prominent swatches
 * (drives backdrop gradients and the palette strip in Photo Detail).
 */
@Immutable
data class PhotoTone(val average: Color, val swatches: List<Color>)

val NeutralTone = PhotoTone(
    average = Color(0xFFB8AFA2),
    swatches = listOf(Color(0xFFDCD4C8), Color(0xFFB8AFA2), Color(0xFF8E8577), Color(0xFF6B6258))
)

/** Gradient built from the photo's own palette swatches; used behind glass to refract its colours. */
fun PhotoTone.brush(): Brush {
    val cols = when {
        swatches.size >= 2 -> swatches.take(4)
        swatches.size == 1 -> listOf(swatches[0], swatches[0])
        else -> listOf(average, average)
    }.map { it.toGlassLight() }
    return Brush.linearGradient(cols, Offset(0f, 0f), Offset(900f, 1200f))
}

/** A scene gradient built from many photos' tones, used as the backdrop behind bars and the dock. */
fun sceneBrush(colors: List<Color>): Brush {
    val cols = colors.ifEmpty { listOf(Color(0xFFE9E3D8), Color(0xFFD5CCC0)) }
    val step = maxOf(1, cols.size / 8)
    val picked = cols.filterIndexed { i, _ -> i % step == 0 }
    val list = (if (picked.size == 1) listOf(picked[0], picked[0]) else picked).map { it.toGlassLight() }
    return Brush.linearGradient(list, Offset(0f, 0f), Offset(1200f, 2400f))
}

/** A short mood word derived from a photo's average colour, used in Moments captions. */
fun moodOf(color: Color): String {
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(color.toArgb(), hsv)
    val hue = hsv[0]
    val sat = hsv[1]
    val value = hsv[2]
    return when {
        sat < 0.16f -> if (value > 0.6f) "soft neutrals" else "quiet darks"
        value < 0.32f -> "low light"
        hue < 25f || hue >= 330f -> "rose glow"
        hue < 70f -> "warm light"
        hue < 165f -> "green hush"
        hue < 255f -> "cool cast"
        else -> "violet dusk"
    }
}

/**
 * Holds each photo's / video's [PhotoTone] as snapshot state. Composables read it with
 * `tones[key]` and recompose when the tone for that key arrives.
 */
@Stable
class ToneStore {
    private val tones = mutableStateMapOf<String, PhotoTone>()

    /** Bumped whenever a new tone lands, so screens can remember colour sums keyed on it. */
    var version by mutableIntStateOf(0)
        private set

    operator fun get(key: String): PhotoTone = tones[key] ?: NeutralTone

    fun put(key: String, tone: PhotoTone) {
        tones[key] = tone
        version++
    }

    /**
     * Writes a whole sampled batch and bumps the version once, so a landing batch costs one
     * recomposition of its observers instead of one per photo.
     */
    fun putAll(entries: List<Pair<String, PhotoTone>>) {
        if (entries.isEmpty()) return
        entries.forEach { tones[it.first] = it.second }
        version++
    }

    /** Drops tones for photos that are no longer in the gallery, so the store cannot grow forever. */
    fun retain(keys: Set<String>) {
        val stale = tones.keys.filter { it !in keys }
        if (stale.isEmpty()) return
        stale.forEach { tones.remove(it) }
        version++
    }
}

/**
 * How the background colour-tone pass is paced. The photos the first screenful, the dock and the
 * backdrops actually show are sampled straight away; the rest of a newly imported library is
 * filled in by a deferred pass that waits for the UI to settle and runs two at a time, so tone
 * sampling does not compete with the first scroll. Every photo is still sampled eventually.
 */
internal object ToneSampling {
    /** Enough to cover the dock (12), the backdrops (9–12) and a first screenful of grid tiles. */
    const val PRIORITY = 24
    const val PRIORITY_CONCURRENCY = 4
    const val BULK_CONCURRENCY = 2
    /** Pause before the bulk pass starts, giving the pour transition and first frame room. */
    const val SETTLE_DELAY_MS = 1_200L
    /** Small breather between bulk chunks so decode work never monopolises the IO dispatcher. */
    const val BULK_GAP_MS = 15L

    /**
     * Splits the un-toned photos, in gallery order, into the ones shown immediately and the
     * deferred bulk. This is a strict partition: nothing is dropped and nothing is repeated.
     */
    fun <T> split(untoned: List<T>): Pair<List<T>, List<T>> {
        if (untoned.size <= PRIORITY) return untoned to emptyList()
        return untoned.subList(0, PRIORITY).toList() to untoned.subList(PRIORITY, untoned.size).toList()
    }
}

/** Reads the device gallery through MediaStore and derives tones through Coil's palette. */
object GalleryRepository {

    private const val TAG = "FluidLens"

    fun hasImagesAccess(context: Context): Boolean =
        granted(context, Manifest.permission.READ_MEDIA_IMAGES) ||
            granted(context, Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED)

    fun hasVideosAccess(context: Context): Boolean =
        granted(context, Manifest.permission.READ_MEDIA_VIDEO) ||
            granted(context, Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED)

    private fun granted(context: Context, permission: String): Boolean =
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

    /** Photos newest first. Returns an empty list when access is missing or the query fails. */
    suspend fun loadPhotos(context: Context): List<GalleryPhoto> = withContext(Dispatchers.IO) {
        val out = ArrayList<GalleryPhoto>()
        val projection = arrayOf(
            MediaStore.Images.Media._ID,
            MediaStore.Images.Media.DISPLAY_NAME,
            MediaStore.Images.Media.DATA,
            MediaStore.Images.Media.DATE_ADDED,
            MediaStore.Images.Media.BUCKET_DISPLAY_NAME,
            MediaStore.Images.Media.WIDTH,
            MediaStore.Images.Media.HEIGHT
        )
        runCatching {
            context.contentResolver.query(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                projection,
                null,
                null,
                MediaStore.Images.Media.DATE_ADDED + " DESC"
            )?.use { c ->
                val idCol = c.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
                val nameCol = c.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME)
                val dateCol = c.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_ADDED)
                val bucketCol = c.getColumnIndexOrThrow(MediaStore.Images.Media.BUCKET_DISPLAY_NAME)
                val wCol = c.getColumnIndexOrThrow(MediaStore.Images.Media.WIDTH)
                val hCol = c.getColumnIndexOrThrow(MediaStore.Images.Media.HEIGHT)
                val pathCol = c.getColumnIndex(MediaStore.Images.Media.DATA)
                while (c.moveToNext()) {
                    val id = c.getLong(idCol)
                    val rawName = c.getString(nameCol) ?: ""
                    out += GalleryPhoto(
                        id = id,
                        uri = ContentUris.withAppendedId(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, id),
                        title = cleanTitle(rawName),
                        date = dateOf(c.getLong(dateCol)),
                        album = c.getString(bucketCol) ?: "Gallery",
                        width = c.getInt(wCol),
                        height = c.getInt(hCol),
                        path = if (pathCol >= 0) c.getString(pathCol) ?: "" else "",
                        fileName = rawName
                    )
                }
            }
        }.onFailure { Log.w(TAG, "Photo query failed", it) }
        out
    }

    /** Videos newest first. Returns an empty list when access is missing or the query fails. */
    suspend fun loadVideos(context: Context): List<GalleryVideo> = withContext(Dispatchers.IO) {
        val out = ArrayList<GalleryVideo>()
        val projection = arrayOf(
            MediaStore.Video.Media._ID,
            MediaStore.Video.Media.DISPLAY_NAME,
            MediaStore.Video.Media.DATA,
            MediaStore.Video.Media.DATE_ADDED,
            MediaStore.Video.Media.BUCKET_DISPLAY_NAME,
            MediaStore.Video.Media.DURATION
        )
        runCatching {
            context.contentResolver.query(
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                projection,
                null,
                null,
                MediaStore.Video.Media.DATE_ADDED + " DESC"
            )?.use { c ->
                val idCol = c.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
                val nameCol = c.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)
                val dateCol = c.getColumnIndexOrThrow(MediaStore.Video.Media.DATE_ADDED)
                val bucketCol = c.getColumnIndexOrThrow(MediaStore.Video.Media.BUCKET_DISPLAY_NAME)
                val durCol = c.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)
                val pathCol = c.getColumnIndex(MediaStore.Video.Media.DATA)
                while (c.moveToNext()) {
                    val id = c.getLong(idCol)
                    val rawName = c.getString(nameCol) ?: ""
                    out += GalleryVideo(
                        id = id,
                        uri = ContentUris.withAppendedId(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, id),
                        title = cleanTitle(rawName),
                        album = c.getString(bucketCol) ?: "Videos",
                        date = dateOf(c.getLong(dateCol)),
                        durationSec = (c.getLong(durCol) / 1000L).toInt(),
                        path = if (pathCol >= 0) c.getString(pathCol) ?: "" else "",
                        fileName = rawName
                    )
                }
            }
        }.onFailure { Log.w(TAG, "Video query failed", it) }
        out
    }

    /**
     * Loads a tiny 72px rendition through Coil (image or, when [atMillis] is set, a video frame),
     * builds a Palette on an IO thread and reduces it to a [PhotoTone]. Never throws.
     */
    suspend fun tone(context: Context, model: Any, atMillis: Long? = null): PhotoTone = withContext(Dispatchers.IO) {
        runCatching {
            val request = ImageRequest.Builder(context)
                .data(model)
                .size(72, 72)
                .allowHardware(false)
                .apply { if (atMillis != null) videoFrameMillis(atMillis) }
                .build()
            val result = context.imageLoader.execute(request)
            val bitmap = (result as? SuccessResult)?.drawable?.toBitmap() ?: return@runCatching NeutralTone
            val palette = Palette.from(bitmap).maximumColorCount(12).generate()
            val raw = palette.swatches
            val swatches = raw.sortedByDescending { it.population }.map { Color(it.rgb) }.distinct().take(4)
            if (raw.isEmpty() || swatches.isEmpty()) return@runCatching NeutralTone
            val total = raw.sumOf { it.population.toDouble() }.coerceAtLeast(1.0)
            var rAcc = 0.0
            var gAcc = 0.0
            var bAcc = 0.0
            raw.forEach { s ->
                val w = s.population.toDouble()
                rAcc += android.graphics.Color.red(s.rgb) * w
                gAcc += android.graphics.Color.green(s.rgb) * w
                bAcc += android.graphics.Color.blue(s.rgb) * w
            }
            val r = (rAcc / total / 255.0).toFloat()
            val g = (gAcc / total / 255.0).toFloat()
            val b = (bAcc / total / 255.0).toFloat()
            PhotoTone(Color(r, g, b, 1f), swatches)
        }.getOrDefault(NeutralTone)
    }

    private fun dateOf(epochSeconds: Long): LocalDate =
        runCatching { LocalDate.ofInstant(Instant.ofEpochSecond(epochSeconds), ZoneId.systemDefault()) }
            .getOrDefault(LocalDate.now())

    private fun cleanTitle(raw: String?): String {
        val base = (raw ?: "Photo").substringBeforeLast('.', raw ?: "Photo").replace('_', ' ').trim()
        return base.ifEmpty { "Photo" }.replaceFirstChar { it.uppercase() }
    }
}
