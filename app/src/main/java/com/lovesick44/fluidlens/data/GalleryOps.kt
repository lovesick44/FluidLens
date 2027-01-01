package com.lovesick44.fluidlens.data

import android.content.Context
import android.content.Intent
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.Settings
import android.widget.Toast
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/** Outcome of a real copy / move / merge on disk. */
data class TransferResult(
    val destPath: String,
    val count: Int,
    val removedFolders: Int = 0,
    val errors: List<String> = emptyList()
)

/**
 * Real disk operations: copy and move files or whole folders into another folder, merge folders
 * into one, create folders under Pictures. All of them write through [File] APIs, which needs
 * "All files access" (MANAGE_EXTERNAL_STORAGE), then update MediaStore by deleting stale rows and
 * rescanning the new paths so every gallery app sees the change.
 */
object GalleryOps {

    fun hasAllFilesAccess(): Boolean =
        Build.VERSION.SDK_INT >= 30 && Environment.isExternalStorageManager()

    /** Opens the system "All files access" page for this app. Returns false when no screen exists. */
    fun openAllFilesSettings(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < 30) return false
        val attempts = listOf(
            Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, Uri.parse("package:" + context.packageName)),
            Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)
        )
        for (intent in attempts) {
            try {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
                return true
            } catch (_: Exception) {
            }
        }
        return false
    }

    fun picturesPath(): String =
        try {
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES).absolutePath
        } catch (_: Exception) {
            ""
        }

    /** Every folder that currently holds photos or videos, plus the Pictures root, for the picker. */
    fun destinationFolders(photos: List<GalleryPhoto>, videos: List<GalleryVideo>): List<FolderOption> {
        val counts = LinkedHashMap<String, Int>()
        photos.forEach { p ->
            val folder = parentFolderOf(p.path)
            if (folder.isNotEmpty()) counts[folder] = (counts[folder] ?: 0) + 1
        }
        videos.forEach { v ->
            val folder = parentFolderOf(v.path)
            if (folder.isNotEmpty()) counts[folder] = (counts[folder] ?: 0) + 1
        }
        val pictures = picturesPath()
        if (pictures.isNotEmpty() && !counts.containsKey(pictures)) counts[pictures] = 0
        return counts.map { entry ->
            val path = entry.key
            FolderOption(path, path.substringAfterLast('/').ifEmpty { path }, entry.value)
        }.sortedBy { it.path.lowercase() }
    }

    /** Creates a folder under Pictures and returns its path, or null when it could not be created. */
    suspend fun createFolderUnderPictures(rawName: String): String? = withContext(Dispatchers.IO) {
        val safe = cleanFolderName(rawName)
        if (safe.isEmpty()) return@withContext null
        val dir = File(picturesPath(), safe)
        if (!dir.exists() && !dir.mkdirs()) return@withContext null
        dir.absolutePath
    }

    /** Copies the selected files into destPath; sources stay where they are. */
    suspend fun copyFiles(context: Context, files: List<GalleryFile>, destPath: String): TransferResult =
        withContext(Dispatchers.IO) { transferFiles(context, files, destPath, copy = true) }

    /** Moves the selected files into destPath; MediaStore rows of the old paths are removed. */
    suspend fun moveFiles(context: Context, files: List<GalleryFile>, destPath: String): TransferResult =
        withContext(Dispatchers.IO) { transferFiles(context, files, destPath, copy = false) }

    private fun transferFiles(context: Context, files: List<GalleryFile>, destPath: String, copy: Boolean): TransferResult {
        val destDir = File(destPath)
        if (!destDir.exists()) destDir.mkdirs()
        val destCanon = canonical(destDir)
        var done = 0
        val errors = ArrayList<String>()
        val scans = ArrayList<String>()
        for (f in files) {
            try {
                if (f.path.isEmpty()) {
                    errors.add(f.name + ": path unknown")
                    continue
                }
                val src = File(f.path)
                if (canonical(src.parentFile ?: src) == destCanon) continue
                if (!src.exists()) {
                    errors.add(f.name + ": file not found")
                    continue
                }
                val target = uniqueFile(destDir, src.name)
                if (copy) {
                    if (copyFile(src, target)) {
                        scans.add(target.absolutePath)
                        done++
                    } else {
                        errors.add(f.name + ": could not copy")
                    }
                } else {
                    if (moveFile(src, target)) {
                        try {
                            context.contentResolver.delete(f.uri, null, null)
                        } catch (_: Exception) {
                        }
                        scans.add(target.absolutePath)
                        done++
                    } else {
                        errors.add(f.name + ": could not move")
                    }
                }
            } catch (e: Exception) {
                errors.add(f.name + ": " + (e.message ?: "error"))
            }
        }
        scan(context, scans)
        return TransferResult(destDir.absolutePath, done, 0, errors)
    }

    /**
     * Moves (or copies) every file inside the selected folders into destPath. A move also deletes
     * the emptied source folders; a copy leaves them untouched. Refuses a destination that sits
     * inside one of the source folders (that would recurse into itself).
     */
    suspend fun transferFolders(context: Context, folders: List<String>, destPath: String, copy: Boolean): TransferResult =
        withContext(Dispatchers.IO) {
            val destDir = File(destPath)
            if (!destDir.exists()) destDir.mkdirs()
            val destCanon = canonical(destDir)
            var done = 0
            var removed = 0
            val errors = ArrayList<String>()
            val scans = ArrayList<String>()
            for (folder in folders) {
                val dir = File(folder)
                val dirCanon = canonical(dir)
                if (dirCanon == destCanon) continue
                if (destCanon.startsWith(dirCanon + File.separator)) {
                    errors.add(dir.name + ": destination is inside this folder")
                    continue
                }
                if (!dir.exists() || !dir.isDirectory) continue
                val files = ArrayList<File>()
                collectFiles(dir, files)
                for (src in files) {
                    try {
                        val target = uniqueFile(destDir, src.name)
                        if (copy) {
                            if (copyFile(src, target)) {
                                scans.add(target.absolutePath)
                                done++
                            } else {
                                errors.add(src.name + ": could not copy")
                            }
                        } else {
                            if (moveFile(src, target)) {
                                try {
                                    context.contentResolver.delete(
                                        MediaStore.Files.getContentUri("external"),
                                        MediaStore.MediaColumns.DATA + "=?",
                                        arrayOf(src.absolutePath)
                                    )
                                } catch (_: Exception) {
                                }
                                scans.add(target.absolutePath)
                                done++
                            } else {
                                errors.add(src.name + ": could not move")
                            }
                        }
                    } catch (e: Exception) {
                        errors.add(src.name + ": " + (e.message ?: "error"))
                    }
                }
                if (!copy && deleteEmptyDirs(dir)) removed++
            }
            scan(context, scans)
            TransferResult(destDir.absolutePath, done, removed, errors)
        }

    /**
     * Real merge: moves every file from the given folders into one destination folder on disk (a
     * selected folder whose name equals destName, otherwise Pictures/destName), removes the
     * emptied source folders and rescans. Other gallery apps then see one folder.
     */
    suspend fun mergeFolders(context: Context, folders: List<String>, destName: String): TransferResult =
        withContext(Dispatchers.IO) {
            val clean = cleanFolderName(destName).ifEmpty { "Merged" }
            val existing = folders.firstOrNull { File(it).name.equals(clean, ignoreCase = true) }
            val destDir = if (existing != null) File(existing) else File(picturesPath(), clean)
            if (!destDir.exists()) destDir.mkdirs()
            val destCanon = canonical(destDir)
            var moved = 0
            var removed = 0
            val errors = ArrayList<String>()
            val scans = ArrayList<String>()
            for (folder in folders) {
                val dir = File(folder)
                if (canonical(dir) == destCanon) continue
                if (!dir.exists() || !dir.isDirectory) continue
                val files = ArrayList<File>()
                collectFiles(dir, files)
                for (src in files) {
                    try {
                        val target = uniqueFile(destDir, src.name)
                        if (moveFile(src, target)) {
                            try {
                                context.contentResolver.delete(
                                    MediaStore.Files.getContentUri("external"),
                                    MediaStore.MediaColumns.DATA + "=?",
                                    arrayOf(src.absolutePath)
                                )
                            } catch (_: Exception) {
                            }
                            scans.add(target.absolutePath)
                            moved++
                        } else {
                            errors.add(src.name + ": could not move")
                        }
                    } catch (e: Exception) {
                        errors.add(src.name + ": " + (e.message ?: "error"))
                    }
                }
                if (deleteEmptyDirs(dir)) removed++
            }
            scan(context, scans)
            TransferResult(destDir.absolutePath, moved, removed, errors)
        }

    // ---------- file helpers ----------

    private fun cleanFolderName(raw: String): String {
        val out = StringBuilder()
        for (ch in raw.trim()) {
            out.append(
                when (ch) {
                    '/', '\\', ':', '*', '?', '"', '<', '>', '|' -> '_'
                    else -> ch
                }
            )
        }
        return out.toString()
    }

    private fun canonical(file: File): String =
        try {
            file.canonicalPath
        } catch (_: Exception) {
            file.absolutePath
        }

    private fun scan(context: Context, paths: List<String>) {
        if (paths.isEmpty()) return
        try {
            MediaScannerConnection.scanFile(context, paths.toTypedArray(), null, null)
        } catch (_: Exception) {
        }
    }

    private fun moveFile(src: File, dst: File): Boolean {
        if (src.renameTo(dst)) return true
        return try {
            src.inputStream().use { input ->
                dst.outputStream().use { output -> input.copyTo(output) }
            }
            if (src.delete()) {
                true
            } else {
                try {
                    dst.delete()
                } catch (_: Exception) {
                }
                false
            }
        } catch (_: Exception) {
            try {
                dst.delete()
            } catch (_: Exception) {
            }
            false
        }
    }

    private fun copyFile(src: File, dst: File): Boolean =
        try {
            src.inputStream().use { input ->
                dst.outputStream().use { output -> input.copyTo(output) }
            }
            true
        } catch (_: Exception) {
            try {
                dst.delete()
            } catch (_: Exception) {
            }
            false
        }

    /** Destination file for [name] in [dir], renaming clashes to "base (n).ext". */
    private fun uniqueFile(dir: File, name: String): File {
        var candidate = File(dir, name)
        if (!candidate.exists()) return candidate
        val dot = name.lastIndexOf('.')
        val base = if (dot > 0) name.substring(0, dot) else name
        val ext = if (dot > 0) name.substring(dot) else ""
        var n = 1
        while (candidate.exists()) {
            candidate = File(dir, base + " (" + n + ")" + ext)
            n++
        }
        return candidate
    }

    private fun collectFiles(dir: File, out: MutableList<File>) {
        val children = dir.listFiles() ?: return
        for (f in children) {
            if (f.isDirectory) collectFiles(f, out) else out.add(f)
        }
    }

    private fun deleteEmptyDirs(dir: File): Boolean {
        val children = dir.listFiles() ?: return false
        for (f in children) {
            if (f.isDirectory) deleteEmptyDirs(f)
        }
        val remaining = dir.listFiles()
        return if (remaining != null && remaining.isEmpty()) dir.delete() else false
    }
}

/**
 * Runs a transfer off the main thread (GalleryOps hops to IO itself), then shows a Toast naming
 * what happened and calls [onDone] on the main thread so the gallery can reload.
 */
fun runTransferOp(
    scope: CoroutineScope,
    context: Context,
    verb: String,
    onDone: () -> Unit,
    work: suspend () -> TransferResult
) {
    scope.launch {
        val result = try {
            work()
        } catch (e: Exception) {
            TransferResult("", 0, 0, listOf(e.message ?: "error"))
        }
        val toTrash = result.destPath == "Trash"
        val destName = if (toTrash) "" else result.destPath.substringAfterLast('/').ifEmpty { result.destPath }
        val where = if (toTrash) "" else " into " + destName
        val items = result.count.toString() + (if (result.count == 1) " item" else " items")
        val message = when {
            result.count == 0 && result.errors.isNotEmpty() -> verb + " 0 items: " + result.errors.first()
            result.errors.isEmpty() -> verb + " " + items + where
            else -> verb + " " + items + where + " - " + result.errors.size + " skipped (" + result.errors.first() + ")"
        }
        Toast.makeText(context, message, Toast.LENGTH_LONG).show()
        onDone()
    }
}
