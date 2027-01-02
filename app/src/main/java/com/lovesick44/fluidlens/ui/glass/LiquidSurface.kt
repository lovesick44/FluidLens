@file:OptIn(ExperimentalFoundationApi::class)

package com.lovesick44.fluidlens.ui.glass

import android.graphics.BlurMaskFilter
import android.graphics.Paint as AndroidPaint
import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader as AndroidShader
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RenderEffect as ComposeRenderEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.lovesick44.fluidlens.theme.FluidColors
import com.lovesick44.fluidlens.theme.FluidMotion
import com.lovesick44.fluidlens.theme.GlassQuality
import com.lovesick44.fluidlens.theme.GlassSpec
import com.lovesick44.fluidlens.theme.LocalFluidColors
import com.lovesick44.fluidlens.theme.LocalGlassSpec
import com.lovesick44.fluidlens.theme.shiftHue
import com.lovesick44.fluidlens.theme.toGlassLight

/**
 * AGSL refraction field. The content layer is sampled at a coordinate offset as a function of
 * distance from the superellipse edge: centre stays undistorted, edges bend outward like a lens.
 * R/G/B are sampled at slightly different offsets (chromatic dispersion).
 */
const val REFRACT_AGSL: String = """
uniform shader content;
uniform float2 resolution;
uniform float strength;
uniform float dispersion;
uniform float exponent;

half4 main(float2 coord) {
    float2 halfRes = resolution * 0.5;
    float2 safe = max(halfRes, float2(1.0, 1.0));
    float2 p = (coord - halfRes) / safe;
    float2 ap = abs(p);
    float d = pow(ap.x, exponent) + pow(ap.y, exponent);
    float edge = smoothstep(0.58, 1.12, d);
    float gx = sign(p.x) * pow(ap.x, exponent - 1.0);
    float gy = sign(p.y) * pow(ap.y, exponent - 1.0);
    float2 g = float2(gx, gy);
    float gl = max(length(g), 0.0001);
    float2 dir = g / gl;
    float2 bend = -dir * edge * strength;
    float2 cR = coord + bend * (1.0 - dispersion);
    float2 cG = coord + bend;
    float2 cB = coord + bend * (1.0 + dispersion);
    half4 base = content.eval(cG);
    half r = content.eval(cR).r;
    half b = content.eval(cB).b;
    return half4(r, base.g, b, base.a);
}
"""

/** A backdrop is drawn in the glass element's local draw scope, given the element's root position. */
typealias BackdropDraw = DrawScope.(rootOffset: Offset) -> Unit

/**
 * Whether glass samples its backdrop at screen (root) coordinates. Static chrome wants that so a
 * pill refracts the scene where it actually sits. Scroll containers provide false around their
 * content: glass that scrolls then keeps its backdrop in local coordinates, so the AGSL lens and
 * blur are not re-run for every moving pill on every scroll frame.
 */
val LocalBackdropAnchored = staticCompositionLocalOf { true }

/** Draws [brush] as a full-screen scene so a glass element refracts what is actually behind it. */
fun sceneBackdrop(brush: Brush): BackdropDraw = { rootOffset ->
    translate(left = -rootOffset.x, top = -rootOffset.y) {
        drawRect(brush = brush, topLeft = Offset.Zero, size = Size(6000f, 6000f))
    }
}

/**
 * The one glass primitive. Layers, bottom to top:
 *  1. content-tinted soft shadow (avg colour at 8%, 24dp blur, 12dp y-offset) — skipped for small controls
 *  2. backdrop AGSL refraction: graphicsLayer.renderEffect = RuntimeShader lens (+ optional blur)
 *  3. milk veil (white 8.7% light / black 13% dark)
 *  4. optional tonal fill for controls, kept below the rim and content
 *  5. 1.5dp prismatic rim (warm edge / cool edge, hue derived from the content average) + 8% specular
 *  6. content
 * Press feedback is deformation (radius overshoot +2dp, scale 0.97, spring 0.6/400), never a ripple.
 */
@Composable
fun LiquidSurface(
    modifier: Modifier = Modifier,
    radius: Dp = 28.dp,
    spec: GlassSpec = LocalGlassSpec.current,
    backdrop: BackdropDraw? = null,
    contentAverage: Color = LocalFluidColors.current.rimBase,
    surfaceTint: Color? = null,
    refractionBoost: Dp = 0.dp,
    castShadow: Boolean = true,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = NoPadding,
    highlightTilt: Offset = Offset.Zero,
    /** Anchor the synthetic backdrop to screen coordinates (see [LocalBackdropAnchored]). */
    anchorToRoot: Boolean = LocalBackdropAnchored.current,
    /** Superellipse exponent for this surface's outline: 4.5 squircle (default), 2 = exact circle. */
    exponent: Float = spec.exponent,
    /** When true (default) a surface whose radius reaches half its shorter side is drawn as a true
     *  pill or circle (exponent 2) instead of a superellipse. The bottom dock opts out. */
    pillCaps: Boolean = true,
    content: @Composable BoxScope.() -> Unit
) {
    val colors: FluidColors = LocalFluidColors.current
    val density = LocalDensity.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val radiusAnim by animateDpAsState(
        targetValue = if (pressed) radius + 2.dp else radius,
        animationSpec = FluidMotion.press(),
        label = "liquidRadius"
    )
    val scaleAnim by animateFloatAsState(
        targetValue = if (pressed) 0.97f else 1f,
        animationSpec = FluidMotion.press(),
        label = "liquidScale"
    )
    var rootOffset by remember { mutableStateOf(Offset.Zero) }
    var boxSize by remember { mutableStateOf(IntSize.Zero) }
    // Pill / circle caps: radius at half the shorter side is a true capsule (or an exact circle on
    // a square button), never a boxy squircle; larger cards keep the superellipse outline.
    val pillShape = pillCaps && boxSize.width > 0 && boxSize.height > 0 &&
        with(density) { radius.toPx() } >= minOf(boxSize.width, boxSize.height) / 2f - 0.5f
    val shapeExponent = if (pillShape) 2f else exponent

    // Every liquid surface has a real scene to refract. Screens may provide a media-derived
    // backdrop; controls without one use the current theme's quiet scene gradient.
    val fallbackBackdrop = remember(colors.backdrop, colors.backdropDeep) {
        sceneBackdrop(Brush.verticalGradient(listOf(colors.backdrop, colors.backdropDeep)))
    }
    val surfaceBackdrop = backdrop ?: fallbackBackdrop
    // Interactive glass gets a quiet theme-toned base by default; selected controls can override it.
    val resolvedSurfaceTint = surfaceTint ?: if (onClick != null || onLongClick != null) {
        colors.backdropDeep.copy(alpha = 0.58f)
    } else {
        null
    }
    val shader = remember(spec.shaderEnabled) {
        if (!spec.shaderEnabled) null else runCatching { RuntimeShader(REFRACT_AGSL) }.getOrNull()
    }

    val blurPx = with(density) { if (spec.quality.blurAllowed) spec.blur.toPx() else 0f }
    val strengthPx = with(density) {
        (spec.refraction.value * spec.quality.refractionScale + refractionBoost.value * spec.quality.refractionScale) * this.density
    }
    val dispersionValue = spec.dispersion * spec.quality.dispersionScale

    // The RenderEffect is rebuilt only when the shader, blur or quality change. It does not
    // depend on the layer size (the lens reads its size from the shader uniforms while drawing),
    // so the first layout pass no longer rebuilds the effect and pops the glass on frame one.
    val effect: ComposeRenderEffect? = remember(shader, spec.shaderEnabled, blurPx) {
        if (shader == null || !spec.shaderEnabled) {
            null
        } else {
            runCatching {
                val lens = RenderEffect.createRuntimeShaderEffect(shader, "content")
                val chained = if (blurPx > 0f) {
                    RenderEffect.createChainEffect(
                        lens,
                        RenderEffect.createBlurEffect(blurPx, blurPx, AndroidShader.TileMode.CLAMP)
                    )
                } else lens
                chained.asComposeRenderEffect()
            }.getOrNull()
        }
    }

    val clickModifier = if (onClick != null || onLongClick != null) {
        Modifier.combinedClickable(
            interactionSource = interaction,
            indication = null,
            onClick = { onClick?.invoke() },
            onLongClick = onLongClick?.let { cb -> { cb() } }
        )
    } else Modifier

    Box(
        modifier = modifier
            .onGloballyPositioned {
                if (!anchorToRoot) return@onGloballyPositioned
                val p = it.positionInRoot()
                // Only publish a moved offset: the value is read in draw, and re-assigning the
                // same Offset on every scroll frame would invalidate every surface needlessly.
                // Inside scroll content anchorToRoot is false, so the backdrop stays local and
                // its AGSL lens is never re-evaluated just because the surface scrolled.
                if (p != rootOffset) rootOffset = p
            }
            .onSizeChanged { boxSize = it }
            .graphicsLayer {
                scaleX = scaleAnim
                scaleY = scaleAnim
            }
            .then(clickModifier)
            .drawWithCache {
                // Shadow path + paint are built once per (size, radius, exponent, tint) change
                // instead of allocating a Path, Paint and BlurMaskFilter on every single draw.
                if (!castShadow || spec.shadowAlpha <= 0f) return@drawWithCache onDrawBehind { }
                val shadowPath = squirclePath(size, radiusAnim.toPx(), shapeExponent).apply {
                    translate(Offset(0f, spec.shadowOffsetY.toPx()))
                }
                val shadowPaint = AndroidPaint().apply {
                    isAntiAlias = true
                    color = contentAverage.copy(alpha = spec.shadowAlpha).toArgb()
                    maskFilter = BlurMaskFilter(spec.shadowBlur.toPx(), BlurMaskFilter.Blur.NORMAL)
                }
                onDrawBehind {
                    drawIntoCanvas { canvas ->
                        canvas.nativeCanvas.drawPath(shadowPath.asAndroidPath(), shadowPaint)
                    }
                }
            }
    ) {
        // 2. refracted backdrop
        Box(
            Modifier
                .matchParentSize()
                .squircle(radiusAnim, shapeExponent)
                .graphicsLayer {
                    if (effect != null && shader != null) {
                        runCatching {
                            shader.setFloatUniform("resolution", boxSize.width.toFloat(), boxSize.height.toFloat())
                            shader.setFloatUniform("strength", strengthPx)
                            shader.setFloatUniform("dispersion", dispersionValue)
                            shader.setFloatUniform("exponent", shapeExponent)
                        }
                    }
                    renderEffect = effect
                }
        ) {
            Canvas(Modifier.matchParentSize()) {
                surfaceBackdrop(if (anchorToRoot) rootOffset else Offset.Zero)
            }
        }
        // 3. milk veil
        val veil = if (colors.dark) Color.Black.copy(alpha = spec.tintDark) else Color.White.copy(alpha = spec.tintLight)
        Box(Modifier.matchParentSize().squircle(radiusAnim, shapeExponent).background(veil))
        // 4. Controls can use a stable tonal fill without replacing the refracted glass beneath it.
        if (resolvedSurfaceTint != null) {
            Box(Modifier.matchParentSize().squircle(radiusAnim, shapeExponent).background(resolvedSurfaceTint))
        }
        // 5. rim + specular highlight (under content so labels stay crisp). Path, gradient brushes
        // and stroke are built once per (size, radius, exponent, tint, spec) in drawWithCache
        // instead of allocating them on every frame of every animated surface.
        Box(
            Modifier
                .matchParentSize()
                .squircle(radiusAnim, shapeExponent)
                .drawWithCache {
                    val path = squirclePath(size, radiusAnim.toPx(), shapeExponent)
                    val light = contentAverage.toGlassLight()
                    val warm = light.shiftHue(26f, satur = 1.25f, value = 1.04f)
                    val cool = light.shiftHue(-34f, satur = 1.2f, value = 0.98f)
                    val rim = Brush.linearGradient(
                        colors = listOf(warm.copy(alpha = 0.85f), Color.White.copy(alpha = 0.22f), cool.copy(alpha = 0.88f)),
                        start = Offset.Zero,
                        end = Offset(size.width, size.height)
                    )
                    val rimStroke = Stroke(width = spec.rimWidth.toPx(), cap = StrokeCap.Round)
                    val highlight = if (spec.highlightAlpha > 0f) {
                        Brush.radialGradient(
                            colors = listOf(Color.White.copy(alpha = spec.highlightAlpha), Color.Transparent),
                            center = Offset(
                                x = size.width * 0.26f + highlightTilt.x * 0.35f,
                                y = size.height * 0.08f + highlightTilt.y * 0.35f
                            ),
                            radius = maxOf(size.width, size.height) * 0.72f
                        )
                    } else null
                    onDrawBehind {
                        drawPath(path, rim, style = rimStroke)
                        if (highlight != null) drawRect(brush = highlight)
                    }
                }
        )
        // 6. content. Wrap-content (not matchParentSize) so a surface constrained only by height
        // still sizes itself to its content's intrinsic width; fixed-size callers are unaffected.
        Box(Modifier.padding(contentPadding), content = content)
    }
}

/** Rim (warm edge / cool edge, hue shifted from content average) + top-left specular highlight. */
fun DrawScope.drawLiquidOverlay(
    radiusPx: Float,
    exponent: Float,
    avg: Color,
    spec: GlassSpec,
    tilt: Offset = Offset.Zero
) {
    val path = squirclePath(size, radiusPx, exponent)
    val light = avg.toGlassLight()
    val warm = light.shiftHue(26f, satur = 1.25f, value = 1.04f)
    val cool = light.shiftHue(-34f, satur = 1.2f, value = 0.98f)
    val rim = Brush.linearGradient(
        colors = listOf(warm.copy(alpha = 0.85f), Color.White.copy(alpha = 0.22f), cool.copy(alpha = 0.88f)),
        start = Offset.Zero,
        end = Offset(size.width, size.height)
    )
    drawPath(path, rim, style = Stroke(width = spec.rimWidth.toPx(), cap = StrokeCap.Round))
    val center = Offset(
        x = size.width * 0.26f + tilt.x * 0.35f,
        y = size.height * 0.08f + tilt.y * 0.35f
    )
    if (spec.highlightAlpha > 0f) {
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(Color.White.copy(alpha = spec.highlightAlpha), Color.Transparent),
                center = center,
                radius = maxOf(size.width, size.height) * 0.72f
            )
        )
    }
}

/** Low-end helper: keep the AGSL lens but reduce its strength and skip the expensive blur. */
fun GlassSpec.dialed(quality: GlassQuality): GlassSpec = copy(
    quality = quality,
    shaderEnabled = true
)
