package org.iosclone.keyboard.settings.ui

import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Create
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.iosclone.keyboard.R
import org.iosclone.keyboard.i18n.tr

/**
 * 1.6.2 Settings layout: a large coloured title per category, an auto-moving banner row,
 * grouped cards with an icon on every row, and the categories in a floating Liquid Glass
 * tab bar at the bottom.
 */

/** Title and active accent color (clean black/white text for Image 4 minimalist style). */
fun settingsAccent(dark: Boolean): Color = if (dark) Color(0xFFFFFFFF) else Color(0xFF111111)

/** The categories in the bottom bar, in order. */
enum class SettingsTab(val label: String, @DrawableRes val iconRes: Int? = null, val vector: ImageVector? = null) {
    KEYBOARD("Keyboard", iconRes = R.drawable.ic_kb_full),
    TYPING("Typing", vector = Icons.Outlined.Edit),
    LANGUAGES("Languages", iconRes = R.drawable.ic_globe),
    TOOLS("Tools", vector = Icons.Outlined.Build),
    ABOUT("About", vector = Icons.Outlined.Info);
}

/** Which category each section of Settings lives in. */
fun tabOfSection(section: String): SettingsTab = when {
    section in setOf("App Language", "Setup", "Appearance", "Keyboard Style", "Colours & Background", "Size & Position", "Key Sounds & Haptics") -> SettingsTab.KEYBOARD
    section in setOf("Typing & Autocorrect", "Incognito", "Dictation") -> SettingsTab.TYPING
    section in setOf("Languages & Layouts", "Keys & Popups", "Word Lists", "Translate") -> SettingsTab.LANGUAGES
    section in setOf("Top Bar & Workflow", "Clipboard Manager", "Toolbar", "Share Setup") || section.startsWith("iOS 26.4 Emojis") -> SettingsTab.TOOLS
    else -> SettingsTab.ABOUT
}

@Composable
fun SettingsLargeTitle(text: String) {
    val dark = isAppDarkTheme()
    val displayTitle = if (text == "Keyboard") "Keyboard Settings" else tr(text)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (dark) Color(0xFF161618) else Color(0xFFFFFFFF))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .padding(horizontal = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                displayTitle,
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (dark) IOSDarkText else IOSLightText,
                modifier = Modifier.testTag("largeTitle")
            )
        }
        Box(
            Modifier
                .fillMaxWidth()
                .height(0.6.dp)
                .background(if (dark) IOSDarkSeparator else IOSLightSeparator)
        )
    }
}

/**
 * Clean minimal docked bottom tab bar matching Image 4: solid white (or dark) background,
 * thin hairline top divider, subtle grey inactive icons, crisp black/white active icon & label.
 */
@Composable
fun SettingsTabBar(selected: SettingsTab, onSelect: (SettingsTab) -> Unit, modifier: Modifier = Modifier) {
    val dark = isAppDarkTheme()
    val barBg = if (dark) Color(0xFF161618) else Color(0xFFFFFFFF)
    val activeFg = if (dark) Color(0xFFFFFFFF) else Color(0xFF111111)
    val inactiveFg = Color(0xFF8E8E93)
    val dividerColor = if (dark) IOSDarkSeparator else IOSLightSeparator
    val tabs = SettingsTab.entries

    Column(
        modifier
            .fillMaxWidth()
            .background(barBg)
            .testTag("tabBar")
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(0.6.dp)
                .background(dividerColor)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            for (t in tabs) {
                val on = t == selected
                val src = remember { MutableInteractionSource() }
                val pressed by src.collectIsPressedAsState()
                val scale by animateFloatAsState(
                    if (pressed) 0.92f else 1f,
                    spring(dampingRatio = 0.65f, stiffness = 620f),
                    label = "tabScale"
                )
                val fg by animateColorAsState(if (on) activeFg else inactiveFg, tween(160), label = "tabFg")
                val label = tr(t.label)
                Column(
                    Modifier
                        .weight(1f)
                        .heightIn(min = 52.dp)
                        .scale(scale)
                        .semantics { this.selected = on; contentDescription = label }
                        .testTag("tab_" + t.name)
                        .clickable(interactionSource = src, indication = null, role = Role.Tab) { onSelect(t) }
                        .padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (on && t == SettingsTab.KEYBOARD) activeFg else Color.Transparent)
                            .padding(horizontal = if (on && t == SettingsTab.KEYBOARD) 4.dp else 0.dp, vertical = 1.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        val iconTint = if (on && t == SettingsTab.KEYBOARD) barBg else fg
                        if (t.iconRes != null) Icon(painterResource(t.iconRes), null, tint = iconTint, modifier = Modifier.size(22.dp))
                        else t.vector?.let { Icon(it, null, tint = iconTint, modifier = Modifier.size(22.dp)) }
                    }
                    Text(
                        label,
                        fontSize = 11.sp,
                        fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal,
                        color = fg,
                        maxLines = 1,
                        modifier = Modifier.padding(top = 3.dp)
                    )
                }
            }
        }
    }
}

/** One banner: its picture, what screen readers say, and what a tap does. */
data class SettingsBanner(val id: String, @DrawableRes val image: Int, val description: String, val onClick: () -> Unit)

/** The tab Settings opens on next (screenshots, links); used once. */
object SettingsStart { @Volatile var tab: SettingsTab? = null }

/** Turned off in tests that take screenshots (a moving banner would make them flaky). */
object BannerAutoplay {
    @Volatile var enabled = android.os.Build.FINGERPRINT != "robolectric"
    @Volatile var intervalMs = 4500L
}

/**
 * Banners that move on by themselves every few seconds (and can be swiped), with dots
 * under them. They loop: after the last comes the first again.
 */
@Composable
fun BannerCarousel(banners: List<SettingsBanner>) {
    if (banners.isEmpty()) return
    val dark = isAppDarkTheme()
    val loops = 1000
    val start = (loops / 2) * banners.size
    val pager = rememberPagerState(initialPage = start) { banners.size * loops }
    val key = banners.joinToString { it.id }
    LaunchedEffect(key) {
        if (banners.size < 2 || !BannerAutoplay.enabled) return@LaunchedEffect
        while (true) {
            kotlinx.coroutines.delay(BannerAutoplay.intervalMs)
            if (BannerAutoplay.enabled && !pager.isScrollInProgress && org.iosclone.keyboard.view.Motion.speed != 0f) {
                try { pager.animateScrollToPage(pager.currentPage + 1, animationSpec = tween(650)) } catch (_: Exception) {}
            }
        }
    }
    Column(Modifier.fillMaxWidth().padding(top = 8.dp)) {
        HorizontalPager(
            state = pager,
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp),
            pageSpacing = 10.dp,
            modifier = Modifier.fillMaxWidth().testTag("banners")
        ) { page ->
            val b = banners[page % banners.size]
            val src = remember { MutableInteractionSource() }
            val pressed by src.collectIsPressedAsState()
            val scale by animateFloatAsState(if (pressed) 0.97f else 1f, spring(dampingRatio = 0.6f, stiffness = 600f), label = "bannerScale")
            val shape = RoundedCornerShape(26.dp)
            Box(
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(2f)
                    .scale(scale)
                    .shadow(if (dark) 0.dp else 8.dp, shape, ambientColor = Color(0x22000000), spotColor = Color(0x33000000))
                    .clip(shape)
                    .border(0.8.dp, if (dark) Color(0x2EFFFFFF) else Color(0x14000000), shape)
                    .semantics { contentDescription = tr(b.description) }
                    .testTag("banner_" + b.id)
                    .clickable(interactionSource = src, indication = null, role = Role.Button, onClick = b.onClick)
            ) {
                Image(painterResource(b.image), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxWidth().aspectRatio(2f))
            }
        }
        if (banners.size > 1) Row(
            Modifier.fillMaxWidth().padding(top = 8.dp).height(8.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val current = pager.currentPage % banners.size
            for (i in banners.indices) {
                val on = i == current
                val w by androidx.compose.animation.core.animateDpAsState(if (on) 18.dp else 6.dp, tween(250), label = "dot")
                Box(
                    Modifier.padding(horizontal = 3.dp).height(6.dp).size(w, 6.dp).clip(CircleShape)
                        .background(if (on) settingsAccent(dark) else (if (dark) Color(0x4DFFFFFF) else Color(0x33000000)))
                )
            }
        }
    }
}

/** A row's icon: a drawable from the app or a Material icon. */
sealed class RowIcon {
    data class Res(@DrawableRes val id: Int) : RowIcon()
    data class Vector(val image: ImageVector) : RowIcon()
}

/**
 * The icon in front of a settings row, picked from its (English) title. Every row gets one,
 * so the text in each card lines up.
 */
fun rowIconFor(title: String): RowIcon {
    val t = title.lowercase()
    fun has(vararg k: String) = k.any { t.contains(it) }
    return when {
        has("incognito") -> RowIcon.Res(R.drawable.ic_t_incognito)
        has("workflow") -> RowIcon.Res(R.drawable.ic_quill_flow)
        has("top-left", "refine", "toolbar", "in the prediction bar", "in top bar") -> RowIcon.Res(R.drawable.ic_more_vert)
        has("ai logo") -> RowIcon.Res(R.drawable.ic_wt_compose)
        has("creator", "khankeyboard") -> RowIcon.Vector(Icons.Outlined.Star)
        has("link & email") -> RowIcon.Res(R.drawable.ic_link)
        has("word list") -> RowIcon.Res(R.drawable.ic_text_doc)
        has("colour editor", "picture", "save theme", "load theme", "share theme") -> RowIcon.Res(R.drawable.ic_s_palette)
        has("landscape", "side padding") -> RowIcon.Res(R.drawable.ic_s_size)
        has("symbol hints", "popup order", "popup delay") -> RowIcon.Res(R.drawable.ic_number)
        has("custom layouts") -> RowIcon.Res(R.drawable.ic_kb_full)
        has("translate") -> RowIcon.Res(R.drawable.ic_translate)
        has("emoji", "zfont", "nothing phone") -> RowIcon.Res(R.drawable.ic_emoji)
        has("clipboard") -> RowIcon.Res(R.drawable.ic_clipboard)
        has("dictation", "engine", "voice", "high-accuracy", "microphone") -> RowIcon.Res(R.drawable.ic_dictation)
        has("app language", "keyboards", "multilingual", "downloaded languages") -> RowIcon.Res(R.drawable.ic_globe)
        has("theme", "accent", "tint", "custom look", "liquid", "glass", "blur", "transparency") -> RowIcon.Res(R.drawable.ic_s_palette)
        has("customize individual keys", "remap", "your symbols") -> RowIcon.Vector(Icons.Outlined.Create)
        has("one-handed") -> RowIcon.Res(R.drawable.ic_onehand_left)
        has("floating", "dock") -> RowIcon.Res(R.drawable.ic_float)
        has("height", "width", "position", "offset", "space below", "original key size", "split") -> RowIcon.Res(R.drawable.ic_s_size)
        has("sound", "keystroke") -> RowIcon.Res(R.drawable.ic_s_volume)
        has("haptic", "vibration", "pulse") -> RowIcon.Res(R.drawable.ic_s_vibration)
        has("animation") -> RowIcon.Vector(Icons.Outlined.PlayArrow)
        has("key font", "character preview") -> RowIcon.Res(R.drawable.ic_text_doc)
        has("auto-correction", "spell check") -> RowIcon.Vector(Icons.Outlined.CheckCircle)
        has("capitalization") -> RowIcon.Res(R.drawable.ic_shift)
        has("predictive") -> RowIcon.Res(R.drawable.ic_wt_list)
        has("glide", "swipe trail", "drag selected") -> RowIcon.Vector(Icons.Outlined.Edit)
        has("undo") -> RowIcon.Res(R.drawable.ic_undo)
        has("delete words") -> RowIcon.Res(R.drawable.ic_backspace)
        has("number", "gboard", "long-press") -> RowIcon.Res(R.drawable.ic_number)
        has("tools key") -> RowIcon.Res(R.drawable.ic_more_vert)
        has("writing tools", "ai service", "server address", "model", "gemini") -> RowIcon.Res(R.drawable.ic_wt_compose)
        has("api key", "privacy") -> RowIcon.Vector(Icons.Outlined.Lock)
        has("text replacement") -> RowIcon.Res(R.drawable.ic_text_doc)
        has("layout editor", "space", "comma", "period", "keys below") -> RowIcon.Res(R.drawable.ic_kb_full)
        has("share my setup", "export") -> RowIcon.Vector(Icons.Outlined.Share)
        has("import a setup") -> RowIcon.Res(R.drawable.ic_link)
        has("update", "wi-fi") -> RowIcon.Vector(Icons.Outlined.Refresh)
        has("credits") -> RowIcon.Vector(Icons.Outlined.Star)
        has("open source") -> RowIcon.Vector(Icons.Outlined.FavoriteBorder)
        has("legal", "version", "how ") -> RowIcon.Vector(Icons.Outlined.Info)
        has("restore") -> RowIcon.Res(R.drawable.ic_retry)
        has("back up", "backup") -> RowIcon.Res(R.drawable.ic_copy)
        has("reset", "uninstall") -> RowIcon.Vector(Icons.Outlined.Delete)
        else -> RowIcon.Vector(Icons.Outlined.Settings)
    }
}

/** Width of the icon column (icon + gap), so dividers start under the text like iOS. */
val RowIconInset = 40.dp

@Composable
fun RowIconView(icon: RowIcon, tint: Color) {
    when (icon) {
        is RowIcon.Res -> Icon(painterResource(icon.id), null, tint = tint, modifier = Modifier.padding(end = 14.dp).size(24.dp, 22.dp))
        is RowIcon.Vector -> Icon(icon.image, null, tint = tint, modifier = Modifier.padding(end = 14.dp).size(24.dp, 22.dp))
    }
}

/** Centered unpadded icon for rounded-square Liquid Glass settings badges and search results. */
@Composable
fun RowIconBadge(icon: RowIcon, tint: Color, modifier: Modifier = Modifier) {
    when (icon) {
        is RowIcon.Res -> Icon(painterResource(icon.id), null, tint = tint, modifier = modifier.size(19.dp))
        is RowIcon.Vector -> Icon(icon.image, null, tint = tint, modifier = modifier.size(19.dp))
    }
}
