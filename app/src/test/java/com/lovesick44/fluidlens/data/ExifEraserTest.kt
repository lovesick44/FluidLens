package com.lovesick44.fluidlens.data

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure-JVM tests for the container-level metadata strippers in [ExifEraser]. Fixtures are tiny
 * hand-built JPEG / PNG / WebP byte streams: the strippers never decode pixels, so header and
 * segment bookkeeping is the whole contract being tested.
 */
class ExifEraserTest {

    // ---- byte-building helpers ----

    private fun bytes(vararg parts: Any): ByteArray {
        val out = java.io.ByteArrayOutputStream()
        for (p in parts) when (p) {
            is ByteArray -> out.write(p)
            is Int -> out.write(p and 0xFF)
            is String -> out.write(p.toByteArray(Charsets.ISO_8859_1))
            else -> error("unsupported fixture part")
        }
        return out.toByteArray()
    }

    /** JPEG marker segment: FF marker + 2-byte length (payload size + 2) + payload. */
    private fun seg(marker: Int, payload: ByteArray): ByteArray {
        val len = payload.size + 2
        return bytes(0xFF, marker, len shr 8, len and 0xFF, payload)
    }

    private fun ascii(s: String): ByteArray = s.toByteArray(Charsets.ISO_8859_1)

    /** 14-byte JFIF APP0 payload, optionally followed by an RGB thumbnail. */
    private fun jfif(thumbW: Int = 0, thumbH: Int = 0, thumb: ByteArray = ByteArray(0)): ByteArray =
        bytes("JFIF\u0000", 1, 1, 0, 0, 1, 0, 1, thumbW, thumbH, thumb)

    /** PNG chunk: 4-byte big-endian length + 4-byte type + payload + 4 dummy CRC bytes. */
    private fun pngChunk(type: String, payload: ByteArray): ByteArray {
        val n = payload.size
        return bytes(n ushr 24, n ushr 16, n ushr 8, n and 0xFF, ascii(type), payload, 0, 0, 0, 0)
    }

    /** RIFF/WebP chunk: 4-byte fourcc + 4-byte little-endian size + payload + odd-size pad byte. */
    private fun riffChunk(fourcc: String, payload: ByteArray): ByteArray {
        val size = payload.size
        val pad = if (size and 1 == 1) byteArrayOf(0) else ByteArray(0)
        return bytes(ascii(fourcc), size and 0xFF, (size ushr 8) and 0xFF, (size ushr 16) and 0xFF, (size ushr 24) and 0xFF, payload, pad)
    }

    private fun le32(v: Int): ByteArray = bytes(v and 0xFF, (v ushr 8) and 0xFF, (v ushr 16) and 0xFF, (v ushr 24) and 0xFF)

    private fun int32le(b: ByteArray, off: Int): Int =
        (b[off].toInt() and 0xFF) or ((b[off + 1].toInt() and 0xFF) shl 8) or
            ((b[off + 2].toInt() and 0xFF) shl 16) or ((b[off + 3].toInt() and 0xFF) shl 24)

    private val soi = bytes(0xFF, 0xD8)
    private val eoi = bytes(0xFF, 0xD9)
    private val icc = ascii("ICC_PROFILE\u0000\u0001\u0001abcdef")
    private val adobe = ascii("Adobe\u0001d\u0000\u0000\u0000\u0000")
    private val dqt = ascii("DQT-DATA")
    private val sof = ascii("SOF-DATA")
    private val scanHeader = ascii("SCAN")
    // Entropy data containing a stuffed FF 00 and a restart marker FF D0: both must survive.
    private val entropy = byteArrayOf(0x12, 0x34, 0xFF.toByte(), 0x00, 0x56, 0xFF.toByte(), 0xD0.toByte(), 0x78)

    // ---- JPEG ----

    @Test
    fun jpeg_removesMetadataAndTrailingData() {
        val jfifSeg = seg(0xE0, jfif())
        val exifSeg = seg(0xE1, bytes("Exif\u0000\u0000", ascii("GPS-SECRET")))
        val xmpSeg = seg(0xE1, bytes("http://ns.adobe.com/xap/1.0/\u0000", ascii("<x:xmpmeta/>")))
        val iccSeg = seg(0xE2, icc)
        val otherApp2 = seg(0xE2, ascii("FPXR\u0000not-icc"))
        val adobeSeg = seg(0xEE, adobe)
        val comSeg = seg(0xFE, ascii("a comment"))
        val dqtSeg = seg(0xDB, dqt)
        val sofSeg = seg(0xC0, sof)
        val sosSeg = seg(0xDA, scanHeader)
        val trailer = ascii("TRAILER-XMP-DATA")
        val src = bytes(soi, jfifSeg, exifSeg, xmpSeg, iccSeg, otherApp2, adobeSeg, comSeg, dqtSeg, sofSeg, sosSeg, entropy, eoi, trailer)

        val out = ExifEraser.stripJpeg(src)!!
        val expected = bytes(soi, jfifSeg, iccSeg, adobeSeg, dqtSeg, sofSeg, sosSeg, entropy, eoi)
        assertArrayEquals(expected, out)

        val text = String(out, Charsets.ISO_8859_1)
        assertFalse("EXIF survived", text.contains("Exif"))
        assertFalse("XMP survived", text.contains("xmpmeta"))
        assertFalse("comment survived", text.contains("a comment"))
        assertFalse("non-ICC APP2 survived", text.contains("FPXR"))
        assertFalse("trailing data survived", text.contains("TRAILER"))
        assertEquals(0xFF, out[out.size - 2].toInt() and 0xFF)
        assertEquals(0xD9, out[out.size - 1].toInt() and 0xFF)
    }

    @Test
    fun jpeg_app0WithThumbnailIsRewrittenToBareHeader() {
        val thumb = ByteArray(12) { 0x7F }
        val withThumb = seg(0xE0, jfif(thumbW = 2, thumbH = 2, thumb = thumb))
        val sos = seg(0xDA, scanHeader)
        val src = bytes(soi, withThumb, sos, entropy, eoi)

        val out = ExifEraser.stripJpeg(src)!!
        val expected = bytes(soi, seg(0xE0, jfif()), sos, entropy, eoi)
        assertArrayEquals(expected, out)
        // The embedded thumbnail pixels are gone; the JFIF header itself (density info) is kept.
        val bareHeader = bytes(0xFF, 0xD8, 0xFF, 0xE0, 0x00, 0x10, "JFIF\u0000")
        assertArrayEquals(bareHeader, out.copyOfRange(0, bareHeader.size))
        assertTrue(out.size < src.size)
    }

    @Test
    fun jpeg_nonJfifApp0IsDropped() {
        val jfxx = seg(0xE0, ascii("JFXX\u0000extension"))
        val sos = seg(0xDA, scanHeader)
        val src = bytes(soi, jfxx, sos, entropy, eoi)

        val out = ExifEraser.stripJpeg(src)!!
        assertArrayEquals(bytes(soi, sos, entropy, eoi), out)
    }

    @Test
    fun jpeg_withoutMetadataIsUnchanged() {
        val src = bytes(soi, seg(0xE0, jfif()), seg(0xDB, dqt), seg(0xC0, sof), seg(0xDA, scanHeader), entropy, eoi)
        val out = ExifEraser.stripJpeg(src)!!
        assertTrue("a clean JPEG must come back byte-identical", out.contentEquals(src))
    }

    @Test
    fun jpeg_rejectsNonJpegAndTruncatedSegments() {
        assertNull(ExifEraser.stripJpeg(byteArrayOf(1, 2, 3, 4)))
        // APP1 segment announcing 0x20 bytes of payload but only one byte follows.
        assertNull(ExifEraser.stripJpeg(byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE1.toByte(), 0x00, 0x20, 0x00)))
        // Garbage where a marker is expected after SOI.
        assertNull(ExifEraser.stripJpeg(byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0x42, 0x42)))
    }

    // ---- PNG ----

    private val pngSig = bytes(0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)

    @Test
    fun png_removesMetadataChunksAndTrailingData() {
        val ihdr = pngChunk("IHDR", ByteArray(13) { it.toByte() })
        val exif = pngChunk("eXIf", ascii("MM\u0000*GPS-SECRET"))
        val text = pngChunk("tEXt", bytes("Comment\u0000secret"))
        val ztxt = pngChunk("zTXt", bytes("Comment\u0000\u0000zz"))
        val itxt = pngChunk("iTXt", bytes("XML:com.adobe.xmp\u0000\u0000\u0000\u0000\u0000<x/>"))
        val time = pngChunk("tIME", ByteArray(7) { 7 })
        val idat = pngChunk("IDAT", ascii("IDAT-DATA-1"))
        val iend = pngChunk("IEND", ByteArray(0))
        val trailer = ascii("TRAILING-DATA")
        val src = bytes(pngSig, ihdr, exif, text, ztxt, itxt, time, idat, iend, trailer)

        val out = ExifEraser.stripPng(src)!!
        assertArrayEquals(bytes(pngSig, ihdr, idat, iend), out)
        val s = String(out, Charsets.ISO_8859_1)
        assertFalse(s.contains("eXIf"))
        assertFalse(s.contains("tEXt"))
        assertFalse(s.contains("zTXt"))
        assertFalse(s.contains("iTXt"))
        assertFalse(s.contains("tIME"))
        assertFalse(s.contains("GPS-SECRET"))
        assertFalse(s.contains("TRAILING"))
        // The output ends exactly at the IEND chunk (length 0 + type + CRC).
        assertEquals("IEND", String(out, out.size - 8, 4, Charsets.ISO_8859_1))
    }

    @Test
    fun png_withoutMetadataIsUnchanged() {
        val src = bytes(pngSig, pngChunk("IHDR", ByteArray(13)), pngChunk("IDAT", ascii("DATA")), pngChunk("IEND", ByteArray(0)))
        val out = ExifEraser.stripPng(src)!!
        assertTrue(out.contentEquals(src))
    }

    @Test
    fun png_rejectsNonPngAndTruncatedChunks() {
        assertNull(ExifEraser.stripPng(ascii("not a png at all")))
        // Chunk length claims 0x7FFFFFFF bytes, far beyond the buffer.
        val truncated = bytes(pngSig, 0x7F, 0xFF, 0xFF, 0xFF, ascii("IHDR"), 0, 0, 0, 0)
        assertNull(ExifEraser.stripPng(truncated))
    }

    // ---- WebP ----

    private fun riff(chunks: ByteArray): ByteArray = bytes(ascii("RIFF"), le32(4 + chunks.size), ascii("WEBP"), chunks)

    @Test
    fun webp_removesExifAndXmpClearsVp8xFlagsAndFixesRiffSize() {
        // VP8X payload byte 0: ICC (0x20) | EXIF (0x08) | XMP (0x04) = 0x2C.
        val vp8xFlags = byteArrayOf(0x2C) + ByteArray(9)
        val vp8x = riffChunk("VP8X", vp8xFlags)
        val iccp = riffChunk("ICCP", ascii("ICC-DATA"))
        val exif = riffChunk("EXIF", ascii("EXIF-SECRET"))
        val xmp = riffChunk("XMP ", ascii("<x:xmpmeta/>"))
        val vp8 = riffChunk("VP8 ", ascii("LOSSY-BITS"))
        val src = riff(bytes(vp8x, iccp, exif, xmp, vp8))

        val out = ExifEraser.stripWebp(src)!!
        val expectedVp8x = riffChunk("VP8X", byteArrayOf(0x20) + ByteArray(9))
        val expected = riff(bytes(expectedVp8x, iccp, vp8))
        assertArrayEquals(expected, out)
        // RIFF container size = total length - 8.
        assertEquals(out.size - 8, int32le(out, 4))
        val s = String(out, Charsets.ISO_8859_1)
        assertFalse(s.contains("EXIF"))
        assertFalse(s.contains("XMP "))
        assertFalse(s.contains("SECRET"))
        assertTrue(s.contains("ICCP"))
        assertTrue(s.contains("VP8 "))
        // Payload byte 0 of VP8X sits at 12 (RIFF/WEBP header) + 8 (chunk header) = 20.
        assertEquals(0x20, out[20].toInt() and 0xFF)
    }

    @Test
    fun webp_withoutMetadataIsUnchanged() {
        val src = riff(bytes(riffChunk("VP8 ", ascii("LOSSY-BITS"))))
        val out = ExifEraser.stripWebp(src)!!
        assertTrue(out.contentEquals(src))
    }

    @Test
    fun webp_rejectsNonWebp() {
        assertNull(ExifEraser.stripWebp(ascii("RIFF\u0000\u0000\u0000\u0000WAVEfmt ")))
        assertNull(ExifEraser.stripWebp(ascii("not a webp")))
    }
}
