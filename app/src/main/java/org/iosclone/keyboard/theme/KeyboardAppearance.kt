package org.iosclone.keyboard.theme

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONObject

/**
 * Optional colour themes. [STOCK] is the untouched iOS keyboard; every other preset
 * tints the keys and the glass panel. [CUSTOM] uses the user's own colours.
 */
enum class ThemePreset(val title: String, val keyTint: Int, val panelTint: Int) {
    STOCK("iOS", 0, 0),
    OCEAN("Ocean", 0xFF0A84FF.toInt(), 0xFF5AC8FA.toInt()),
    SUNSET("Sunset", 0xFFFF9F0A.toInt(), 0xFFFF375F.toInt()),
    FOREST("Forest", 0xFF30D158.toInt(), 0xFF248A3D.toInt()),
    LAVENDER("Lavender", 0xFFBF5AF2.toInt(), 0xFF5E5CE6.toInt()),
    ROSE("Rose", 0xFFFF6482.toInt(), 0xFFFF2D55.toInt()),
    MINT("Mint", 0xFF63E6E2.toInt(), 0xFF00C7BE.toInt()),
    GRAPHITE("Graphite", 0xFF8E8E93.toInt(), 0xFF3A3A3C.toInt()),
    MIDNIGHT("Midnight", 0xFF5E5CE6.toInt(), 0xFF101036.toInt()),
    /** Free custom themes matching the uploaded designs. */
    PILLOW_WHITE("Soft 3D", 0xFFFFFFFF.toInt(), 0xFFF5F6F8.toInt()),
    SPLIT_WAVE("Wave Split", 0xFF121214.toInt(), 0xFFF0F1F4.toInt()),
    TYPEWRITER("Typewriter", 0xFFFAFAF8.toInt(), 0xFF727270.toInt()),
    NIGHT_VISION("Night Vision", 0xFF7ED6BA.toInt(), 0xFF062119.toInt()),
    POCKET_BLACK("Pocket Black", 0xFF28282C.toInt(), 0xFF09090B.toInt()),
    LEAD_GRADIENT("Lead Gradient", 0xFFB8BDC5.toInt(), 0xFF2C3138.toInt()),
    SNOW_GAMING("Snow Gaming", 0xFFDCE2EC.toInt(), 0xFF0A0F18.toInt()),
    RETRO_ORANGE("Retro Orange", 0xFFE06D2A.toInt(), 0xFF0B0B0C.toInt()),
    MINIMAL_BLACK("Minimal Black", 0xFF2A2A2D.toInt(), 0xFF060607.toInt()),
    DARKST_GRID("Darkst Grid", 0xFF25272C.toInt(), 0xFFE6E8EC.toInt()),
    SNES_WASD("SNES WASD", 0xFF463FA0.toInt(), 0xFFCECACD.toInt()),
    CLOUD_PUPPY("Cloud Puppy", 0xFFFFFFFF.toInt(), 0xFFF4F5F7.toInt()),
    LAKE_REFLECTION("Lake Reflection", 0xFF67D2E2.toInt(), 0xFF041A21.toInt()),
    MECHA_GREY("Mecha Grey", 0xFFC8423B.toInt(), 0xFFECEBE6.toInt()),
    MINT_CHOCO("Mint Choco", 0xFF694D40.toInt(), 0xFFD1AF97.toInt()),
    RAINY_DAY("Rainy Day", 0xFFF7F8FA.toInt(), 0xFFA8B9C7.toInt()),
    SNES_CLASSIC("SNES Classic", 0xFF463FA0.toInt(), 0xFFCECACD.toInt()),
    SOFT_IOS("Soft Cloud iOS", 0xFF1482FF.toInt(), 0xFFE6E9EE.toInt()),
    BLACK_CAT("Black Cat", 0xFF111113.toInt(), 0xFFF2F2F4.toInt()),
    TUXEDO_CAT("Tuxedo Cat", 0xFF3E4652.toInt(), 0xFFE9ECF0.toInt()),
    DOODLE_BUNNY("Doodle Bunny", 0xFFF3B5C8.toInt(), 0xFFFFFFFF.toInt()),
    RAINY_TYPE("Rainy Type", 0xFF98AAB9.toInt(), 0xFFB0C0CD.toInt()),
    CLASSIC_GREY("Classic Grey", 0xFFFFFFFF.toInt(), 0xFFDCDDE1.toInt()),
    WIREFRAME_KEY("Wireframe", 0xFF222224.toInt(), 0xFFFFFFFF.toInt()),
    SQUARE_GOOSE("Square Goose", 0xFF3F5666.toInt(), 0xFF3F5666.toInt()),
    BLACK_AND_WHITE("Black & White", 0xFF1F2024.toInt(), 0xFFC5C7CC.toInt()),
    CHARCOAL_DARK("Charcoal Dark", 0xFF565658.toInt(), 0xFF1B1B1D.toInt()),
    SMOKED_GLASS("Smoked Glass", 0xFF7A7776.toInt(), 0xFF4A4644.toInt()),
    /** Material You: the phone's wallpaper colours (Android 12+). */
    DYNAMIC("Material You", 0, 0),
    CUSTOM("Custom", 0, 0);

    val isFreeCustom: Boolean
        get() = this in FREE_CUSTOM

    val isSculpted3d: Boolean
        get() = this in SCULPTED_3D

    val isDarkStyle: Boolean
        get() = this in DARK_STYLES

    companion object {
        val FREE_CUSTOM = setOf(
            PILLOW_WHITE, SPLIT_WAVE, TYPEWRITER,
            NIGHT_VISION, POCKET_BLACK, LEAD_GRADIENT,
            SNOW_GAMING, RETRO_ORANGE, MINIMAL_BLACK,
            DARKST_GRID, SNES_WASD, CLOUD_PUPPY,
            LAKE_REFLECTION, MECHA_GREY, MINT_CHOCO,
            RAINY_DAY, SNES_CLASSIC, SOFT_IOS,
            BLACK_CAT, TUXEDO_CAT, DOODLE_BUNNY,
            RAINY_TYPE, CLASSIC_GREY, WIREFRAME_KEY,
            SQUARE_GOOSE, BLACK_AND_WHITE, CHARCOAL_DARK,
            SMOKED_GLASS
        )
        val SCULPTED_3D = setOf(
            PILLOW_WHITE, TYPEWRITER, NIGHT_VISION,
            LEAD_GRADIENT, SNOW_GAMING, RETRO_ORANGE,
            MINIMAL_BLACK, POCKET_BLACK, SNES_WASD,
            LAKE_REFLECTION, MECHA_GREY, MINT_CHOCO,
            SNES_CLASSIC, SOFT_IOS, TUXEDO_CAT,
            BLACK_AND_WHITE
        )
        val DARK_STYLES = setOf(
            SPLIT_WAVE, NIGHT_VISION, POCKET_BLACK,
            LEAD_GRADIENT, SNOW_GAMING, RETRO_ORANGE,
            MINIMAL_BLACK, LAKE_REFLECTION, MIDNIGHT, GRAPHITE,
            SQUARE_GOOSE, BLACK_AND_WHITE, CHARCOAL_DARK, SMOKED_GLASS
        )
    }
}

/** Style override for one key (letters by their lowercase char, others by key type). */
data class KeyStyle(
    val tint: Int? = null,
    val tintStrength: Float = 0.55f,
    val textColor: Int? = null,
    val imagePath: String? = null,
    val glass: Boolean = true,
    val hideLabel: Boolean = false
) {
    val isEmpty: Boolean get() = tint == null && textColor == null && imagePath == null

    fun toJson(): JSONObject = JSONObject().apply {
        tint?.let { put("tint", it) }
        put("strength", tintStrength.toDouble())
        textColor?.let { put("text", it) }
        imagePath?.let { put("image", it) }
        put("glass", glass)
        put("hideLabel", hideLabel)
    }

    companion object {
        fun fromJson(o: JSONObject) = KeyStyle(
            tint = if (o.has("tint")) o.getInt("tint") else null,
            tintStrength = o.optDouble("strength", 0.55).toFloat(),
            textColor = if (o.has("text")) o.getInt("text") else null,
            imagePath = if (o.has("image")) o.getString("image") else null,
            glass = o.optBoolean("glass", true),
            hideLabel = o.optBoolean("hideLabel", false)
        )
    }
}

/** Everything the user can change about the look of the keys. */
data class AppearanceConfig(
    val customEnabled: Boolean = false,
    val preset: ThemePreset = ThemePreset.STOCK,
    val keyTint: Int = 0xFF0A84FF.toInt(),
    val keyTintStrength: Float = 0.35f,
    val panelTint: Int = 0xFF5AC8FA.toInt(),
    val panelTintStrength: Float = 0.25f,
    val glassKeys: Boolean = true,
    val perKey: Map<String, KeyStyle> = emptyMap(),
    /** iOS 26 Liquid Glass panel (see-through, blurred). Off = the solid panel. */
    val glassBackground: Boolean = true,
    /** 0 = no tint, otherwise the colour mixed into the glass. */
    val glassTint: Int = 0,
    val glassTintStrength: Float = 0.25f,
    /** How see-through the glass is (0 = solid, 1 = almost clear). */
    val glassTransparency: Float = 0.45f,
    /** Blur what is behind the keyboard (Android 12+ window blur). */
    val glassBlur: Boolean = true,
    /** How strong the background blur is in dp (0 = sharp, 80 = ultra frosted). */
    val glassBlurRadiusDp: Int = 36,
    /** How liquid/glossy the glass sheen and rims look (0 = matte, 1 = high liquid sheen). */
    val glassLiquidIntensity: Float = 0.68f,
    /** Colour Editor: element id (ThemeElements) → ARGB, for the light and the dark look. */
    val colorsLight: Map<String, Int> = emptyMap(),
    val colorsDark: Map<String, Int> = emptyMap(),
    /** Material You colours of this phone (filled in when loaded; 0 = not available). */
    val dynamicKey: Int = 0,
    val dynamicPanel: Int = 0
) {
    /** Stock iOS look: no tints, no glass sheen, no per-key overrides. */
    val isStock: Boolean get() = !customEnabled

    /** True when any Liquid Glass, transparency, tint, intensity, or blur setting differs from defaults. */
    val hasCustomGlassSettings: Boolean
        get() = !glassBackground ||
            !glassBlur ||
            !glassKeys ||
            glassTint != 0 ||
            kotlin.math.abs(glassTintStrength - DEFAULT_GLASS_TINT_STRENGTH) > 0.01f ||
            kotlin.math.abs(glassTransparency - DEFAULT_GLASS_TRANSPARENCY) > 0.01f ||
            glassBlurRadiusDp != DEFAULT_GLASS_BLUR_RADIUS_DP ||
            kotlin.math.abs(glassLiquidIntensity - DEFAULT_GLASS_LIQUID_INTENSITY) > 0.01f

    /**
     * Clean state when switching themes: custom themes start pure at their own default
     * look with no leftover glass/blur/tint/color overrides; Stock restores default glass.
     */
    fun forThemeSelection(picked: ThemePreset): AppearanceConfig = copy(
        customEnabled = picked != ThemePreset.STOCK,
        preset = picked,
        glassBackground = picked == ThemePreset.STOCK,
        glassTint = 0,
        glassTintStrength = DEFAULT_GLASS_TINT_STRENGTH,
        glassTransparency = DEFAULT_GLASS_TRANSPARENCY,
        glassBlur = picked == ThemePreset.STOCK,
        glassBlurRadiusDp = DEFAULT_GLASS_BLUR_RADIUS_DP,
        glassLiquidIntensity = DEFAULT_GLASS_LIQUID_INTENSITY,
        glassKeys = picked == ThemePreset.STOCK,
        colorsLight = emptyMap(),
        colorsDark = emptyMap(),
        perKey = emptyMap()
    )

    /** Restores Liquid Glass, intensity, transparency, tint, and blur to balanced defaults. */
    fun withDefaultGlass(): AppearanceConfig = copy(
        glassBackground = true,
        glassTint = 0,
        glassTintStrength = DEFAULT_GLASS_TINT_STRENGTH,
        glassTransparency = DEFAULT_GLASS_TRANSPARENCY,
        glassBlur = true,
        glassBlurRadiusDp = DEFAULT_GLASS_BLUR_RADIUS_DP,
        glassLiquidIntensity = DEFAULT_GLASS_LIQUID_INTENSITY,
        glassKeys = true
    )

    fun perKeyJson(): String {
        val root = JSONObject()
        for ((id, style) in perKey) if (!style.isEmpty) root.put(id, style.toJson())
        return root.toString()
    }

    companion object {
        const val DEFAULT_GLASS_TRANSPARENCY = 0.45f
        const val DEFAULT_GLASS_BLUR_RADIUS_DP = 36
        const val DEFAULT_GLASS_LIQUID_INTENSITY = 0.68f
        const val DEFAULT_GLASS_TINT_STRENGTH = 0.25f

        fun parsePerKey(json: String?): Map<String, KeyStyle> {
            if (json.isNullOrBlank()) return emptyMap()
            return try {
                val o = JSONObject(json)
                val out = LinkedHashMap<String, KeyStyle>()
                val it = o.keys()
                while (it.hasNext()) {
                    val k = it.next()
                    out[k] = KeyStyle.fromJson(o.getJSONObject(k))
                }
                out
            } catch (_: Exception) {
                emptyMap()
            }
        }
    }
}

/** Persists [AppearanceConfig] in the keyboard's SharedPreferences. */
class AppearanceStore(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("ios_keyboard_prefs", Context.MODE_PRIVATE)

    fun load(): AppearanceConfig = AppearanceConfig(
        customEnabled = prefs.getBoolean("appearance_custom", false),
        preset = runCatching { ThemePreset.valueOf(prefs.getString("appearance_preset", "STOCK")!!) }
            .getOrDefault(ThemePreset.STOCK),
        keyTint = prefs.getInt("appearance_key_tint", 0xFF0A84FF.toInt()),
        keyTintStrength = prefs.getFloat("appearance_key_tint_strength", 0.35f),
        panelTint = prefs.getInt("appearance_panel_tint", 0xFF5AC8FA.toInt()),
        panelTintStrength = prefs.getFloat("appearance_panel_tint_strength", 0.25f),
        glassKeys = prefs.getBoolean("appearance_glass_keys", true),
        perKey = AppearanceConfig.parsePerKey(prefs.getString("appearance_per_key", null)),
        glassBackground = prefs.getBoolean("glass_background", true),
        glassTint = prefs.getInt("glass_tint", 0),
        glassTintStrength = prefs.getFloat("glass_tint_strength", 0.25f),
        glassTransparency = prefs.getFloat("glass_transparency", 0.45f),
        glassBlur = prefs.getBoolean("glass_blur", true),
        glassBlurRadiusDp = prefs.getInt("glass_blur_radius_dp", 36).coerceIn(0, 80),
        glassLiquidIntensity = prefs.getFloat("glass_liquid_intensity", 0.68f).coerceIn(0f, 1f),
        colorsLight = ThemeElements.parse(prefs.getString("appearance_colors_light", null)),
        colorsDark = ThemeElements.parse(prefs.getString("appearance_colors_dark", null)),
        dynamicKey = dynamicColor(appContext, "system_accent1_500"),
        dynamicPanel = dynamicColor(appContext, "system_accent2_500")
    )

    private val appContext = context.applicationContext ?: context

    /** A Material You system colour (Android 12+), or 0. */
    private fun dynamicColor(ctx: Context, name: String): Int {
        if (android.os.Build.VERSION.SDK_INT < 31) return 0
        return try {
            val id = ctx.resources.getIdentifier(name, "color", "android")
            if (id == 0) 0 else ctx.getColor(id)
        } catch (_: Exception) { 0 }
    }

    fun save(c: AppearanceConfig) {
        prefs.edit()
            .putBoolean("appearance_custom", c.customEnabled)
            .putString("appearance_preset", c.preset.name)
            .putInt("appearance_key_tint", c.keyTint)
            .putFloat("appearance_key_tint_strength", c.keyTintStrength)
            .putInt("appearance_panel_tint", c.panelTint)
            .putFloat("appearance_panel_tint_strength", c.panelTintStrength)
            .putBoolean("appearance_glass_keys", c.glassKeys)
            .putString("appearance_per_key", c.perKeyJson())
            .putBoolean("glass_background", c.glassBackground)
            .putInt("glass_tint", c.glassTint)
            .putFloat("glass_tint_strength", c.glassTintStrength)
            .putFloat("glass_transparency", c.glassTransparency)
            .putBoolean("glass_blur", c.glassBlur)
            .putInt("glass_blur_radius_dp", c.glassBlurRadiusDp.coerceIn(0, 80))
            .putFloat("glass_liquid_intensity", c.glassLiquidIntensity.coerceIn(0f, 1f))
            .putString("appearance_colors_light", ThemeElements.toJson(c.colorsLight))
            .putString("appearance_colors_dark", ThemeElements.toJson(c.colorsDark))
            .apply()
    }
}

/** Pure colour maths used to derive tinted themes. */
object ColorMath {
    fun alpha(c: Int) = (c ushr 24) and 0xFF
    fun red(c: Int) = (c shr 16) and 0xFF
    fun green(c: Int) = (c shr 8) and 0xFF
    fun blue(c: Int) = c and 0xFF
    fun argb(a: Int, r: Int, g: Int, b: Int) =
        (a.coerceIn(0, 255) shl 24) or (r.coerceIn(0, 255) shl 16) or (g.coerceIn(0, 255) shl 8) or b.coerceIn(0, 255)

    /** Mixes the RGB of [over] into [base] by [amount] (0..1); keeps the alpha of [base]. */
    fun mix(base: Int, over: Int, amount: Float): Int {
        val t = amount.coerceIn(0f, 1f)
        fun ch(a: Int, b: Int) = (a + (b - a) * t + 0.5f).toInt()
        return argb(alpha(base), ch(red(base), red(over)), ch(green(base), green(over)), ch(blue(base), blue(over)))
    }

    fun withAlpha(c: Int, a: Int) = (c and 0x00FFFFFF) or (a.coerceIn(0, 255) shl 24)

    /** Relative luminance (sRGB, 0..1). */
    fun luminance(c: Int): Double {
        fun lin(v: Int): Double {
            val s = v / 255.0
            return if (s <= 0.03928) s / 12.92 else Math.pow((s + 0.055) / 1.055, 2.4)
        }
        return 0.2126 * lin(red(c)) + 0.7152 * lin(green(c)) + 0.0722 * lin(blue(c))
    }

    /** Black or white, whichever reads better on [background]. */
    fun contrastText(background: Int): Int =
        if (luminance(background) > 0.36) 0xFF000000.toInt() else 0xFFFFFFFF.toInt()

    /** Alpha-composites [fg] over [bg]. */
    fun composite(fg: Int, bg: Int): Int {
        val fa = alpha(fg) / 255f
        val ba = alpha(bg) / 255f
        val outA = fa + ba * (1f - fa)
        if (outA <= 0.001f) return 0
        fun ch(fc: Int, bc: Int) = ((fc * fa + bc * ba * (1f - fa)) / outA + 0.5f).toInt().coerceIn(0, 255)
        return argb((outA * 255f + 0.5f).toInt(), ch(red(fg), red(bg)), ch(green(fg), green(bg)), ch(blue(fg), blue(bg)))
    }

    /** Resolves a potentially translucent foreground pill/card color over a background and theme polarity fallback. */
    fun resolveSurface(fg: Int, bg: Int, isDark: Boolean): Int {
        val fallback = if (isDark) 0xFF1C1C1E.toInt() else 0xFFF2F2F7.toInt()
        val resolvedBg = if (alpha(bg) < 255) composite(bg, fallback) else bg
        return if (alpha(fg) < 255) composite(fg, resolvedBg) else fg
    }

    /** WCAG contrast ratio (1.0..21.0) between two colors. */
    fun contrastRatio(c1: Int, c2: Int): Double {
        val l1 = luminance(c1)
        val l2 = luminance(c2)
        val hi = maxOf(l1, l2)
        val lo = minOf(l1, l2)
        return (hi + 0.05) / (lo + 0.05)
    }

    /** Crisp dark charcoal or white foreground with the stronger contrast on [bg]. */
    fun bestForeground(bg: Int): Int {
        val dark = 0xFF1C1C1E.toInt()
        val light = 0xFFFFFFFF.toInt()
        return if (contrastRatio(bg, dark) >= contrastRatio(bg, light)) dark else light
    }

    /** Keeps [preferred] if legible against [bg]; otherwise switches to [bestForeground]. */
    fun adaptiveColor(bg: Int, preferred: Int, minRatio: Double = 3.2): Int {
        val resolvedBg = if (alpha(bg) < 255) composite(bg, 0xFF808080.toInt()) else bg
        val resolvedFg = if (alpha(preferred) < 255) composite(preferred, resolvedBg) else preferred
        return if (contrastRatio(resolvedBg, resolvedFg) >= minRatio) preferred else bestForeground(resolvedBg)
    }

    /** Keeps [accent] if it stands out against [bg]; otherwise switches to [bestForeground]. */
    fun adaptiveAccent(bg: Int, accent: Int, minRatio: Double = 3.0): Int =
        adaptiveColor(bg, accent, minRatio)
}

/** Builds the final [ThemeColors] from the stock palette and the user's appearance config. */
object ThemeEngine {
    // Apply custom/tinted theme first so Liquid Glass, transparency, tint, and intensity layer on top of ALL themes.
    fun apply(base: ThemeColors, cfg: AppearanceConfig): ThemeColors = applyGlass(applyCustom(base, cfg), cfg)

    /**
     * Liquid Glass panel: works on Stock AND every Custom/Tinted theme. Preserves the
     * custom theme's signature palette while modulating opacity, tint, sheen, rim, and key glass.
     */
    fun applyGlass(base: ThemeColors, cfg: AppearanceConfig): ThemeColors {
        if (!cfg.glassBackground) {
            return if (base.customStyle.isNotEmpty()) base
            else base.copy(
                keyboardBackground = ColorMath.withAlpha(base.keyboardBackground, 0xFF),
                liquidIntensity = 0f,
                glassKeys = false
            )
        }
        val t = cfg.glassTransparency.coerceIn(0f, 1f)
        val liq = cfg.glassLiquidIntensity.coerceIn(0f, 1f)
        val isStockNeutral = base.customStyle.isEmpty() && !cfg.customEnabled
        // Panel opacity reacts smoothly to Glass Transparency while keeping keys legible.
        val panelAlpha = (255 * (1f - t * 0.78f)).toInt().coerceIn(48, 255)
        var panel = if (isStockNeutral) {
            if (base.isDark) 0xFF141416.toInt() else 0xFFE5E8EE.toInt()
        } else {
            ColorMath.withAlpha(base.keyboardBackground, 0xFF)
        }
        if (cfg.glassTint != 0) panel = ColorMath.mix(panel, cfg.glassTint, cfg.glassTintStrength)

        // Scale key/modifier/pill alpha relative to the theme's own base alpha so custom themes stay balanced.
        val keyScale = (1f - t * 0.38f).coerceIn(0.56f, 1f)
        val baseKeyAlpha = if (base.customStyle == "split_wave") ColorMath.alpha(base.keyBackground)
        else (if (base.isDark) 245 else 250)
        val keyAlpha = (baseKeyAlpha * keyScale).toInt().coerceIn(if (base.customStyle == "split_wave") 36 else 135, 255)
        val baseModAlpha = if (base.customStyle == "split_wave") ColorMath.alpha(base.modifierKeyBackground) else keyAlpha
        val modAlpha = if (base.customStyle == "split_wave") (baseModAlpha * keyScale).toInt().coerceIn(40, 255) else keyAlpha
        val pillAlpha = (keyAlpha + 14).coerceIn(if (base.customStyle == "split_wave") 140 else 160, 255)
        val highlightAlpha = ((if (base.isDark) 130 else 235) * (0.12f + 0.88f * liq)).toInt().coerceIn(0, 255)

        return base.copy(
            keyboardBackground = ColorMath.withAlpha(panel, panelAlpha),
            keyBackground = ColorMath.withAlpha(base.keyBackground, keyAlpha),
            modifierKeyBackground = ColorMath.withAlpha(base.modifierKeyBackground, modAlpha),
            keyShadow = ColorMath.withAlpha(
                base.keyShadow,
                (ColorMath.alpha(base.keyShadow) * (0.4f + 0.6f * (1f - t * 0.4f))).toInt()
            ),
            panelHighlight = ColorMath.withAlpha(0xFFFFFFFF.toInt(), highlightAlpha),
            topBarPillFill = ColorMath.withAlpha(base.topBarPillFill, pillAlpha),
            liquidIntensity = liq,
            glassKeys = cfg.glassKeys
        )
    }

    private fun applyCustom(base: ThemeColors, cfg: AppearanceConfig): ThemeColors {
        if (cfg.isStock) return base
        when (cfg.preset) {
            ThemePreset.PILLOW_WHITE -> return base.copy(
                isDark = false,
                keyboardBackground = 0xFFF6F7FA.toInt(),
                keyboardGlassStroke = 0x00FFFFFF,
                keyBackground = 0xFFFAFAFC.toInt(),
                keyBackgroundPressed = 0xFFE6E8EE.toInt(),
                keyShadow = 0x26000000,
                modifierKeyBackground = 0xFFF7F8FB.toInt(),
                modifierKeyBackgroundPressed = 0xFFE4E6EC.toInt(),
                textPrimary = 0xFF1E1E22.toInt(),
                textSecondary = 0xFF70737C.toInt(),
                accentBlue = 0xFF1877F2.toInt(),
                returnKeyBlue = 0xFF1877F2.toInt(),
                returnKeyText = 0xFFFFFFFF.toInt(),
                suggestionStripBackground = 0x00000000,
                suggestionStripText = 0xFF222226.toInt(),
                suggestionAutocorrectBackground = 0xFFFFFFFF.toInt(),
                popupBackground = 0xFFFFFFFF.toInt(),
                popupShadow = 0x2A000000,
                gestureTrailColor = 0x801877F2.toInt(),
                panelHighlight = 0xFFFFFFFF.toInt(),
                bottomIcon = 0xFF3C3C43.toInt(),
                topBarPillFill = 0xFFFFFFFF.toInt(),
                separator = 0x24000000,
                glassKeys = false,
                liquidIntensity = 0f,
                customStyle = "pillow_3d"
            )
            ThemePreset.SPLIT_WAVE -> return base.copy(
                isDark = true,
                keyboardBackground = 0xFF0E0E10.toInt(),
                keyboardGlassStroke = 0x28FFFFFF,
                keyBackground = 0x26FFFFFF,
                keyBackgroundPressed = 0x45FFFFFF,
                keyShadow = 0x33000000,
                modifierKeyBackground = 0x2EFFFFFF,
                modifierKeyBackgroundPressed = 0x4AFFFFFF,
                textPrimary = 0xFFFFFFFF.toInt(),
                textSecondary = 0xFFD0D0D6.toInt(),
                accentBlue = 0xFF1E75FF.toInt(),
                returnKeyBlue = 0xFF1E75FF.toInt(),
                returnKeyText = 0xFFFFFFFF.toInt(),
                suggestionStripBackground = 0x00000000,
                suggestionStripText = 0xFF1C1C1E.toInt(),
                suggestionAutocorrectBackground = 0xE6FFFFFF.toInt(),
                popupBackground = 0xEE1C1C1F.toInt(),
                popupShadow = 0x55000000,
                gestureTrailColor = 0x801E75FF.toInt(),
                panelHighlight = 0x55FFFFFF,
                bottomIcon = 0xFFFFFFFF.toInt(),
                topBarPillFill = 0xD9FFFFFF.toInt(),
                separator = 0x44888888,
                glassKeys = true,
                liquidIntensity = 0.85f,
                customStyle = "split_wave"
            )
            ThemePreset.TYPEWRITER -> return base.copy(
                isDark = false,
                keyboardBackground = 0xFF727270.toInt(),
                keyboardGlassStroke = 0x00FFFFFF,
                keyBackground = 0xFFFAFAF8.toInt(),
                keyBackgroundPressed = 0xFFE5E3DC.toInt(),
                keyShadow = 0x55000000,
                modifierKeyBackground = 0xFFF7F7F4.toInt(),
                modifierKeyBackgroundPressed = 0xFFE0DED7.toInt(),
                textPrimary = 0xFF2B2B29.toInt(),
                textSecondary = 0xFF62625E.toInt(),
                accentBlue = 0xFF4A4A48.toInt(),
                returnKeyBlue = 0xFFF7F7F4.toInt(),
                returnKeyText = 0xFF2B2B29.toInt(),
                suggestionStripBackground = 0x00000000,
                suggestionStripText = 0xFFF8F8F6.toInt(),
                suggestionAutocorrectBackground = 0xFF9C9C9A.toInt(),
                popupBackground = 0xFFFAFAF8.toInt(),
                popupShadow = 0x55000000,
                gestureTrailColor = 0x80FFFFFF.toInt(),
                panelHighlight = 0x33FFFFFF,
                bottomIcon = 0xFFF2F2F0.toInt(),
                topBarPillFill = 0xFFE8E8E6.toInt(),
                separator = 0x44FFFFFF,
                glassKeys = false,
                liquidIntensity = 0f,
                customStyle = "typewriter"
            )
            ThemePreset.NIGHT_VISION -> return base.copy(
                isDark = true,
                keyboardBackground = 0xFF062119.toInt(),
                keyboardGlassStroke = 0x1852E5B7,
                keyBackground = 0xFF28735B.toInt(),
                keyBackgroundPressed = 0xFF3E9478.toInt(),
                keyShadow = 0x66000000,
                modifierKeyBackground = 0xFF134033.toInt(),
                modifierKeyBackgroundPressed = 0xFF1D5A48.toInt(),
                textPrimary = 0xFFC5F4E4.toInt(),
                textSecondary = 0xFF1F5444.toInt(),
                accentBlue = 0xFF3CD6A3.toInt(),
                returnKeyBlue = 0xFF1A5241.toInt(),
                returnKeyText = 0xFFB8EFE0.toInt(),
                suggestionStripBackground = 0x00000000,
                suggestionStripText = 0xFFC5F4E4.toInt(),
                suggestionAutocorrectBackground = 0xFF1E5C49.toInt(),
                popupBackground = 0xFF1C5A46.toInt(),
                popupShadow = 0x77000000,
                gestureTrailColor = 0x805CE6B8.toInt(),
                panelHighlight = 0x285CE6B8,
                bottomIcon = 0xFFB8EFE0.toInt(),
                topBarPillFill = 0xFF174A3B.toInt(),
                separator = 0x336AE0BC,
                glassKeys = false,
                liquidIntensity = 0.2f,
                customStyle = "night_vision"
            )
            ThemePreset.POCKET_BLACK -> return base.copy(
                isDark = true,
                keyboardBackground = 0xFF0A0A0C.toInt(),
                keyboardGlassStroke = 0x22FFFFFF,
                keyBackground = 0xFF18181B.toInt(),
                keyBackgroundPressed = 0xFF2C2C32.toInt(),
                keyShadow = 0x99000000.toInt(),
                modifierKeyBackground = 0xFF121215.toInt(),
                modifierKeyBackgroundPressed = 0xFF26262B.toInt(),
                textPrimary = 0xFFE6E6EC.toInt(),
                textSecondary = 0xFF8A8A94.toInt(),
                accentBlue = 0xFF8E8E98.toInt(),
                returnKeyBlue = 0xFF18181B.toInt(),
                returnKeyText = 0xFFFFFFFF.toInt(),
                suggestionStripBackground = 0x00000000,
                suggestionStripText = 0xFFDCDCE2.toInt(),
                suggestionAutocorrectBackground = 0xFF232327.toInt(),
                popupBackground = 0xFF222226.toInt(),
                popupShadow = 0x88000000.toInt(),
                gestureTrailColor = 0x80FFFFFF.toInt(),
                panelHighlight = 0x26FFFFFF,
                bottomIcon = 0xFFDCDCE2.toInt(),
                topBarPillFill = 0xFF222226.toInt(),
                separator = 0x33FFFFFF,
                glassKeys = false,
                liquidIntensity = 0.15f,
                customStyle = "pocket_black"
            )
            ThemePreset.LEAD_GRADIENT -> return base.copy(
                isDark = true,
                keyboardBackground = 0xFF2C3138.toInt(),
                keyboardGlassStroke = 0x24FFFFFF,
                keyBackground = 0xFF707680.toInt(),
                keyBackgroundPressed = 0xFF8A919C.toInt(),
                keyShadow = 0x66000000,
                modifierKeyBackground = 0xFF21252B.toInt(),
                modifierKeyBackgroundPressed = 0xFF343A43.toInt(),
                textPrimary = 0xFFFFFFFF.toInt(),
                textSecondary = 0xFFAEB4BC.toInt(),
                accentBlue = 0xFF8C96A5.toInt(),
                returnKeyBlue = 0xFF23272E.toInt(),
                returnKeyText = 0xFFFFFFFF.toInt(),
                suggestionStripBackground = 0x00000000,
                suggestionStripText = 0xFFEAECEF.toInt(),
                suggestionAutocorrectBackground = 0xFF454B54.toInt(),
                popupBackground = 0xFF434850.toInt(),
                popupShadow = 0x77000000,
                gestureTrailColor = 0x80C9CDD3.toInt(),
                panelHighlight = 0x30FFFFFF,
                bottomIcon = 0xFFE4E7EC.toInt(),
                topBarPillFill = 0xFF3D424A.toInt(),
                separator = 0x38FFFFFF,
                glassKeys = false,
                liquidIntensity = 0.22f,
                customStyle = "lead_gradient"
            )
            ThemePreset.SNOW_GAMING -> return base.copy(
                isDark = true,
                keyboardBackground = 0xFF0A0F18.toInt(),
                keyboardGlassStroke = 0x28A8C2E0,
                keyBackground = 0xFF141D2B.toInt(),
                keyBackgroundPressed = 0xFF243349.toInt(),
                keyShadow = 0x80000000.toInt(),
                modifierKeyBackground = 0xFF162030.toInt(),
                modifierKeyBackgroundPressed = 0xFF25344B.toInt(),
                textPrimary = 0xFFFFFFFF.toInt(),
                textSecondary = 0xFF7B8FA8.toInt(),
                accentBlue = 0xFFB8CCE4.toInt(),
                returnKeyBlue = 0xFFE0E5EC.toInt(),
                returnKeyText = 0xFF1A2230.toInt(),
                suggestionStripBackground = 0x00000000,
                suggestionStripText = 0xFFE8EEF6.toInt(),
                suggestionAutocorrectBackground = 0xFF223044.toInt(),
                popupBackground = 0xFF1F2D40.toInt(),
                popupShadow = 0x80000000.toInt(),
                gestureTrailColor = 0x80D8E4F2.toInt(),
                panelHighlight = 0x35C8DCF2,
                bottomIcon = 0xFFDCE4F0.toInt(),
                topBarPillFill = 0xFF1F2B3D.toInt(),
                separator = 0x35B8CCE4,
                glassKeys = false,
                liquidIntensity = 0.35f,
                customStyle = "snow_gaming"
            )
            ThemePreset.RETRO_ORANGE -> return base.copy(
                isDark = true,
                keyboardBackground = 0xFF0B0B0C.toInt(),
                keyboardGlassStroke = 0x18FFFFFF,
                keyBackground = 0xFFECEEF0.toInt(),
                keyBackgroundPressed = 0xFFD4D7DC.toInt(),
                keyShadow = 0x77000000,
                modifierKeyBackground = 0xFF242426.toInt(),
                modifierKeyBackgroundPressed = 0xFF3A3A3E.toInt(),
                textPrimary = 0xFF2B2D30.toInt(),
                textSecondary = 0xFF6B6E75.toInt(),
                accentBlue = 0xFFE06D2A.toInt(),
                returnKeyBlue = 0xFF242426.toInt(),
                returnKeyText = 0xFFFFFFFF.toInt(),
                suggestionStripBackground = 0x00000000,
                suggestionStripText = 0xFFF2F2F4.toInt(),
                suggestionAutocorrectBackground = 0xFF2C2C2E.toInt(),
                popupBackground = 0xFFECEEF0.toInt(),
                popupShadow = 0x77000000,
                gestureTrailColor = 0x99E06D2A.toInt(),
                panelHighlight = 0x26FFFFFF,
                bottomIcon = 0xFFECEEF0.toInt(),
                topBarPillFill = 0xFF2A2A2D.toInt(),
                separator = 0x38FFFFFF,
                glassKeys = false,
                liquidIntensity = 0.1f,
                customStyle = "retro_orange"
            )
            ThemePreset.MINIMAL_BLACK -> return base.copy(
                isDark = true,
                keyboardBackground = 0xFF060607.toInt(),
                keyboardGlassStroke = 0x1AFFFFFF,
                keyBackground = 0xFF232326.toInt(),
                keyBackgroundPressed = 0xFF38383D.toInt(),
                keyShadow = 0x88000000.toInt(),
                modifierKeyBackground = 0xFF0B0B0D.toInt(),
                modifierKeyBackgroundPressed = 0xFF1F1F22.toInt(),
                textPrimary = 0xFFFFFFFF.toInt(),
                textSecondary = 0xFF7D7D84.toInt(),
                accentBlue = 0xFFFFFFFF.toInt(),
                returnKeyBlue = 0xFF0B0B0D.toInt(),
                returnKeyText = 0xFFFFFFFF.toInt(),
                suggestionStripBackground = 0x00000000,
                suggestionStripText = 0xFFF0F0F2.toInt(),
                suggestionAutocorrectBackground = 0xFF1F1F22.toInt(),
                popupBackground = 0xFF2A2A2E.toInt(),
                popupShadow = 0x88000000.toInt(),
                gestureTrailColor = 0x70FFFFFF,
                panelHighlight = 0x22FFFFFF,
                bottomIcon = 0xFFFFFFFF.toInt(),
                topBarPillFill = 0xFF222225.toInt(),
                separator = 0x2EFFFFFF,
                glassKeys = false,
                liquidIntensity = 0.18f,
                customStyle = "minimal_black"
            )
            ThemePreset.DARKST_GRID -> return base.copy(
                isDark = false,
                keyboardBackground = 0xFFE6E8EC.toInt(),
                keyboardGlassStroke = 0x00FFFFFF,
                keyBackground = 0xFF7F838C.toInt(),
                keyBackgroundPressed = 0xFF686C75.toInt(),
                keyShadow = 0x33000000,
                modifierKeyBackground = 0xFF24262B.toInt(),
                modifierKeyBackgroundPressed = 0xFF3B3E46.toInt(),
                textPrimary = 0xFFFFFFFF.toInt(),
                textSecondary = 0xFFD0D4DC.toInt(),
                accentBlue = 0xFF24262B.toInt(),
                returnKeyBlue = 0xFF24262B.toInt(),
                returnKeyText = 0xFFFFFFFF.toInt(),
                suggestionStripBackground = 0x00000000,
                suggestionStripText = 0xFF1E2024.toInt(),
                suggestionAutocorrectBackground = 0xFFFFFFFF.toInt(),
                popupBackground = 0xFF24262B.toInt(),
                popupShadow = 0x44000000,
                gestureTrailColor = 0x8024262B.toInt(),
                panelHighlight = 0xAAFFFFFF.toInt(),
                bottomIcon = 0xFF24262B.toInt(),
                topBarPillFill = 0xFFFFFFFF.toInt(),
                separator = 0x28000000,
                glassKeys = false,
                liquidIntensity = 0f,
                customStyle = "darkst_grid"
            )
            ThemePreset.SNES_WASD -> return base.copy(
                isDark = false,
                keyboardBackground = 0xFFCECACD.toInt(),
                keyboardGlassStroke = 0x00FFFFFF,
                keyBackground = 0xFFD6D3D6.toInt(),
                keyBackgroundPressed = 0xFFC0BDC2.toInt(),
                keyShadow = 0x38000000,
                modifierKeyBackground = 0xFFD0CDD2.toInt(),
                modifierKeyBackgroundPressed = 0xFFB9B6BC.toInt(),
                textPrimary = 0xFF262629.toInt(),
                textSecondary = 0xFF6B6A70.toInt(),
                accentBlue = 0xFF463FA0.toInt(),
                returnKeyBlue = 0xFF463FA0.toInt(),
                returnKeyText = 0xFFFFFFFF.toInt(),
                suggestionStripBackground = 0x00000000,
                suggestionStripText = 0xFF2A2930.toInt(),
                suggestionAutocorrectBackground = 0xFFE6E3E7.toInt(),
                popupBackground = 0xFFE8E5EA.toInt(),
                popupShadow = 0x44000000,
                gestureTrailColor = 0x80463FA0.toInt(),
                panelHighlight = 0x66FFFFFF,
                bottomIcon = 0xFF2D2C32.toInt(),
                topBarPillFill = 0xFFE6E3E7.toInt(),
                separator = 0x28000000,
                glassKeys = false,
                liquidIntensity = 0f,
                customStyle = "snes_wasd"
            )
            ThemePreset.CLOUD_PUPPY -> return base.copy(
                isDark = false,
                keyboardBackground = 0xFFFFFFFF.toInt(),
                keyboardGlassStroke = 0x16000000,
                keyBackground = 0xFFFFFFFF.toInt(),
                keyBackgroundPressed = 0xFFECEEF2.toInt(),
                keyShadow = 0x14000000,
                modifierKeyBackground = 0xFFD6D8DC.toInt(),
                modifierKeyBackgroundPressed = 0xFFC2C5CA.toInt(),
                textPrimary = 0xFF2B2B2E.toInt(),
                textSecondary = 0xFF666870.toInt(),
                accentBlue = 0xFF8C8F98.toInt(),
                returnKeyBlue = 0xFFD6D8DC.toInt(),
                returnKeyText = 0xFF2B2B2E.toInt(),
                suggestionStripBackground = 0x00000000,
                suggestionStripText = 0xFF4A4B50.toInt(),
                suggestionAutocorrectBackground = 0xFFF2F3F6.toInt(),
                popupBackground = 0xFFFFFFFF.toInt(),
                popupShadow = 0x28000000,
                gestureTrailColor = 0x669C9EA4.toInt(),
                panelHighlight = 0xFFFFFFFF.toInt(),
                bottomIcon = 0xFF5A5C62.toInt(),
                topBarPillFill = 0xFFF0F1F4.toInt(),
                separator = 0x22000000,
                glassKeys = false,
                liquidIntensity = 0f,
                customStyle = "cloud_puppy"
            )
            ThemePreset.LAKE_REFLECTION -> return base.copy(
                isDark = true,
                keyboardBackground = 0xFF041A21.toInt(),
                keyboardGlassStroke = 0x2267D2E2,
                keyBackground = 0xFF1F6A7A.toInt(),
                keyBackgroundPressed = 0xFF3DA7BA.toInt(),
                keyShadow = 0x77000000,
                modifierKeyBackground = 0xFF0C3440.toInt(),
                modifierKeyBackgroundPressed = 0xFF165060.toInt(),
                textPrimary = 0xFFB8EDF5.toInt(),
                textSecondary = 0xFF5FB0BF.toInt(),
                accentBlue = 0xFF67D2E2.toInt(),
                returnKeyBlue = 0xFF0F404D.toInt(),
                returnKeyText = 0xFFB8EDF5.toInt(),
                suggestionStripBackground = 0x00000000,
                suggestionStripText = 0xFFB8EDF5.toInt(),
                suggestionAutocorrectBackground = 0xFF114452.toInt(),
                popupBackground = 0xFF114452.toInt(),
                popupShadow = 0x80000000.toInt(),
                gestureTrailColor = 0x8867D2E2.toInt(),
                panelHighlight = 0x2A67D2E2,
                bottomIcon = 0xFFB8EDF5.toInt(),
                topBarPillFill = 0xFF0D3945.toInt(),
                separator = 0x3367D2E2,
                glassKeys = false,
                liquidIntensity = 0.2f,
                customStyle = "lake_reflection"
            )
            ThemePreset.MECHA_GREY -> return base.copy(
                isDark = false,
                keyboardBackground = 0xFFECEBE6.toInt(),
                keyboardGlassStroke = 0x00FFFFFF,
                keyBackground = 0xFFF7F7F4.toInt(),
                keyBackgroundPressed = 0xFFE2E1DC.toInt(),
                keyShadow = 0x36000000,
                modifierKeyBackground = 0xFF747A84.toInt(),
                modifierKeyBackgroundPressed = 0xFF5E646E.toInt(),
                textPrimary = 0xFF2F3238.toInt(),
                textSecondary = 0xFF6E7278.toInt(),
                accentBlue = 0xFFC8423B.toInt(),
                returnKeyBlue = 0xFFF7F7F4.toInt(),
                returnKeyText = 0xFF2F3238.toInt(),
                suggestionStripBackground = 0x00000000,
                suggestionStripText = 0xFF2F3238.toInt(),
                suggestionAutocorrectBackground = 0xFFFFFFFF.toInt(),
                popupBackground = 0xFFF7F7F4.toInt(),
                popupShadow = 0x44000000,
                gestureTrailColor = 0x88C8423B.toInt(),
                panelHighlight = 0x99FFFFFF.toInt(),
                bottomIcon = 0xFF2F3238.toInt(),
                topBarPillFill = 0xFFFFFFFF.toInt(),
                separator = 0x24000000,
                glassKeys = false,
                liquidIntensity = 0f,
                customStyle = "mecha_grey"
            )
            ThemePreset.MINT_CHOCO -> return base.copy(
                isDark = false,
                keyboardBackground = 0xFFC8A994.toInt(),
                keyboardGlassStroke = 0x00FFFFFF,
                keyBackground = 0xFFD5E5E7.toInt(),
                keyBackgroundPressed = 0xFFBDD1D4.toInt(),
                keyShadow = 0x33000000,
                modifierKeyBackground = 0xFF694D40.toInt(),
                modifierKeyBackgroundPressed = 0xFF52392E.toInt(),
                textPrimary = 0xFF2E2A28.toInt(),
                textSecondary = 0xFF5B5550.toInt(),
                accentBlue = 0xFF694D40.toInt(),
                returnKeyBlue = 0xFFD5E5E7.toInt(),
                returnKeyText = 0xFF2E2A28.toInt(),
                suggestionStripBackground = 0x00000000,
                suggestionStripText = 0xFF3E2C22.toInt(),
                suggestionAutocorrectBackground = 0xFFF6E6C9.toInt(),
                popupBackground = 0xFFF6E6C9.toInt(),
                popupShadow = 0x44000000,
                gestureTrailColor = 0x88694D40.toInt(),
                panelHighlight = 0x66FFFFFF,
                bottomIcon = 0xFF3E2C22.toInt(),
                topBarPillFill = 0xFFF6E6C9.toInt(),
                separator = 0x2A3E2C22,
                glassKeys = false,
                liquidIntensity = 0f,
                customStyle = "mint_choco"
            )
            ThemePreset.RAINY_DAY -> return base.copy(
                isDark = false,
                keyboardBackground = 0xFFAABCCB.toInt(),
                keyboardGlassStroke = 0x22FFFFFF,
                keyBackground = 0xFFF7F8FA.toInt(),
                keyBackgroundPressed = 0xFFE3E8EE.toInt(),
                keyShadow = 0x22000000,
                modifierKeyBackground = 0xFF9DAAB6.toInt(),
                modifierKeyBackgroundPressed = 0xFF8896A3.toInt(),
                textPrimary = 0xFF2A333B.toInt(),
                textSecondary = 0xFF6A7784.toInt(),
                accentBlue = 0xFF5A7388.toInt(),
                returnKeyBlue = 0xFF9DAAB6.toInt(),
                returnKeyText = 0xFF2A333B.toInt(),
                suggestionStripBackground = 0x00000000,
                suggestionStripText = 0xFF263038.toInt(),
                suggestionAutocorrectBackground = 0xFFF7F8FA.toInt(),
                popupBackground = 0xFFF7F8FA.toInt(),
                popupShadow = 0x33000000,
                gestureTrailColor = 0x885A7388.toInt(),
                panelHighlight = 0x77FFFFFF,
                bottomIcon = 0xFF2A333B.toInt(),
                topBarPillFill = 0xE6FFFFFF.toInt(),
                separator = 0x2A2A333B,
                glassKeys = false,
                liquidIntensity = 0.25f,
                customStyle = "rainy_day"
            )
            ThemePreset.SNES_CLASSIC -> return base.copy(
                isDark = false,
                keyboardBackground = 0xFFCECACD.toInt(),
                keyboardGlassStroke = 0x00FFFFFF,
                keyBackground = 0xFFD9D6DA.toInt(),
                keyBackgroundPressed = 0xFFC4C0C6.toInt(),
                keyShadow = 0x38000000,
                modifierKeyBackground = 0xFFA6A3DC.toInt(),
                modifierKeyBackgroundPressed = 0xFF8D89C8.toInt(),
                textPrimary = 0xFF2B2A30.toInt(),
                textSecondary = 0xFF6A6872.toInt(),
                accentBlue = 0xFF463FA0.toInt(),
                returnKeyBlue = 0xFF463FA0.toInt(),
                returnKeyText = 0xFFFFFFFF.toInt(),
                suggestionStripBackground = 0x00000000,
                suggestionStripText = 0xFF2B2A30.toInt(),
                suggestionAutocorrectBackground = 0xFFE6E3E8.toInt(),
                popupBackground = 0xFFE8E5EA.toInt(),
                popupShadow = 0x44000000,
                gestureTrailColor = 0x80463FA0.toInt(),
                panelHighlight = 0x66FFFFFF,
                bottomIcon = 0xFF2B2A30.toInt(),
                topBarPillFill = 0xFFE6E3E8.toInt(),
                separator = 0x26000000,
                glassKeys = false,
                liquidIntensity = 0f,
                customStyle = "snes_classic"
            )
            ThemePreset.SOFT_IOS -> return base.copy(
                isDark = false,
                keyboardBackground = 0xFFE2E6EC.toInt(),
                keyboardGlassStroke = 0x28FFFFFF,
                keyBackground = 0xFFFFFFFF.toInt(),
                keyBackgroundPressed = 0xFFE6EAF0.toInt(),
                keyShadow = 0x22000000,
                modifierKeyBackground = 0xFFFFFFFF.toInt(),
                modifierKeyBackgroundPressed = 0xFFE2E6EC.toInt(),
                textPrimary = 0xFF2C2E33.toInt(),
                textSecondary = 0xFF6F7580.toInt(),
                accentBlue = 0xFF1482FF.toInt(),
                returnKeyBlue = 0xFF1482FF.toInt(),
                returnKeyText = 0xFFFFFFFF.toInt(),
                suggestionStripBackground = 0x00000000,
                suggestionStripText = 0xFF2C2E33.toInt(),
                suggestionAutocorrectBackground = 0xFFFFFFFF.toInt(),
                popupBackground = 0xFFFFFFFF.toInt(),
                popupShadow = 0x2A000000,
                gestureTrailColor = 0x881482FF.toInt(),
                panelHighlight = 0xDDFFFFFF.toInt(),
                bottomIcon = 0xFF5A606B.toInt(),
                topBarPillFill = 0xFFFFFFFF.toInt(),
                separator = 0x20000000,
                glassKeys = false,
                liquidIntensity = 0.35f,
                customStyle = "soft_ios"
            )
            ThemePreset.BLACK_CAT -> return base.copy(
                isDark = false,
                keyboardBackground = 0xFFEFEFF2.toInt(),
                keyboardGlassStroke = 0x20000000,
                keyBackground = 0xFFFFFFFF.toInt(),
                keyBackgroundPressed = 0xFFE5E5EA.toInt(),
                keyShadow = 0x1A000000,
                modifierKeyBackground = 0xFF111113.toInt(),
                modifierKeyBackgroundPressed = 0xFF2C2C30.toInt(),
                textPrimary = 0xFF111113.toInt(),
                textSecondary = 0xFF6A6A70.toInt(),
                accentBlue = 0xFF111113.toInt(),
                returnKeyBlue = 0xFF111113.toInt(),
                returnKeyText = 0xFFFFFFFF.toInt(),
                suggestionStripBackground = 0x00000000,
                suggestionStripText = 0xFF111113.toInt(),
                suggestionAutocorrectBackground = 0xFFFFFFFF.toInt(),
                popupBackground = 0xFFFFFFFF.toInt(),
                popupShadow = 0x28000000,
                gestureTrailColor = 0x80111113.toInt(),
                panelHighlight = 0xCCFFFFFF.toInt(),
                bottomIcon = 0xFF111113.toInt(),
                topBarPillFill = 0xFFFFFFFF.toInt(),
                separator = 0x22000000,
                glassKeys = false,
                liquidIntensity = 0f,
                customStyle = "black_cat"
            )
            ThemePreset.TUXEDO_CAT -> return base.copy(
                isDark = false,
                keyboardBackground = 0xFFECEFF3.toInt(),
                keyboardGlassStroke = 0x18000000,
                keyBackground = 0xFFEAEDF2.toInt(),
                keyBackgroundPressed = 0xFFD2D7DF.toInt(),
                keyShadow = 0x36000000,
                modifierKeyBackground = 0xFF3E4652.toInt(),
                modifierKeyBackgroundPressed = 0xFF2D333D.toInt(),
                textPrimary = 0xFF22252A.toInt(),
                textSecondary = 0xFF5D6470.toInt(),
                accentBlue = 0xFF3E4652.toInt(),
                returnKeyBlue = 0xFFE6E9EE.toInt(),
                returnKeyText = 0xFF22252A.toInt(),
                suggestionStripBackground = 0x00000000,
                suggestionStripText = 0xFF22252A.toInt(),
                suggestionAutocorrectBackground = 0xFFFFFFFF.toInt(),
                popupBackground = 0xFFFFFFFF.toInt(),
                popupShadow = 0x38000000,
                gestureTrailColor = 0x883E4652.toInt(),
                panelHighlight = 0xAAFFFFFF.toInt(),
                bottomIcon = 0xFF2E343D.toInt(),
                topBarPillFill = 0xFFFFFFFF.toInt(),
                separator = 0x22000000,
                glassKeys = false,
                liquidIntensity = 0f,
                customStyle = "tuxedo_cat"
            )
            ThemePreset.DOODLE_BUNNY -> return base.copy(
                isDark = false,
                keyboardBackground = 0xFFFFFFFF.toInt(),
                keyboardGlassStroke = 0x18000000,
                keyBackground = 0xFFFFFFFF.toInt(),
                keyBackgroundPressed = 0xFFF3F4F7.toInt(),
                keyShadow = 0x14000000,
                modifierKeyBackground = 0xFFFFFFFF.toInt(),
                modifierKeyBackgroundPressed = 0xFFF0F1F4.toInt(),
                textPrimary = 0xFF3A3A3E.toInt(),
                textSecondary = 0xFF7D7D85.toInt(),
                accentBlue = 0xFFE898B0.toInt(),
                returnKeyBlue = 0xFFFFFFFF.toInt(),
                returnKeyText = 0xFF3A3A3E.toInt(),
                suggestionStripBackground = 0x00000000,
                suggestionStripText = 0xFF3A3A3E.toInt(),
                suggestionAutocorrectBackground = 0xFFF8F8FA.toInt(),
                popupBackground = 0xFFFFFFFF.toInt(),
                popupShadow = 0x22000000,
                gestureTrailColor = 0x88E898B0.toInt(),
                panelHighlight = 0xFFFFFFFF.toInt(),
                bottomIcon = 0xFF5A5A62.toInt(),
                topBarPillFill = 0xFFF6F6F9.toInt(),
                separator = 0x1E000000,
                glassKeys = false,
                liquidIntensity = 0f,
                customStyle = "doodle_bunny"
            )
            ThemePreset.RAINY_TYPE -> return base.copy(
                isDark = false,
                keyboardBackground = 0xFFAABCCB.toInt(),
                keyboardGlassStroke = 0x28FFFFFF,
                keyBackground = 0xFFF9F9F6.toInt(),
                keyBackgroundPressed = 0xFFE6E9EE.toInt(),
                keyShadow = 0x24000000,
                modifierKeyBackground = 0xFF98A9B8.toInt(),
                modifierKeyBackgroundPressed = 0xFF8395A5.toInt(),
                textPrimary = 0xFF28313A.toInt(),
                textSecondary = 0xFF5B6875.toInt(),
                accentBlue = 0xFF4D6A82.toInt(),
                returnKeyBlue = 0xFF98A9B8.toInt(),
                returnKeyText = 0xFF28313A.toInt(),
                suggestionStripBackground = 0x00000000,
                suggestionStripText = 0xFF242D36.toInt(),
                suggestionAutocorrectBackground = 0xFFF9F9F6.toInt(),
                popupBackground = 0xFFF9F9F6.toInt(),
                popupShadow = 0x33000000,
                gestureTrailColor = 0x884D6A82.toInt(),
                panelHighlight = 0x88FFFFFF.toInt(),
                bottomIcon = 0xFF28313A.toInt(),
                topBarPillFill = 0xE6FFFFFF.toInt(),
                separator = 0x2A28313A,
                glassKeys = false,
                liquidIntensity = 0.22f,
                customStyle = "rainy_type"
            )
            ThemePreset.CLASSIC_GREY -> return base.copy(
                isDark = false,
                keyboardBackground = 0xFFDCDDE1.toInt(),
                keyboardGlassStroke = 0x00FFFFFF,
                keyBackground = 0xFFFFFFFF.toInt(),
                keyBackgroundPressed = 0xFFEBECF0.toInt(),
                keyShadow = 0x2E000000,
                modifierKeyBackground = 0xFFFFFFFF.toInt(),
                modifierKeyBackgroundPressed = 0xFFE6E8EC.toInt(),
                textPrimary = 0xFF141416.toInt(),
                textSecondary = 0xFF6B6E75.toInt(),
                accentBlue = 0xFF007AFF.toInt(),
                returnKeyBlue = 0xFFFFFFFF.toInt(),
                returnKeyText = 0xFF141416.toInt(),
                suggestionStripBackground = 0x00000000,
                suggestionStripText = 0xFF141416.toInt(),
                suggestionAutocorrectBackground = 0xFFFFFFFF.toInt(),
                popupBackground = 0xFFFFFFFF.toInt(),
                popupShadow = 0x2A000000,
                gestureTrailColor = 0x80007AFF.toInt(),
                panelHighlight = 0x88FFFFFF.toInt(),
                bottomIcon = 0xFF1C1C1E.toInt(),
                topBarPillFill = 0xFFFFFFFF.toInt(),
                separator = 0x22000000,
                glassKeys = false,
                liquidIntensity = 0f,
                customStyle = "classic_grey"
            )
            ThemePreset.WIREFRAME_KEY -> return base.copy(
                isDark = false,
                keyboardBackground = 0xFFFFFFFF.toInt(),
                keyboardGlassStroke = 0x1F000000,
                keyBackground = 0xFFFFFFFF.toInt(),
                keyBackgroundPressed = 0xFFEEEEF2.toInt(),
                keyShadow = 0x00000000,
                modifierKeyBackground = 0xFFFFFFFF.toInt(),
                modifierKeyBackgroundPressed = 0xFFE8E8ED.toInt(),
                textPrimary = 0xFF1A1A1C.toInt(),
                textSecondary = 0xFF55555A.toInt(),
                accentBlue = 0xFF1A1A1C.toInt(),
                returnKeyBlue = 0xFFFFFFFF.toInt(),
                returnKeyText = 0xFF1A1A1C.toInt(),
                suggestionStripBackground = 0x00000000,
                suggestionStripText = 0xFF1A1A1C.toInt(),
                suggestionAutocorrectBackground = 0xFFF5F5F7.toInt(),
                popupBackground = 0xFFFFFFFF.toInt(),
                popupShadow = 0x20000000,
                gestureTrailColor = 0x771A1A1C.toInt(),
                panelHighlight = 0x00FFFFFF,
                bottomIcon = 0xFF1A1A1C.toInt(),
                topBarPillFill = 0xFFF4F4F6.toInt(),
                separator = 0x22000000,
                glassKeys = false,
                liquidIntensity = 0f,
                customStyle = "wireframe_key"
            )
            ThemePreset.SQUARE_GOOSE -> return base.copy(
                isDark = true,
                keyboardBackground = 0xFF3F5666.toInt(),
                keyboardGlassStroke = 0x20FFFFFF,
                keyBackground = 0xFFF7F5F0.toInt(),
                keyBackgroundPressed = 0xFFE3E0D8.toInt(),
                keyShadow = 0x2E000000,
                modifierKeyBackground = 0xFFAAB8C2.toInt(),
                modifierKeyBackgroundPressed = 0xFF93A3AE.toInt(),
                textPrimary = 0xFF283A47.toInt(),
                textSecondary = 0xFF5F7280.toInt(),
                accentBlue = 0xFF88A4B8.toInt(),
                returnKeyBlue = 0xFFAAB8C2.toInt(),
                returnKeyText = 0xFF283A47.toInt(),
                suggestionStripBackground = 0x00000000,
                suggestionStripText = 0xFFF2F5F7.toInt(),
                suggestionAutocorrectBackground = 0xFF516B7D.toInt(),
                popupBackground = 0xFFF7F5F0.toInt(),
                popupShadow = 0x44000000,
                gestureTrailColor = 0x88E59B3E.toInt(),
                panelHighlight = 0x33FFFFFF,
                bottomIcon = 0xFFF2F5F7.toInt(),
                topBarPillFill = 0xFF516B7D.toInt(),
                separator = 0x33FFFFFF,
                glassKeys = false,
                liquidIntensity = 0f,
                customStyle = "square_goose"
            )
            ThemePreset.BLACK_AND_WHITE -> return base.copy(
                isDark = false,
                keyboardBackground = 0xFFC5C7CC.toInt(),
                keyboardGlassStroke = 0x22FFFFFF,
                keyBackground = 0xFF212226.toInt(),
                keyBackgroundPressed = 0xFF373940.toInt(),
                keyShadow = 0x44000000,
                modifierKeyBackground = 0xFFF4F5F7.toInt(),
                modifierKeyBackgroundPressed = 0xFFE1E3E8.toInt(),
                textPrimary = 0xFFFFFFFF.toInt(),
                textSecondary = 0xFF9FA4AD.toInt(),
                accentBlue = 0xFF212226.toInt(),
                returnKeyBlue = 0xFFF4F5F7.toInt(),
                returnKeyText = 0xFF1A1B1F.toInt(),
                suggestionStripBackground = 0x00000000,
                suggestionStripText = 0xFF1A1B1F.toInt(),
                suggestionAutocorrectBackground = 0xFFFFFFFF.toInt(),
                popupBackground = 0xFF212226.toInt(),
                popupShadow = 0x55000000,
                gestureTrailColor = 0x80212226.toInt(),
                panelHighlight = 0x55FFFFFF,
                bottomIcon = 0xFF1A1B1F.toInt(),
                topBarPillFill = 0xFFFFFFFF.toInt(),
                separator = 0x28000000,
                glassKeys = false,
                liquidIntensity = 0f,
                customStyle = "black_and_white"
            )
            ThemePreset.CHARCOAL_DARK -> return base.copy(
                isDark = true,
                keyboardBackground = 0xFF1B1B1D.toInt(),
                keyboardGlassStroke = 0x1AFFFFFF,
                keyBackground = 0xFF565658.toInt(),
                keyBackgroundPressed = 0xFF6B6B6F.toInt(),
                keyShadow = 0x40000000,
                modifierKeyBackground = 0xFF3B3B3E.toInt(),
                modifierKeyBackgroundPressed = 0xFF505054.toInt(),
                textPrimary = 0xFFFFFFFF.toInt(),
                textSecondary = 0xFFD0D0D5.toInt(),
                accentBlue = 0xFFE0E0E5.toInt(),
                returnKeyBlue = 0xFF3B3B3E.toInt(),
                returnKeyText = 0xFFFFFFFF.toInt(),
                suggestionStripBackground = 0x00000000,
                suggestionStripText = 0xFFF2F2F5.toInt(),
                suggestionAutocorrectBackground = 0xFF3B3B3E.toInt(),
                popupBackground = 0xFF48484C.toInt(),
                popupShadow = 0x66000000,
                gestureTrailColor = 0x80FFFFFF.toInt(),
                panelHighlight = 0x22FFFFFF,
                bottomIcon = 0xFFFFFFFF.toInt(),
                topBarPillFill = 0xFF343438.toInt(),
                separator = 0x2EFFFFFF,
                glassKeys = false,
                liquidIntensity = 0.12f,
                customStyle = "charcoal_dark"
            )
            ThemePreset.SMOKED_GLASS -> return base.copy(
                isDark = true,
                keyboardBackground = 0xFF4A4644.toInt(),
                keyboardGlassStroke = 0x28FFFFFF,
                keyBackground = 0xFF7A7776.toInt(),
                keyBackgroundPressed = 0xFF908C8B.toInt(),
                keyShadow = 0x2A000000,
                modifierKeyBackground = 0xFF5B5756.toInt(),
                modifierKeyBackgroundPressed = 0xFF706C6A.toInt(),
                textPrimary = 0xFFFFFFFF.toInt(),
                textSecondary = 0xFFE2E0DE.toInt(),
                accentBlue = 0xFFEAE8E6.toInt(),
                returnKeyBlue = 0xFF5B5756.toInt(),
                returnKeyText = 0xFFFFFFFF.toInt(),
                suggestionStripBackground = 0x00000000,
                suggestionStripText = 0xFFFFFFFF.toInt(),
                suggestionAutocorrectBackground = 0xFF6B6765.toInt(),
                popupBackground = 0xFF6E6A68.toInt(),
                popupShadow = 0x44000000,
                gestureTrailColor = 0x88FFFFFF.toInt(),
                panelHighlight = 0x55FFFFFF,
                bottomIcon = 0xFFFFFFFF.toInt(),
                topBarPillFill = 0xFF625E5C.toInt(),
                separator = 0x33FFFFFF,
                glassKeys = false,
                liquidIntensity = 0.25f,
                customStyle = "smoked_glass"
            )
            else -> {}
        }
        val (keyTint, keyAmt, panelTint, panelAmt) = when (cfg.preset) {
            ThemePreset.STOCK -> return base.copy(glassKeys = cfg.glassKeys)
            ThemePreset.CUSTOM -> Quad(cfg.keyTint, cfg.keyTintStrength, cfg.panelTint, cfg.panelTintStrength)
            ThemePreset.DYNAMIC -> if (cfg.dynamicKey == 0) return base.copy(glassKeys = cfg.glassKeys) else Quad(
                cfg.dynamicKey, if (base.isDark) 0.40f else 0.24f,
                cfg.dynamicPanel, if (base.isDark) 0.30f else 0.26f
            )
            else -> Quad(
                cfg.preset.keyTint, if (base.isDark) 0.45f else 0.28f,
                cfg.preset.panelTint, if (base.isDark) 0.35f else 0.30f
            )
        }
        // Glass keys are a little see-through so the tinted panel glows through them.
        val keyAlpha = if (cfg.glassKeys) (if (base.isDark) 0xD0 else 0xE0) else 0xFF
        val key = ColorMath.withAlpha(ColorMath.mix(base.keyBackground, keyTint, keyAmt), keyAlpha)
        val keyPressed = ColorMath.withAlpha(ColorMath.mix(base.keyBackgroundPressed, keyTint, keyAmt + 0.1f), keyAlpha)
        val panel = ColorMath.mix(base.keyboardBackground, panelTint, panelAmt)
        val text = ColorMath.contrastText(ColorMath.withAlpha(key, 0xFF))
        val accent = ColorMath.withAlpha(keyTint, 0xFF)
        return base.copy(
            keyboardBackground = panel,
            keyBackground = key,
            keyBackgroundPressed = keyPressed,
            modifierKeyBackground = key,
            modifierKeyBackgroundPressed = keyPressed,
            textPrimary = text,
            accentBlue = accent,
            returnKeyBlue = accent,
            gestureTrailColor = ColorMath.withAlpha(accent, 0x88),
            popupBackground = ColorMath.withAlpha(ColorMath.mix(base.popupBackground, keyTint, keyAmt * 0.6f), 0xFF),
            suggestionAutocorrectBackground = ColorMath.withAlpha(key, 0xFF),
            glassKeys = cfg.glassKeys
        )
    }

    private data class Quad(val a: Int, val b: Float, val c: Int, val d: Float)

    /**
     * The last step of every keyboard look: Blue Accents, then the Colour Editor's own
     * colours (only while Custom Look is on). Used by the keyboard and the Settings preview.
     */
    fun finish(t: ThemeColors, cfg: AppearanceConfig, blueAccents: Boolean): ThemeColors {
        val blue = if (blueAccents) KeyboardTheme.withBlueAccents(t) else t
        if (!cfg.customEnabled) return blue
        return ThemeElements.applyAll(blue, if (blue.isDark) cfg.colorsDark else cfg.colorsLight)
    }
}

/** The parts of the keyboard the Colour Editor can colour. */
object ThemeElements {
    data class Element(val label: String, val id: String)

    private fun item(label: String, id: String) = Element(label, id)

    val ALL = listOf(
        item("Background", "keyboardBackground"),
        item("Keys", "keyBackground"),
        item("Pressed Keys", "keyBackgroundPressed"),
        item("Function Keys", "modifierKeyBackground"),
        item("Key Text", "textPrimary"),
        item("Hint Text", "textSecondary"),
        item("Action Key", "returnKeyBlue"),
        item("Action Key Text", "returnKeyText"),
        item("Prediction Text", "suggestionStripText"),
        item("Popups", "popupBackground"),
        item("Swipe Trail", "gestureTrailColor"),
        item("Icons Below Keys", "bottomIcon"),
        item("Accent", "accentBlue")
    )

    /** The colour [id] has in [t] (what the editor starts from). */
    fun get(t: ThemeColors, id: String): Int = when (id) {
        "keyboardBackground" -> t.keyboardBackground
        "keyBackground" -> t.keyBackground
        "keyBackgroundPressed" -> t.keyBackgroundPressed
        "modifierKeyBackground" -> t.modifierKeyBackground
        "textPrimary" -> t.textPrimary
        "textSecondary" -> t.textSecondary
        "returnKeyBlue" -> t.returnKeyBlue
        "returnKeyText" -> t.returnKeyText
        "suggestionStripText" -> t.suggestionStripText
        "popupBackground" -> t.popupBackground
        "gestureTrailColor" -> t.gestureTrailColor
        "bottomIcon" -> t.bottomIcon
        "accentBlue" -> t.accentBlue
        else -> 0
    }

    fun applyAll(t: ThemeColors, colors: Map<String, Int>): ThemeColors {
        var r = t
        for ((id, c) in colors) r = when (id) {
            "keyboardBackground" -> r.copy(keyboardBackground = c)
            "keyBackground" -> r.copy(keyBackground = c, suggestionAutocorrectBackground = ColorMath.withAlpha(c, 0xFF))
            "keyBackgroundPressed" -> r.copy(keyBackgroundPressed = c, modifierKeyBackgroundPressed = c)
            "modifierKeyBackground" -> r.copy(modifierKeyBackground = c)
            "textPrimary" -> r.copy(textPrimary = c)
            "textSecondary" -> r.copy(textSecondary = c)
            "returnKeyBlue" -> r.copy(returnKeyBlue = c)
            "returnKeyText" -> r.copy(returnKeyText = c)
            "suggestionStripText" -> r.copy(suggestionStripText = c)
            "popupBackground" -> r.copy(popupBackground = c)
            "gestureTrailColor" -> r.copy(gestureTrailColor = c)
            "bottomIcon" -> r.copy(bottomIcon = c)
            "accentBlue" -> r.copy(accentBlue = c)
            else -> r
        }
        return r
    }

    fun parse(json: String?): Map<String, Int> {
        if (json.isNullOrBlank()) return emptyMap()
        return try {
            val o = JSONObject(json)
            o.keys().asSequence().filter { k -> ALL.any { it.id == k } }.associateWith { o.getLong(it).toInt() }
        } catch (_: Exception) { emptyMap() }
    }

    fun toJson(m: Map<String, Int>): String = JSONObject().apply { for ((k, v) in m) put(k, v.toLong() and 0xFFFFFFFFL) }.toString()
}

/**
 * Theme files (Settings › Save / Load / Share Theme): the whole look as JSON, without
 * key pictures (those stay on the phone they were picked on).
 */
object ThemeFile {
    const val FORMAT = "ios-keyboard-theme"

    fun export(c: AppearanceConfig, themeMode: String, blueAccents: Boolean): String = JSONObject().apply {
        put("format", FORMAT); put("version", 1)
        put("themeMode", themeMode); put("blueAccents", blueAccents)
        put("custom", c.customEnabled); put("preset", c.preset.name)
        put("keyTint", c.keyTint.toLong() and 0xFFFFFFFFL); put("keyTintStrength", c.keyTintStrength.toDouble())
        put("panelTint", c.panelTint.toLong() and 0xFFFFFFFFL); put("panelTintStrength", c.panelTintStrength.toDouble())
        put("glassKeys", c.glassKeys); put("glassBackground", c.glassBackground)
        put("glassTint", c.glassTint.toLong() and 0xFFFFFFFFL); put("glassTintStrength", c.glassTintStrength.toDouble())
        put("glassTransparency", c.glassTransparency.toDouble()); put("glassBlur", c.glassBlur)
        put("glassBlurRadiusDp", c.glassBlurRadiusDp); put("glassLiquidIntensity", c.glassLiquidIntensity.toDouble())
        put("colorsLight", JSONObject(ThemeElements.toJson(c.colorsLight)))
        put("colorsDark", JSONObject(ThemeElements.toJson(c.colorsDark)))
        val keys = JSONObject()
        for ((id, st) in c.perKey) { val k = st.copy(imagePath = null); if (!k.isEmpty) keys.put(id, k.toJson()) }
        put("perKey", keys)
    }.toString(2)

    data class Loaded(val config: AppearanceConfig, val themeMode: String?, val blueAccents: Boolean?)

    /** The theme in [json] applied over [current] (key pictures kept), or null if it isn't a theme file. */
    fun import(json: String, current: AppearanceConfig): Loaded? = try {
        val o = JSONObject(json)
        if (o.optString("format") != FORMAT) null else {
            fun color(k: String, d: Int) = if (o.has(k)) o.getLong(k).toInt() else d
            fun f(k: String, d: Float) = o.optDouble(k, d.toDouble()).toFloat()
            val per = AppearanceConfig.parsePerKey(o.optJSONObject("perKey")?.toString())
            val merged = current.perKey.mapValues { (_, v) -> v } .toMutableMap()
            for ((id, st) in per) merged[id] = st.copy(imagePath = current.perKey[id]?.imagePath)
            Loaded(current.copy(
                customEnabled = o.optBoolean("custom", true),
                preset = runCatching { ThemePreset.valueOf(o.optString("preset", "CUSTOM")) }.getOrDefault(ThemePreset.CUSTOM),
                keyTint = color("keyTint", current.keyTint), keyTintStrength = f("keyTintStrength", current.keyTintStrength),
                panelTint = color("panelTint", current.panelTint), panelTintStrength = f("panelTintStrength", current.panelTintStrength),
                glassKeys = o.optBoolean("glassKeys", current.glassKeys), glassBackground = o.optBoolean("glassBackground", current.glassBackground),
                glassTint = color("glassTint", current.glassTint), glassTintStrength = f("glassTintStrength", current.glassTintStrength),
                glassTransparency = f("glassTransparency", current.glassTransparency), glassBlur = o.optBoolean("glassBlur", current.glassBlur),
                glassBlurRadiusDp = o.optInt("glassBlurRadiusDp", current.glassBlurRadiusDp).coerceIn(0, 80),
                glassLiquidIntensity = f("glassLiquidIntensity", current.glassLiquidIntensity).coerceIn(0f, 1f),
                colorsLight = ThemeElements.parse(o.optJSONObject("colorsLight")?.toString()),
                colorsDark = ThemeElements.parse(o.optJSONObject("colorsDark")?.toString()),
                perKey = merged
            ), o.optString("themeMode").takeIf { it.isNotEmpty() }, if (o.has("blueAccents")) o.getBoolean("blueAccents") else null)
        }
    } catch (_: Exception) { null }
}
