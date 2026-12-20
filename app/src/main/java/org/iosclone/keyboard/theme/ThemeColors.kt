package org.iosclone.keyboard.theme

import android.graphics.Color

/**
 * Colours for one keyboard appearance. [Dark] matches the KhanKeys Liquid Glass
 * dark aesthetic: deep obsidian frosted panel, elevated charcoal keycaps with crisp
 * specular rims, pure white glyphs, and electric blue (#0A84FF) action accents.
 */
data class ThemeColors(
    val isDark: Boolean,
    val keyboardBackground: Int,
    val keyboardGlassStroke: Int,
    val keyBackground: Int,
    val keyBackgroundPressed: Int,
    val keyShadow: Int,
    val modifierKeyBackground: Int,
    val modifierKeyBackgroundPressed: Int,
    val textPrimary: Int,
    val textSecondary: Int,
    val accentBlue: Int,
    val returnKeyBlue: Int,
    val returnKeyText: Int,
    val suggestionStripBackground: Int,
    val suggestionStripText: Int,
    val suggestionAutocorrectBackground: Int,
    val popupBackground: Int,
    val popupShadow: Int,
    val gestureTrailColor: Int,
    val trackpadHighlightColor: Int,
    /** Thin specular line along the top edge of the glass panel. */
    val panelHighlight: Int = if (isDark) 0x38FFFFFF else 0xC8FFFFFF.toInt(),
    /** Key colour while the space-bar trackpad is active (labels hidden). */
    val trackpadKey: Int = if (isDark) 0x33FFFFFF else 0x66FFFFFF,
    /** Selected item in the accent bar and menus. */
    val selectionFill: Int = if (isDark) 0x33FFFFFF else 0x1F000000,
    /** Globe / mic icons in the bar under the keys. */
    val bottomIcon: Int = if (isDark) 0xFFEBEBF0.toInt() else 0xFF1C1C1E.toInt(),
    /** Disc behind the mic while dictation is running. */
    val dictationActiveFill: Int = if (isDark) 0xFF0A84FF.toInt() else 0xFF007AFF.toInt(),
    val dictationActiveIcon: Int = 0xFFFFFFFF.toInt(),
    /** Draw keys with the Liquid Glass sheen + rim. */
    val glassKeys: Boolean = false,
    /** Strength of the Liquid Glass rim/sheen on panel and keys (0..1). */
    val liquidIntensity: Float = 0.65f,
    /** Fill colour for circular frosted top-bar action pills (refine menu / clipboard). */
    val topBarPillFill: Int = if (isDark) 0xFF3E3E41.toInt() else 0xE6FFFFFF.toInt(),
    /** Colour of the separators between predictions. */
    val separator: Int = if (isDark) 0x38FFFFFF else 0x24000000,
    /** Special custom theme renderer style: "", "pillow_3d", "split_wave", "typewriter". */
    val customStyle: String = ""
) {
    companion object {
        val Light = ThemeColors(
            isDark = false,
            keyboardBackground = Color.parseColor("#E6E5E8EE"),
            keyboardGlassStroke = Color.parseColor("#00FFFFFF"),
            keyBackground = Color.parseColor("#FFFFFFFF"),
            keyBackgroundPressed = Color.parseColor("#FFD8DADF"),
            keyShadow = Color.parseColor("#22000000"),
            modifierKeyBackground = Color.parseColor("#FFFFFFFF"),
            modifierKeyBackgroundPressed = Color.parseColor("#FFD8DADF"),
            textPrimary = Color.parseColor("#FF000000"),
            textSecondary = Color.parseColor("#FF8A8A8E"),
            accentBlue = Color.parseColor("#FF007AFF"),
            returnKeyBlue = Color.parseColor("#FF007AFF"),
            returnKeyText = Color.parseColor("#FFFFFFFF"),
            suggestionStripBackground = Color.TRANSPARENT,
            suggestionStripText = Color.parseColor("#FF1C1C1E"),
            suggestionAutocorrectBackground = Color.parseColor("#FFFFFFFF"),
            popupBackground = Color.parseColor("#FFFFFFFF"),
            popupShadow = Color.parseColor("#33000000"),
            gestureTrailColor = Color.parseColor("#66007AFF"),
            trackpadHighlightColor = Color.parseColor("#00000000"),
            liquidIntensity = 0.6f,
            topBarPillFill = Color.parseColor("#E6FFFFFF")
        )

        val Dark = ThemeColors(
            isDark = true,
            keyboardBackground = Color.parseColor("#EE141416"),
            keyboardGlassStroke = Color.parseColor("#1FFFFFFF"),
            keyBackground = Color.parseColor("#FF3C3C3F"),
            keyBackgroundPressed = Color.parseColor("#FF5C5C60"),
            keyShadow = Color.parseColor("#59000000"),
            modifierKeyBackground = Color.parseColor("#FF333336"),
            modifierKeyBackgroundPressed = Color.parseColor("#FF545458"),
            textPrimary = Color.parseColor("#FFFFFFFF"),
            textSecondary = Color.parseColor("#FFC4C4C8"),
            accentBlue = Color.parseColor("#FF0A84FF"),
            returnKeyBlue = Color.parseColor("#FF0A84FF"),
            returnKeyText = Color.parseColor("#FFFFFFFF"),
            suggestionStripBackground = Color.TRANSPARENT,
            suggestionStripText = Color.parseColor("#FFE5E5EA"),
            suggestionAutocorrectBackground = Color.parseColor("#FF3E3E42"),
            popupBackground = Color.parseColor("#FF434347"),
            popupShadow = Color.parseColor("#73000000"),
            gestureTrailColor = Color.parseColor("#800A84FF"),
            trackpadHighlightColor = Color.parseColor("#00000000"),
            panelHighlight = Color.parseColor("#47FFFFFF"),
            glassKeys = true,
            liquidIntensity = 0.68f,
            topBarPillFill = Color.parseColor("#FF424246"),
            separator = Color.parseColor("#42FFFFFF")
        )
    }
}
