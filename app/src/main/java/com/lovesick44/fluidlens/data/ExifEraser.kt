package com.lovesick44.fluidlens.data

import android.content.Context
import android.net.Uri
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

/** What an EXIF erase attempt did. */
enum class ExifEraseResult {
    /** Metadata was stripped and the file rewritten. */
    DONE,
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

    fun erase(context: Context, path: String, uri: Uri, fileName: String): ExifEraseResult {
        val src = readSource(context, path, uri) ?: return ExifEraseResult.FAILED
        if (src.isEmpty()) return ExifEraseResult.FAILED
        val stripped = when (formatOf(fileName, context, uri, src)) {
            "jpeg" -> stripJpeg(src)
            "png" -> stripPng(src)
            "webp" -> stripWebp(src)
            else -> return ExifEraseResult.UNSUPPORTED
        } ?: return ExifEraseResult.FAILED
        if (stripped.contentEquals(src)) return ExifEraseResult.CLEAN
        return if (writeBack(context, path, uri, stripped)) ExifEraseResult.DONE else ExifEraseResult.FAILED
    }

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
                if (f.exists() && f.canRead()) return f.readBytes()
            }
        }
        return runCatching {
            context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
        }.getOrNull()
    }

    private fun writeBack(context: Context, path: String, uri: Uri, bytes: ByteArray): Boolean {
        // Preferred: rewrite the real file next to itself through a temp file, so a crash can
        // never leave a half-written photo behind.
        if (path.isNotEmpty()) {
            runCatching {
                val target = File(path)
                if (!target.exists() || !target.canWrite()) return@runCatching false
                val temp = File(target.parentFile, "." + target.name + ".fluidlens-tmp")
                FileOutputStream(temp).use { out ->
                    out.write(bytes)
                    out.flush()
                    runCatching { out.fd.sync() }
                }
                if (temp.renameTo(target)) return true
                // Rename can fail on some FUSE mounts: fall back to an in-place overwrite.
                FileOutputStream(target).use { out -> out.write(bytes) }
                temp.delete()
                return true
            }.onFailure { /* fall through to the content resolver */ }
        }
        return runCatching {
            context.contentResolver.openOutputStream(uri, "wt")?.use { out ->
                out.write(bytes)
                out.flush()
            } != null
        }.getOrDefault(false)
    }

    // ---------------------------------------------------------------------------------------
    // JPEG
    // ---------------------------------------------------------------------------------------

    /**
     * Rebuilds the JPEG segment list without metadata. Keeps APP0 (JFIF), APP2 only when it is
     * an ICC profile, APP14 (Adobe colour transform) and every codec segment (DQT, DHT, SOF,
     * DRI, SOS); drops EXIF/XMP/IPTC/maker-note APPn segments and COM comments.
     */
    private fun stripJpeg(src: ByteArray): ByteArray? {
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
                    val keep = when {
                        marker == 0xE0 -> true                                  // JFIF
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
    private fun stripPng(src: ByteArray): ByteArray? {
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
    private fun stripWebp(src: ByteArray): ByteArray? {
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
