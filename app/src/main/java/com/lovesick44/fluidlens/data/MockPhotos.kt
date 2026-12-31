package com.lovesick44.fluidlens.data

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import com.lovesick44.fluidlens.theme.averageColors
import java.time.LocalDate

/**
 * Procedural "photos": each is a small set of gradient stops and organic blobs, so the gallery has
 * rich colour for the glass to refract without shipping bitmaps.
 */
data class MockPhoto(
    val id: Int,
    val title: String,
    val date: LocalDate,
    val album: String,
    val palette: List<Color>,
    val wide: Boolean = false
) {
    val monthKey: String get() = "%04d-%02d".format(date.year, date.monthValue)
    val monthLabel: String get() = date.month.name.lowercase().replaceFirstChar { it.uppercase() } + " " + date.year
    val average: Color get() = averageColors(palette)
}

private fun c(hex: Long) = Color(hex)

val MockAlbums = listOf("Coastline", "Night Bloom", "Terracotta", "Moss & Rain", "Paper Skies")

val MockPhotos: List<MockPhoto> = listOf(
    MockPhoto(1, "Morning haze", LocalDate.of(2026, 12, 28), "Coastline", listOf(c(0xFFF6D7B0), c(0xFFE9A178), c(0xFF7BA7C9), c(0xFF2F5D7C))),
    MockPhoto(2, "Salt flats", LocalDate.of(2026, 12, 24), "Coastline", listOf(c(0xFFF3EDE2), c(0xFFC9DCE6), c(0xFF8FB3C9), c(0xFF5E7F96))),
    MockPhoto(3, "Low tide", LocalDate.of(2026, 12, 21), "Coastline", listOf(c(0xFFD9E8E3), c(0xFF8FC1B5), c(0xFF3E7C77), c(0xFF1E3F44))),
    MockPhoto(4, "Tangerine dusk", LocalDate.of(2026, 12, 17), "Coastline", listOf(c(0xFFFFC48B), c(0xFFF27A4A), c(0xFFB23A48), c(0xFF4A1E3C))),
    MockPhoto(5, "Blue hour pier", LocalDate.of(2026, 12, 12), "Night Bloom", listOf(c(0xFF9BB8E8), c(0xFF4B6CB7), c(0xFF27356B), c(0xFF121531))),
    MockPhoto(6, "Neon rain", LocalDate.of(2026, 12, 9), "Night Bloom", listOf(c(0xFFFF7AD9), c(0xFF8A5CF6), c(0xFF2A1B5E), c(0xFF0E0A24))),
    MockPhoto(7, "Lantern street", LocalDate.of(2026, 12, 4), "Night Bloom", listOf(c(0xFFFFD9A0), c(0xFFE08A3C), c(0xFF5C3324), c(0xFF1A1210))),
    MockPhoto(8, "Midnight pool", LocalDate.of(2026, 11, 29), "Night Bloom", listOf(c(0xFF7FE3E0), c(0xFF2B8A9E), c(0xFF16324F), c(0xFF0A1626))),
    MockPhoto(9, "Clay pots", LocalDate.of(2026, 11, 25), "Terracotta", listOf(c(0xFFF2C6A0), c(0xFFD9885B), c(0xFFA24E2C), c(0xFF5C2A1A))),
    MockPhoto(10, "Adobe wall", LocalDate.of(2026, 11, 20), "Terracotta", listOf(c(0xFFF7E3CE), c(0xFFE4B48C), c(0xFFC77B52), c(0xFF7E4429))),
    MockPhoto(11, "Market spice", LocalDate.of(2026, 11, 16), "Terracotta", listOf(c(0xFFF6D36B), c(0xFFE08D2F), c(0xFFB33A2B), c(0xFF6B1F1A))),
    MockPhoto(12, "Fern after rain", LocalDate.of(2026, 11, 11), "Moss & Rain", listOf(c(0xFFE3F0C8), c(0xFF9CC27A), c(0xFF4E7D4A), c(0xFF21402E))),
    MockPhoto(13, "Moss stone", LocalDate.of(2026, 11, 7), "Moss & Rain", listOf(c(0xFFCBD8B6), c(0xFF7E9A6C), c(0xFF445C41), c(0xFF1D2A20))),
    MockPhoto(14, "Pine fog", LocalDate.of(2026, 11, 2), "Moss & Rain", listOf(c(0xFFDDE6DC), c(0xFF9BB0A0), c(0xFF56705F), c(0xFF2A3A33))),
    MockPhoto(15, "Wet leaves", LocalDate.of(2026, 10, 28), "Moss & Rain", listOf(c(0xFFE9F2D9), c(0xFFA8C98B), c(0xFF3D6B4F), c(0xFF173325))),
    MockPhoto(16, "Folded paper", LocalDate.of(2026, 10, 23), "Paper Skies", listOf(c(0xFFFBF7F1), c(0xFFE7DED2), c(0xFFC4B8AA), c(0xFF8F8478))),
    MockPhoto(17, "Cloud study", LocalDate.of(2026, 10, 18), "Paper Skies", listOf(c(0xFFF4F7FB), c(0xFFD5E1EE), c(0xFFA8BFD8), c(0xFF6F8CAE))),
    MockPhoto(18, "Warm linen", LocalDate.of(2026, 10, 14), "Paper Skies", listOf(c(0xFFFFF1DE), c(0xFFF0D3AE), c(0xFFD0A77C), c(0xFF9A7650))),
    MockPhoto(19, "Blush sky", LocalDate.of(2026, 10, 9), "Paper Skies", listOf(c(0xFFFFE4EC), c(0xFFF6B8CC), c(0xFFC889B0), c(0xFF7C5C8F))),
    MockPhoto(20, "Harbour lights", LocalDate.of(2026, 10, 3), "Coastline", listOf(c(0xFFCBE7F2), c(0xFF77B5D1), c(0xFF356C8F), c(0xFF17324A))),
    MockPhoto(21, "Apricot field", LocalDate.of(2026, 9, 27), "Terracotta", listOf(c(0xFFFFE9BD), c(0xFFF6BC6A), c(0xFFD9823C), c(0xFF8A4A27))),
    MockPhoto(22, "Deep fern", LocalDate.of(2026, 9, 19), "Moss & Rain", listOf(c(0xFFB8D8B0), c(0xFF5E9A74), c(0xFF2C5C48), c(0xFF12261F))),
    MockPhoto(23, "Rose neon", LocalDate.of(2026, 9, 12), "Night Bloom", listOf(c(0xFFFFB4C8), c(0xFFE2557E), c(0xFF7A2450), c(0xFF2A0E24))),
    MockPhoto(24, "First light", LocalDate.of(2026, 9, 5), "Coastline", listOf(c(0xFFFFF0D2), c(0xFFF9C98A), c(0xFFE98B6B), c(0xFF7C4E63)))
)

/** Palette brush for a photo tile. */
fun MockPhoto.brush(): Brush = Brush.linearGradient(
    colors = palette,
    start = Offset(0f, 0f),
    end = Offset(1000f, 1400f)
)

/** Draws the procedural photo filling the current DrawScope: gradient plus soft blobs seeded by id. */
fun DrawScope.drawMockPhoto(photo: MockPhoto) {
    val w = size.width
    val h = size.height
    drawRect(brush = Brush.linearGradient(photo.palette, Offset(0f, 0f), Offset(w, h)))
    val seed = photo.id * 9301 + 49297
    for (i in 0..2) {
        val fx = (((seed * (i + 3)) % 1000) / 1000f)
        val fy = (((seed * (i + 7)) % 1000) / 1000f)
        val col = photo.palette[(i + 1) % photo.palette.size]
        val radius = maxOf(w, h) * (0.34f + 0.1f * i)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(col.copy(alpha = 0.55f), Color.Transparent),
                center = Offset(w * fx, h * fy),
                radius = radius
            ),
            radius = radius,
            center = Offset(w * fx, h * fy)
        )
    }
}

/** A mock "video": a procedural photo doubles as the poster, plus a pretend duration. */
data class MockVideo(val id: Int, val title: String, val photo: MockPhoto, val durationSec: Int) {
    val durationLabel: String get() = formatDuration(durationSec)
}

/** Formats seconds as m:ss. */
fun formatDuration(totalSec: Int): String {
    val s = totalSec.coerceAtLeast(0)
    return (s / 60).toString() + ":" + (s % 60).toString().padStart(2, '0')
}

val MockVideos: List<MockVideo> = listOf(
    MockVideo(1, "Tangerine dusk", MockPhotos[3], 34),
    MockVideo(2, "Neon rain walk", MockPhotos[5], 52),
    MockVideo(3, "Midnight pool", MockPhotos[7], 21),
    MockVideo(4, "Fern after rain", MockPhotos[11], 46),
    MockVideo(5, "First light timelapse", MockPhotos[23], 28)
)

/** A single warm-to-cool brush built from many photos, used as the scene behind glass chrome. */
fun sceneBrush(photos: List<MockPhoto>): Brush {
    val cols = photos.flatMap { it.palette }.ifEmpty { listOf(Color(0xFFF2F0EC), Color(0xFFE6E1D8)) }
    val step = maxOf(1, cols.size / 8)
    return Brush.linearGradient(
        colors = cols.filterIndexed { i, _ -> i % step == 0 },
        start = Offset(0f, 0f),
        end = Offset(1200f, 2400f)
    )
}
