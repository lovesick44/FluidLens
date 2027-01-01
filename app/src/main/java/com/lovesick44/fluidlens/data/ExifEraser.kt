package com.lovesick44.fluidlens.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.media.MediaScannerConnection
import android.net.Uri
import android.util.Log
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

/** What an EXIF erase attempt did. */
enum class ExifEraseResult {
    /** Metadata was stripped and the file rewritten. */
    DONE,
    /** EXIF removed and the photo's orientation tag was baked into the pixels (re-saved upright). */
    DONE_ROTATED,
    /** EXIF removed, but the photo carried a non-normal orientation that could not be baked in, so it may now display rotated. */
    DONE_ORIENTATION_LOST,
    /** The file had no EXIF / metadata chunks left to remove. */
    CLEAN,
    /** The container format is not one we can rewrite (HEIC, GIF, BMP ...). */
    UNSUPPORTED,
    /** The file could not be rewritten (missing permission, unreadable file). */
    FAILED
}

/**
 * Removes metadata from a photo file in place, working at the container level so the image
 * bitstream itself is never decoded or recompressed (no quality loss, no colour shift):
 *
 *  - JPEG: drops every APP1..APPn metadata segment (EXIF, XMP, IPTC, maker notes, MPF ...)
 *          and COM comments, keeping only JFIF APP0 and the ICC colour profile in APP2, and
 *          cuts anything appended after the EOI marker (trailing XMP, embedded motion data).
 *  - PNG : drops eXIf, tEXt, zTXt, iTXt and tIME chunks (GPS, software, timestamps, comments)
 *          and anything after IEND.
 *  - WebP: drops EXIF and XMP chunks, clears their flags in the VP8X header and rewrites the
 *          RIFF container size. ICC / alpha / animation chunks are kept.
 *
 * HEIC / HEIF, GIF and BMP are reported as [ExifEraseResult.UNSUPPORTED] because rewriting
 * their item tables safely needs a full ISOBMFF parser.
 */
object ExifEraser {

    private const val TAG = "FluidLens"

    /** Hard cap on the file we are willing to load and rewrite in memory (64 MB). */
    private const val MAX_BYTES = 64L * 1024L * 1024L

    fun erase(context: Context, path: String, uri: Uri, fileName: String): ExifEraseResult {
        // Nothing in here may crash the viewer: any unexpected failure is reported as FAILED.
        return try {
            eraseInner(context, path, uri, fileName)
        } catch (t: Throwable) {
            Log.w(TAG, "EXIF erase failed for " + fileName, t)
            ExifEraseResult.FAILED
        }
    }

    private fun eraseInner(context: Context, path: String, uri: Uri, fileName: String): ExifEraseResult {
        val src = readSource(context, path, uri) ?: return ExifEraseResult.FAILED
        if (src.isEmpty()) return ExifEraseResult.FAILED
        var outcome = ExifEraseResult.DONE
        val stripped = when (formatOf(fileName, context, uri, src)) {
            "jpeg" -> {
                // Camera JPEGs are usually stored sideways with an EXIF orientation tag. Removing
                // EXIF would leave the pixels sideways, so the rotation is baked in first. That
                // re-encodes the image once; every other photo stays bit-exact at container level.
                val orientation = jpegOrientation(src)
                if (orientation in 2..8) {
                    val upright = rotateJpeg(src, orientation)
                    if (upright != null) {
                        outcome = ExifEraseResult.DONE_ROTATED
                        stripJpeg(upright) ?: upright
                    } else {
                        outcome = ExifEraseResult.DONE_ORIENTATION_LOST
                        stripJpeg(src)
                    }
                } else {
                    stripJpeg(src)
                }
            }
            "png" -> stripPng(src)
            "webp" -> stripWebp(src)
            else -> return ExifEraseResult.UNSUPPORTED
        } ?: return ExifEraseResult.FAILED
        if (outcome == ExifEraseResult.DONE && stripped.contentEquals(src)) return ExifEraseResult.CLEAN
        return if (writeBack(context, path, uri, stripped)) outcome else ExifEraseResult.FAILED
    }

    /** EXIF orientation (1..8) of a JPEG, or 1 when there is no readable EXIF. */
    private fun jpegOrientation(src: ByteArray): Int = runCatching {
        val exif = ExifInterface(ByteArrayInputStream(src))
        exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
    }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

    /** Decodes, applies the orientation transform and re-encodes at high quality; null on failure. */
    private fun rotateJpeg(src: ByteArray, orientation: Int): ByteArray? = runCatching {
        val bmp = BitmapFactory.decodeByteArray(src, 0, src.size) ?: return null
        val m = Matrix()
        when (orientation) {
            2 -> m.setScale(-1f, 1f)
            3 -> m.setRotate(180f)
            4 -> { m.setRotate(180f); m.postScale(-1f, 1f) }
            5 -> { m.setRotate(90f); m.postScale(-1f, 1f) }
            6 -> m.setRotate(90f)
            7 -> { m.setRotate(-90f); m.postScale(-1f, 1f) }
            8 -> m.setRotate(-90f)
        }
        val upright = Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, m, true)
        if (upright !== bmp) bmp.recycle()
        val bos = ByteArrayOutputStream(src.size)
        upright.compress(Bitmap.CompressFormat.JPEG, 95, bos)
        upright.recycle()
        bos.toByteArray()
    }.onFailure { Log.w(TAG, "Could not bake EXIF orientation " + orientation, it) }.getOrNull()

    // ---------------------------------------------------------------------------------------
    // Format detection, IO
    // ---------------------------------------------------------------------------------------

    private fun formatOf(name: String, context: Context, uri: Uri, bytes: ByteArray): String {
        // Magic bytes win over the extension, so a mislabelled file is still handled correctly.
        if (bytes.size >= 3 && u8(bytes[0]) == 0xFF && u8(bytes[1]) == 0xD8 && u8(bytes[2]) == 0xFF) return "jpeg"
        if (bytes.size >= 8 && u8(bytes[0]) == 0x89 && bytes[1].toInt() == 0x50 && bytes[2].toInt() == 0x4E && bytes[3].toInt() == 0x47) return "png"
        if (bytes.size >= 12 && ascii(bytes, 0, 4) == "RIFF" && ascii(bytes, 8, 4) == "WEBP") return "webp"
        val ext = if (name.contains('.')) name.substringAfterLast('.').lowercase(Locale.US) else ""
        if (ext.isNotEmpty()) {
            return when (ext) {
                "jpg", "jpeg", "jpe", "jfif" -> "jpeg"
                "png" -> "png"
                "webp" -> "webp"
                else -> "other"
            }
        }
        val mime = runCatching { context.contentResolver.getType(uri) }.getOrNull().orEmpty().lowercase(Locale.US)
        return when {
            mime.contains("jpeg") || mime.contains("jpg") -> "jpeg"
            mime.contains("png") -> "png"
            mime.contains("webp") -> "webp"
            else -> "other"
        }
    }

    private fun readSource(context: Context, path: String, uri: Uri): ByteArray? {
        if (path.isNotEmpty()) {
            runCatching {
                val f = File(path)
                if (f.exists() && f.canRead() && f.length() in 1..MAX_BYTES) return f.readBytes()
            }.onFailure { Log.w(TAG, "Could not read " + path, it) }
        }
        return runCatching {
            context.contentResolver.openInputStream(uri)?.use { input ->
                // Bounded read: never slurp an arbitrarily large stream into memory.
                val buf = ByteArrayOutputStream()
                val chunk = ByteArray(64 * 1024)
                while (true) {
                    val n = input.read(chunk)
                    if (n < 0) break
                    buf.write(chunk, 0, n)
                    if (buf.size() > MAX_BYTES) return null
                }
                if (buf.size() == 0) null else buf.toByteArray()
            }
        }.onFailure { Log.w(TAG, "Could not open " + uri, it) }.getOrNull()
    }

    private fun writeBack(context: Context, path: String, uri: Uri, bytes: ByteArray): Boolean {
        // Preferred: rewrite the real file next to itself through a temp file, so a crash can
        // never leave a half-written photo behind.
        var ok = false
        if (path.isNotEmpty()) {
            ok = runCatching {
                val target = File(path)
                if (!target.exists() || !target.canWrite()) return@runCatching false
                val temp = File(target.parentFile, "." + target.name + ".fluidlens-tmp")
                FileOutputStream(temp).use { out ->
                    out.write(bytes)
                    out.flush()
                    runCatching { out.fd.sync() }
                }
                if (temp.renameTo(target)) {
                    true
                } else {
                    // Rename can fail on some FUSE mounts. While the temp file still holds a full
                    // copy of the new bytes, rewrite through the ContentResolver ("rwt") first,
                    // then fall back to a plain overwrite; the temp is only dropped once one of
                    // them succeeds, so a failed write is never left as the only copy.
                    val viaResolver = runCatching {
                        context.contentResolver.openOutputStream(uri, "rwt")?.use { out ->
                            out.write(bytes)
                            out.flush()
                        } != null
                    }.onFailure { Log.w(TAG, "Could not rewrite " + uri + " after rename failed", it) }
                        .getOrDefault(false)
                    if (viaResolver) {
                        temp.delete()
                        true
                    } else {
                        val direct = runCatching {
                            FileOutputStream(target).use { out ->
                                temp.inputStream().use { input -> input.copyTo(out) }
                                out.flush()
                                runCatching { out.fd.sync() }
                            }
                            true
                        }.onFailure { Log.w(TAG, "Could not rewrite " + path + " from temp", it) }
                            .getOrDefault(false)
                        if (direct) temp.delete()
                        direct
                    }
                }
            }.onFailure { Log.w(TAG, "Could not rewrite " + path, it) }.getOrDefault(false)
        }
        if (!ok) {
            ok = runCatching {
                context.contentResolver.openOutputStream(uri, "wt")?.use { out ->
                    out.write(bytes)
                    out.flush()
                } != null
            }.onFailure { Log.w(TAG, "Could not rewrite " + uri, it) }.getOrDefault(false)
        }
        if (ok && path.isNotEmpty()) {
            // Tell MediaStore the bytes changed, so its cached size / orientation / date refresh.
            runCatching {
                MediaScannerConnection.scanFile(context.applicationContext, arrayOf(path), null, null)
            }.onFailure { Log.w(TAG, "Media scan failed for " + path, it) }
        }
        return ok
    }

    // ---------------------------------------------------------------------------------------
    // JPEG
    // ---------------------------------------------------------------------------------------

    /**
     * Rebuilds the JPEG segment list without metadata. Keeps APP0 (JFIF), APP2 only when it is
     * an ICC profile, APP14 (Adobe colour transform) and every codec segment (DQT, DHT, SOF,
     * DRI, SOS); drops EXIF/XMP/IPTC/maker-note APPn segments and COM comments.
     */
    internal fun stripJpeg(src: ByteArray): ByteArray? {
        if (src.size < 4 || u8(src[0]) != 0xFF || u8(src[1]) != 0xD8) return null
        val out = ByteArrayOutputStream(src.size)
        out.write(0xFF)
        out.write(0xD8)
        var i = 2
        while (i < src.size) {
            if (u8(src[i]) != 0xFF) return null
            var p = i + 1
            while (p < src.size && u8(src[p]) == 0xFF) p++
            if (p >= src.size) break
            val marker = u8(src[p])
            when {
                marker == 0xD9 -> {
                    out.write(0xFF)
                    out.write(0xD9)
                    return out.toByteArray()
                }
                marker == 0x01 || marker in 0xD0..0xD7 -> i = p + 1
                else -> {
                    if (p + 2 >= src.size) break
                    val len = (u8(src[p + 1]) shl 8) or u8(src[p + 2])
                    val segEnd = p + 1 + len
                    if (len < 2 || segEnd > src.size) return null
                    if (marker == 0xDA) {
                        // Start of scan: keep the scan header then copy entropy-coded data up to
                        // the EOI marker; anything after EOI (trailing XMP, motion data) is cut.
                        out.write(src, i, segEnd - i)
                        var j = segEnd
                        while (j + 1 < src.size) {
                            if (u8(src[j]) == 0xFF) {
                                val n = u8(src[j + 1])
                                if (n == 0xD9) {
                                    out.write(src, segEnd, j + 2 - segEnd)
                                    return out.toByteArray()
                                }
                                // Stuffed zero / restart markers are part of the entropy stream.
                                if (n == 0x00 || n in 0xD0..0xD7) {
                                    j += 2
                                    continue
                                }
                            }
                            j++
                        }
                        out.write(src, segEnd, src.size - segEnd)
                        return out.toByteArray()
                    }
                    if (marker == 0xE0) {
                        // JFIF APP0. Keep it only when it carries no thumbnail: a JFIF thumbnail is
                        // an embedded RGB image that would otherwise survive "erase" as leftover
                        // picture data. With one present, rewrite the segment as the bare 14-byte
                        // JFIF header (density info kept, thumbnail dropped).
                        val payload = p + 3
                        val payloadLen = len - 2
                        if (payloadLen >= 14 && ascii(src, payload, 5) == "JFIF\u0000") {
                            if (u8(src[payload + 12]) == 0 && u8(src[payload + 13]) == 0) {
                                out.write(src, i, segEnd - i)
                            } else {
                                out.write(0xFF)
                                out.write(0xE0)
                                out.write(0x00)
                                out.write(0x10)
                                out.write(src, payload, 12)
                                // No thumbnail data follows, so the thumbnail dimensions must be 0,0
                                // too — a header claiming a 2x2 thumbnail with no pixels after it
                                // is malformed and some decoders reject it.
                                out.write(0x00)
                                out.write(0x00)
                            }
                        }
                        i = segEnd
                        continue
                    }
                    val keep = when {
                        marker == 0xE2 -> ascii(src, p + 3, 11) == "ICC_PROFILE" // colour profile only
                        marker == 0xEE -> true                                  // APP14 Adobe transform
                        marker in 0xE1..0xEF -> false                           // EXIF / XMP / IPTC / maker
                        marker == 0xFE -> false                                 // COM
                        else -> true                                            // DQT, DHT, SOF, DRI ...
                    }
                    if (keep) out.write(src, i, segEnd - i)
                    i = segEnd
                }
            }
        }
        return out.toByteArray()
    }

    // ---------------------------------------------------------------------------------------
    // PNG
    // ---------------------------------------------------------------------------------------

    /** Drops metadata chunks from a PNG and anything trailing after IEND. */
    internal fun stripPng(src: ByteArray): ByteArray? {
        if (src.size < 8 || u8(src[0]) != 0x89 || ascii(src, 1, 3) != "PNG") return null
        val out = ByteArrayOutputStream(src.size)
        out.write(src, 0, 8)
        var i = 8
        while (i + 12 <= src.size) {
            val len = int32be(src, i)
            if (len < 0 || i + 12L + len > src.size.toLong()) return null
            val type = ascii(src, i + 4, 4)
            val end = i + 12 + len
            val keep = when (type) {
                "eXIf", "tEXt", "zTXt", "iTXt", "tIME" -> false
                else -> true
            }
            if (keep) out.write(src, i, end - i)
            i = end
            if (type == "IEND") break
        }
        return out.toByteArray()
    }

    // ---------------------------------------------------------------------------------------
    // WebP
    // ---------------------------------------------------------------------------------------

    /** Drops EXIF and XMP chunks, clears their VP8X flags and rewrites the RIFF size. */
    internal fun stripWebp(src: ByteArray): ByteArray? {
        if (src.size < 12 || ascii(src, 0, 4) != "RIFF" || ascii(src, 8, 4) != "WEBP") return null
        val body = ByteArrayOutputStream(src.size)
        var i = 12
        while (i + 8 <= src.size) {
            val fourcc = ascii(src, i, 4)
            val size = int32le(src, i + 4)
            if (size < 0) return null
            val chunkEnd = i + 8L + size + (size and 1)
            if (chunkEnd > src.size.toLong()) {
                // Truncated trailing chunk: copy what is there, nothing to strip from it.
                body.write(src, i, src.size - i)
                break
            }
            when (fourcc) {
                "EXIF", "XMP " -> { /* dropped */ }
                "VP8X" -> {
                    val copy = src.copyOfRange(i, chunkEnd.toInt())
                    // VP8X payload byte 0: bit 3 = EXIF present (0x08), bit 2 = XMP present (0x04).
                    copy[8] = (copy[8].toInt() and 0x08.inv() and 0x04.inv()).toByte()
                    body.write(copy)
                }
                else -> body.write(src, i, chunkEnd.toInt() - i)
            }
            i = chunkEnd.toInt()
        }
        val payload = body.toByteArray()
        val out = ByteArrayOutputStream(12 + payload.size)
        out.write("RIFF".toByteArray(Charsets.US_ASCII))
        out.write(le32(4 + payload.size))
        out.write("WEBP".toByteArray(Charsets.US_ASCII))
        out.write(payload)
        return out.toByteArray()
    }

    // ---------------------------------------------------------------------------------------
    // Small byte helpers
    // ---------------------------------------------------------------------------------------

    private fun u8(b: Byte): Int = b.toInt() and 0xFF

    private fun ascii(b: ByteArray, off: Int, len: Int): String =
        if (off < 0 || off + len > b.size) "" else String(b, off, len, Charsets.ISO_8859_1)

    private fun int32be(b: ByteArray, off: Int): Int =
        (u8(b[off]) shl 24) or (u8(b[off + 1]) shl 16) or (u8(b[off + 2]) shl 8) or u8(b[off + 3])

    private fun int32le(b: ByteArray, off: Int): Int =
        u8(b[off]) or (u8(b[off + 1]) shl 8) or (u8(b[off + 2]) shl 16) or (u8(b[off + 3]) shl 24)

    private fun le32(v: Int): ByteArray =
        byteArrayOf((v and 0xFF).toByte(), ((v ushr 8) and 0xFF).toByte(), ((v ushr 16) and 0xFF).toByte(), ((v ushr 24) and 0xFF).toByte())
}
