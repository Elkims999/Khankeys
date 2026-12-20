package org.iosclone.keyboard.settings.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.iosclone.keyboard.settings.KeyboardPreferences
import org.iosclone.keyboard.theme.AppearanceConfig
import org.iosclone.keyboard.theme.ColorMath
import org.iosclone.keyboard.theme.ThemePreset
import kotlin.math.hypot
import kotlin.math.pow

private enum class ThemeFilter(val label: String) {
    ALL("All"),
    CUSTOM("Custom"),
    SCULPTED("3D"),
    DARK("Dark"),
    CLASSIC("Classic")
}

private fun presetsFor(filter: ThemeFilter, dynamicAvailable: Boolean): List<ThemePreset> {
    val all = ThemePreset.entries.filter { it != ThemePreset.DYNAMIC || dynamicAvailable }
    return when (filter) {
        ThemeFilter.ALL -> all
        ThemeFilter.CUSTOM -> all.filter { it.isFreeCustom || it == ThemePreset.CUSTOM }
        ThemeFilter.SCULPTED -> all.filter { it.isSculpted3d }
        ThemeFilter.DARK -> all.filter { it.isDarkStyle }
        ThemeFilter.CLASSIC -> all.filter { !it.isFreeCustom && it != ThemePreset.CUSTOM }
    }
}

/**
 * Compact horizontal showcase embedded directly inside Keyboard Settings so users
 * can spot and tap any of the 12 free custom themes instantly, or open the full gallery.
 */
@Composable
fun QuickCustomThemesShelf(
    selected: ThemePreset,
    dynamic: Pair<Int, Int>,
    onPick: (ThemePreset) -> Unit,
    onSeeAll: () -> Unit
) {
    val dark = isAppDarkTheme()
    val accent = glassAccent(dark)
    val subColor = if (dark) IOSDarkTextSecondary else IOSLightTextSecondary
    val featured = remember {
        listOf(
            ThemePreset.BLACK_CAT,
            ThemePreset.TUXEDO_CAT,
            ThemePreset.DOODLE_BUNNY,
            ThemePreset.RAINY_TYPE,
            ThemePreset.CLASSIC_GREY,
            ThemePreset.WIREFRAME_KEY,
            ThemePreset.SQUARE_GOOSE,
            ThemePreset.BLACK_AND_WHITE,
            ThemePreset.CHARCOAL_DARK,
            ThemePreset.SMOKED_GLASS,
            ThemePreset.LAKE_REFLECTION,
            ThemePreset.MECHA_GREY,
            ThemePreset.MINT_CHOCO,
            ThemePreset.RAINY_DAY,
            ThemePreset.SNES_CLASSIC,
            ThemePreset.SOFT_IOS,
            ThemePreset.NIGHT_VISION,
            ThemePreset.SNOW_GAMING,
            ThemePreset.RETRO_ORANGE,
            ThemePreset.LEAD_GRADIENT,
            ThemePreset.SNES_WASD,
            ThemePreset.DARKST_GRID,
            ThemePreset.MINIMAL_BLACK,
            ThemePreset.POCKET_BLACK,
            ThemePreset.CLOUD_PUPPY,
            ThemePreset.PILLOW_WHITE,
            ThemePreset.SPLIT_WAVE,
            ThemePreset.TYPEWRITER
        )
    }

    Column(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Custom Themes",
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (dark) IOSDarkText else IOSLightText,
                modifier = Modifier.weight(1f)
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(accent.copy(alpha = 0.14f))
                    .clickable(onClick = onSeeAll)
                    .padding(horizontal = 12.dp, vertical = 5.dp)
                    .testTag("see_all_themes_button")
            ) {
                Text(
                    "See All (${ThemePreset.FREE_CUSTOM.size})",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = accent
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            for (preset in featured) {
                val active = preset == selected
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .width(108.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onPick(preset) }
                        .padding(bottom = 4.dp)
                        .testTag("quick_theme_${preset.name}")
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1.62f)
                            .clip(RoundedCornerShape(12.dp))
                            .border(
                                width = if (active) 2.2.dp else 0.7.dp,
                                color = if (active) accent else if (dark) Color(0x33FFFFFF) else Color(0x1F000000),
                                shape = RoundedCornerShape(12.dp)
                            )
                    ) {
                        MiniKeyboardThumbnail(preset = preset, dynamic = dynamic, modifier = Modifier.fillMaxSize())
                        if (active) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(4.dp)
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .background(accent),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Outlined.Check, contentDescription = "Active", tint = Color.White, modifier = Modifier.size(12.dp))
                            }
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        preset.title,
                        fontSize = 11.5.sp,
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (active) accent else subColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * Full-screen redesigned Themes Gallery matching KhanKeys' clean minimalist look:
 * sticky live keyboard preview, category filter chips, and a 2-column grid of
 * richly rendered mini-keyboard cards for instant one-tap switching.
 */
@Composable
fun ThemesGalleryOverlay(
    prefs: KeyboardPreferences,
    config: AppearanceConfig,
    onPick: (ThemePreset) -> Unit,
    onClose: () -> Unit
) {
    val dark = isAppDarkTheme()
    val bg = if (dark) IOSDarkBackground else IOSLightBackground
    val barBg = if (dark) Color(0xFF161618) else Color(0xFFFFFFFF)
    val textColor = if (dark) IOSDarkText else IOSLightText
    val subColor = if (dark) IOSDarkTextSecondary else IOSLightTextSecondary
    val accent = glassAccent(dark)
    val activePreset = if (config.customEnabled) config.preset else ThemePreset.STOCK
    var filter by remember { mutableStateOf(ThemeFilter.CUSTOM) }
    val dynamic = config.dynamicKey to config.dynamicPanel
    val items = remember(filter, dynamic.first) { presetsFor(filter, dynamic.first != 0) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bg)
            .statusBarsPadding()
            .testTag("themes_gallery_overlay")
    ) {
        // Minimal centered header bar matching Image 4
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .background(barBg)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Keyboard Themes",
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                color = textColor,
                modifier = Modifier.weight(1f).padding(start = 4.dp)
            )
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(if (dark) Color(0xFF28282C) else Color(0xFFF0F0F3))
                    .clickable(onClick = onClose)
                    .testTag("close_themes_gallery"),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Outlined.Close, contentDescription = "Close", tint = textColor, modifier = Modifier.size(20.dp))
            }
        }
        Box(Modifier.fillMaxWidth().height(0.6.dp).background(if (dark) IOSDarkSeparator else IOSLightSeparator))

        // Live sticky preview + active theme label
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(barBg)
                .padding(top = 12.dp, bottom = 10.dp)
        ) {
            KeyboardPreview(prefs, config)
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Active: ${activePreset.title}",
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = textColor,
                    modifier = Modifier.weight(1f)
                )
                if (activePreset.isFreeCustom) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(accent.copy(alpha = 0.14f))
                            .padding(horizontal = 9.dp, vertical = 3.dp)
                    ) {
                        Text("FREE CUSTOM", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = accent)
                    }
                }
            }
        }

        // Category filter chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            for (f in ThemeFilter.entries) {
                val sel = f == filter
                val chipBg by animateColorAsState(
                    if (sel) accent else if (dark) Color(0xFF1F1F23) else Color(0xFFFFFFFF),
                    tween(160),
                    label = "chipBg"
                )
                val chipFg by animateColorAsState(
                    if (sel) Color.White else textColor,
                    tween(160),
                    label = "chipFg"
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(chipBg)
                        .border(
                            width = 0.7.dp,
                            color = if (sel) Color.Transparent else if (dark) Color(0xFF2E2E33) else Color(0xFFE0E0E5),
                            shape = RoundedCornerShape(999.dp)
                        )
                        .clickable { filter = f }
                        .padding(horizontal = 15.dp, vertical = 8.dp)
                        .testTag("theme_filter_${f.name}")
                ) {
                    Text(f.label, fontSize = 13.sp, fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Medium, color = chipFg)
                }
            }
        }

        // Scrollable 2-column gallery grid
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
        ) {
            items.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    pair.forEach { preset ->
                        ThemeGalleryCard(
                            preset = preset,
                            active = preset == activePreset,
                            dynamic = dynamic,
                            dark = dark,
                            accent = accent,
                            textColor = textColor,
                            subColor = subColor,
                            modifier = Modifier.weight(1f),
                            onClick = { onPick(preset) }
                        )
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
                Spacer(Modifier.height(12.dp))
            }
            Spacer(Modifier.navigationBarsPadding().height(20.dp))
        }
    }
}

@Composable
private fun ThemeGalleryCard(
    preset: ThemePreset,
    active: Boolean,
    dynamic: Pair<Int, Int>,
    dark: Boolean,
    accent: Color,
    textColor: Color,
    subColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val scale by animateFloatAsState(
        if (pressed) 0.96f else 1f,
        spring(dampingRatio = 0.65f, stiffness = 560f),
        label = "themeCardScale"
    )
    val cardBg = if (dark) IOSDarkCardBackground else IOSLightCardBackground

    Column(
        modifier = modifier
            .scale(scale)
            .clip(RoundedCornerShape(14.dp))
            .background(cardBg)
            .border(
                width = if (active) 2.2.dp else 0.7.dp,
                color = if (active) accent else if (dark) IOSDarkSeparator else IOSLightSeparator,
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(interactionSource = src, indication = null, onClick = onClick)
            .padding(8.dp)
            .testTag("gallery_theme_${preset.name}")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1.62f)
                .clip(RoundedCornerShape(10.dp))
        ) {
            MiniKeyboardThumbnail(preset = preset, dynamic = dynamic, modifier = Modifier.fillMaxSize())
            if (active) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(accent),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Outlined.Check, contentDescription = "Selected", tint = Color.White, modifier = Modifier.size(13.dp))
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    preset.title,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (active) accent else textColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    when {
                        preset.isFreeCustom -> "Free · Custom"
                        preset == ThemePreset.DYNAMIC -> "Wallpaper Colors"
                        preset == ThemePreset.CUSTOM -> "Pick Any Color"
                        preset == ThemePreset.STOCK -> "Default Glass"
                        else -> "Tinted Preset"
                    },
                    fontSize = 11.sp,
                    color = subColor,
                    maxLines = 1
                )
            }
            if (preset.isFreeCustom) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(accent.copy(alpha = 0.14f))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text("FREE", fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = accent)
                }
            }
        }
    }
}

/**
 * Draws a crisp, recognizable miniature keyboard preview for each [ThemePreset]
 * so the Themes Gallery loads instantaneously at 60/120fps without spawning 15 AndroidViews.
 */
@Composable
fun MiniKeyboardThumbnail(
    preset: ThemePreset,
    dynamic: Pair<Int, Int> = 0 to 0,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val pad = w * 0.055f
        val gap = w * 0.022f

        // Background panel
        when (preset) {
            ThemePreset.SPLIT_WAVE -> {
                drawRect(Brush.verticalGradient(listOf(Color(0xFFF3F4F6), Color(0xFFDDE0E6))))
                val wave = Path().apply {
                    moveTo(w * 0.45f, 0f)
                    cubicTo(w * 0.68f, h * 0.12f, w * 0.66f, h * 0.28f, w * 0.50f, h * 0.38f)
                    cubicTo(w * 0.36f, h * 0.48f, w * 0.52f, h * 0.60f, w * 0.43f, h * 0.72f)
                    cubicTo(w * 0.33f, h * 0.85f, w * 0.41f, h * 0.95f, w * 0.48f, h)
                    lineTo(w, h); lineTo(w, 0f); close()
                }
                drawPath(wave, Color(0xFF0C0C0E))
            }
            ThemePreset.PILLOW_WHITE -> drawRect(Brush.verticalGradient(listOf(Color(0xFFFFFFFF), Color(0xFFECEDF2))))
            ThemePreset.TYPEWRITER -> drawRect(Brush.verticalGradient(listOf(Color(0xFF7D7D7B), Color(0xFF5E5E5C))))
            ThemePreset.NIGHT_VISION -> drawRect(Brush.verticalGradient(listOf(Color(0xFF0A2E23), Color(0xFF041711))))
            ThemePreset.POCKET_BLACK -> drawRect(Color(0xFF09090B))
            ThemePreset.LEAD_GRADIENT -> drawRect(Brush.verticalGradient(listOf(Color(0xFF393F48), Color(0xFF21252B))))
            ThemePreset.SNOW_GAMING -> drawRect(Brush.verticalGradient(listOf(Color(0xFF0E1522), Color(0xFF06090F))))
            ThemePreset.RETRO_ORANGE -> drawRect(Color(0xFF0B0B0C))
            ThemePreset.MINIMAL_BLACK -> drawRect(Color(0xFF060607))
            ThemePreset.DARKST_GRID -> drawRect(Color(0xFFE6E8EC))
            ThemePreset.SNES_WASD -> drawRect(Color(0xFFCECACD))
            ThemePreset.CLOUD_PUPPY -> drawRect(Color(0xFFFFFFFF))
            ThemePreset.LAKE_REFLECTION -> drawRect(Brush.verticalGradient(listOf(Color(0xFF062530), Color(0xFF03141B))))
            ThemePreset.MECHA_GREY -> drawRect(Brush.verticalGradient(listOf(Color(0xFFF0EFEA), Color(0xFFDFDDD6))))
            ThemePreset.MINT_CHOCO -> drawRect(Brush.verticalGradient(listOf(Color(0xFFD5B49C), Color(0xFFB8927B))))
            ThemePreset.RAINY_DAY -> drawRect(Brush.verticalGradient(listOf(Color(0xFFC1D0DC), Color(0xFF8EA1B2))))
            ThemePreset.SNES_CLASSIC -> drawRect(Color(0xFFCECACD))
            ThemePreset.SOFT_IOS -> drawRect(Brush.verticalGradient(listOf(Color(0xFFE9EDF2), Color(0xFFD9DEE6))))
            ThemePreset.BLACK_CAT -> drawRect(Brush.radialGradient(listOf(Color(0xFFC5C7CD), Color(0xFFFFFFFF))))
            ThemePreset.TUXEDO_CAT -> drawRect(Brush.verticalGradient(listOf(Color(0xFFF3F5F8), Color(0xFFDFE3E8))))
            ThemePreset.DOODLE_BUNNY -> drawRect(Color(0xFFFFFFFF))
            ThemePreset.RAINY_TYPE -> drawRect(Brush.verticalGradient(listOf(Color(0xFFBACAD8), Color(0xFF889BAC))))
            ThemePreset.CLASSIC_GREY -> drawRect(Color(0xFFDCDDE1))
            ThemePreset.WIREFRAME_KEY -> drawRect(Color(0xFFFFFFFF))
            ThemePreset.SQUARE_GOOSE -> drawRect(Color(0xFF3F5666))
            ThemePreset.BLACK_AND_WHITE -> drawRect(Color(0xFFC5C7CC))
            ThemePreset.CHARCOAL_DARK -> drawRect(Color(0xFF1B1B1D))
            ThemePreset.SMOKED_GLASS -> drawRect(Brush.verticalGradient(listOf(Color(0xFF5A5552), Color(0xFF3D3937))))
            ThemePreset.STOCK -> drawRect(Brush.verticalGradient(listOf(Color(0xFF242428), Color(0xFF141416))))
            ThemePreset.CUSTOM -> drawRect(Brush.sweepGradient(listOf(Color(0xFFFF3B30), Color(0xFFFFCC00), Color(0xFF34C759), Color(0xFF0A84FF), Color(0xFFAF52DE), Color(0xFFFF3B30))))
            ThemePreset.DYNAMIC -> drawRect(Brush.linearGradient(listOf(Color(if (dynamic.first != 0) dynamic.first else 0xFF34C759.toInt()), Color(if (dynamic.second != 0) dynamic.second else 0xFF0A84FF.toInt()))))
            else -> drawRect(Brush.linearGradient(listOf(Color(preset.panelTint).copy(alpha = 0.85f), Color(preset.keyTint).copy(alpha = 0.55f))))
        }

        // Draw 4 stylized keycap rows
        val rows = listOf(10, 9, 9, 5)
        val totalGapY = gap * 3f
        val keyH = (h - pad * 2f - totalGapY) / 4f
        val r = when (preset) {
            ThemePreset.SNES_WASD, ThemePreset.SNES_CLASSIC -> keyH * 0.48f
            ThemePreset.TYPEWRITER -> 2.dp.toPx()
            ThemePreset.POCKET_BLACK -> 2.dp.toPx()
            ThemePreset.CLOUD_PUPPY -> keyH * 0.36f
            else -> keyH * 0.24f
        }

        val darkstBlack = setOf(1, 3, 4, 7, 8, 9)
        for (ri in rows.indices) {
            val count = rows[ri]
            val y = pad + ri * (keyH + gap)
            val rowPad = if (ri == 1) pad + w * 0.045f else pad
            val availW = w - rowPad * 2f
            if (ri < 3) {
                val kw = (availW - gap * (count - 1)) / count
                for (ci in 0 until count) {
                    val x = rowPad + ci * (kw + gap)
                    val cx = x + kw / 2f
                    val cy = y + keyH / 2f
                    val keyColor = when (preset) {
                        ThemePreset.NIGHT_VISION -> {
                            val dist = hypot((cx - w * 0.49f) / (w * 0.54f), (cy - h * 0.34f) / (h * 0.72f)).coerceIn(0f, 1f)
                            val t = (1f - dist).pow(1.3f)
                            Color(ColorMath.mix(0xFF154738.toInt(), 0xFFC5F2E2.toInt(), t))
                        }
                        ThemePreset.LEAD_GRADIENT -> {
                            val dist = hypot((cx - w * 0.49f) / (w * 0.54f), (cy - h * 0.34f) / (h * 0.72f)).coerceIn(0f, 1f)
                            val t = (1f - dist).pow(1.3f)
                            Color(ColorMath.mix(0xFF1F2329.toInt(), 0xFFD9DCE2.toInt(), t))
                        }
                        ThemePreset.SNOW_GAMING -> {
                            val white = (ri == 0 && ci == 1) || (ri == 1 && ci in 0..2) || (ri == 2 && ci == 0)
                            if (white) Color(0xFFE4E8EF) else Color(0xFF162131)
                        }
                        ThemePreset.RETRO_ORANGE -> when {
                            ri == 2 && ci == 8 -> Color(0xFFE3702B)
                            ri == 2 && ci == 0 -> Color(0xFF252528)
                            else -> Color(0xFFF0F1F3)
                        }
                        ThemePreset.MINIMAL_BLACK -> if (ri == 2 && (ci == 0 || ci == 8)) Color(0xFF0A0A0C) else Color(0xFF2A2A2D)
                        ThemePreset.POCKET_BLACK -> Color(0xFF1A1A1E)
                        ThemePreset.DARKST_GRID -> when {
                            ri == 0 && ci in darkstBlack -> Color(0xFF23252A)
                            ri == 2 && ci in setOf(0, 2, 3, 6, 8) -> Color(0xFF23252A)
                            else -> Color(0xFF7F838C)
                        }
                        ThemePreset.SNES_WASD -> when {
                            (ri == 0 && ci == 1) || (ri == 1 && ci in 0..2) -> Color(0xFF1E1E21)
                            ri == 0 && ci in 8..9 -> Color(0xFFA6A3DC)
                            ri == 1 && ci in 7..8 -> Color(0xFF463FA0)
                            else -> Color(0xFFDAD7DC)
                        }
                        ThemePreset.CLOUD_PUPPY -> if (ri == 2 && (ci == 0 || ci == 8)) Color(0xFFD6D8DC) else Color(0xFFFFFFFF)
                        ThemePreset.LAKE_REFLECTION -> {
                            val dist = hypot((cx - w * 0.56f) / (w * 0.48f), (cy - h * 0.36f) / (h * 0.68f)).coerceIn(0f, 1f)
                            val t = (1f - dist).pow(1.4f)
                            Color(ColorMath.mix(0xFF0F3843.toInt(), 0xFF67D2E2.toInt(), t))
                        }
                        ThemePreset.MECHA_GREY -> when {
                            (ri == 1 && ci in 5..7) || (ri == 2 && ci == 6) -> Color(0xFFC8423B)
                            ri == 2 && (ci == 0 || ci == 8) -> Color(0xFF747A84)
                            else -> Color(0xFFF7F7F4)
                        }
                        ThemePreset.MINT_CHOCO -> when {
                            ri == 2 && ci == 0 -> Color(0xFF402A20)
                            (ri == 0 && ci in 0..4) || (ri == 2 && ci in 4..7) -> Color(0xFF694D40)
                            ri == 1 && ci in 5..8 -> Color(0xFFF6E6C9)
                            else -> Color(0xFFD5E5E7)
                        }
                        ThemePreset.RAINY_DAY -> if (ri == 2 && (ci == 0 || ci == 8)) Color(0xFFA6B4C0) else Color(0xFFF7F8FA)
                        ThemePreset.SNES_CLASSIC -> if (ri == 2 && (ci == 0 || ci == 8)) Color(0xFFB0ACE2) else Color(0xFFD8D4D8)
                        ThemePreset.SOFT_IOS -> Color(0xFFFFFFFF)
                        ThemePreset.BLACK_CAT -> when {
                            (ri == 0 && ci == 8) || (ri == 1 && ci == 7) || (ri == 2 && ci == 0) -> Color(0xFF111113)
                            else -> Color(0xFFFFFFFF)
                        }
                        ThemePreset.TUXEDO_CAT -> when {
                            ri == 0 && ci in 0..3 -> Color(0xFFFAFBFD)
                            ri == 0 -> Color(0xFFD9DEE6)
                            ri == 1 -> Color(0xFFC8CDD5)
                            else -> Color(0xFF3E4652)
                        }
                        ThemePreset.DOODLE_BUNNY -> Color(0xFFFFFFFF)
                        ThemePreset.RAINY_TYPE -> if (ri == 2 && (ci == 0 || ci == 8)) Color(0xFF98A9B8) else Color(0xFFF9F9F6)
                        ThemePreset.CLASSIC_GREY -> Color(0xFFFFFFFF)
                        ThemePreset.WIREFRAME_KEY -> Color(0xFFFFFFFF)
                        ThemePreset.SQUARE_GOOSE -> if (ri == 2 && (ci == 0 || ci == 8)) Color(0xFFAAB8C2) else Color(0xFFF7F5F0)
                        ThemePreset.BLACK_AND_WHITE -> if (ri == 2 && (ci == 0 || ci == 8)) Color(0xFFF4F5F7) else Color(0xFF212226)
                        ThemePreset.CHARCOAL_DARK -> when {
                            ri == 2 && ci == 0 -> Color(0xFFE2E2E6)
                            ri == 2 && ci == 8 -> Color(0xFF3A3A3E)
                            else -> Color(0xFF565658)
                        }
                        ThemePreset.SMOKED_GLASS -> when {
                            ri == 2 && ci == 0 -> Color(0xFFECEAE8)
                            ri == 2 && ci == 8 -> Color(0xFF5B5756)
                            else -> Color(0xFF7D7A79)
                        }
                        ThemePreset.PILLOW_WHITE -> Color(0xFFFFFFFF)
                        ThemePreset.TYPEWRITER -> Color(0xFFFAFAF8)
                        ThemePreset.SPLIT_WAVE -> if (cx > w * 0.49f) Color(0x88262629) else Color(0xD8FFFFFF)
                        ThemePreset.STOCK -> Color(0xFF3E3E42)
                        else -> Color(0xCCFFFFFF)
                    }
                    if (preset == ThemePreset.PILLOW_WHITE || preset == ThemePreset.TYPEWRITER || preset == ThemePreset.SOFT_IOS || preset == ThemePreset.MECHA_GREY || preset == ThemePreset.CLASSIC_GREY) {
                        drawRoundRect(Color(0x28000000), Offset(x, y + 1.2.dp.toPx()), Size(kw, keyH), CornerRadius(r, r))
                    }
                    drawRoundRect(keyColor, Offset(x, y), Size(kw, keyH), CornerRadius(r, r))
                    if (preset == ThemePreset.CLOUD_PUPPY && !(ri == 2 && (ci == 0 || ci == 8))) {
                        drawRoundRect(Color(0xFF9C9FA6), Offset(x, y), Size(kw, keyH), CornerRadius(r, r), style = Stroke(0.7.dp.toPx()))
                    } else if (preset == ThemePreset.BLACK_CAT || preset == ThemePreset.WIREFRAME_KEY || preset == ThemePreset.DOODLE_BUNNY) {
                        drawRoundRect(Color(0xFF2E3036), Offset(x, y), Size(kw, keyH), CornerRadius(r, r), style = Stroke(0.75.dp.toPx()))
                    } else if (preset == ThemePreset.SQUARE_GOOSE && !(ri == 2 && (ci == 0 || ci == 8))) {
                        val s = minOf(kw, keyH) * 0.56f
                        drawRoundRect(Color(0xFF283A47), Offset(cx - s / 2f, cy - s / 2f), Size(s, s), CornerRadius(1.2.dp.toPx()), style = Stroke(0.7.dp.toPx()))
                    } else if (preset == ThemePreset.POCKET_BLACK || preset == ThemePreset.DARKST_GRID) {
                        drawRoundRect(Color(0x66FFFFFF), Offset(x + 0.5f, y + 0.5f), Size(kw - 1f, keyH - 1f), CornerRadius(r, r), style = Stroke(0.6.dp.toPx()))
                    } else if (preset == ThemePreset.SNOW_GAMING) {
                        drawRoundRect(Color(0x44A8C4E4), Offset(x, y), Size(kw, keyH), CornerRadius(r, r), style = Stroke(0.55.dp.toPx()))
                    } else if (preset == ThemePreset.MINT_CHOCO) {
                        drawRoundRect(Color(0xCCFFFFFF), Offset(x + 0.8f, y + 0.8f), Size(kw - 1.6f, keyH - 1.6f), CornerRadius(r, r), style = Stroke(0.55.dp.toPx()))
                    }
                }
            } else {
                // Bottom row: mod, emoji, wide spacebar, period, return
                val weights = floatArrayOf(1.4f, 1.0f, 3.8f, 0.9f, 1.6f)
                val totalW = weights.sum()
                var cx = rowPad
                val usableW = availW - gap * (weights.size - 1)
                for (i in weights.indices) {
                    val kw = usableW * (weights[i] / totalW)
                    val keyColor = when (preset) {
                        ThemePreset.RETRO_ORANGE -> when (i) {
                            2 -> Color(0xFFE3702B)
                            0, 1, 4 -> Color(0xFF252528)
                            else -> Color(0xFFF0F1F3)
                        }
                        ThemePreset.SNOW_GAMING -> if (i == 2 || i == 4) Color(0xFFE4E8EF) else Color(0xFF162131)
                        ThemePreset.SNES_WASD -> if (i == 4) Color(0xFF463FA0) else Color(0xFFDAD7DC)
                        ThemePreset.DARKST_GRID -> if (i == 0 || i == 2 || i == 4) Color(0xFF23252A) else Color(0xFFD4D7DC)
                        ThemePreset.NIGHT_VISION -> Color(0xFF174A3B)
                        ThemePreset.LEAD_GRADIENT -> Color(0xFF23272E)
                        ThemePreset.MINIMAL_BLACK -> if (i == 2) Color(0xFF262629) else Color(0xFF0A0A0C)
                        ThemePreset.POCKET_BLACK -> Color(0xFF161619)
                        ThemePreset.CLOUD_PUPPY -> if (i == 2) Color(0xFFFFFFFF) else Color(0xFFD6D8DC)
                        ThemePreset.LAKE_REFLECTION -> Color(0xFF0C3440)
                        ThemePreset.MECHA_GREY -> when (i) {
                            0, 1 -> Color(0xFF747A84)
                            3 -> Color(0xFFC8423B)
                            else -> Color(0xFFF7F7F4)
                        }
                        ThemePreset.MINT_CHOCO -> when (i) {
                            1 -> Color(0xFFF6E6C9)
                            3 -> Color(0xFF694D40)
                            else -> Color(0xFFD5E5E7)
                        }
                        ThemePreset.RAINY_DAY -> if (i == 2 || i == 3) Color(0xFFF7F8FA) else Color(0xFFA6B4C0)
                        ThemePreset.SNES_CLASSIC -> if (i == 0 || i == 4) Color(0xFF4841A8) else Color(0xFFD8D4D8)
                        ThemePreset.SOFT_IOS -> if (i == 4) Color(0xFF1482FF) else Color(0xFFFFFFFF)
                        ThemePreset.BLACK_CAT -> if (i == 2 || i == 4) Color(0xFF111113) else Color(0xFFFFFFFF)
                        ThemePreset.TUXEDO_CAT -> if (i == 4) Color(0xFFE1E5EB) else Color(0xFF3E4652)
                        ThemePreset.DOODLE_BUNNY -> Color(0xFFFFFFFF)
                        ThemePreset.RAINY_TYPE -> if (i == 2) Color(0xFFF6F7F8) else Color(0xFF98AAB9)
                        ThemePreset.CLASSIC_GREY -> Color(0xFFFFFFFF)
                        ThemePreset.WIREFRAME_KEY -> Color(0xFFFFFFFF)
                        ThemePreset.SQUARE_GOOSE -> if (i == 2) Color(0xFF8CA1B0) else Color(0xFF314452)
                        ThemePreset.BLACK_AND_WHITE -> if (i == 2 || i == 4) Color(0xFF1F2024) else Color(0xFF565860)
                        ThemePreset.CHARCOAL_DARK -> Color(0xFF3B3B3E)
                        ThemePreset.SMOKED_GLASS -> Color(0xAA7A7776)
                        ThemePreset.PILLOW_WHITE -> if (i == 4) Color(0xFF1877F2) else Color(0xFFFFFFFF)
                        ThemePreset.TYPEWRITER -> Color(0xFFFAFAF8)
                        ThemePreset.SPLIT_WAVE -> when (i) {
                            0 -> Color(0xFF3ED660)
                            4 -> Color(0xFF1E75FF)
                            2 -> Color(0xAA26262A)
                            else -> Color(0xD8FFFFFF)
                        }
                        ThemePreset.STOCK -> if (i == 4) Color(0xFF0A84FF) else Color(0xFF3A3A3E)
                        else -> if (i == 4) Color(preset.keyTint) else Color(0xCCFFFFFF)
                    }
                    if (preset == ThemePreset.PILLOW_WHITE || preset == ThemePreset.TYPEWRITER || preset == ThemePreset.CLASSIC_GREY) {
                        drawRoundRect(Color(0x28000000), Offset(cx, y + 1.2.dp.toPx()), Size(kw, keyH), CornerRadius(r, r))
                    }
                    drawRoundRect(keyColor, Offset(cx, y), Size(kw, keyH), CornerRadius(r, r))
                    if (preset == ThemePreset.CLOUD_PUPPY && i == 2) {
                        drawRoundRect(Color(0xFF4C4E54), Offset(cx, y), Size(kw, keyH), CornerRadius(r, r), style = Stroke(0.75.dp.toPx()))
                    } else if (preset == ThemePreset.POCKET_BLACK) {
                        drawRoundRect(Color(0x55FFFFFF), Offset(cx + 0.5f, y + 0.5f), Size(kw - 1f, keyH - 1f), CornerRadius(r, r), style = Stroke(0.55.dp.toPx()))
                    } else if (preset == ThemePreset.BLACK_CAT || preset == ThemePreset.WIREFRAME_KEY) {
                        drawRoundRect(Color(0xFF1B1B1E), Offset(cx, y), Size(kw, keyH), CornerRadius(r, r), style = Stroke(0.75.dp.toPx()))
                    } else if (preset == ThemePreset.DOODLE_BUNNY) {
                        drawRoundRect(Color(0xFF7B7B82), Offset(cx, y), Size(kw, keyH), CornerRadius(r, r), style = Stroke(0.6.dp.toPx()))
                    }
                    cx += kw + gap
                }
            }
        }
    }
}
