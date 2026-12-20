package org.iosclone.keyboard.settings.ui

import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/**
 * Shared live backdrop layer that captures scrollable app content (outside the floating dock)
 * so floating Liquid Glass surfaces blur and refract the exact pixels scrolling beneath them.
 */
@Stable
class LiquidBackdropState internal constructor(val layer: GraphicsLayer) {
    internal var sourceOriginInRoot: Offset = Offset.Zero
    @Volatile internal var hasRecorded: Boolean = false
    @Volatile internal var isRecording: Boolean = false
}

@Composable
fun rememberLiquidBackdropState(): LiquidBackdropState {
    val layer = rememberGraphicsLayer()
    return remember(layer) { LiquidBackdropState(layer) }
}

/**
 * Records the decorated subtree (ambient orbs + scrolling pages) into [state] every frame
 * so sibling Liquid Glass overlays can sample and blur it without recursive self-drawing.
 */
fun Modifier.liquidBackdropSource(state: LiquidBackdropState): Modifier = this
    .onGloballyPositioned { coords ->
        state.sourceOriginInRoot = coords.positionInRoot()
    }
    .drawWithContent {
        if (size.width <= 0f || size.height <= 0f || state.isRecording) {
            drawContent()
            return@drawWithContent
        }
        state.isRecording = true
        val recordedOk = try {
            state.layer.record {
                this@drawWithContent.drawContent()
            }
            state.hasRecorded = true
            true
        } catch (_: Throwable) {
            state.hasRecorded = false
            false
        } finally {
            state.isRecording = false
        }
        if (recordedOk && state.layer.size.width > 0 && state.layer.size.height > 0) {
            try {
                drawLayer(state.layer)
            } catch (_: Throwable) {
                drawContent()
            }
        } else {
            drawContent()
        }
    }

/**
 * Authentic Apple-inspired Liquid Glass surface:
 * - On Android 12+ (API 31+): blurs the live recorded [backdrop] layer beneath this exact
 *   screen region with subtle vibrancy boost and oversized edge bleed (zero dark edge clamping).
 * - On Android 8–11 (API 26–30): gracefully falls back to rich translucent frosted layering.
 * - Top specular highlight arc, bottom lavender caustic glow, and crisp glass hairline rim.
 */
@Composable
fun LiquidGlassLensBox(
    backdrop: LiquidBackdropState?,
    shape: Shape,
    dark: Boolean,
    scrollTickProvider: () -> Int = { 0 },
    modifier: Modifier = Modifier,
    blurRadius: Dp = 26.dp,
    tintAlphaLight: Float = 0.36f,
    tintAlphaDark: Float = 0.44f,
    saturation: Float = 1.42f,
    content: @Composable BoxScope.() -> Unit
) {
    val density = LocalDensity.current
    val blurPx = with(density) { blurRadius.toPx() }.coerceAtLeast(1f)
    val bleedPx = with(density) { (blurRadius * 1.15f).toPx() }.roundToInt().coerceAtLeast(0)
    var selfOrigin by remember { mutableStateOf(Offset.Zero) }
    var posTick by remember { mutableIntStateOf(0) }

    val glassRenderEffect = remember(blurPx, saturation) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            try {
                val blur = RenderEffect.createBlurEffect(
                    blurPx,
                    blurPx,
                    Shader.TileMode.CLAMP
                )
                val satMatrix = ColorMatrix().apply { setSaturation(saturation) }
                val vibrancy = RenderEffect.createColorFilterEffect(
                    ColorMatrixColorFilter(satMatrix),
                    blur
                )
                vibrancy.asComposeRenderEffect()
            } catch (_: Throwable) {
                null
            }
        } else {
            null
        }
    }

    val useLiveBlur = backdrop != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && glassRenderEffect != null
    val resolvedLightAlpha = if (useLiveBlur) tintAlphaLight else 0.88f
    val resolvedDarkAlpha = if (useLiveBlur) tintAlphaDark else 0.86f

    val topTint by animateColorAsState(
        targetValue = if (dark) Color(0xFF1F1F2E).copy(alpha = resolvedDarkAlpha + 0.08f)
        else Color.White.copy(alpha = resolvedLightAlpha + 0.14f),
        animationSpec = LiquidMotion.ThemeColor,
        label = "liquidTopTint"
    )
    val bottomTint by animateColorAsState(
        targetValue = if (dark) Color(0xFF12121B).copy(alpha = resolvedDarkAlpha)
        else Color(0xFFF4F3FB).copy(alpha = resolvedLightAlpha),
        animationSpec = LiquidMotion.ThemeColor,
        label = "liquidBottomTint"
    )
    val rimTop by animateColorAsState(
        targetValue = if (dark) Color(0x66FFFFFF) else Color(0xF5FFFFFF),
        animationSpec = LiquidMotion.ThemeColor,
        label = "liquidRimTop"
    )
    val rimBottom by animateColorAsState(
        targetValue = if (dark) Color(0x28B8B0FF) else Color(0x88DCD8F8),
        animationSpec = LiquidMotion.ThemeColor,
        label = "liquidRimBottom"
    )
    val caustic by animateColorAsState(
        targetValue = if (dark) Color(0x269F96FF) else Color(0x24B8B0F8),
        animationSpec = LiquidMotion.ThemeColor,
        label = "liquidCaustic"
    )

    Box(
        modifier = modifier
            .onGloballyPositioned { coords ->
                val p = coords.positionInRoot()
                if (p != selfOrigin) {
                    selfOrigin = p
                    posTick++
                }
            }
            .clip(shape)
    ) {
        // Layer 1: Live blurred & refracted copy of the scrolling content directly behind this glass element
        if (useLiveBlur && backdrop != null) {
            Spacer(
                modifier = Modifier
                    .matchParentSize()
                    .layout { measurable, constraints ->
                        val baseW = if (constraints.hasBoundedWidth) constraints.maxWidth else constraints.minWidth
                        val baseH = if (constraints.hasBoundedHeight) constraints.maxHeight else constraints.minHeight
                        val placeable = measurable.measure(
                            Constraints.fixed(
                                width = (baseW + bleedPx * 2).coerceAtLeast(0),
                                height = (baseH + bleedPx * 2).coerceAtLeast(0)
                            )
                        )
                        layout(baseW, baseH) {
                            placeable.place(-bleedPx, -bleedPx)
                        }
                    }
                    .graphicsLayer {
                        renderEffect = glassRenderEffect
                        // Tiny optical lens magnification along the glass body
                        scaleX = 1.02f
                        scaleY = 1.02f
                    }
                    .drawBehind {
                        // Read scroll/position/theme ticks strictly in draw phase for zero-recomposition 60/120 FPS blur
                        val _scroll = scrollTickProvider()
                        val _pos = posTick
                        val _dark = dark
                        if (_scroll >= 0 && _pos >= 0 && (_dark || !_dark)) {
                            if (backdrop.hasRecorded && !backdrop.isRecording &&
                                backdrop.layer.size.width > 0 && backdrop.layer.size.height > 0
                            ) {
                                val relX = selfOrigin.x - backdrop.sourceOriginInRoot.x - bleedPx
                                val relY = selfOrigin.y - backdrop.sourceOriginInRoot.y - bleedPx
                                translate(left = -relX, top = -relY) {
                                    runCatching { drawLayer(backdrop.layer) }
                                }
                            }
                        }
                    }
            )
        }

        // Layer 2: Translucent liquid glass tint + curved specular highlight + lavender caustic sheen
        Spacer(
            modifier = Modifier
                .matchParentSize()
                .background(Brush.verticalGradient(listOf(topTint, bottomTint)))
        )
        Canvas(modifier = Modifier.matchParentSize()) {
            // Top curved glass reflection band
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = if (dark) 0.16f else 0.42f),
                        Color.Transparent
                    ),
                    startY = 0f,
                    endY = size.height * 0.44f
                ),
                size = size
            )
            // Subtle bottom caustic glow mimicking refracted light pooling at the bottom rim
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.Transparent, caustic),
                    startY = size.height * 0.56f,
                    endY = size.height
                ),
                size = size
            )
        }

        // Layer 3: Sharp content rendered above the glass (never blurred)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .border(
                    width = 1.dp,
                    brush = Brush.verticalGradient(listOf(rimTop, rimBottom)),
                    shape = shape
                ),
            content = content
        )
    }
}
