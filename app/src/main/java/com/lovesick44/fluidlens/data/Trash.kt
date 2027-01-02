package com.lovesick44.fluidlens.data

import android.content.Context
import android.media.MediaScannerConnection
import android.os.Environment
import android.util.Log
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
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
    private fun backupFile(context: Context) = File(context.filesDir, "trash_index.json.bak")

    /**
     * Reads the trash index. A missing, truncated or otherwise unreadable primary falls back to
     * the previous good index (.bak); when both are unusable the index is rebuilt from the files
     * actually sitting in the trash folder (restore then falls back to Pictures) and written back,
     * so a crash or corruption can never make trashed files invisible.
     */
    fun list(context: Context): List<TrashItem> {
        val f = indexFile(context)
        val bak = backupFile(context)
        val primaryText = if (f.exists()) runCatching { f.readText() }.getOrNull() else null
        val primary = primaryText?.let { parseIndex(it) }
        if (primary != null) return primary.filter { File(it.trashedPath).exists() }.sortedByDescending { it.deletedAt }
        val backupText = if (bak.exists()) runCatching { bak.readText() }.getOrNull() else null
        val backup = backupText?.let { parseIndex(it) }
        if (backup != null) {
            val alive = backup.filter { File(it.trashedPath).exists() }
            if (primaryText != null) save(context, alive)
            return alive.sortedByDescending { it.deletedAt }
        }
        val rebuilt = rebuildFromDisk(context)
        if (primaryText != null || backupText != null || rebuilt.isNotEmpty()) save(context, rebuilt)
        return rebuilt.sortedByDescending { it.deletedAt }
    }

    /** Parses an index JSON array. Returns null when the text is not a readable JSON array. */
    internal fun parseIndex(text: String): List<TrashItem>? {
        return try {
            val arr = JSONArray(text)
            val out = ArrayList<TrashItem>()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val path = o.optString("trashedPath")
                if (path.isEmpty()) continue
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
            out
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Rebuilds index entries from the files in the trash folder. Trashed files are named
     * "<id>_<original name>", so the id and name can be recovered; the original path is unknown
     * and restore puts the file back under Pictures.
     */
    private fun rebuildFromDisk(context: Context): List<TrashItem> {
        val files = trashDir(context).listFiles() ?: return emptyList()
        val out = ArrayList<TrashItem>()
        for (file in files) {
            if (!file.isFile) continue
            val n = file.name
            val cut = n.indexOf('_')
            if (cut <= 0 || cut >= n.length - 1) continue
            val id = n.substring(0, cut)
            val name = n.substring(cut + 1)
            val ext = name.substringAfterLast('.', "").lowercase()
            out += TrashItem(
                id = id,
                name = name,
                originalPath = "",
                trashedPath = file.absolutePath,
                album = "Pictures",
                isVideo = ext in VIDEO_EXTENSIONS,
                deletedAt = file.lastModified()
            )
        }
        return out
    }

    private val VIDEO_EXTENSIONS = setOf("mp4", "mkv", "mov", "webm", "3gp", "m4v", "avi")

    /**
     * Writes the index atomically: the JSON goes to a .tmp file (flushed and synced), the previous
     * good index is kept as .bak, then the temp file is renamed over the primary. A crash at any
     * point leaves either the old index, the new index, or a .bak that list() falls back to.
     */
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
            val text = arr.toString()
            val target = indexFile(context)
            val bak = backupFile(context)
            val tmp = File(target.parentFile, target.name + ".tmp")
            FileOutputStream(tmp).use { out ->
                out.write(text.toByteArray(Charsets.UTF_8))
                out.flush()
                runCatching { out.fd.sync() }
            }
            if (target.exists()) {
                runCatching {
                    if (bak.exists()) bak.delete()
                    if (!target.renameTo(bak)) target.copyTo(bak, overwrite = true)
                }
            }
            if (!tmp.renameTo(target)) {
                tmp.copyTo(target, overwrite = true)
                runCatching { tmp.delete() }
            }
        }.onFailure { Log.w("FluidLens", "trash index save failed", it) }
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
                val moved = moveFile(src, target)
                if (moved != MoveOutcome.MOVED) {
                    // Only a real move counts as trashed; a copied-but-original-kept fallback would
                    // leave the photo visible in the gallery AND in trash, so undo the copy.
                    if (moved == MoveOutcome.COPIED_KEPT_ORIGINAL) runCatching { target.delete() }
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
            // Restored means the copy reached the destination, even in the rare fallback where
            // the trash copy itself could not be removed.
            if (moveFile(src, target) == MoveOutcome.FAILED) return false
            val mime = when {
                t.isVideo -> "video/*"
                t.name.endsWith(".svg", ignoreCase = true) -> "image/svg+xml"
                else -> "image/*"
            }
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

    private fun moveFile(src: File, dst: File): MoveOutcome {
        if (src.renameTo(dst)) return MoveOutcome.MOVED
        return try {
            src.inputStream().use { input -> dst.outputStream().use { output -> input.copyTo(output) } }
            when {
                src.delete() -> MoveOutcome.MOVED
                dst.delete() -> MoveOutcome.FAILED
                else -> MoveOutcome.COPIED_KEPT_ORIGINAL
            }
        } catch (_: Exception) {
            runCatching { dst.delete() }
            MoveOutcome.FAILED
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
