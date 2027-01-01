package com.lovesick44.fluidlens.data

import android.content.Context
import android.media.MediaScannerConnection
import android.os.Environment
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

/** One real file moved into FluidLens' own trash folder, waiting to be restored or deleted. */
@Immutable
data class TrashItem(
    val id: String,
    val name: String,
    val originalPath: String,
    val trashedPath: String,
    val album: String,
    val isVideo: Boolean,
    val deletedAt: Long
)

/**
 * App-managed trash. Trashing moves the real file out of the gallery into the app's trash folder
 * (no re-encode, same bytes), removes its MediaStore row and records where it came from. Restore
 * moves it back and rescans it; Delete forever removes it for good. Needs All files access.
 */
object TrashStore {

    private fun trashDir(context: Context): File {
        val base = context.getExternalFilesDir(null) ?: context.filesDir
        return File(base, "trash").apply { if (!exists()) mkdirs() }
    }

    private fun indexFile(context: Context) = File(context.filesDir, "trash_index.json")

    fun list(context: Context): List<TrashItem> {
        val f = indexFile(context)
        if (!f.exists()) return emptyList()
        val out = ArrayList<TrashItem>()
        runCatching {
            val arr = JSONArray(f.readText())
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val path = o.optString("trashedPath")
                if (path.isEmpty() || !File(path).exists()) continue
                out += TrashItem(
                    id = o.optString("id"),
                    name = o.optString("name"),
                    originalPath = o.optString("originalPath"),
                    trashedPath = path,
                    album = o.optString("album"),
                    isVideo = o.optBoolean("isVideo"),
                    deletedAt = o.optLong("deletedAt")
                )
            }
        }
        return out.sortedByDescending { it.deletedAt }
    }

    private fun save(context: Context, items: List<TrashItem>) {
        runCatching {
            val arr = JSONArray()
            items.forEach { t ->
                arr.put(JSONObject().apply {
                    put("id", t.id)
                    put("name", t.name)
                    put("originalPath", t.originalPath)
                    put("trashedPath", t.trashedPath)
                    put("album", t.album)
                    put("isVideo", t.isVideo)
                    put("deletedAt", t.deletedAt)
                })
            }
            indexFile(context).writeText(arr.toString())
        }
    }

    suspend fun trash(context: Context, files: List<GalleryFile>): TransferResult = withContext(Dispatchers.IO) {
        val dir = trashDir(context)
        val items = list(context).toMutableList()
        var done = 0
        val errors = ArrayList<String>()
        for (f in files) {
            try {
                if (f.path.isEmpty()) {
                    errors += f.name + ": path unknown"
                    continue
                }
                val src = File(f.path)
                if (!src.exists()) {
                    errors += f.name + ": file not found"
                    continue
                }
                val id = UUID.randomUUID().toString()
                val target = File(dir, id + "_" + src.name)
                if (!moveFile(src, target)) {
                    errors += f.name + ": could not move to trash"
                    continue
                }
                runCatching { context.contentResolver.delete(f.uri, null, null) }
                items += TrashItem(id, f.name, f.path, target.absolutePath, f.album, f.isVideo, System.currentTimeMillis())
                done++
                runCatching { MediaScannerConnection.scanFile(context, arrayOf(f.path), null, null) }
            } catch (e: Exception) {
                errors += f.name + ": " + (e.message ?: "error")
            }
        }
        save(context, items)
        TransferResult("Trash", done, 0, errors)
    }

    suspend fun restore(context: Context, ids: List<String>): Int = withContext(Dispatchers.IO) {
        val all = list(context)
        val keep = ArrayList<TrashItem>()
        var done = 0
        all.forEach { t ->
            if (t.id !in ids) {
                keep += t
            } else if (restoreOne(context, t)) {
                done++
            } else {
                keep += t
            }
        }
        save(context, keep)
        done
    }

    private fun restoreOne(context: Context, t: TrashItem): Boolean {
        val src = File(t.trashedPath)
        if (!src.exists()) return false
        return try {
            val dest = if (t.originalPath.isNotEmpty()) {
                File(t.originalPath)
            } else {
                val pics = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES).absolutePath
                File(pics, t.name)
            }
            val dir = dest.parentFile ?: return false
            if (!dir.exists()) dir.mkdirs()
            val target = uniqueFile(dir, dest.name)
            if (!moveFile(src, target)) return false
            val mime = if (t.isVideo) "video/*" else "image/*"
            runCatching {
                MediaScannerConnection.scanFile(context, arrayOf(target.absolutePath), arrayOf(mime), null)
            }
            true
        } catch (_: Exception) {
            false
        }
    }

    suspend fun deleteForever(context: Context, ids: List<String>): Int = withContext(Dispatchers.IO) {
        val all = list(context)
        var done = 0
        val keep = ArrayList<TrashItem>()
        all.forEach { t ->
            if (t.id in ids) {
                val f = File(t.trashedPath)
                if (!f.exists() || f.delete()) done++ else keep += t
            } else {
                keep += t
            }
        }
        save(context, keep)
        done
    }

    /**
     * Removes trashed items older than [days] days (0 = keep forever). Called once on app start
     * so the Settings "Keep trashed items" option really expires old trash.
     */
    suspend fun purgeOlderThan(context: Context, days: Int): Int {
        if (days <= 0) return 0
        val cutoff = System.currentTimeMillis() - days * 86_400_000L
        val old = list(context).filter { it.deletedAt < cutoff }.map { it.id }
        return if (old.isEmpty()) 0 else deleteForever(context, old)
    }

    suspend fun empty(context: Context): Int = withContext(Dispatchers.IO) {
        val all = list(context)
        var done = 0
        all.forEach { t ->
            val f = File(t.trashedPath)
            if (!f.exists() || f.delete()) done++
        }
        save(context, emptyList())
        done
    }

    private fun moveFile(src: File, dst: File): Boolean {
        if (src.renameTo(dst)) return true
        return try {
            src.inputStream().use { input -> dst.outputStream().use { output -> input.copyTo(output) } }
            if (src.delete()) {
                true
            } else {
                runCatching { dst.delete() }
                false
            }
        } catch (_: Exception) {
            runCatching { dst.delete() }
            false
        }
    }

    private fun uniqueFile(dir: File, name: String): File {
        if (!dir.exists()) dir.mkdirs()
        var f = File(dir, name)
        if (!f.exists()) return f
        val dot = name.lastIndexOf('.')
        val base = if (dot > 0) name.substring(0, dot) else name
        val ext = if (dot > 0) name.substring(dot) else ""
        var i = 1
        while (f.exists()) {
            f = File(dir, base + " (" + i + ")" + ext)
            i++
        }
        return f
    }
}
