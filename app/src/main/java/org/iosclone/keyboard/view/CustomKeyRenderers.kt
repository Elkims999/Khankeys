package org.iosclone.keyboard.view

import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import org.iosclone.keyboard.layout.KeyDefinition
import org.iosclone.keyboard.layout.KeyType
import org.iosclone.keyboard.theme.ColorMath
import kotlin.math.hypot
import kotlin.math.pow

/**
 * Bespoke, allocation-light Canvas renderers for the 9 new free custom themes:
 * night_vision, pocket_black, lead_gradient, snow_gaming, retro_orange,
 * minimal_black, darkst_grid, snes_wasd, and cloud_puppy.
 */
class CustomKeyRenderers {
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val shadow = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rect = RectF()
    private val inner = RectF()
    private val cloudPath = Path()
    private val accentPath = Path()
    private val shaderCache = HashMap<Long, Shader>()

    private val darkstBlackLetters = setOf("w", "r", "t", "i", "o", "p", "x", "c", "n")
    private val snesBlackLetters = setOf("w", "a", "s", "d")
    private val snesLavenderLetters = setOf("o", "p")
    private val snesIndigoLetters = setOf("k", "l")
    private val snowWhiteLetters = setOf("w", "a", "s", "d")
    private val mechaRedLetters = setOf("h", "j", "k", "n", ".")
    private val mintChocoBrownLetters = setOf("q", "w", "e", "r", "t", "v", "b", "n", "m", ",", ".")
    private val mintChocoVanillaLetters = setOf("h", "j", "k", "l", "ñ")

    fun clearCaches() {
        shaderCache.clear()
    }

    /** Returns true if [style] is handled by this renderer class. */
    fun handles(style: String): Boolean = when (style) {
        "night_vision", "pocket_black", "lead_gradient", "snow_gaming",
        "retro_orange", "minimal_black", "darkst_grid", "snes_wasd", "cloud_puppy",
        "lake_reflection", "mecha_grey", "mint_choco", "rainy_day", "snes_classic", "soft_ios",
        "black_cat", "tuxedo_cat", "doodle_bunny", "rainy_type", "classic_grey",
        "wireframe_key", "square_goose", "black_and_white", "charcoal_dark", "smoked_glass" -> true
        else -> false
    }

    /** Corner radius tuned for each custom theme. */
    fun cornerRadius(style: String, rowHeight: Float, d: Float): Float? = when (style) {
        "night_vision", "lead_gradient", "minimal_black", "lake_reflection" -> (rowHeight * 0.25f).coerceIn(9f * d, 14f * d)
        "pocket_black" -> 4.5f * d
        "snow_gaming", "mecha_grey", "mint_choco", "rainy_day", "rainy_type" -> (rowHeight * 0.22f).coerceIn(8f * d, 12f * d)
        "retro_orange" -> (rowHeight * 0.20f).coerceIn(7f * d, 11f * d)
        "darkst_grid", "classic_grey", "charcoal_dark", "smoked_glass" -> 6.5f * d
        "wireframe_key" -> 5.5f * d
        "snes_wasd", "snes_classic" -> (rowHeight * 0.43f).coerceIn(14f * d, 24f * d)
        "cloud_puppy", "black_cat", "doodle_bunny" -> (rowHeight * 0.23f).coerceIn(8f * d, 12f * d)
        "tuxedo_cat", "black_and_white" -> (rowHeight * 0.24f).coerceIn(8f * d, 13f * d)
        "square_goose" -> (rowHeight * 0.34f).coerceIn(10f * d, 16f * d)
        "soft_ios" -> (rowHeight * 0.24f).coerceIn(8f * d, 13f * d)
        else -> null
    }

    /** Returns foreground glyph/icon color for [key] on [style], so contrast is always faithful. */
    fun foregroundColor(style: String, key: KeyDefinition, viewW: Float, viewH: Float): Int {
        val ch = key.label.lowercase()
        val glow = radialGlow(key.bounds, viewW, viewH)
        return when (style) {
            "night_vision" -> if (glow > 0.56f && key.keyType == KeyType.CHARACTER) 0xFF0A3A2B.toInt() else 0xFFC5F4E4.toInt()
            "lead_gradient" -> if (glow > 0.56f && key.keyType == KeyType.CHARACTER) 0xFF1E2228.toInt() else 0xFFF4F6F8.toInt()
            "lake_reflection" -> if (lakeGlow(key.bounds, viewW, viewH) > 0.52f && key.keyType == KeyType.CHARACTER) 0xFF0A4754.toInt() else 0xFFB8EDF5.toInt()
            "mecha_grey" -> when {
                key.keyType == KeyType.SHIFT || key.keyType == KeyType.DELETE ||
                    key.keyType == KeyType.SWITCH_NUMERIC || key.keyType == KeyType.EMOJI ||
                    key.keyType == KeyType.GLOBE || key.keyType == KeyType.DICTATION -> 0xFFFFFFFF.toInt()
                ch in mechaRedLetters -> 0xFFFFFFFF.toInt()
                else -> 0xFF2F3238.toInt()
            }
            "mint_choco" -> when {
                key.keyType == KeyType.SHIFT -> 0xFFFFFFFF.toInt()
                ch in mintChocoBrownLetters -> 0xFFFFFFFF.toInt()
                else -> 0xFF2E2A28.toInt()
            }
            "rainy_day" -> 0xFF2A333B.toInt()
            "snes_classic" -> when {
                key.keyType == KeyType.SWITCH_NUMERIC || key.keyType == KeyType.RETURN -> 0xFFFFFFFF.toInt()
                key.keyType == KeyType.SHIFT || key.keyType == KeyType.DELETE -> 0xFF332F7A.toInt()
                else -> 0xFF2B2A30.toInt()
            }
            "soft_ios" -> if (key.keyType == KeyType.RETURN) 0xFFFFFFFF.toInt() else 0xFF2C2E33.toInt()
            "pocket_black" -> 0xFFE8E8EE.toInt()
            "snow_gaming" -> when {
                key.keyType == KeyType.SHIFT || key.keyType == KeyType.SPACE || key.keyType == KeyType.RETURN -> 0xFF1B2432.toInt()
                key.keyType == KeyType.CHARACTER && ch in snowWhiteLetters -> 0xFF1B2432.toInt()
                else -> 0xFFF2F5FA.toInt()
            }
            "retro_orange" -> when {
                key.keyType == KeyType.SPACE || key.keyType == KeyType.DELETE -> 0xFF1E140E.toInt()
                key.keyType == KeyType.SHIFT || key.keyType == KeyType.SWITCH_NUMERIC ||
                    key.keyType == KeyType.EMOJI || key.keyType == KeyType.GLOBE ||
                    key.keyType == KeyType.DICTATION || key.keyType == KeyType.RETURN -> 0xFFFFFFFF.toInt()
                else -> 0xFF2D3035.toInt()
            }
            "minimal_black" -> 0xFFFFFFFF.toInt()
            "darkst_grid" -> when {
                ch == "," || ch == "." || key.keyType == KeyType.EMOJI || key.keyType == KeyType.GLOBE -> 0xFF1E2025.toInt()
                else -> 0xFFFFFFFF.toInt()
            }
            "snes_wasd" -> when {
                key.keyType == KeyType.RETURN -> 0xFFFFFFFF.toInt()
                key.keyType == KeyType.CHARACTER && (ch in snesBlackLetters || ch in snesIndigoLetters || ch in snesLavenderLetters) -> 0xFFFFFFFF.toInt()
                else -> 0xFF2B2A30.toInt()
            }
            "cloud_puppy" -> 0xFF2E3035.toInt()
            "black_cat" -> when {
                key.keyType == KeyType.SHIFT || key.keyType == KeyType.RETURN ||
                    ch == "o" || ch == "k" || ch == "." -> 0xFFFFFFFF.toInt()
                else -> 0xFF141416.toInt()
            }
            "tuxedo_cat" -> when {
                key.keyType == KeyType.CHARACTER && ch in setOf("q","w","e","r","t","y","u","i","o","p","a","s","d","f","g","h","j","k","l") -> 0xFF22252A.toInt()
                key.keyType == KeyType.RETURN -> 0xFF22252A.toInt()
                key.keyType == KeyType.DELETE -> 0x00000000
                else -> 0xFFFFFFFF.toInt()
            }
            "doodle_bunny" -> 0xFF3A3A3E.toInt()
            "rainy_type" -> 0xFF28313A.toInt()
            "classic_grey" -> 0xFF141416.toInt()
            "wireframe_key" -> 0xFF1A1A1C.toInt()
            "square_goose" -> 0xFF283A47.toInt()
            "black_and_white" -> when {
                key.keyType == KeyType.CHARACTER && ch != "." && ch != "," -> 0xFFFFFFFF.toInt()
                else -> 0xFF1C1D21.toInt()
            }
            "charcoal_dark" -> if (key.keyType == KeyType.SHIFT) 0xFF18181A.toInt() else 0xFFFFFFFF.toInt()
            "smoked_glass" -> if (key.keyType == KeyType.SHIFT) 0xFF242220.toInt() else 0xFFFFFFFF.toInt()
            else -> 0xFFFFFFFF.toInt()
        }
    }

    /** Returns secondary hint color (numbers/symbols) matching each theme. */
    fun secondaryColor(style: String, key: KeyDefinition, viewW: Float, viewH: Float): Int? = when (style) {
        "night_vision" -> if (radialGlow(key.bounds, viewW, viewH) > 0.56f) 0xFF175240.toInt() else 0x88B8EFE0.toInt()
        "lead_gradient" -> if (radialGlow(key.bounds, viewW, viewH) > 0.56f) 0xFF454B54.toInt() else 0x99FFFFFF.toInt()
        "lake_reflection" -> if (lakeGlow(key.bounds, viewW, viewH) > 0.52f) 0xFF175D6B.toInt() else 0x88B8EDF5.toInt()
        "mecha_grey" -> if (key.label.lowercase() in mechaRedLetters) 0xCCFCE2E0.toInt() else 0xFF70757D.toInt()
        "mint_choco" -> if (key.label.lowercase() in mintChocoBrownLetters) 0xCCE8D6CB.toInt() else 0xFF6B635C.toInt()
        "rainy_day", "rainy_type" -> 0xFF6C7985.toInt()
        "snes_classic" -> 0xFF6B6A72.toInt()
        "soft_ios" -> 0xFF7A808C.toInt()
        "pocket_black" -> 0xFF9A9AA6.toInt()
        "snow_gaming" -> if (key.label.lowercase() in snowWhiteLetters) 0xFF56657A.toInt() else 0xFF8AA0BC.toInt()
        "retro_orange" -> 0xFF5C6066.toInt()
        "minimal_black" -> 0xFF8A8A94.toInt()
        "darkst_grid" -> 0xFFD8DCE2.toInt()
        "snes_wasd" -> if (key.label.lowercase() in snesBlackLetters) 0xFFBBBDC6.toInt() else 0xFF6B6A72.toInt()
        "cloud_puppy", "doodle_bunny" -> 0xFF555860.toInt()
        "black_cat" -> if (key.label.lowercase() in setOf("o", "k")) 0xCCFFFFFF.toInt() else 0xFF6E6E74.toInt()
        "tuxedo_cat" -> if (key.label.lowercase() in setOf("z","x","c","v","b","n","m")) 0xCCFFFFFF.toInt() else 0xFF5D6470.toInt()
        "classic_grey" -> 0xFF70737A.toInt()
        "wireframe_key" -> 0xFF55555A.toInt()
        "square_goose" -> 0xFF5F7280.toInt()
        "black_and_white" -> 0xFFD0D3D9.toInt()
        "charcoal_dark" -> 0xFFD4D4DA.toInt()
        "smoked_glass" -> 0xFFE6E3E0.toInt()
        else -> null
    }

    /** Draws the keycap body for [style]. */
    fun drawKey(
        canvas: Canvas,
        style: String,
        key: KeyDefinition,
        b: RectF,
        radius: Float,
        d: Float,
        pressed: Boolean,
        viewW: Float,
        viewH: Float
    ) {
        when (style) {
            "night_vision" -> drawRadialSculpted(canvas, b, radius, d, pressed, key, viewW, viewH, emerald = true)
            "lead_gradient" -> drawRadialSculpted(canvas, b, radius, d, pressed, key, viewW, viewH, emerald = false)
            "lake_reflection" -> drawLakeReflection(canvas, b, radius, d, pressed, key, viewW, viewH)
            "mecha_grey" -> drawMechaGrey(canvas, b, radius, d, pressed, key)
            "mint_choco" -> drawMintChoco(canvas, b, radius, d, pressed, key)
            "rainy_day" -> drawRainyDay(canvas, b, radius, d, pressed, key)
            "snes_classic" -> drawSnesClassic(canvas, b, radius, d, pressed, key)
            "soft_ios" -> drawSoftIos(canvas, b, radius, d, pressed, key)
            "pocket_black" -> drawPocketBlack(canvas, b, radius, d, pressed)
            "snow_gaming" -> drawSnowGaming(canvas, b, radius, d, pressed, key)
            "retro_orange" -> drawRetroOrange(canvas, b, radius, d, pressed, key)
            "minimal_black" -> drawMinimalBlack(canvas, b, radius, d, pressed, key)
            "darkst_grid" -> drawDarkstGrid(canvas, b, radius, d, pressed, key)
            "snes_wasd" -> drawSnesWasd(canvas, b, radius, d, pressed, key)
            "cloud_puppy" -> drawCloudPuppy(canvas, b, radius, d, pressed, key)
            "black_cat" -> drawBlackCat(canvas, b, radius, d, pressed, key)
            "tuxedo_cat" -> drawTuxedoCat(canvas, b, radius, d, pressed, key)
            "doodle_bunny" -> drawDoodleBunny(canvas, b, radius, d, pressed, key)
            "rainy_type" -> drawRainyType(canvas, b, radius, d, pressed, key)
            "classic_grey" -> drawClassicGrey(canvas, b, radius, d, pressed)
            "wireframe_key" -> drawWireframeKey(canvas, b, radius, d, pressed)
            "square_goose" -> drawSquareGoose(canvas, b, radius, d, pressed, key)
            "black_and_white" -> drawBlackAndWhite(canvas, b, radius, d, pressed, key)
            "charcoal_dark" -> drawCharcoalDark(canvas, b, radius, d, pressed, key)
            "smoked_glass" -> drawSmokedGlass(canvas, b, radius, d, pressed, key)
        }
    }

    private fun radialGlow(b: RectF, viewW: Float, viewH: Float): Float {
        val w = viewW.coerceAtLeast(1f)
        val h = viewH.coerceAtLeast(1f)
        val cx = w * 0.49f
        val cy = h * 0.34f
        val dx = (b.centerX() - cx) / (w * 0.56f)
        val dy = (b.centerY() - cy) / (h * 0.78f)
        val dist = hypot(dx, dy).coerceIn(0f, 1.05f)
        return (1f - (dist / 1.05f)).coerceIn(0f, 1f).pow(1.35f)
    }

    /** Exact Image 1 (Night Vision) & Image 3 (Lead Gradient) radial spotlight 3D sculpted dish keycaps. */
    private fun drawRadialSculpted(
        canvas: Canvas,
        b: RectF,
        radius: Float,
        d: Float,
        pressed: Boolean,
        key: KeyDefinition,
        viewW: Float,
        viewH: Float,
        emerald: Boolean
    ) {
        val t = radialGlow(b, viewW, viewH).let { if (key.keyType == KeyType.SPACE) it * 0.65f else it }
        val bezelColor = if (emerald) {
            ColorMath.mix(0xFF144234.toInt(), 0xFFA2DEC9.toInt(), t)
        } else {
            ColorMath.mix(0xFF1E2228.toInt(), 0xFFD9DCE2.toInt(), t)
        }
        val bezelBottom = ColorMath.mix(bezelColor, 0xFF000000.toInt(), 0.28f)
        val faceColor = if (emerald) {
            ColorMath.mix(0xFF1F5A48.toInt(), 0xFFCFF2E6.toInt(), t)
        } else {
            ColorMath.mix(0xFF2B3038.toInt(), 0xFFEAECF0.toInt(), t)
        }
        val facePressed = ColorMath.mix(faceColor, if (t > 0.5f) 0xFF000000.toInt() else 0xFFFFFFFF.toInt(), 0.14f)

        // Deep ambient contact shadow
        shadow.color = if (pressed) 0x40000000 else 0x60000000
        rect.set(b.left, b.top + 1.5f * d, b.right, b.bottom + (if (pressed) 1.5f else 3.0f) * d)
        canvas.drawRoundRect(rect, radius, radius, shadow)

        // Sculpted outer bezel gradient
        val dy = if (pressed) 0.9f * d else 0f
        rect.set(b.left, b.top + dy, b.right, b.bottom + dy * 0.3f)
        fill.shader = null
        fill.color = bezelBottom
        canvas.drawRoundRect(rect, radius, radius, fill)

        inner.set(rect.left, rect.top, rect.right, rect.bottom - (if (pressed) 1.2f else 2.6f) * d)
        fill.color = bezelColor
        canvas.drawRoundRect(inner, radius, radius, fill)

        // Soft recessed pillow top face
        val insetH = (3.4f * d).coerceAtMost(b.width() * 0.14f)
        val insetTop = 2.4f * d
        val insetBot = (if (pressed) 3.4f else 5.2f) * d
        inner.set(rect.left + insetH, rect.top + insetTop, rect.right - insetH, rect.bottom - insetBot)
        val innerR = (radius - 2.5f * d).coerceAtLeast(3f * d)
        fill.color = if (pressed) facePressed else faceColor
        canvas.drawRoundRect(inner, innerR, innerR, fill)

        // Crisp subtle top specular highlight rim
        stroke.color = if (emerald) ColorMath.withAlpha(0xFFC8F7E6.toInt(), (45 + 115 * t).toInt())
        else ColorMath.withAlpha(0xFFFFFFFF.toInt(), (50 + 135 * t).toInt())
        stroke.strokeWidth = 0.9f * d
        canvas.drawRoundRect(rect, radius, radius, stroke)

        // Signature tiny indicator dot on top-right of Shift (Images 1 & 3)
        if (key.keyType == KeyType.SHIFT) {
            fill.color = 0xFF0A0A0C.toInt()
            canvas.drawCircle(rect.right - 7f * d, rect.top + 7f * d, 1.8f * d, fill)
        }
    }

    /** Exact Image 2 renderer: miniature jet-black hardware keycaps with crisp thin bevel edges. */
    private fun drawPocketBlack(canvas: Canvas, b: RectF, radius: Float, d: Float, pressed: Boolean) {
        shadow.color = 0x99000000.toInt()
        rect.set(b.left, b.top + 1.2f * d, b.right, b.bottom + 1.6f * d)
        canvas.drawRoundRect(rect, radius, radius, shadow)

        val dy = if (pressed) 0.7f * d else 0f
        rect.set(b.left, b.top + dy, b.right, b.bottom + dy * 0.3f)
        fill.shader = null
        fill.color = if (pressed) 0xFF28282E.toInt() else 0xFF17171A.toInt()
        canvas.drawRoundRect(rect, radius, radius, fill)

        // Crisp silver hardware rim
        stroke.color = if (pressed) 0x66FFFFFF else 0x42FFFFFF
        stroke.strokeWidth = 0.85f * d
        canvas.drawRoundRect(rect, radius, radius, stroke)

        // Subtle inner key dish
        inner.set(rect); inner.inset(2.1f * d, 1.9f * d)
        fill.color = if (pressed) 0xFF303036.toInt() else 0xFF1D1D21.toInt()
        canvas.drawRoundRect(inner, (radius - 1.5f * d).coerceAtLeast(2f * d), (radius - 1.5f * d).coerceAtLeast(2f * d), fill)
        stroke.color = 0x1CFFFFFF
        stroke.strokeWidth = 0.6f * d
        canvas.drawRoundRect(inner, (radius - 1.5f * d).coerceAtLeast(2f * d), (radius - 1.5f * d).coerceAtLeast(2f * d), stroke)
    }

    /** Exact Image 4 renderer: midnight-navy gaming keyboard with glowing ice-white WASD / Shift / Space / Return. */
    private fun drawSnowGaming(canvas: Canvas, b: RectF, radius: Float, d: Float, pressed: Boolean, key: KeyDefinition) {
        val ch = key.label.lowercase()
        val isSnow = key.keyType == KeyType.SHIFT || key.keyType == KeyType.SPACE ||
            key.keyType == KeyType.RETURN || (key.keyType == KeyType.CHARACTER && ch in snowWhiteLetters)
        val isGlowEdge = key.keyType == KeyType.DELETE || ch == "."

        shadow.color = if (isSnow) 0x55A8C4E4 else 0x80000000.toInt()
        rect.set(b.left, b.top + 1.5f * d, b.right, b.bottom + (if (pressed) 1.5f else 2.8f) * d)
        canvas.drawRoundRect(rect, radius, radius, shadow)

        val dy = if (pressed) 0.8f * d else 0f
        rect.set(b.left, b.top + dy, b.right, b.bottom + dy * 0.3f)
        fill.shader = null

        if (isSnow) {
            fill.color = if (pressed) 0xFFB8C0CC.toInt() else 0xFFCBD2DC.toInt()
            canvas.drawRoundRect(rect, radius, radius, fill)
            inner.set(rect.left + 2.2f * d, rect.top + 1.8f * d, rect.right - 2.2f * d, rect.bottom - (if (pressed) 2.2f else 4.2f) * d)
            fill.color = if (pressed) 0xFFD2D8E0.toInt() else 0xFFECEFF4.toInt()
            canvas.drawRoundRect(inner, (radius - 2f * d).coerceAtLeast(3f * d), (radius - 2f * d).coerceAtLeast(3f * d), fill)
            stroke.color = 0xAAFFFFFF.toInt()
            stroke.strokeWidth = 0.9f * d
            canvas.drawRoundRect(rect, radius, radius, stroke)
        } else {
            val cacheKey = (b.top.toBits().toLong() shl 32) or (if (isGlowEdge) 2L else 0L) or (if (pressed) 1L else 0L)
            val sh = shaderCache.getOrPut(cacheKey) {
                val topCol = if (isGlowEdge) 0xFF1F2F46.toInt() else if (pressed) 0xFF263852.toInt() else 0xFF152030.toInt()
                val botCol = if (isGlowEdge) 0xFF425978.toInt() else if (pressed) 0xFF1B283B.toInt() else 0xFF0E1522.toInt()
                LinearGradient(0f, b.top, 0f, b.bottom, intArrayOf(topCol, botCol), floatArrayOf(0f, 1f), Shader.TileMode.CLAMP)
            }
            fill.shader = sh
            canvas.drawRoundRect(rect, radius, radius, fill)
            fill.shader = null
            stroke.color = if (isGlowEdge) 0x88BFD4EC.toInt() else 0x3596B2D4
            stroke.strokeWidth = 0.9f * d
            canvas.drawRoundRect(rect, radius, radius, stroke)
        }
        if (key.keyType == KeyType.SHIFT) {
            fill.color = 0xFF242D3B.toInt()
            canvas.drawCircle(rect.right - 7f * d, rect.top + 7f * d, 1.8f * d, fill)
        }
    }

    /** Exact Image 5 renderer: "orange is the new black" — crisp white keys, charcoal mods, burnt orange Space & Delete. */
    private fun drawRetroOrange(canvas: Canvas, b: RectF, radius: Float, d: Float, pressed: Boolean, key: KeyDefinition) {
        val isOrange = key.keyType == KeyType.SPACE || key.keyType == KeyType.DELETE
        val isDarkMod = key.keyType == KeyType.SHIFT || key.keyType == KeyType.SWITCH_NUMERIC ||
            key.keyType == KeyType.EMOJI || key.keyType == KeyType.GLOBE ||
            key.keyType == KeyType.DICTATION || key.keyType == KeyType.RETURN

        val skirtColor = when {
            isOrange -> 0xFF9C4312.toInt()
            isDarkMod -> 0xFF131315.toInt()
            else -> 0xFFBABDC3.toInt()
        }
        val faceColor = when {
            isOrange -> if (pressed) 0xFFC95E21.toInt() else 0xFFE3702B.toInt()
            isDarkMod -> if (pressed) 0xFF38383D.toInt() else 0xFF252528.toInt()
            else -> if (pressed) 0xFFD9DCE0.toInt() else 0xFFF0F1F3.toInt()
        }

        val dy = if (pressed) 0.9f * d else 0f
        rect.set(b.left, b.top + dy, b.right, b.bottom + dy * 0.25f)
        fill.shader = null
        fill.color = skirtColor
        canvas.drawRoundRect(rect, radius, radius, fill)

        val insetTop = 1.6f * d
        val insetSide = 2.0f * d
        val insetBot = if (pressed) 2.2f * d else 4.2f * d
        inner.set(rect.left + insetSide, rect.top + insetTop, rect.right - insetSide, rect.bottom - insetBot)
        fill.color = faceColor
        canvas.drawRoundRect(inner, (radius - 1.5f * d).coerceAtLeast(3f * d), (radius - 1.5f * d).coerceAtLeast(3f * d), fill)

        stroke.color = when {
            isOrange -> 0x66FFCCAA
            isDarkMod -> 0x26FFFFFF
            else -> 0xCCFFFFFF.toInt()
        }
        stroke.strokeWidth = 0.85f * d
        canvas.drawRoundRect(inner, (radius - 1.5f * d).coerceAtLeast(3f * d), (radius - 1.5f * d).coerceAtLeast(3f * d), stroke)

        if (key.keyType == KeyType.SHIFT) {
            fill.color = 0xFF56565C.toInt()
            canvas.drawCircle(rect.right - 7f * d, rect.top + 7f * d, 1.8f * d, fill)
        }
    }

    /** Exact Image 6 renderer: ultra-sleek obsidian Minimal Black with velvety graphite letter pillows. */
    private fun drawMinimalBlack(canvas: Canvas, b: RectF, radius: Float, d: Float, pressed: Boolean, key: KeyDefinition) {
        val ch = key.label.lowercase()
        val isDarkMod = key.keyType == KeyType.SHIFT || key.keyType == KeyType.DELETE ||
            key.keyType == KeyType.SWITCH_NUMERIC || key.keyType == KeyType.EMOJI ||
            key.keyType == KeyType.GLOBE || key.keyType == KeyType.DICTATION ||
            key.keyType == KeyType.RETURN || ch == "."

        val dy = if (pressed) 0.8f * d else 0f
        rect.set(b.left, b.top + dy, b.right, b.bottom + dy * 0.25f)
        fill.shader = null

        val bezel = if (isDarkMod) 0xFF060607.toInt() else 0xFF141416.toInt()
        val face = when {
            isDarkMod && pressed -> 0xFF1E1E22.toInt()
            isDarkMod -> 0xFF0C0C0E.toInt()
            pressed -> 0xFF3A3A3F.toInt()
            else -> 0xFF28282B.toInt()
        }
        fill.color = bezel
        canvas.drawRoundRect(rect, radius, radius, fill)

        inner.set(rect.left + 2.0f * d, rect.top + 1.6f * d, rect.right - 2.0f * d, rect.bottom - (if (pressed) 2.2f else 4.0f) * d)
        fill.color = face
        canvas.drawRoundRect(inner, (radius - 1.5f * d).coerceAtLeast(3f * d), (radius - 1.5f * d).coerceAtLeast(3f * d), fill)

        stroke.color = if (isDarkMod) 0x22FFFFFF else 0x2EFFFFFF
        stroke.strokeWidth = 0.75f * d
        canvas.drawRoundRect(rect, radius, radius, stroke)

        if (key.keyType == KeyType.SHIFT) {
            fill.color = 0xFF424246.toInt()
            canvas.drawCircle(rect.right - 7f * d, rect.top + 7f * d, 1.8f * d, fill)
        }
    }

    /** Exact Image 7 renderer: Darkst Grid checkerboard keys with crisp white inner inset borders. */
    private fun drawDarkstGrid(canvas: Canvas, b: RectF, radius: Float, d: Float, pressed: Boolean, key: KeyDefinition) {
        val ch = key.label.lowercase()
        val isBlack = key.keyType == KeyType.SHIFT || key.keyType == KeyType.DELETE ||
            key.keyType == KeyType.SWITCH_NUMERIC || key.keyType == KeyType.SPACE ||
            key.keyType == KeyType.RETURN || (key.keyType == KeyType.CHARACTER && ch in darkstBlackLetters)
        val isLightPearl = ch == "," || ch == "." || key.keyType == KeyType.EMOJI || key.keyType == KeyType.GLOBE

        shadow.color = 0x22000000
        rect.set(b.left, b.top + 1f * d, b.right, b.bottom + 1.8f * d)
        canvas.drawRoundRect(rect, radius, radius, shadow)

        val base = when {
            isBlack -> if (pressed) 0xFF393C44.toInt() else 0xFF23252A.toInt()
            isLightPearl -> if (pressed) 0xFFBFC3CA.toInt() else 0xFFD4D7DC.toInt()
            else -> if (pressed) 0xFF696D76.toInt() else 0xFF7F838C.toInt()
        }
        fill.shader = null
        fill.color = base
        canvas.drawRoundRect(b, radius, radius, fill)

        // Crisp double-border white inset frame matching Image 7
        inner.set(b); inner.inset(1.7f * d, 1.7f * d)
        stroke.color = if (isLightPearl) 0xCCFFFFFF.toInt() else 0xAAFFFFFF.toInt()
        stroke.strokeWidth = 0.85f * d
        canvas.drawRoundRect(inner, (radius - 1.5f * d).coerceAtLeast(2f * d), (radius - 1.5f * d).coerceAtLeast(2f * d), stroke)

        if (key.keyType == KeyType.SHIFT) {
            fill.color = 0xFF4F545C.toInt()
            canvas.drawCircle(b.right - 6.5f * d, b.top + 6.5f * d, 1.7f * d, fill)
        }
    }

    /** Exact Image 8 renderer: retro SNES WASD pill-shaped 3D keys (black WASD, lavender O/P, indigo K/L/Return). */
    private fun drawSnesWasd(canvas: Canvas, b: RectF, radius: Float, d: Float, pressed: Boolean, key: KeyDefinition) {
        val ch = key.label.lowercase()
        val base = when {
            key.keyType == KeyType.RETURN -> 0xFF463FA0.toInt()
            key.keyType == KeyType.CHARACTER && ch in snesBlackLetters -> 0xFF1E1E21.toInt()
            key.keyType == KeyType.CHARACTER && ch in snesLavenderLetters -> 0xFFA6A3DC.toInt()
            key.keyType == KeyType.CHARACTER && ch in snesIndigoLetters -> 0xFF463FA0.toInt()
            else -> 0xFFD9D6DA.toInt()
        }
        val skirt = ColorMath.mix(base, 0xFF000000.toInt(), 0.28f)
        val topFace = if (pressed) ColorMath.mix(base, 0xFF000000.toInt(), 0.14f) else base

        shadow.color = 0x33000000
        rect.set(b.left, b.top + 1.5f * d, b.right, b.bottom + (if (pressed) 1.5f else 3.0f) * d)
        canvas.drawRoundRect(rect, radius, radius, shadow)

        val dy = if (pressed) 0.9f * d else 0f
        rect.set(b.left, b.top + dy, b.right, b.bottom + dy * 0.2f)
        fill.shader = null
        fill.color = skirt
        canvas.drawRoundRect(rect, radius, radius, fill)

        inner.set(rect.left + 0.5f * d, rect.top, rect.right - 0.5f * d, rect.bottom - (if (pressed) 1.2f else 2.6f) * d)
        fill.color = topFace
        canvas.drawRoundRect(inner, radius, radius, fill)

        stroke.color = if (base == 0xFF1E1E21.toInt()) 0x22FFFFFF else 0x55FFFFFF
        stroke.strokeWidth = 0.8f * d
        canvas.drawRoundRect(inner, radius, radius, stroke)

        if (key.keyType == KeyType.SHIFT) {
            fill.color = 0xFF3E3D42.toInt()
            canvas.drawCircle(inner.right - 7f * d, inner.top + 7f * d, 1.8f * d, fill)
        }
    }

    /** Exact Image 9 renderer: kawaii Cloud Puppy — scalloped white cloud letter keys & puppy spacebar! */
    private fun drawCloudPuppy(canvas: Canvas, b: RectF, radius: Float, d: Float, pressed: Boolean, key: KeyDefinition) {
        val isMod = key.keyType == KeyType.SHIFT || key.keyType == KeyType.DELETE ||
            key.keyType == KeyType.SWITCH_NUMERIC || key.keyType == KeyType.EMOJI ||
            key.keyType == KeyType.GLOBE || key.keyType == KeyType.DICTATION ||
            key.keyType == KeyType.RETURN || key.label == "."

        fill.shader = null
        if (key.keyType == KeyType.SPACE) {
            // Puppy-shaped wide pill spacebar with tiny paws and ears/face on the right
            val pillR = 11f * d
            val fx = (b.right - 22f * d).coerceAtLeast(b.centerX() + 14f * d)
            val fy = b.top + b.height() * 0.44f
            val earR = 4.4f * d
            // Draw outer outlines for ears & paws behind the white pill body so seams stay clean
            stroke.color = 0xFF4C4E54.toInt()
            stroke.strokeWidth = 2.1f * d
            canvas.drawCircle(fx - 8.5f * d, b.top + 3.5f * d, earR, stroke)
            canvas.drawCircle(fx + 8.5f * d, b.top + 3.5f * d, earR, stroke)
            canvas.drawCircle(b.left + 12f * d, b.bottom - 1f * d, 3.4f * d, stroke)
            canvas.drawCircle(fx - 10f * d, b.bottom - 1f * d, 3.4f * d, stroke)
            canvas.drawCircle(fx + 10f * d, b.bottom - 1f * d, 3.4f * d, stroke)

            fill.color = if (pressed) 0xFFF0F1F4.toInt() else 0xFFFFFFFF.toInt()
            canvas.drawRoundRect(b, pillR, pillR, fill)
            stroke.strokeWidth = 1.15f * d
            canvas.drawRoundRect(b, pillR, pillR, stroke)

            // Fill ears & paws white over seams
            canvas.drawCircle(fx - 8.5f * d, b.top + 3.5f * d, earR - 0.5f * d, fill)
            canvas.drawCircle(fx + 8.5f * d, b.top + 3.5f * d, earR - 0.5f * d, fill)
            canvas.drawCircle(b.left + 12f * d, b.bottom - 1f * d, 2.9f * d, fill)
            canvas.drawCircle(fx - 10f * d, b.bottom - 1f * d, 2.9f * d, fill)
            canvas.drawCircle(fx + 10f * d, b.bottom - 1f * d, 2.9f * d, fill)

            // Tiny eyes and nose
            fill.color = 0xFF3E4046.toInt()
            canvas.drawCircle(fx - 4f * d, fy, 1.35f * d, fill)
            canvas.drawCircle(fx + 4f * d, fy, 1.35f * d, fill)
            canvas.drawCircle(fx, fy + 2.4f * d, 1.6f * d, fill)
            return
        }

        if (isMod) {
            fill.color = if (pressed) 0xFFC2C5CA.toInt() else 0xFFD8DADF.toInt()
            canvas.drawRoundRect(b, radius, radius, fill)
            stroke.color = 0x1F000000
            stroke.strokeWidth = 0.7f * d
            canvas.drawRoundRect(b, radius, radius, stroke)
            return
        }

        // Single clean scalloped cloud contour (no interior intersecting strokes!)
        buildCloudPath(cloudPath, b, d)
        fill.color = if (pressed) 0xFFECEEF2.toInt() else 0xFFFFFFFF.toInt()
        canvas.drawPath(cloudPath, fill)
        stroke.color = 0xFF9C9FA6.toInt()
        stroke.strokeWidth = 1.0f * d
        canvas.drawPath(cloudPath, stroke)
    }

    private fun buildCloudPath(out: Path, b: RectF, d: Float) {
        val l = b.left + 1.5f * d
        val t = b.top + 1.8f * d
        val r = b.right - 1.5f * d
        val bt = b.bottom - 1.8f * d
        val w = r - l
        val h = bt - t
        val puff = (w * 0.12f).coerceAtMost(3.2f * d)
        out.reset()
        // Start at top-left shoulder
        out.moveTo(l + w * 0.18f, t + puff)
        // Top edge: 2 soft cloud scallops
        out.quadTo(l + w * 0.34f, t - puff * 0.85f, l + w * 0.50f, t + puff * 0.55f)
        out.quadTo(l + w * 0.66f, t - puff * 0.85f, r - w * 0.18f, t + puff)
        // Top-right corner puff
        out.quadTo(r + puff * 0.6f, t + puff * 0.6f, r - puff * 0.35f, t + h * 0.25f)
        // Right edge: 2 soft scallops
        out.quadTo(r + puff * 0.9f, t + h * 0.38f, r - puff * 0.4f, t + h * 0.50f)
        out.quadTo(r + puff * 0.9f, t + h * 0.62f, r - puff * 0.35f, bt - h * 0.25f)
        // Bottom-right corner puff
        out.quadTo(r + puff * 0.6f, bt - puff * 0.6f, r - w * 0.18f, bt - puff)
        // Bottom edge: 2 soft scallops
        out.quadTo(l + w * 0.66f, bt + puff * 0.85f, l + w * 0.50f, bt - puff * 0.55f)
        out.quadTo(l + w * 0.34f, bt + puff * 0.85f, l + w * 0.18f, bt - puff)
        // Bottom-left corner puff
        out.quadTo(l - puff * 0.6f, bt - puff * 0.6f, l + puff * 0.35f, bt - h * 0.25f)
        // Left edge: 2 soft scallops
        out.quadTo(l - puff * 0.9f, t + h * 0.62f, l + puff * 0.4f, t + h * 0.50f)
        out.quadTo(l - puff * 0.9f, t + h * 0.38f, l + puff * 0.35f, t + h * 0.25f)
        // Close back to top-left shoulder
        out.quadTo(l - puff * 0.6f, t + puff * 0.6f, l + w * 0.18f, t + puff)
        out.close()
    }

    /** Radial underwater spotlight centered around H/J/G/B/V/U for Lake Reflection. */
    private fun lakeGlow(b: RectF, viewW: Float, viewH: Float): Float {
        val w = viewW.coerceAtLeast(1f)
        val h = viewH.coerceAtLeast(1f)
        val cx = w * 0.56f
        val cy = h * 0.36f
        val dx = (b.centerX() - cx) / (w * 0.48f)
        val dy = (b.centerY() - cy) / (h * 0.68f)
        val dist = hypot(dx, dy).coerceIn(0f, 1.05f)
        return (1f - (dist / 1.05f)).coerceIn(0f, 1f).pow(1.45f)
    }

    /** Exact Image 1 (Lake Reflection / Reflexo no Fundo do Lago): glowing cyan-aqua center on deep midnight teal. */
    private fun drawLakeReflection(
        canvas: Canvas, b: RectF, radius: Float, d: Float, pressed: Boolean,
        key: KeyDefinition, viewW: Float, viewH: Float
    ) {
        val t = lakeGlow(b, viewW, viewH).let { if (key.keyType == KeyType.SPACE) it * 0.28f else it }
        val bezelColor = ColorMath.mix(0xFF0A2E38.toInt(), 0xFF399CAF.toInt(), t)
        val bezelBottom = ColorMath.mix(bezelColor, 0xFF020C10.toInt(), 0.42f)
        val faceColor = ColorMath.mix(0xFF0F3843.toInt(), 0xFF67D2E2.toInt(), t)
        val facePressed = ColorMath.mix(faceColor, if (t > 0.5f) 0xFF04222A.toInt() else 0xFFFFFFFF.toInt(), 0.16f)

        shadow.color = if (pressed) 0x44000000 else 0x72000000
        rect.set(b.left, b.top + 1.5f * d, b.right, b.bottom + (if (pressed) 1.5f else 3.0f) * d)
        canvas.drawRoundRect(rect, radius, radius, shadow)

        val dy = if (pressed) 0.9f * d else 0f
        rect.set(b.left, b.top + dy, b.right, b.bottom + dy * 0.3f)
        fill.shader = null
        fill.color = bezelBottom
        canvas.drawRoundRect(rect, radius, radius, fill)

        inner.set(rect.left, rect.top, rect.right, rect.bottom - (if (pressed) 1.2f else 2.6f) * d)
        fill.color = bezelColor
        canvas.drawRoundRect(inner, radius, radius, fill)

        val insetH = (3.4f * d).coerceAtMost(b.width() * 0.14f)
        inner.set(rect.left + insetH, rect.top + 2.3f * d, rect.right - insetH, rect.bottom - (if (pressed) 3.4f else 5.2f) * d)
        fill.color = if (pressed) facePressed else faceColor
        canvas.drawRoundRect(inner, (radius - 2.5f * d).coerceAtLeast(3f * d), (radius - 2.5f * d).coerceAtLeast(3f * d), fill)

        stroke.color = ColorMath.withAlpha(0xFFA6F0FA.toInt(), (32 + 120 * t).toInt())
        stroke.strokeWidth = 0.85f * d
        canvas.drawRoundRect(rect, radius, radius, stroke)

        if (key.keyType == KeyType.SHIFT) {
            fill.color = 0xFF77B4BD.toInt()
            canvas.drawCircle(rect.right - 7f * d, rect.top + 7f * d, 1.8f * d, fill)
        }
    }

    /** Exact Image 2 (Mecha Grey): warm white 3D mechanical keys, slate modifiers, red H/J/K/N/. accents. */
    private fun drawMechaGrey(canvas: Canvas, b: RectF, radius: Float, d: Float, pressed: Boolean, key: KeyDefinition) {
        val ch = key.label.lowercase()
        val isRed = ch in mechaRedLetters
        val isSlate = key.keyType == KeyType.SHIFT || key.keyType == KeyType.DELETE ||
            key.keyType == KeyType.SWITCH_NUMERIC || key.keyType == KeyType.EMOJI ||
            key.keyType == KeyType.GLOBE || key.keyType == KeyType.DICTATION

        val skirtColor = when {
            isRed -> 0xFF8C2A25.toInt()
            isSlate -> 0xFF555B64.toInt()
            else -> 0xFFC8C9C6.toInt()
        }
        val faceColor = when {
            isRed -> if (pressed) 0xFFAE342E.toInt() else 0xFFC8423B.toInt()
            isSlate -> if (pressed) 0xFF606670.toInt() else 0xFF747A84.toInt()
            else -> if (pressed) 0xFFE5E4DF.toInt() else 0xFFF7F7F4.toInt()
        }

        shadow.color = 0x28000000
        rect.set(b.left, b.top + 1.4f * d, b.right, b.bottom + (if (pressed) 1.4f else 2.8f) * d)
        canvas.drawRoundRect(rect, radius, radius, shadow)

        val dy = if (pressed) 0.9f * d else 0f
        rect.set(b.left, b.top + dy, b.right, b.bottom + dy * 0.25f)
        fill.shader = null
        fill.color = skirtColor
        canvas.drawRoundRect(rect, radius, radius, fill)

        inner.set(rect.left + 2.6f * d, rect.top + 1.8f * d, rect.right - 2.6f * d, rect.bottom - (if (pressed) 2.2f else 4.6f) * d)
        fill.color = faceColor
        val innerR = (radius - 1.8f * d).coerceAtLeast(3f * d)
        canvas.drawRoundRect(inner, innerR, innerR, fill)

        // Subtle oval dish highlight on Spacebar matching Image 2
        if (key.keyType == KeyType.SPACE) {
            stroke.color = 0x55FFFFFF
            stroke.strokeWidth = 0.8f * d
            canvas.drawOval(
                inner.left + inner.width() * 0.12f, inner.top + 1.5f * d,
                inner.right - inner.width() * 0.12f, inner.bottom - 1.5f * d, stroke
            )
        }

        stroke.color = if (isRed) 0x44FFD4D0 else if (isSlate) 0x33FFFFFF else 0xCCFFFFFF.toInt()
        stroke.strokeWidth = 0.85f * d
        canvas.drawRoundRect(inner, innerR, innerR, stroke)

        if (key.keyType == KeyType.SHIFT) {
            fill.color = 0xFF282B30.toInt()
            canvas.drawCircle(rect.right - 7f * d, rect.top + 7f * d, 1.8f * d, fill)
        }
    }

    /** Exact Image 3 (Mint Choco / mintchocoolatte): chocolate, mint ice & vanilla cream pastel keys with white rims. */
    private fun drawMintChoco(canvas: Canvas, b: RectF, radius: Float, d: Float, pressed: Boolean, key: KeyDefinition) {
        val ch = key.label.lowercase()
        val isEspresso = key.keyType == KeyType.SHIFT
        val isBrown = ch in mintChocoBrownLetters
        val isVanilla = key.keyType == KeyType.EMOJI || ch in mintChocoVanillaLetters

        val faceColor = when {
            isEspresso -> if (pressed) 0xFF332018.toInt() else 0xFF402A20.toInt()
            isBrown -> if (pressed) 0xFF553B30.toInt() else 0xFF694D40.toInt()
            isVanilla -> if (pressed) 0xFFE5D2B2.toInt() else 0xFFF6E6C9.toInt()
            else -> if (pressed) 0xFFBDD2D5.toInt() else 0xFFD5E5E7.toInt()
        }
        val skirtColor = ColorMath.mix(faceColor, 0xFF1F1612.toInt(), 0.25f)

        shadow.color = 0x26000000
        rect.set(b.left, b.top + 1.2f * d, b.right, b.bottom + (if (pressed) 1.2f else 2.5f) * d)
        canvas.drawRoundRect(rect, radius, radius, shadow)

        val dy = if (pressed) 0.8f * d else 0f
        rect.set(b.left, b.top + dy, b.right, b.bottom + dy * 0.25f)
        fill.shader = null
        fill.color = skirtColor
        canvas.drawRoundRect(rect, radius, radius, fill)

        inner.set(rect.left + 0.5f * d, rect.top, rect.right - 0.5f * d, rect.bottom - (if (pressed) 1.2f else 3.0f) * d)
        fill.color = faceColor
        canvas.drawRoundRect(inner, radius, radius, fill)

        // Delicate white inner rim matching Image 3
        val rimRect = inner
        rimRect.inset(1.5f * d, 1.5f * d)
        stroke.color = if (isEspresso || isBrown) 0xAAFFFFFF.toInt() else 0xE6FFFFFF.toInt()
        stroke.strokeWidth = 0.85f * d
        canvas.drawRoundRect(rimRect, (radius - 1.5f * d).coerceAtLeast(3f * d), (radius - 1.5f * d).coerceAtLeast(3f * d), stroke)

        if (key.keyType == KeyType.SHIFT) {
            fill.color = 0xFF7D6B5E.toInt()
            canvas.drawCircle(rect.right - 7f * d, rect.top + 7f * d, 1.8f * d, fill)
        }
    }

    /** Exact Image 4 (Rainy Day): soft ivory-white rounded keys with muted slate blue-grey modifiers. */
    private fun drawRainyDay(canvas: Canvas, b: RectF, radius: Float, d: Float, pressed: Boolean, key: KeyDefinition) {
        val isMod = key.keyType == KeyType.SHIFT || key.keyType == KeyType.DELETE ||
            key.keyType == KeyType.SWITCH_NUMERIC || key.keyType == KeyType.EMOJI ||
            key.keyType == KeyType.GLOBE || key.keyType == KeyType.DICTATION || key.keyType == KeyType.RETURN

        shadow.color = 0x1E000000
        rect.set(b.left, b.top + 1.1f * d, b.right, b.bottom + (if (pressed) 1.1f else 2.1f) * d)
        canvas.drawRoundRect(rect, radius, radius, shadow)

        val dy = if (pressed) 0.7f * d else 0f
        rect.set(b.left, b.top + dy, b.right, b.bottom + dy * 0.2f)
        fill.shader = null
        fill.color = if (isMod) {
            if (pressed) 0xFF8C9BA8.toInt() else 0xFFA6B4C0.toInt()
        } else {
            if (pressed) 0xFFE3E7EC.toInt() else 0xFFF7F8FA.toInt()
        }
        canvas.drawRoundRect(rect, radius, radius, fill)

        stroke.color = if (isMod) 0x44FFFFFF else 0xCCFFFFFF.toInt()
        stroke.strokeWidth = 0.8f * d
        canvas.drawRoundRect(rect, radius, radius, stroke)
    }

    /** Exact Image 5 (SNES Classic): plump grey pill keys, lavender Shift & Delete, purple-indigo ?123 & Return. */
    private fun drawSnesClassic(canvas: Canvas, b: RectF, radius: Float, d: Float, pressed: Boolean, key: KeyDefinition) {
        val base = when (key.keyType) {
            KeyType.SWITCH_NUMERIC, KeyType.RETURN -> 0xFF4841A8.toInt()
            KeyType.SHIFT, KeyType.DELETE -> 0xFFB0ACE2.toInt()
            else -> 0xFFD8D4D8.toInt()
        }
        val skirt = ColorMath.mix(base, 0xFF1A1722.toInt(), 0.26f)
        val topFace = if (pressed) ColorMath.mix(base, 0xFF000000.toInt(), 0.14f) else base

        shadow.color = 0x33000000
        rect.set(b.left, b.top + 1.5f * d, b.right, b.bottom + (if (pressed) 1.5f else 3.0f) * d)
        canvas.drawRoundRect(rect, radius, radius, shadow)

        val dy = if (pressed) 0.9f * d else 0f
        rect.set(b.left, b.top + dy, b.right, b.bottom + dy * 0.2f)
        fill.shader = null
        fill.color = skirt
        canvas.drawRoundRect(rect, radius, radius, fill)

        inner.set(rect.left + 0.5f * d, rect.top, rect.right - 0.5f * d, rect.bottom - (if (pressed) 1.2f else 2.6f) * d)
        fill.color = topFace
        canvas.drawRoundRect(inner, radius, radius, fill)

        stroke.color = if (key.keyType == KeyType.SWITCH_NUMERIC || key.keyType == KeyType.RETURN) 0x44FFFFFF else 0x77FFFFFF
        stroke.strokeWidth = 0.85f * d
        canvas.drawRoundRect(inner, radius, radius, stroke)

        if (key.keyType == KeyType.SHIFT) {
            fill.color = 0xFF332F7A.toInt()
            canvas.drawCircle(inner.right - 7f * d, inner.top + 7f * d, 1.8f * d, fill)
        }
    }

    /** Exact Image 6 (Soft Cloud iOS): glossy double-layered 3D white keys + glossy sky-blue iOS Return pill. */
    private fun drawSoftIos(canvas: Canvas, b: RectF, radius: Float, d: Float, pressed: Boolean, key: KeyDefinition) {
        val isReturn = key.keyType == KeyType.RETURN
        shadow.color = if (isReturn) 0x380A6EE8 else 0x22000000
        rect.set(b.left, b.top + 1.4f * d, b.right, b.bottom + (if (pressed) 1.2f else 2.6f) * d)
        canvas.drawRoundRect(rect, radius, radius, shadow)

        val dy = if (pressed) 0.85f * d else 0f
        rect.set(b.left, b.top + dy, b.right, b.bottom + dy * 0.2f)
        fill.shader = null
        fill.color = if (isReturn) 0xFF0854B8.toInt() else 0xFFD1D6DE.toInt()
        canvas.drawRoundRect(rect, radius, radius, fill)

        inner.set(rect.left + 1.6f * d, rect.top + 1.0f * d, rect.right - 1.6f * d, rect.bottom - (if (pressed) 1.8f else 3.8f) * d)
        val cacheKey = (inner.top.toBits().toLong() shl 32) or (if (isReturn) 4L else 8L) or (if (pressed) 1L else 0L)
        val sh = shaderCache.getOrPut(cacheKey) {
            val cols = if (isReturn) {
                if (pressed) intArrayOf(0xFF1072DC.toInt(), 0xFF0656C2.toInt())
                else intArrayOf(0xFF33A1FF.toInt(), 0xFF0A6EE8.toInt())
            } else {
                if (pressed) intArrayOf(0xFFEEF1F5.toInt(), 0xFFDFE4EC.toInt())
                else intArrayOf(0xFFFFFFFF.toInt(), 0xFFF4F6F9.toInt())
            }
            LinearGradient(0f, inner.top, 0f, inner.bottom, cols, floatArrayOf(0f, 1f), Shader.TileMode.CLAMP)
        }
        fill.shader = sh
        val innerR = (radius - 1.4f * d).coerceAtLeast(3f * d)
        canvas.drawRoundRect(inner, innerR, innerR, fill)
        fill.shader = null

        stroke.color = if (isReturn) 0x66FFFFFF else 0xDDFFFFFF.toInt()
        stroke.strokeWidth = 0.85f * d
        canvas.drawRoundRect(inner, innerR, innerR, stroke)
    }

    /** Black Cat: crisp white outlined keys with playful black cat accents on Shift, O, K, Space, Return, and '.'. */
    private fun drawBlackCat(canvas: Canvas, b: RectF, radius: Float, d: Float, pressed: Boolean, key: KeyDefinition) {
        val ch = key.label.lowercase()
        val isBlackKey = key.keyType == KeyType.SHIFT || key.keyType == KeyType.RETURN ||
            ch == "o" || ch == "k" || ch == "."
        fill.shader = null
        fill.color = when {
            isBlackKey -> if (pressed) 0xFF2D2D32.toInt() else 0xFF111113.toInt()
            pressed -> 0xFFE6E6EC.toInt()
            else -> 0xFFFFFFFF.toInt()
        }
        canvas.drawRoundRect(b, radius, radius, fill)
        stroke.color = if (isBlackKey) 0xFF111113.toInt() else 0xFF2A2A2E.toInt()
        stroke.strokeWidth = 1.0f * d
        canvas.drawRoundRect(b, radius, radius, stroke)

        // Cute cat ears on Spacebar and accent keys
        if (key.keyType == KeyType.SPACE || ch == "o" || ch == "k" || key.keyType == KeyType.SHIFT || key.keyType == KeyType.RETURN) {
            val cx = b.centerX()
            val earW = 4.6f * d
            val topY = if (key.keyType == KeyType.SPACE) b.top + 5f * d else b.top + 1.5f * d
            val catR = minOf(b.height() * 0.42f, 12f * d)
            if (key.keyType == KeyType.SPACE) {
                fill.color = 0xFF111113.toInt()
                canvas.drawCircle(cx, b.centerY() + 2f * d, catR, fill)
                drawCatEars(canvas, cx, topY, earW, 0xFF111113.toInt(), d)
                // Tiny cute white eyes
                fill.color = 0xFFFFFFFF.toInt()
                canvas.drawCircle(cx - 4.2f * d, b.centerY() - 1f * d, 1.3f * d, fill)
                canvas.drawCircle(cx + 4.2f * d, b.centerY() - 1f * d, 1.3f * d, fill)
                // Bottom underline bar
                fill.color = 0xFF111113.toInt()
                canvas.drawRoundRect(b.left + 12f * d, b.bottom - 3.5f * d, b.right - 12f * d, b.bottom - 1.5f * d, 1f * d, 1f * d, fill)
            } else {
                drawCatEars(canvas, cx, topY + 2f * d, 4f * d, 0xFF111113.toInt(), d)
            }
        }
    }

    private fun drawCatEars(canvas: Canvas, cx: Float, y: Float, spread: Float, color: Int, d: Float) {
        accentPath.reset()
        accentPath.moveTo(cx - spread * 1.6f, y + 3f * d)
        accentPath.lineTo(cx - spread * 1.15f, y - 4.5f * d)
        accentPath.lineTo(cx - spread * 0.2f, y + 1.5f * d)
        accentPath.close()
        fill.color = color
        canvas.drawPath(accentPath, fill)

        accentPath.reset()
        accentPath.moveTo(cx + spread * 1.6f, y + 3f * d)
        accentPath.lineTo(cx + spread * 1.15f, y - 4.5f * d)
        accentPath.lineTo(cx + spread * 0.2f, y + 1.5f * d)
        accentPath.close()
        canvas.drawPath(accentPath, fill)
    }

    /** Tuxedo Cat: Q–R white, T–P cool silver, A–L ash grey, bottom rows deep slate-charcoal, tuxedo cat on Delete. */
    private fun drawTuxedoCat(canvas: Canvas, b: RectF, radius: Float, d: Float, pressed: Boolean, key: KeyDefinition) {
        val ch = key.label.lowercase()
        val face = when {
            key.keyType == KeyType.RETURN -> 0xFFE6E9EE.toInt()
            ch in setOf("q", "w", "e", "r") -> 0xFFFAFBFD.toInt()
            ch in setOf("t", "y", "u", "i", "o", "p") -> 0xFFD9DEE6.toInt()
            ch in setOf("a", "s", "d", "f", "g", "h", "j", "k", "l") -> 0xFFC8CDD5.toInt()
            else -> 0xFF3E4652.toInt()
        }
        val skirt = ColorMath.mix(face, 0xFF14181F.toInt(), 0.30f)
        val top = if (pressed) ColorMath.mix(face, 0xFF000000.toInt(), 0.14f) else face

        shadow.color = 0x2E000000
        rect.set(b.left, b.top + 1.4f * d, b.right, b.bottom + (if (pressed) 1.3f else 2.6f) * d)
        canvas.drawRoundRect(rect, radius, radius, shadow)

        val dy = if (pressed) 0.9f * d else 0f
        rect.set(b.left, b.top + dy, b.right, b.bottom + dy * 0.25f)
        fill.shader = null
        fill.color = skirt
        canvas.drawRoundRect(rect, radius, radius, fill)

        inner.set(rect.left + 1.6f * d, rect.top + 1.0f * d, rect.right - 1.6f * d, rect.bottom - (if (pressed) 2.0f else 4.0f) * d)
        fill.color = top
        val innerR = (radius - 1.4f * d).coerceAtLeast(3f * d)
        canvas.drawRoundRect(inner, innerR, innerR, fill)

        stroke.color = if (face == 0xFF3E4652.toInt()) 0x30FFFFFF else 0xCCFFFFFF.toInt()
        stroke.strokeWidth = 0.8f * d
        canvas.drawRoundRect(inner, innerR, innerR, stroke)

        // Signature tuxedo cat face on Delete key
        if (key.keyType == KeyType.DELETE) {
            val cx = inner.centerX()
            val cy = inner.centerY()
            val r = minOf(inner.width() * 0.34f, inner.height() * 0.36f)
            drawCatEars(canvas, cx, cy - r * 0.7f, r * 0.52f, 0xFF1E2228.toInt(), d)
            fill.color = 0xFF1E2228.toInt()
            canvas.drawCircle(cx, cy, r, fill)
            // White lower tuxedo muzzle
            fill.color = 0xFFFDFEFE.toInt()
            canvas.drawOval(cx - r * 0.78f, cy - r * 0.05f, cx + r * 0.78f, cy + r * 0.92f, fill)
            // Yellow-green eyes
            fill.color = 0xFFC5D86D.toInt()
            canvas.drawCircle(cx - r * 0.36f, cy - r * 0.14f, r * 0.21f, fill)
            canvas.drawCircle(cx + r * 0.36f, cy - r * 0.14f, r * 0.21f, fill)
            fill.color = 0xFF14181F.toInt()
            canvas.drawCircle(cx - r * 0.36f, cy - r * 0.14f, r * 0.10f, fill)
            canvas.drawCircle(cx + r * 0.36f, cy - r * 0.14f, r * 0.10f, fill)
            // Tiny pink nose
            fill.color = 0xFFE8A2A8.toInt()
            canvas.drawCircle(cx, cy + r * 0.18f, r * 0.11f, fill)
        }
    }

    /** Doodle Bunny: pure white rounded keys with thin grey sketch borders and subtle pastel pink accents. */
    private fun drawDoodleBunny(canvas: Canvas, b: RectF, radius: Float, d: Float, pressed: Boolean, key: KeyDefinition) {
        fill.shader = null
        fill.color = if (pressed) 0xFFF0F1F5.toInt() else 0xFFFFFFFF.toInt()
        canvas.drawRoundRect(b, radius, radius, fill)
        stroke.color = 0xFF4B4D54.toInt()
        stroke.strokeWidth = 0.95f * d
        canvas.drawRoundRect(b, radius, radius, stroke)

        if (key.keyType == KeyType.SPACE) {
            fill.color = 0xFFF2B6C8.toInt()
            canvas.drawCircle(b.left + 16f * d, b.centerY(), 2.2f * d, fill)
            canvas.drawCircle(b.right - 16f * d, b.centerY(), 2.2f * d, fill)
        }
    }

    /** Rainy Type: off-white rounded typewriter keycaps paired with cool slate-grey modifiers. */
    private fun drawRainyType(canvas: Canvas, b: RectF, radius: Float, d: Float, pressed: Boolean, key: KeyDefinition) {
        val isMod = key.keyType == KeyType.SHIFT || key.keyType == KeyType.DELETE ||
            key.keyType == KeyType.SWITCH_NUMERIC || key.keyType == KeyType.EMOJI ||
            key.keyType == KeyType.GLOBE || key.keyType == KeyType.DICTATION || key.keyType == KeyType.RETURN
        shadow.color = 0x22000000
        rect.set(b.left, b.top + 1.1f * d, b.right, b.bottom + (if (pressed) 1.0f else 2.2f) * d)
        canvas.drawRoundRect(rect, radius, radius, shadow)

        fill.shader = null
        fill.color = if (isMod) {
            if (pressed) 0xFF8394A4.toInt() else 0xFF98A9B8.toInt()
        } else {
            if (pressed) 0xFFE6E8EC.toInt() else 0xFFF9F9F6.toInt()
        }
        canvas.drawRoundRect(b, radius, radius, fill)
        stroke.color = if (isMod) 0x3AFFFFFF else 0xBBFFFFFF.toInt()
        stroke.strokeWidth = 0.8f * d
        canvas.drawRoundRect(b, radius, radius, stroke)
    }

    /** Classic Grey: crisp pure white rounded keys with soft shadow over light cool grey. */
    private fun drawClassicGrey(canvas: Canvas, b: RectF, radius: Float, d: Float, pressed: Boolean) {
        shadow.color = 0x30000000
        rect.set(b.left, b.top + 1.2f * d, b.right, b.bottom + (if (pressed) 0.8f else 1.8f) * d)
        canvas.drawRoundRect(rect, radius, radius, shadow)
        fill.shader = null
        fill.color = if (pressed) 0xFFEBECF0.toInt() else 0xFFFFFFFF.toInt()
        canvas.drawRoundRect(b, radius, radius, fill)
    }

    /** Wireframe: minimalist pure white keys framed with crisp dark rectangular outlines. */
    private fun drawWireframeKey(canvas: Canvas, b: RectF, radius: Float, d: Float, pressed: Boolean) {
        fill.shader = null
        fill.color = if (pressed) 0xFFEEEEF2.toInt() else 0xFFFFFFFF.toInt()
        canvas.drawRoundRect(b, radius, radius, fill)
        stroke.color = 0xFF202024.toInt()
        stroke.strokeWidth = 1.25f * d
        canvas.drawRoundRect(b, radius, radius, stroke)
    }

    /** Square Goose: cream-white rounded keys with a crisp inner square frame around letters. */
    private fun drawSquareGoose(canvas: Canvas, b: RectF, radius: Float, d: Float, pressed: Boolean, key: KeyDefinition) {
        val isMod = key.keyType == KeyType.SHIFT || key.keyType == KeyType.DELETE ||
            key.keyType == KeyType.SWITCH_NUMERIC || key.keyType == KeyType.EMOJI ||
            key.keyType == KeyType.GLOBE || key.keyType == KeyType.DICTATION || key.keyType == KeyType.RETURN
        shadow.color = 0x28000000
        rect.set(b.left, b.top + 1.2f * d, b.right, b.bottom + (if (pressed) 1.0f else 2.2f) * d)
        canvas.drawRoundRect(rect, radius, radius, shadow)

        fill.shader = null
        fill.color = if (isMod) {
            if (pressed) 0xFF94A4B0.toInt() else 0xFFAAB8C2.toInt()
        } else {
            if (pressed) 0xFFE5E2DA.toInt() else 0xFFF7F5F0.toInt()
        }
        canvas.drawRoundRect(b, radius, radius, fill)

        // Signature crisp square frame inside every letter key
        if (key.keyType == KeyType.CHARACTER) {
            val side = minOf(b.width(), b.height()) * 0.62f
            val cx = b.centerX()
            val cy = b.centerY()
            inner.set(cx - side / 2f, cy - side / 2f, cx + side / 2f, cy + side / 2f)
            stroke.color = 0xFF283A47.toInt()
            stroke.strokeWidth = 1.15f * d
            canvas.drawRoundRect(inner, 3f * d, 3f * d, stroke)
        }
    }

    /** Black & White (preto e branco): matte black 3D sculpted letters paired with pearl-white 3D modifiers. */
    private fun drawBlackAndWhite(canvas: Canvas, b: RectF, radius: Float, d: Float, pressed: Boolean, key: KeyDefinition) {
        val ch = key.label.lowercase()
        val isDarkKey = key.keyType == KeyType.CHARACTER && ch != "." && ch != ","
        val skirt = if (isDarkKey) 0xFF0A0A0C.toInt() else 0xFFB8BBC2.toInt()
        val face = if (isDarkKey) {
            if (pressed) 0xFF383A42.toInt() else 0xFF212226.toInt()
        } else {
            if (pressed) 0xFFE0E3E8.toInt() else 0xFFF5F6F8.toInt()
        }
        shadow.color = 0x3D000000
        rect.set(b.left, b.top + 1.4f * d, b.right, b.bottom + (if (pressed) 1.3f else 2.8f) * d)
        canvas.drawRoundRect(rect, radius, radius, shadow)

        val dy = if (pressed) 0.9f * d else 0f
        rect.set(b.left, b.top + dy, b.right, b.bottom + dy * 0.25f)
        fill.shader = null
        fill.color = skirt
        canvas.drawRoundRect(rect, radius, radius, fill)

        inner.set(rect.left + 1.8f * d, rect.top + 1.2f * d, rect.right - 1.8f * d, rect.bottom - (if (pressed) 2.0f else 4.2f) * d)
        fill.color = face
        val innerR = (radius - 1.5f * d).coerceAtLeast(3f * d)
        canvas.drawRoundRect(inner, innerR, innerR, fill)

        stroke.color = if (isDarkKey) 0x48FFFFFF else 0xCCFFFFFF.toInt()
        stroke.strokeWidth = 0.85f * d
        canvas.drawRoundRect(inner, innerR, innerR, stroke)

        if (key.keyType == KeyType.SHIFT) {
            fill.color = 0xFF2E3036.toInt()
            canvas.drawCircle(inner.right - 6.5f * d, inner.top + 6.5f * d, 1.7f * d, fill)
        }
    }

    /** Charcoal Dark: flat smoky graphite rounded keys with crisp bright silver-white Shift. */
    private fun drawCharcoalDark(canvas: Canvas, b: RectF, radius: Float, d: Float, pressed: Boolean, key: KeyDefinition) {
        val isShift = key.keyType == KeyType.SHIFT
        val isMod = key.keyType == KeyType.DELETE || key.keyType == KeyType.SWITCH_NUMERIC ||
            key.keyType == KeyType.EMOJI || key.keyType == KeyType.GLOBE ||
            key.keyType == KeyType.DICTATION || key.keyType == KeyType.RETURN
        shadow.color = 0x38000000
        rect.set(b.left, b.top + 1.0f * d, b.right, b.bottom + (if (pressed) 0.9f else 1.8f) * d)
        canvas.drawRoundRect(rect, radius, radius, shadow)

        fill.shader = null
        fill.color = when {
            isShift -> if (pressed) 0xFFC8C8CE.toInt() else 0xFFE2E2E6.toInt()
            isMod -> if (pressed) 0xFF4F4F54.toInt() else 0xFF3A3A3E.toInt()
            pressed -> 0xFF6E6E72.toInt()
            else -> 0xFF565658.toInt()
        }
        canvas.drawRoundRect(b, radius, radius, fill)
    }

    /** Smoked Glass: soft translucent warm taupe-grey keys with bright pearl Shift. */
    private fun drawSmokedGlass(canvas: Canvas, b: RectF, radius: Float, d: Float, pressed: Boolean, key: KeyDefinition) {
        val isShift = key.keyType == KeyType.SHIFT
        val isMod = key.keyType == KeyType.DELETE || key.keyType == KeyType.SWITCH_NUMERIC ||
            key.keyType == KeyType.EMOJI || key.keyType == KeyType.GLOBE ||
            key.keyType == KeyType.DICTATION || key.keyType == KeyType.RETURN
        shadow.color = 0x26000000
        rect.set(b.left, b.top + 1.0f * d, b.right, b.bottom + (if (pressed) 0.9f else 1.7f) * d)
        canvas.drawRoundRect(rect, radius, radius, shadow)

        fill.shader = null
        fill.color = when {
            isShift -> if (pressed) 0xFFD6D4D2.toInt() else 0xFFECEAE8.toInt()
            isMod -> if (pressed) 0xCC706C6A.toInt() else 0xC85B5756.toInt()
            pressed -> 0xD8928E8D.toInt()
            else -> 0xCC7D7A79.toInt()
        }
        canvas.drawRoundRect(b, radius, radius, fill)
        stroke.color = if (isShift) 0x80FFFFFF.toInt() else 0x28FFFFFF
        stroke.strokeWidth = 0.7f * d
        canvas.drawRoundRect(b, radius, radius, stroke)
    }
}
