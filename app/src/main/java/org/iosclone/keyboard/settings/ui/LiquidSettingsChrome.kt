package org.iosclone.keyboard.settings.ui

import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import org.iosclone.keyboard.R
import org.iosclone.keyboard.i18n.tr
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Soft Liquid Glass lavender accent palette echoing both UI reference designs. */
val LiquidLavender = Color(0xFFCBC4F8)
val LiquidLavenderDeep = Color(0xFF7B6EF6)
val LiquidLavenderDark = Color(0xFF9F96FF)
val LiquidMintGreen = Color(0xFF34C759)
val LiquidSurfaceLight = Color(0xFFF3F3F8)
val LiquidSurfaceDark = Color(0xFF09090E)

/** Shared, restrained Apple-inspired spring and timing specs for consistent 60+ FPS motion. */
object LiquidMotion {
    val ThemeColor = tween<Color>(durationMillis = 360, easing = FastOutSlowInEasing)
    val CardSpring = spring<Float>(dampingRatio = 0.76f, stiffness = 360f)
    val PressSpring = spring<Float>(dampingRatio = 0.62f, stiffness = 560f)
    val IconBounceSpring = spring<Float>(dampingRatio = 0.56f, stiffness = 520f)
    val SwitchSpring = spring<Float>(dampingRatio = 0.58f, stiffness = 460f)
    val MorphSpring = spring<Float>(dampingRatio = 0.64f, stiffness = 360f)
}

/**
 * Airy liquid-glass ambient backdrop with smoothly animated diffused lavender, sky, and
 * pearl orbs so Light <-> Dark transitions melt like liquid glass on Android 8–16.
 */
@Composable
fun LiquidGlassAmbientBackdrop(dark: Boolean, modifier: Modifier = Modifier) {
    val base by animateColorAsState(if (dark) LiquidSurfaceDark else LiquidSurfaceLight, LiquidMotion.ThemeColor, label = "bgBase")
    val orb1 by animateColorAsState(if (dark) Color(0x454A3F9E) else Color(0x66D2CCFB), LiquidMotion.ThemeColor, label = "orb1")
    val orb2 by animateColorAsState(if (dark) Color(0x38205870) else Color(0x52D8ECFF), LiquidMotion.ThemeColor, label = "orb2")
    val orb3 by animateColorAsState(if (dark) Color(0x302A5C48) else Color(0x40D7F5EA), LiquidMotion.ThemeColor, label = "orb3")
    val orb4 by animateColorAsState(if (dark) Color(0x285B386B) else Color(0x4CF3DCFA), LiquidMotion.ThemeColor, label = "orb4")

    Canvas(modifier = modifier.fillMaxSize().background(base)) {
        val w = size.width
        val h = size.height
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(orb1, Color.Transparent),
                center = Offset(w * 0.85f, h * 0.10f),
                radius = w * 0.85f
            ),
            center = Offset(w * 0.85f, h * 0.10f),
            radius = w * 0.85f
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(orb2, Color.Transparent),
                center = Offset(w * 0.12f, h * 0.34f),
                radius = w * 0.78f
            ),
            center = Offset(w * 0.12f, h * 0.34f),
            radius = w * 0.78f
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(orb4, Color.Transparent),
                center = Offset(w * 0.76f, h * 0.68f),
                radius = w * 0.74f
            ),
            center = Offset(w * 0.76f, h * 0.68f),
            radius = w * 0.74f
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(orb3, Color.Transparent),
                center = Offset(w * 0.22f, h * 0.90f),
                radius = w * 0.70f
            ),
            center = Offset(w * 0.22f, h * 0.90f),
            radius = w * 0.70f
        )
    }
}

/**
 * Apple-inspired Liquid Glass Sun / Crescent Moon toggle button for the Home header.
 * Smoothly rotates & morphs between a glowing golden sun (light) and a luminous crescent
 * moon (dark) with a soft spring bounce and expanding liquid ripple ring on tap.
 */
@Composable
fun LiquidThemeToggleButton(
    dark: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    sizeDp: Int = 44
) {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val scope = rememberCoroutineScope()

    val morph by animateFloatAsState(
        targetValue = if (dark) 1f else 0f,
        animationSpec = LiquidMotion.MorphSpring,
        label = "sunMoonMorph"
    )
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.88f else 1f,
        animationSpec = LiquidMotion.PressSpring,
        label = "sunMoonPress"
    )
    val tapBounce = remember { Animatable(1f) }
    val ripple = remember { Animatable(0f) }

    val glassTop by animateColorAsState(
        if (dark) Color(0xE8222230) else Color(0xFAFFFFFF),
        LiquidMotion.ThemeColor,
        label = "toggleTop"
    )
    val glassBottom by animateColorAsState(
        if (dark) Color(0xD815151E) else Color(0xE8F6F4FF),
        LiquidMotion.ThemeColor,
        label = "toggleBottom"
    )
    val rimColor by animateColorAsState(
        if (dark) Color(0x46CFC8FF) else Color(0xFFFFFFFF),
        LiquidMotion.ThemeColor,
        label = "toggleRim"
    )
    val glowColor by animateColorAsState(
        if (dark) Color(0x559F96FF) else Color(0x55FFB830),
        LiquidMotion.ThemeColor,
        label = "toggleGlow"
    )

    val label = tr(if (dark) "Switch to Light Mode" else "Switch to Dark Mode")

    Box(
        modifier = modifier
            .size(maxOf(sizeDp, 48).dp)
            .testTag("home_theme_toggle_button")
            .semantics { this.contentDescription = label }
            .clickable(
                interactionSource = src,
                indication = null,
                role = Role.Button
            ) {
                onToggle()
                scope.launch {
                    tapBounce.snapTo(0.86f)
                    tapBounce.animateTo(1f, spring(dampingRatio = 0.48f, stiffness = 460f))
                }
                scope.launch {
                    ripple.snapTo(0.01f)
                    ripple.animateTo(1f, tween(durationMillis = 480, easing = FastOutSlowInEasing))
                    ripple.snapTo(0f)
                }
            },
        contentAlignment = Alignment.Center
    ) {
        // Soft expanding liquid ripple halo around the button on tap
        val r = ripple.value
        if (r > 0f) {
            Canvas(Modifier.size((sizeDp + 22).dp)) {
                val baseR = (sizeDp.dp.toPx() / 2f)
                val maxExtra = 11.dp.toPx()
                val ringR = baseR + maxExtra * r
                val alpha = (1f - r) * 0.55f
                drawCircle(
                    color = glowColor.copy(alpha = alpha),
                    radius = ringR,
                    style = Stroke(width = (3.5.dp.toPx() * (1f - r * 0.5f)))
                )
            }
        }

        // Translucent circular Liquid Glass capsule
        Box(
            modifier = Modifier
                .size(sizeDp.dp)
                .graphicsLayer {
                    val s = pressScale * tapBounce.value
                    scaleX = s
                    scaleY = s
                }
                .shadow(
                    elevation = if (dark) 8.dp else 12.dp,
                    shape = CircleShape,
                    ambientColor = glowColor,
                    spotColor = glowColor
                )
                .clip(CircleShape)
                .background(Brush.verticalGradient(listOf(glassTop, glassBottom)))
                .border(1.dp, rimColor, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            // Subtle warm / cool ambient radial sheen inside the glass sphere
            Canvas(Modifier.fillMaxSize()) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(glowColor.copy(alpha = 0.36f), Color.Transparent),
                        center = Offset(size.width * 0.5f, size.height * 0.5f),
                        radius = size.width * 0.62f
                    )
                )
                // Top specular glass highlight
                drawCircle(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color.White.copy(alpha = if (dark) 0.16f else 0.72f), Color.Transparent),
                        startY = 0f,
                        endY = size.height * 0.52f
                    ),
                    radius = size.width * 0.44f,
                    center = Offset(size.width * 0.5f, size.height * 0.22f)
                )
            }

            // Smoothly morphing Sun <-> Crescent Moon drawn cleanly with Canvas
            Canvas(Modifier.size(22.dp)) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val sunAlpha = (1f - morph * 1.35f).coerceIn(0f, 1f)
                val moonAlpha = ((morph - 0.18f) * 1.35f).coerceIn(0f, 1f)

                // Sun (light mode)
                if (sunAlpha > 0.01f) {
                    val sunScale = 1f - morph * 0.38f
                    rotate(degrees = morph * 95f, pivot = Offset(cx, cy)) {
                        val coreR = 4.6.dp.toPx() * sunScale
                        val rayInner = 6.9.dp.toPx() * sunScale
                        val rayOuter = 9.4.dp.toPx() * sunScale
                        val rayBrush = Brush.linearGradient(
                            listOf(Color(0xFFFFC93C).copy(alpha = sunAlpha), Color(0xFFFF9500).copy(alpha = sunAlpha))
                        )
                        for (i in 0 until 8) {
                            val angle = i * PI / 4.0
                            val sx = cx + cos(angle).toFloat() * rayInner
                            val sy = cy + sin(angle).toFloat() * rayInner
                            val ex = cx + cos(angle).toFloat() * rayOuter
                            val ey = cy + sin(angle).toFloat() * rayOuter
                            drawLine(
                                brush = rayBrush,
                                start = Offset(sx, sy),
                                end = Offset(ex, ey),
                                strokeWidth = 1.9.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                        }
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color(0xFFFFDF6B).copy(alpha = sunAlpha),
                                    Color(0xFFFF9F0A).copy(alpha = sunAlpha)
                                ),
                                center = Offset(cx - 1.2.dp.toPx(), cy - 1.2.dp.toPx()),
                                radius = coreR * 1.4f
                            ),
                            radius = coreR,
                            center = Offset(cx, cy)
                        )
                    }
                }

                // Crescent Moon (dark mode)
                if (moonAlpha > 0.01f) {
                    val moonScale = 0.62f + 0.38f * morph
                    rotate(degrees = (1f - morph) * -75f, pivot = Offset(cx, cy)) {
                        val outerR = 7.9.dp.toPx() * moonScale
                        val cutR = 6.7.dp.toPx() * moonScale
                        val fullMoon = Path().apply {
                            addOval(
                                androidx.compose.ui.geometry.Rect(
                                    cx - outerR, cy - outerR, cx + outerR, cy + outerR
                                )
                            )
                        }
                        val cutout = Path().apply {
                            val ox = cx + 3.4.dp.toPx() * moonScale
                            val oy = cy - 2.6.dp.toPx() * moonScale
                            addOval(
                                androidx.compose.ui.geometry.Rect(
                                    ox - cutR, oy - cutR, ox + cutR, oy + cutR
                                )
                            )
                        }
                        val crescent = Path().apply {
                            val ok = runCatching { op(fullMoon, cutout, PathOperation.Difference) }.getOrDefault(false)
                            if (!ok) addPath(fullMoon)
                        }
                        drawPath(
                            path = crescent,
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color(0xFFF3F0FF).copy(alpha = moonAlpha),
                                    Color(0xFFC5BCFF).copy(alpha = moonAlpha)
                                ),
                                start = Offset(cx - outerR, cy - outerR),
                                end = Offset(cx + outerR, cy + outerR)
                            )
                        )
                        // Subtle twinkling stars beside the crescent
                        drawCircle(
                            color = Color(0xFFE7E2FF).copy(alpha = moonAlpha * 0.9f),
                            radius = 1.25.dp.toPx() * moonScale,
                            center = Offset(cx + 5.8.dp.toPx() * moonScale, cy - 5.2.dp.toPx() * moonScale)
                        )
                        drawCircle(
                            color = Color(0xFFC9C0FF).copy(alpha = moonAlpha * 0.7f),
                            radius = 0.85.dp.toPx() * moonScale,
                            center = Offset(cx + 7.2.dp.toPx() * moonScale, cy - 1.2.dp.toPx() * moonScale)
                        )
                    }
                }
            }
        }
    }
}

/** Circular frosted Liquid Glass icon button (top bar `<`, grid, status, or Search). */
@Composable
fun LiquidCircleButton(
    icon: ImageVector? = null,
    @DrawableRes iconRes: Int? = null,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    sizeDp: Int = 46,
    tint: Color? = null,
    testTag: String? = null,
    backdrop: LiquidBackdropState? = null,
    scrollTickProvider: () -> Int = { 0 }
) {
    val dark = isAppDarkTheme()
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val scale by animateFloatAsState(
        if (pressed) 0.89f else 1f,
        LiquidMotion.PressSpring,
        label = "circleBtnScale"
    )
    val fg by animateColorAsState(tint ?: if (dark) Color.White else Color(0xFF141418), LiquidMotion.ThemeColor, label = "circleFg")

    Box(
        modifier = modifier
            .size(maxOf(sizeDp, 48).dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .semantics { this.contentDescription = contentDescription }
            .clickable(interactionSource = src, indication = null, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        val shadowMod = Modifier
            .size(sizeDp.dp)
            .shadow(
                elevation = if (dark) 8.dp else 14.dp,
                shape = CircleShape,
                ambientColor = Color(0x2E352D70),
                spotColor = Color(0x24000000)
            )
        if (backdrop != null) {
            LiquidGlassLensBox(
                backdrop = backdrop,
                shape = CircleShape,
                dark = dark,
                scrollTickProvider = scrollTickProvider,
                blurRadius = 24.dp,
                tintAlphaLight = 0.34f,
                tintAlphaDark = 0.42f,
                modifier = shadowMod
            ) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    if (iconRes != null) {
                        Icon(painterResource(iconRes), contentDescription = null, tint = fg, modifier = Modifier.size(21.dp))
                    } else if (icon != null) {
                        Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(22.dp))
                    }
                }
            }
        } else {
            val fill by animateColorAsState(if (dark) Color(0xCC22222C) else Color(0xE8FFFFFF), LiquidMotion.ThemeColor, label = "circleFill")
            val edge by animateColorAsState(if (dark) Color(0x36FFFFFF) else Color(0xFFFFFFFF), LiquidMotion.ThemeColor, label = "circleEdge")
            Box(
                modifier = shadowMod
                    .clip(CircleShape)
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                fill.copy(alpha = if (dark) 0.90f else 0.96f),
                                fill.copy(alpha = if (dark) 0.78f else 0.82f)
                            )
                        )
                    )
                    .border(0.9.dp, edge, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                if (iconRes != null) {
                    Icon(painterResource(iconRes), contentDescription = null, tint = fg, modifier = Modifier.size(21.dp))
                } else if (icon != null) {
                    Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(22.dp))
                }
            }
        }
    }
}

/**
 * Rounded frosted Settings header with circular `<` back button and centered title,
 * matching the clean airy iOS Liquid Glass Settings reference image.
 */
@Composable
fun LiquidSettingsTopBar(
    title: String,
    showBack: Boolean,
    onBack: () -> Unit,
    trailing: @Composable (() -> Unit)? = null
) {
    val dark = isAppDarkTheme()
    val fg = if (dark) Color.White else Color(0xFF111115)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .height(52.dp)
    ) {
        if (showBack) {
            LiquidCircleButton(
                icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                contentDescription = tr("Back"),
                onClick = onBack,
                sizeDp = 42,
                testTag = "settings_back_button",
                modifier = Modifier.align(Alignment.CenterStart)
            )
        }
        Text(
            text = tr(title),
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
            color = fg,
            modifier = Modifier.align(Alignment.Center).testTag("largeTitle")
        )
        if (trailing != null) {
            Box(Modifier.align(Alignment.CenterEnd)) { trailing() }
        }
    }
}

/** Top-level destinations for the redesigned Liquid Glass floating dock. */
enum class DockTab(val label: String, val icon: ImageVector? = null, @DrawableRes val iconRes: Int? = null) {
    HOME("Home", icon = Icons.Outlined.Home),
    THEMES("Themes", iconRes = R.drawable.ic_s_palette),
    SETTINGS("Settings", icon = Icons.Outlined.Settings),
    TOOLS("Tools", icon = Icons.Outlined.Build)
}

/**
 * Floating frosted Liquid Glass pill navigation dock paired with a detached circular
 * Search glass button on the right, combining both reference images harmoniously.
 */
@Composable
fun LiquidFloatingDock(
    selectedTab: DockTab,
    onSelect: (DockTab) -> Unit,
    onSearchClick: () -> Unit,
    modifier: Modifier = Modifier,
    backdrop: LiquidBackdropState? = null,
    scrollTickProvider: () -> Int = { 0 }
) {
    val dark = isAppDarkTheme()
    val mistColor by animateColorAsState(
        if (dark) LiquidSurfaceDark.copy(alpha = 0.50f) else LiquidSurfaceLight.copy(alpha = 0.48f),
        LiquidMotion.ThemeColor,
        label = "dockMist"
    )
    val activeChipBg by animateColorAsState(
        if (dark) LiquidLavender.copy(alpha = 0.30f) else LiquidLavender.copy(alpha = 0.52f),
        LiquidMotion.ThemeColor,
        label = "activeChipBg"
    )
    val activeChipRim by animateColorAsState(
        if (dark) Color(0x44FFFFFF) else Color(0xAAFFFFFF),
        LiquidMotion.ThemeColor,
        label = "activeChipRim"
    )
    val activeFg by animateColorAsState(if (dark) Color(0xFFEAE6FF) else Color(0xFF392CB3), LiquidMotion.ThemeColor, label = "activeFg")
    val inactiveFg by animateColorAsState(if (dark) Color(0xFFD0D0DC) else Color(0xFF3A3A44), LiquidMotion.ThemeColor, label = "inactiveFg")

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color.Transparent, mistColor)
                )
            )
            .testTag("liquidFloatingDock")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            LiquidGlassLensBox(
                backdrop = backdrop,
                shape = RoundedCornerShape(32.dp),
                dark = dark,
                scrollTickProvider = scrollTickProvider,
                blurRadius = 28.dp,
                tintAlphaLight = 0.32f,
                tintAlphaDark = 0.40f,
                saturation = 1.48f,
                modifier = Modifier
                    .weight(1f)
                    .height(62.dp)
                    .shadow(
                        elevation = if (dark) 14.dp else 20.dp,
                        shape = RoundedCornerShape(32.dp),
                        ambientColor = Color(0x362A2464),
                        spotColor = Color(0x2B000000)
                    )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 6.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    for (t in DockTab.entries) {
                        val active = t == selectedTab
                        val src = remember { MutableInteractionSource() }
                        val pressed by src.collectIsPressedAsState()
                        val scale by animateFloatAsState(
                            if (pressed) 0.91f else 1f,
                            LiquidMotion.PressSpring,
                            label = "dockItemScale"
                        )
                        val iconScale by animateFloatAsState(
                            targetValue = if (active) 1.12f else 1f,
                            animationSpec = LiquidMotion.IconBounceSpring,
                            label = "dockIconScale"
                        )
                        val bg by animateColorAsState(
                            if (active) activeChipBg else Color.Transparent,
                            tween(220, easing = FastOutSlowInEasing),
                            label = "dockChipBg"
                        )
                        val fg by animateColorAsState(
                            if (active) activeFg else inactiveFg,
                            tween(190, easing = FastOutSlowInEasing),
                            label = "dockChipFg"
                        )
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .graphicsLayer {
                                    scaleX = scale
                                    scaleY = scale
                                }
                                .clip(RoundedCornerShape(26.dp))
                                .background(bg)
                                .then(
                                    if (active) Modifier.border(0.7.dp, activeChipRim, RoundedCornerShape(26.dp))
                                    else Modifier
                                )
                                .semantics {
                                    selected = active
                                    contentDescription = tr(t.label)
                                }
                                .testTag("dock_${t.name}")
                                .clickable(interactionSource = src, indication = null, role = Role.Tab) { onSelect(t) }
                                .padding(vertical = 5.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            val iconMod = Modifier.size(21.dp).graphicsLayer {
                                scaleX = iconScale
                                scaleY = iconScale
                            }
                            if (t.iconRes != null) {
                                Icon(painterResource(t.iconRes), contentDescription = null, tint = fg, modifier = iconMod)
                            } else if (t.icon != null) {
                                Icon(t.icon, contentDescription = null, tint = fg, modifier = iconMod)
                            }
                            Spacer(Modifier.height(2.dp))
                            Text(
                                tr(t.label),
                                fontSize = 10.5.sp,
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                color = fg,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Detached circular live-blurred Liquid Glass Search button
            LiquidCircleButton(
                icon = Icons.Outlined.Search,
                contentDescription = tr("Search settings"),
                onClick = onSearchClick,
                sizeDp = 56,
                testTag = "open_settings_search_button",
                tint = if (dark) Color.White else Color(0xFF141418),
                backdrop = backdrop,
                scrollTickProvider = scrollTickProvider
            )
        }
    }
}
