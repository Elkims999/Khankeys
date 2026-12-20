package org.iosclone.keyboard.settings.ui

import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.annotation.DrawableRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.iosclone.keyboard.R
import org.iosclone.keyboard.i18n.tr
import org.iosclone.keyboard.settings.KeyboardPreferences
import org.iosclone.keyboard.theme.AppearanceConfig
import org.iosclone.keyboard.theme.ThemePreset

/**
 * Home Dashboard tab inspired by the soft lavender Liquid Glass bento reference:
 * top circular controls + KhanKeys emblem, 2x2 status cards with circular rings,
 * 4-tile quick actions row, live keyboard preview, and quick toggle controls.
 */
@Composable
fun DashboardHomeTab(
    prefs: KeyboardPreferences,
    appearance: AppearanceConfig,
    keyboardEnabled: Boolean,
    keyboardSelected: Boolean,
    emojiFontReady: Boolean,
    onOpenThemes: () -> Unit,
    onOpenGlass: () -> Unit,
    onOpenSounds: () -> Unit,
    onOpenEmoji: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenSettings: () -> Unit,
    onToggleGlassKeys: (Boolean) -> Unit,
    onToggleClipboard: (Boolean) -> Unit,
    onToggleDarkMode: () -> Unit
) {
    val context = LocalContext.current
    val dark = isAppDarkTheme()
    val textPrimary by animateColorAsState(if (dark) Color.White else Color(0xFF141418), LiquidMotion.ThemeColor, label = "homeTxt")
    val textSecondary by animateColorAsState(if (dark) Color(0xFFA2A2B4) else Color(0xFF6B6B78), LiquidMotion.ThemeColor, label = "homeSub")
    val activePreset = if (appearance.customEnabled) appearance.preset else ThemePreset.STOCK
    val setupStepsDone = (if (keyboardEnabled) 1 else 0) + (if (keyboardSelected) 1 else 0)
    val setupPct = setupStepsDone * 50
    val glassPct = if (appearance.glassBackground) (appearance.glassLiquidIntensity * 100).toInt() else 0
    val themeCount = ThemePreset.FREE_CUSTOM.size

    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        Spacer(Modifier.height(6.dp))

        // Top bar: circular grid/search + status & KhanKeys emblem badge
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LiquidThemeToggleButton(
                dark = dark,
                onToggle = onToggleDarkMode,
                sizeDp = 44
            )
            Spacer(Modifier.weight(1f))
            LiquidCircleButton(
                icon = Icons.Outlined.Search,
                contentDescription = tr("Search settings"),
                onClick = onOpenSearch,
                sizeDp = 44,
                testTag = "home_search_button"
            )
            Spacer(Modifier.width(4.dp))
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .shadow(if (dark) 4.dp else 10.dp, CircleShape, ambientColor = Color(0x28352D70))
                    .clip(CircleShape)
                    .background(if (dark) Color(0xFF20202A) else Color.White)
                    .border(1.5.dp, if (dark) Color(0x40FFFFFF) else Color.White, CircleShape)
                    .clickable(onClick = onOpenSettings)
                    .testTag("home_logo_badge"),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(R.drawable.khankeys_logo),
                    contentDescription = "KhanKeys",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(42.dp).clip(CircleShape)
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        // Hero title + version pill
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    "KhanKeys",
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    color = textPrimary,
                    letterSpacing = (-0.5).sp
                )
                Text(
                    tr("Crafted by Elkims wrld999 · Liquid Glass IME"),
                    fontSize = 12.5.sp,
                    color = textSecondary
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(if (dark) Color(0xC020202A) else Color(0xD8FFFFFF))
                    .border(0.8.dp, if (dark) Color(0x30FFFFFF) else Color.White, RoundedCornerShape(999.dp))
                    .padding(horizontal = 12.dp, vertical = 7.dp)
            ) {
                Text(
                    if (keyboardSelected) tr("Active") else tr("Setup"),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (keyboardSelected) LiquidMintGreen else if (dark) LiquidLavenderDark else LiquidLavenderDeep
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        // 2x2 Bento Stat Cards (matching reference image 6a9f8973)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            BentoStatCard(
                iconRes = R.drawable.ic_kb_full,
                label = tr("Keyboard Status"),
                value = if (keyboardSelected) tr("Ready") else if (keyboardEnabled) tr("Select") else tr("Enable"),
                suffix = "$setupStepsDone/2",
                progress = setupPct / 100f,
                badgeText = "$setupPct%",
                highlighted = false,
                dark = dark,
                modifier = Modifier.weight(1f),
                onClick = {
                    if (!keyboardEnabled) {
                        runCatching {
                            context.startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                        }
                    } else if (!keyboardSelected) {
                        (context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager)?.showInputMethodPicker()
                    } else {
                        onOpenSettings()
                    }
                }
            )
            BentoStatCard(
                iconRes = R.drawable.ic_s_palette,
                label = tr("Custom Themes"),
                value = "$themeCount",
                suffix = tr("free"),
                progress = 1f,
                badgeText = activePreset.title.take(6),
                highlighted = true,
                dark = dark,
                modifier = Modifier.weight(1f),
                onClick = onOpenThemes
            )
        }
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            BentoStatCard(
                iconRes = R.drawable.ic_wt_compose,
                label = tr("Liquid Blur"),
                value = if (appearance.glassBackground) "${appearance.glassBlurRadiusDp}dp" else tr("Off"),
                suffix = if (appearance.glassKeys) tr("glass") else tr("matte"),
                progress = glassPct / 100f,
                badgeText = "$glassPct%",
                highlighted = false,
                dark = dark,
                modifier = Modifier.weight(1f),
                onClick = onOpenGlass
            )
            BentoStatCard(
                iconRes = R.drawable.ic_emoji,
                label = tr("Emoji Pack"),
                value = if (emojiFontReady) tr("iOS") else tr("System"),
                suffix = tr("clean"),
                progress = if (emojiFontReady) 1f else 0.72f,
                badgeText = if (emojiFontReady) "100%" else "Safe",
                highlighted = false,
                dark = dark,
                modifier = Modifier.weight(1f),
                onClick = onOpenEmoji
            )
        }

        Spacer(Modifier.height(20.dp))

        // Quick Actions row (4 frosted tiles, first one lavender-accented)
        Text(
            tr("Quick Actions"),
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = textPrimary,
            modifier = Modifier.padding(bottom = 10.dp)
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            QuickActionTile(
                iconRes = R.drawable.ic_s_palette,
                label = tr("Themes"),
                accented = true,
                dark = dark,
                modifier = Modifier.weight(1f),
                onClick = onOpenThemes
            )
            QuickActionTile(
                iconRes = R.drawable.ic_wt_compose,
                label = tr("Glass"),
                accented = false,
                dark = dark,
                modifier = Modifier.weight(1f),
                onClick = onOpenGlass
            )
            QuickActionTile(
                iconRes = R.drawable.ic_s_volume,
                label = tr("Sounds"),
                accented = false,
                dark = dark,
                modifier = Modifier.weight(1f),
                onClick = onOpenSounds
            )
            QuickActionTile(
                iconRes = R.drawable.ic_emoji,
                label = tr("Emoji"),
                accented = false,
                dark = dark,
                modifier = Modifier.weight(1f),
                onClick = onOpenEmoji
            )
        }

        Spacer(Modifier.height(20.dp))

        // Active preview card
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                tr("Active Theme"),
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = textPrimary,
                modifier = Modifier.weight(1f)
            )
            Text(
                tr("View All"),
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = if (dark) LiquidLavenderDark else LiquidLavenderDeep,
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .clickable(onClick = onOpenThemes)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
    }

    // Live interactive keyboard preview full-bleed with 16dp side margin
    KeyboardPreview(prefs, appearance)

    Spacer(Modifier.height(14.dp))

    // Quick Controls frosted card
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        Text(
            tr("Quick Controls"),
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = textPrimary,
            modifier = Modifier.padding(bottom = 10.dp)
        )
    }
    IOSGroupedCard {
        IOSSettingsToggleRow(
            title = "Liquid Glass Keys",
            subtitle = if (appearance.glassKeys) "Glossy glass sheen on keys" else "Off: clean matte non-glassy keys",
            checked = appearance.glassKeys,
            onCheckedChange = onToggleGlassKeys,
            showDivider = true
        )
        IOSSettingsToggleRow(
            title = "Clipboard Shortcut",
            subtitle = "Quick paste & screenshots in top bar",
            checked = prefs.showClipboardButton,
            onCheckedChange = onToggleClipboard,
            showDivider = true
        )
        IOSSettingsActionRow(
            title = "All Settings",
            subtitle = "Appearance, typing, languages, sounds, emoji & about",
            onClick = onOpenSettings,
            showDivider = false
        )
    }
}

@Composable
private fun BentoStatCard(
    @DrawableRes iconRes: Int,
    label: String,
    value: String,
    suffix: String,
    progress: Float,
    badgeText: String,
    highlighted: Boolean,
    dark: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val scale by animateFloatAsState(
        if (pressed) 0.955f else 1f,
        LiquidMotion.PressSpring,
        label = "bentoScale"
    )
    val entrance = remember { Animatable(0f) }
    LaunchedEffect(Unit) { entrance.animateTo(1f, LiquidMotion.CardSpring) }
    val shape = RoundedCornerShape(24.dp)
    val bgTop by animateColorAsState(
        when {
            highlighted && dark -> Color(0xFF423A82)
            highlighted -> Color(0xFFD5CEFC)
            dark -> Color(0xD420202C)
            else -> Color(0xF0FFFFFF)
        },
        LiquidMotion.ThemeColor,
        label = "bentoTop"
    )
    val bgBottom by animateColorAsState(
        when {
            highlighted && dark -> Color(0xFF2D275B)
            highlighted -> Color(0xFFC3BAF8)
            dark -> Color(0xBC181822)
            else -> Color(0xD6F6F6FC)
        },
        LiquidMotion.ThemeColor,
        label = "bentoBottom"
    )
    val edge by animateColorAsState(
        when {
            highlighted && !dark -> Color(0x99FFFFFF)
            dark -> Color(0x2EFFFFFF)
            else -> Color(0xFFFFFFFF)
        },
        LiquidMotion.ThemeColor,
        label = "bentoEdge"
    )
    val fg by animateColorAsState(
        if (dark || !highlighted) (if (dark) Color.White else Color(0xFF141418)) else Color(0xFF191536),
        LiquidMotion.ThemeColor,
        label = "bentoFg"
    )
    val sub by animateColorAsState(
        if (highlighted && !dark) Color(0xFF423978) else if (dark) Color(0xFFA2A2B8) else Color(0xFF6B6B78),
        LiquidMotion.ThemeColor,
        label = "bentoSub"
    )
    val ringColor by animateColorAsState(
        if (highlighted) (if (dark) Color(0xFFE0DAFF) else Color(0xFF231D4F)) else LiquidLavenderDeep,
        LiquidMotion.ThemeColor,
        label = "bentoRing"
    )
    val ringTrack = if (highlighted) fg.copy(alpha = 0.14f) else fg.copy(alpha = 0.09f)

    Column(
        modifier = modifier
            .graphicsLayer {
                val p = entrance.value
                alpha = p.coerceIn(0f, 1f)
                translationY = (1f - p) * 16f
                val s = scale * (0.97f + 0.03f * p)
                scaleX = s
                scaleY = s
            }
            .shadow(if (dark) 6.dp else 12.dp, shape, ambientColor = Color(0x22382F80), spotColor = Color(0x18000000))
            .clip(shape)
            .background(Brush.verticalGradient(listOf(bgTop, bgBottom)))
            .border(0.9.dp, edge, shape)
            .clickable(interactionSource = src, indication = null, onClick = onClick)
            .padding(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(if (highlighted) Color.White.copy(alpha = if (dark) 0.16f else 0.55f) else if (dark) Color(0x22FFFFFF) else Color(0xFFF0EFF7)),
                contentAlignment = Alignment.Center
            ) {
                Icon(painterResource(iconRes), contentDescription = null, tint = fg, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.weight(1f))
            Box(modifier = Modifier.size(38.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.size(38.dp)) {
                    val stroke = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                    drawArc(ringTrack, 0f, 360f, false, style = stroke)
                    drawArc(ringColor, -90f, 360f * progress.coerceIn(0.05f, 1f), false, style = stroke)
                }
                Text(
                    badgeText,
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = fg,
                    maxLines = 1,
                    overflow = TextOverflow.Clip
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        Text(label, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = sub, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(2.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(value, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = fg, maxLines = 1)
            Spacer(Modifier.width(4.dp))
            Text(suffix, fontSize = 11.5.sp, color = sub, modifier = Modifier.padding(bottom = 3.dp), maxLines = 1)
        }
    }
}

@Composable
private fun QuickActionTile(
    @DrawableRes iconRes: Int,
    label: String,
    accented: Boolean,
    dark: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val scale by animateFloatAsState(
        if (pressed) 0.91f else 1f,
        LiquidMotion.PressSpring,
        label = "quickActionScale"
    )
    val shape = RoundedCornerShape(20.dp)
    val bgTop by animateColorAsState(
        when {
            accented && dark -> Color(0xFF494090)
            accented -> Color(0xFFD6CFFC)
            dark -> Color(0xD420202C)
            else -> Color(0xF2FFFFFF)
        },
        LiquidMotion.ThemeColor,
        label = "qaTop"
    )
    val bgBottom by animateColorAsState(
        when {
            accented && dark -> Color(0xFF332C69)
            accented -> Color(0xFFC5BCFA)
            dark -> Color(0xBC181822)
            else -> Color(0xD8F6F6FB)
        },
        LiquidMotion.ThemeColor,
        label = "qaBottom"
    )
    val fg by animateColorAsState(
        when {
            accented && !dark -> Color(0xFF1E1747)
            dark -> Color.White
            else -> Color(0xFF1C1C24)
        },
        LiquidMotion.ThemeColor,
        label = "qaFg"
    )
    val edge by animateColorAsState(
        if (dark) Color(0x2EFFFFFF) else Color.White,
        LiquidMotion.ThemeColor,
        label = "qaEdge"
    )

    Column(
        modifier = modifier
            .heightIn(min = 72.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(if (dark) 4.dp else 8.dp, shape, ambientColor = Color(0x1F352D70))
            .clip(shape)
            .background(Brush.verticalGradient(listOf(bgTop, bgBottom)))
            .border(0.9.dp, edge, shape)
            .clickable(interactionSource = src, indication = null, onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(painterResource(iconRes), contentDescription = null, tint = fg, modifier = Modifier.size(21.dp))
        Spacer(Modifier.height(6.dp))
        Text(label, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = fg, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
