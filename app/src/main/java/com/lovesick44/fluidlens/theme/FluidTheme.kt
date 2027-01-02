package com.lovesick44.fluidlens.theme

import android.graphics.Color as AndroidColor
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Light is the hero: warm neutral backdrop, milk glass, photos bleed colour. Dark is a derivation. */
@Immutable
data class FluidColors(
    val backdrop: Color,
    val backdropDeep: Color,
    val ink: Color,
    val inkSoft: Color,
    val rimBase: Color,
    val scrim: Color,
    val dark: Boolean,
    /** Text / glyph drawn on top of [ink] fills (dark discs, primary pills). */
    val onInk: Color = Color(0xFFF8F6F2),
    /** Selected controls stay dark and distinct in both themes. */
    val controlFill: Color = Color(0xFF1D1B18),
    val onControlFill: Color = Color(0xFFF8F6F2),
    /** Positive status dot (permissions granted, checks). */
    val success: Color = Color(0xFF3E9B55),
    /** Full-bleed video player backdrop behind the clip (always dark, whatever the UI theme). */
    val videoBackdrop: Color = Color(0xFF0B0A09)
)

val LightFluidColors = FluidColors(
    backdrop = Color(0xFFF2F0EC),
    backdropDeep = Color(0xFFE6E1D8),
    ink = Color(0xFF1D1B18),
    // 0.68 over the light surfaces reads 5.4-5.9:1 (WCAG AA needs 4.5:1); 0.58 was only ~4.1:1.
    inkSoft = Color(0xFF1D1B18).copy(alpha = 0.68f),
    rimBase = Color(0xFFB8AFA2),
    scrim = Color(0x331D1B18),
    dark = false
)

val DarkFluidColors = FluidColors(
    backdrop = Color(0xFF111318),
    backdropDeep = Color(0xFF1C1F25),
    ink = Color(0xFFF2F0EA),
    inkSoft = Color(0xFFC8C6C1),
    rimBase = Color(0xFF929BA8),
    scrim = Color(0x99000000),
    dark = true,
    onInk = Color(0xFF17191D),
    controlFill = Color(0xFF373C45),
    onControlFill = Color(0xFFF8F6F2),
    success = Color(0xFF77D5A1)
)

val LocalFluidColors = staticCompositionLocalOf { LightFluidColors }

/** Motion tokens. No decelerate interpolators anywhere; everything is a custom spring. */
object FluidMotion {
    const val DAMP_STANDARD = 0.65f
    const val STIFF_STANDARD = 350f
    const val DAMP_PRESS = 0.6f
    const val STIFF_PRESS = 400f
    const val DAMP_POUR = 0.72f
    const val STIFF_POUR = 260f
    const val DAMP_POP = 0.36f
    const val STIFF_POP = 1500f

    fun <T> standard(): SpringSpec<T> = spring(dampingRatio = DAMP_STANDARD, stiffness = STIFF_STANDARD)
    fun <T> press(): SpringSpec<T> = spring(dampingRatio = DAMP_PRESS, stiffness = STIFF_PRESS)
    fun <T> pour(): SpringSpec<T> = spring(dampingRatio = DAMP_POUR, stiffness = STIFF_POUR)

    /** Quick overshoot for glyph / toggle pops (the old ad-hoc 0.34-0.38 / medium spring). */
    fun <T> pop(): SpringSpec<T> = spring(dampingRatio = DAMP_POP, stiffness = STIFF_POP)
}

/** Render quality presets; every preset keeps the AGSL lens, with lower GPU cost at Low. */
enum class GlassQuality(val refractionScale: Float, val blurAllowed: Boolean, val dispersionScale: Float) {
    LOW(0.35f, false, 0.4f),
    MEDIUM(0.7f, true, 0.7f),
    HIGH(1f, true, 1f)
}

/**
 * The glass material spec. Every LiquidSurface reads this (or a local override).
 * Tint is a white/black veil over the refracted backdrop; colour never hardcoded beyond the veil.
 */
@Immutable
data class GlassSpec(
    val blur: Dp = 22.dp,
    val refraction: Dp = 16.dp,
    val dispersion: Float = 0.09f,
    val exponent: Float = 4.5f,
    val rimWidth: Dp = 1.5.dp,
    val tintLight: Float = 0.087f,
    val tintDark: Float = 0.13f,
    val highlightAlpha: Float = 0.08f,
    val shadowAlpha: Float = 0.08f,
    val shadowBlur: Dp = 24.dp,
    val shadowOffsetY: Dp = 12.dp,
    val quality: GlassQuality = GlassQuality.HIGH,
    val shaderEnabled: Boolean = true
) {
    val refractionPxScale: Float get() = refraction.value * quality.refractionScale
}

val DefaultGlassSpec = GlassSpec()

val LocalGlassSpec = staticCompositionLocalOf { DefaultGlassSpec }

fun GlassSpec.withQuality(q: GlassQuality): GlassSpec = copy(quality = q, shaderEnabled = true)

/** Shifts a colour along the hue wheel (degrees) keeping saturation/value. */
fun Color.shiftHue(degrees: Float, satur: Float = 1f, value: Float = 1f): Color {
    val hsv = FloatArray(3)
    AndroidColor.colorToHSV(toArgb(), hsv)
    hsv[0] = (hsv[0] + degrees + 360f) % 360f
    hsv[1] = (hsv[1] * satur).coerceIn(0f, 1f)
    hsv[2] = (hsv[2] * value).coerceIn(0f, 1f)
    return Color(AndroidColor.HSVToColor(hsv)).copy(alpha = alpha)
}

/**
 * Lifts a colour into a bright pastel for light glass scenes, or a muted dark tone for dark
 * glass scenes. Hue is kept and saturation is capped so real media colours stay calm.
 */
fun Color.toGlassLight(): Color {
    val hsv = FloatArray(3)
    AndroidColor.colorToHSV(toArgb(), hsv)
    hsv[1] = (hsv[1] * 0.55f).coerceAtMost(0.42f)
    hsv[2] = 0.80f + hsv[2] * 0.15f
    return Color(AndroidColor.HSVToColor(hsv)).copy(alpha = alpha)
}

/** Mutes a media colour into a dark, low-saturation scene behind dark-mode glass. */
fun Color.toGlassDark(): Color {
    val hsv = FloatArray(3)
    AndroidColor.colorToHSV(toArgb(), hsv)
    hsv[1] = (hsv[1] * 0.55f).coerceAtMost(0.42f)
    hsv[2] = 0.12f + hsv[2] * 0.2f
    return Color(AndroidColor.HSVToColor(hsv)).copy(alpha = alpha)
}

private fun Color.toArgb(): Int = android.graphics.Color.argb(
    (alpha * 255f + 0.5f).toInt(), (red * 255f + 0.5f).toInt(), (green * 255f + 0.5f).toInt(), (blue * 255f + 0.5f).toInt()
)

/** Average of a list of colours — how a glass rim learns what sits beneath it. */
fun averageColors(colors: List<Color>): Color {
    if (colors.isEmpty()) return Color(0xFFB8AFA2)
    var r = 0f; var g = 0f; var b = 0f
    for (c in colors) { r += c.red; g += c.green; b += c.blue }
    val n = colors.size.toFloat()
    return Color(r / n, g / n, b / n, 1f)
}

/**
 * Fluid Lens has an explicit in-app appearance choice. It does not follow system dark mode so
 * the selected look stays stable when the device setting changes.
 */
@Composable
fun FluidLensTheme(
    dark: Boolean = false,
    glass: GlassSpec = DefaultGlassSpec,
    content: @Composable () -> Unit
) {
    val fluid = if (dark) DarkFluidColors else LightFluidColors
    val scheme = if (dark) {
        darkColorScheme(
            primary = Color(0xFFD8B48E), onPrimary = Color(0xFF21180E),
            background = fluid.backdrop, onBackground = fluid.ink,
            surface = fluid.backdrop, onSurface = fluid.ink
        )
    } else {
        lightColorScheme(
            primary = Color(0xFF7A5C3E), onPrimary = Color(0xFFFFF8EF),
            background = fluid.backdrop, onBackground = fluid.ink,
            surface = fluid.backdrop, onSurface = fluid.ink
        )
    }
    CompositionLocalProvider(LocalFluidColors provides fluid, LocalGlassSpec provides glass) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}
