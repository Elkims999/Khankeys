package org.iosclone.keyboard.service

import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.drawable.Drawable

/**
 * Background of the whole keyboard: the iOS 26 Liquid Glass panel. A frosted fill
 * with large rounded top corners, a soft light sheen at the top and a thin
 * specular rim along the top edge. Cheap to draw (one path, two shaders built on
 * size change only).
 */
class LiquidGlassPanelDrawable(private val density: Float) : Drawable() {
    var fillColor: Int = 0xEDE3E5EA.toInt()
        set(v) { field = v; invalidateSelf() }
    var highlightColor: Int = 0xB3FFFFFF.toInt()
        set(v) { field = v; rebuild(bounds); invalidateSelf() }
    /** How liquid and glossy the panel sheen and specular rim appear (0..1). */
    var liquidIntensity: Float = 0.68f
        set(v) {
            val c = v.coerceIn(0f, 1f)
            if (field != c) { field = c; rebuild(bounds); invalidateSelf() }
        }
    var cornerRadius: Float = 26f * density
    /** Floating keyboard: round the bottom corners too (docked, the bottom sits on the screen edge). */
    var roundAllCorners: Boolean = false
        set(v) { if (field != v) { field = v; rebuild(bounds); invalidateSelf() } }

    /** Your background picture (Settings › Background Image), drawn under a dimming layer. */
    var image: android.graphics.Bitmap? = null
        set(v) { if (field !== v) { field = v; imageShader = null; invalidateSelf() } }
    /** How dark (dark theme) or light the layer over the picture is, 0..255. */
    var imageScrim: Int = 0x40000000
        set(v) { field = v; invalidateSelf() }
    var customStyle: String = ""
        set(v) { if (field != v) { field = v; rebuild(bounds); invalidateSelf() } }
    /** Optional glass tint wash drawn over custom theme chassis gradients. */
    var tintOverlayColor: Int = 0
        set(v) { if (field != v) { field = v; invalidateSelf() } }
    private var imageShader: android.graphics.BitmapShader? = null
    private val imagePaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val sheen = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rim = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val path = Path()
    private val rimPath = Path()
    private val wavePath = Path()
    private val wavePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val chassisPaint = Paint(Paint.ANTI_ALIAS_FLAG)

    override fun onBoundsChange(b: Rect) {
        super.onBoundsChange(b)
        imageShader = null
        rebuild(b)
    }

    /** Centre-crops [image] into the panel. */
    private fun shaderFor(bmp: android.graphics.Bitmap): android.graphics.BitmapShader? {
        val b = bounds
        if (b.isEmpty || bmp.width <= 0 || bmp.height <= 0) return null
        return imageShader ?: android.graphics.BitmapShader(bmp, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).also { sh ->
            val scale = maxOf(b.width().toFloat() / bmp.width, b.height().toFloat() / bmp.height)
            val m = android.graphics.Matrix()
            m.setScale(scale, scale)
            m.postTranslate(b.left + (b.width() - bmp.width * scale) / 2f, b.top + (b.height() - bmp.height * scale) / 2f)
            sh.setLocalMatrix(m)
            imageShader = sh
        }
    }

    private fun rebuild(b: Rect) {
        if (b.isEmpty) return
        val r = cornerRadius
        val bottom = if (roundAllCorners) r else 0f
        val radii = floatArrayOf(r, r, r, r, bottom, bottom, bottom, bottom)
        path.reset()
        path.addRoundRect(RectF(b), radii, Path.Direction.CW)
        rimPath.reset()
        val inset = 0.5f * density
        rimPath.addRoundRect(RectF(b.left + inset, b.top + inset, b.right - inset, if (roundAllCorners) b.bottom - inset else b.bottom + r), radii, Path.Direction.CW)

        // Exact S-curve Yin-Yang wave path shared with split_wave keys
        val w = b.width().toFloat()
        val h = b.height().toFloat()
        val l = b.left.toFloat()
        val t = b.top.toFloat()
        wavePath.reset()
        buildSplitWaveRightPath(wavePath, l, t, w, h)

        chassisPaint.shader = when (customStyle) {
            "pillow_3d" -> LinearGradient(
                0f, t, 0f, t + h,
                intArrayOf(0xFFFFFFFF.toInt(), 0xFFF4F5F8.toInt(), 0xFFECEEF3.toInt()),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP
            )
            "typewriter" -> LinearGradient(
                0f, t, 0f, t + h,
                intArrayOf(0xFF7D7D7B.toInt(), 0xFF6B6B69.toInt(), 0xFF5D5D5B.toInt()),
                floatArrayOf(0f, 0.6f, 1f),
                Shader.TileMode.CLAMP
            )
            "night_vision" -> LinearGradient(
                0f, t, 0f, t + h,
                intArrayOf(0xFF0A2E23.toInt(), 0xFF062119.toInt(), 0xFF031510.toInt()),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
            "pocket_black" -> LinearGradient(
                0f, t, 0f, t + h,
                intArrayOf(0xFF141416.toInt(), 0xFF0B0B0D.toInt(), 0xFF060607.toInt()),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP
            )
            "lead_gradient" -> LinearGradient(
                0f, t, 0f, t + h,
                intArrayOf(0xFF393F48.toInt(), 0xFF2B3037.toInt(), 0xFF1F2329.toInt()),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP
            )
            "snow_gaming" -> LinearGradient(
                0f, t, 0f, t + h,
                intArrayOf(0xFF0E1522.toInt(), 0xFF090D16.toInt(), 0xFF05080E.toInt()),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
            "retro_orange" -> LinearGradient(
                0f, t, 0f, t + h,
                intArrayOf(0xFF141416.toInt(), 0xFF0B0B0C.toInt(), 0xFF050506.toInt()),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP
            )
            "minimal_black" -> LinearGradient(
                0f, t, 0f, t + h,
                intArrayOf(0xFF101012.toInt(), 0xFF060607.toInt(), 0xFF020203.toInt()),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP
            )
            "darkst_grid" -> LinearGradient(
                0f, t, 0f, t + h,
                intArrayOf(0xFFECEEF2.toInt(), 0xFFE4E7EC.toInt(), 0xFFDCE0E6.toInt()),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
            "snes_wasd" -> LinearGradient(
                0f, t, 0f, t + h,
                intArrayOf(0xFFD4D0D4.toInt(), 0xFFCBC7CB.toInt(), 0xFFC2BEC2.toInt()),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
            "cloud_puppy" -> LinearGradient(
                0f, t, 0f, t + h,
                intArrayOf(0xFFFFFFFF.toInt(), 0xFFFBFBFD.toInt(), 0xFFF5F6F8.toInt()),
                floatArrayOf(0f, 0.6f, 1f),
                Shader.TileMode.CLAMP
            )
            "lake_reflection" -> LinearGradient(
                0f, t, 0f, t + h,
                intArrayOf(0xFF062530.toInt(), 0xFF041A21.toInt(), 0xFF021117.toInt()),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
            "mecha_grey" -> LinearGradient(
                0f, t, 0f, t + h,
                intArrayOf(0xFFF0EFEA.toInt(), 0xFFEAE8E2.toInt(), 0xFFDFDDD6.toInt()),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
            "mint_choco" -> LinearGradient(
                0f, t, 0f, t + h,
                intArrayOf(0xFFD5B49C.toInt(), 0xFFCAA68E.toInt(), 0xFFB8927B.toInt()),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
            "rainy_day" -> LinearGradient(
                0f, t, 0f, t + h,
                intArrayOf(0xFFC1D0DC.toInt(), 0xFFA5B7C7.toInt(), 0xFF8EA1B2.toInt()),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
            "snes_classic" -> LinearGradient(
                0f, t, 0f, t + h,
                intArrayOf(0xFFD6D2D6.toInt(), 0xFFCCC8CC.toInt(), 0xFFC1BDC2.toInt()),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
            "soft_ios" -> LinearGradient(
                0f, t, 0f, t + h,
                intArrayOf(0xFFE9EDF2.toInt(), 0xFFE2E6EC.toInt(), 0xFFD9DEE6.toInt()),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
            "black_cat" -> android.graphics.RadialGradient(
                l + w * 0.45f, t + h * 0.46f, (w * 0.52f).coerceAtLeast(1f),
                intArrayOf(0xFFBFC1C7.toInt(), 0xFFF2F2F5.toInt(), 0xFFFFFFFF.toInt()),
                floatArrayOf(0f, 0.62f, 1f),
                Shader.TileMode.CLAMP
            )
            "tuxedo_cat" -> LinearGradient(
                0f, t, 0f, t + h,
                intArrayOf(0xFFF3F5F8.toInt(), 0xFFE7EAEE.toInt(), 0xFFDFE3E8.toInt()),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
            "doodle_bunny" -> LinearGradient(
                0f, t, 0f, t + h,
                intArrayOf(0xFFFFFFFF.toInt(), 0xFFFEFEFF.toInt(), 0xFFFAFAFC.toInt()),
                floatArrayOf(0f, 0.6f, 1f),
                Shader.TileMode.CLAMP
            )
            "rainy_type" -> LinearGradient(
                0f, t, 0f, t + h,
                intArrayOf(0xFFBACAD8.toInt(), 0xFF9FB1C0.toInt(), 0xFF889BAC.toInt()),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP
            )
            "classic_grey" -> LinearGradient(
                0f, t, 0f, t + h,
                intArrayOf(0xFFE0E1E5.toInt(), 0xFFDCDDE1.toInt(), 0xFFD5D6DB.toInt()),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP
            )
            "wireframe_key" -> LinearGradient(
                0f, t, 0f, t + h,
                intArrayOf(0xFFFFFFFF.toInt(), 0xFFFFFFFF.toInt()),
                floatArrayOf(0f, 1f),
                Shader.TileMode.CLAMP
            )
            "square_goose" -> LinearGradient(
                0f, t, 0f, t + h,
                intArrayOf(0xFF476071.toInt(), 0xFF3F5666.toInt(), 0xFF364B59.toInt()),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
            "black_and_white" -> LinearGradient(
                0f, t, 0f, t + h,
                intArrayOf(0xFFD2D4D9.toInt(), 0xFFC5C7CC.toInt(), 0xFFB8BAC0.toInt()),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
            "charcoal_dark" -> LinearGradient(
                0f, t, 0f, t + h,
                intArrayOf(0xFF212124.toInt(), 0xFF1B1B1D.toInt(), 0xFF141416.toInt()),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
            "smoked_glass" -> LinearGradient(
                0f, t, 0f, t + h,
                intArrayOf(0xFF5A5552.toInt(), 0xFF4A4644.toInt(), 0xFF3D3937.toInt()),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
            else -> null
        }

        val liq = liquidIntensity.coerceIn(0f, 1f)
        val sheenH = (42f + 46f * liq) * density
        val topSheenAlpha = (0x14 + (0x38 * liq).toInt()).coerceIn(0, 0x66)
        val midSheenAlpha = (topSheenAlpha * 0.35f).toInt()
        val topSheen = (highlightColor and 0x00FFFFFF) or (topSheenAlpha shl 24)
        val midSheen = (highlightColor and 0x00FFFFFF) or (midSheenAlpha shl 24)
        sheen.shader = LinearGradient(
            0f, b.top.toFloat(), 0f, b.top + sheenH,
            intArrayOf(topSheen, midSheen, 0x00FFFFFF),
            floatArrayOf(0f, 0.48f, 1f),
            Shader.TileMode.CLAMP
        )
        val rimH = (36f + 68f * liq) * density
        val rimAlpha = (((highlightColor ushr 24) and 0xFF) * (0.25f + 0.75f * liq)).toInt().coerceIn(0, 255)
        val rimTop = (highlightColor and 0x00FFFFFF) or (rimAlpha shl 24)
        val rimMid = (highlightColor and 0x00FFFFFF) or ((rimAlpha / 4) shl 24)
        rim.shader = LinearGradient(
            0f, b.top.toFloat(), 0f, b.top + rimH,
            intArrayOf(rimTop, rimMid, 0x00FFFFFF),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP
        )
    }

    override fun draw(canvas: Canvas) {
        val bmp = image
        val sh = bmp?.let { shaderFor(it) }
        val panelAlpha = (fillColor ushr 24) and 0xFF
        if (sh != null) {
            imagePaint.shader = sh
            canvas.drawPath(path, imagePaint)
            fill.color = imageScrim
            canvas.drawPath(path, fill)
        } else if (customStyle == "split_wave") {
            canvas.save()
            canvas.clipPath(path)
            wavePaint.alpha = panelAlpha
            // Left frosted pearl white side
            wavePaint.shader = LinearGradient(
                bounds.left.toFloat(), bounds.top.toFloat(), bounds.left.toFloat(), bounds.bottom.toFloat(),
                intArrayOf(0xFFF3F4F6.toInt(), 0xFFE8EAEE.toInt(), 0xFFD9DCE2.toInt()),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
            wavePaint.alpha = panelAlpha
            canvas.drawRect(bounds, wavePaint)
            // Right glossy obsidian black wave side
            wavePaint.shader = LinearGradient(
                bounds.left.toFloat(), bounds.top.toFloat(), bounds.left.toFloat(), bounds.bottom.toFloat(),
                intArrayOf(0xFF141416.toInt(), 0xFF0A0A0C.toInt(), 0xFF050507.toInt()),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP
            )
            wavePaint.alpha = panelAlpha
            canvas.drawPath(wavePath, wavePaint)
            if (((tintOverlayColor ushr 24) and 0xFF) > 0) {
                fill.color = tintOverlayColor
                canvas.drawRect(bounds, fill)
            }
            canvas.restore()
        } else if (customStyle.isNotEmpty() && chassisPaint.shader != null) {
            chassisPaint.alpha = panelAlpha
            canvas.drawPath(path, chassisPaint)
            if (customStyle == "rainy_day" || customStyle == "rainy_type") {
                canvas.save()
                canvas.clipPath(path)
                val bw = bounds.width().toFloat()
                val bh = bounds.height().toFloat()
                val bl = bounds.left.toFloat()
                val bt = bounds.top.toFloat()
                val a1 = (0x33 * panelAlpha / 255).coerceIn(0, 0x33)
                val a2 = (0x22 * panelAlpha / 255).coerceIn(0, 0x22)
                fill.color = (a1 shl 24) or 0xFFFFFF
                canvas.drawCircle(bl + bw * 0.14f, bt + bh * 0.28f, bh * 0.16f, fill)
                canvas.drawCircle(bl + bw * 0.52f, bt + bh * 0.18f, bh * 0.12f, fill)
                canvas.drawCircle(bl + bw * 0.84f, bt + bh * 0.44f, bh * 0.18f, fill)
                fill.color = (a2 shl 24) or 0xFFFFFF
                canvas.drawCircle(bl + bw * 0.34f, bt + bh * 0.72f, bh * 0.20f, fill)
                canvas.drawCircle(bl + bw * 0.70f, bt + bh * 0.76f, bh * 0.14f, fill)
                canvas.drawCircle(bl + bw * 0.22f, bt + bh * 0.46f, 5f * density, fill)
                canvas.drawCircle(bl + bw * 0.62f, bt + bh * 0.50f, 4f * density, fill)
                canvas.drawCircle(bl + bw * 0.90f, bt + bh * 0.20f, 6f * density, fill)
                canvas.restore()
            } else if (customStyle == "square_goose") {
                // Cute peeking white goose silhouette behind the right side of the keys
                canvas.save()
                canvas.clipPath(path)
                val bw = bounds.width().toFloat()
                val bh = bounds.height().toFloat()
                val gx = bounds.left + bw * 0.83f
                val gy = bounds.top + bh * 0.78f
                val a = (panelAlpha * 235 / 255).coerceIn(0, 235)
                fill.color = (a shl 24) or 0xF8F6F0
                canvas.drawCircle(gx, gy - bh * 0.08f, bh * 0.13f, fill)
                canvas.drawRect(gx - bh * 0.07f, gy - bh * 0.04f, gx + bh * 0.09f, bounds.bottom.toFloat(), fill)
                fill.color = (a shl 24) or 0xE59B3E
                canvas.drawOval(gx - bh * 0.08f, gy - bh * 0.07f, gx + bh * 0.01f, gy + bh * 0.00f, fill)
                fill.color = (a shl 24) or 0x22303A
                canvas.drawCircle(gx + bh * 0.02f, gy - bh * 0.10f, 2.2f * density, fill)
                canvas.restore()
            } else if (customStyle == "doodle_bunny") {
                // Subtle pastel pink heart accents below the bottom row area
                canvas.save()
                canvas.clipPath(path)
                val bw = bounds.width().toFloat()
                val bt = bounds.bottom - 10f * density
                val a = (panelAlpha * 170 / 255).coerceIn(0, 170)
                fill.color = (a shl 24) or 0xF5B7C9
                canvas.drawCircle(bounds.left + bw * 0.22f, bt, 3.2f * density, fill)
                canvas.drawCircle(bounds.left + bw * 0.78f, bt, 3.2f * density, fill)
                canvas.restore()
            }
            if (((tintOverlayColor ushr 24) and 0xFF) > 0) {
                fill.color = tintOverlayColor
                canvas.drawPath(path, fill)
            }
        } else {
            fill.color = fillColor
            canvas.drawPath(path, fill)
        }

        // Liquid Glass sheen + crisp specular rim now works on ALL stock and custom themes.
        if (liquidIntensity > 0.02f) {
            canvas.drawPath(path, sheen)
            rim.strokeWidth = (0.7f + 0.75f * liquidIntensity) * density
            canvas.save()
            canvas.clipPath(path)
            canvas.drawPath(rimPath, rim)
            canvas.restore()
        }
    }

    companion object {
        /** Builds the right-side dark region of the signature S-curve Yin-Yang wave. */
        fun buildSplitWaveRightPath(out: Path, left: Float, top: Float, width: Float, height: Float) {
            val r = left + width
            val b = top + height
            out.reset()
            out.moveTo(left + width * 0.45f, top)
            out.cubicTo(
                left + width * 0.68f, top + height * 0.08f,
                left + width * 0.68f, top + height * 0.25f,
                left + width * 0.50f, top + height * 0.34f
            )
            out.cubicTo(
                left + width * 0.36f, top + height * 0.42f,
                left + width * 0.52f, top + height * 0.54f,
                left + width * 0.43f, top + height * 0.66f
            )
            out.cubicTo(
                left + width * 0.32f, top + height * 0.80f,
                left + width * 0.40f, top + height * 0.94f,
                left + width * 0.47f, b
            )
            out.lineTo(r, b)
            out.lineTo(r, top)
            out.close()
        }
    }

    override fun setAlpha(alpha: Int) { fill.alpha = alpha }
    override fun setColorFilter(colorFilter: ColorFilter?) { fill.colorFilter = colorFilter }
    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT

    override fun getOutline(outline: android.graphics.Outline) {
        val b = bounds
        outline.setRoundRect(b.left, b.top, b.right, if (roundAllCorners) b.bottom else b.bottom + cornerRadius.toInt(), cornerRadius)
    }
}
