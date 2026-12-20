package org.iosclone.keyboard.view

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.text.TextPaint
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import androidx.core.content.ContextCompat
import org.iosclone.keyboard.clipboard.ClipboardEntry
import org.iosclone.keyboard.dictionary.AutocorrectResult
import org.iosclone.keyboard.emoji.EmojiTextView
import org.iosclone.keyboard.theme.ColorMath
import org.iosclone.keyboard.theme.ThemeColors
import java.util.concurrent.Executors

/**
 * The iOS prediction bar above the keys, drawn in one pass (no child views).
 *
 * Every icon, orb, pill, and label auto-adapts its foreground contrast against its
 * true composited surface so no theme (including split/dual-tone or Liquid Glass themes)
 * can hide an icon.
 */
class SuggestionStripView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    var onCandidateSelected: ((String) -> Unit)? = null
    var onQuickPasteSelected: ((String) -> Unit)? = null
    var onQuickPasteImageSelected: ((ClipboardEntry) -> Unit)? = null
    var onWritingToolsRequested: (() -> Unit)? = null
    var onClipboardRequested: (() -> Unit)? = null
    var onStatusTapped: (() -> Unit)? = null
    /** Settings › Swipe Gestures: -1 = swiped left (undo), 1 = right (redo). Null = off. */
    var onSwipe: ((Int) -> Unit)? = null
    private var swipeDownX = 0f
    private var swipeDownY = 0f
    private var swiped = false

    var showOrb = true
        set(v) { field = v; invalidate() }
    var showClipboardButton = true
        set(v) { field = v; invalidate() }
    /** Settings › Toolbar › ⋮ in the Prediction Bar: opens the tools bar. */
    var showToolsButton = false
        set(v) { field = v; invalidate() }
    var onToolsRequested: (() -> Unit)? = null
    var onSettingsRequested: (() -> Unit)? = null
    var onWorkflowRequested: (() -> Unit)? = null
    /** Top-left button mode: "settings", "ai_orb", "refine_menu", "clipboard", or "none". */
    var topLeftSlot: String = "settings"
        set(v) { if (field != v) { field = v; invalidate() } }
    /** Master switch for showing the AI orb logo at top-left. */
    var showAiLogo: Boolean = false
        set(v) { if (field != v) { field = v; invalidate() } }
    /** Show the unread dot badge on the clipboard icon when clipboard has items. */
    var hasClipboardItems: Boolean = false
        set(v) { if (field != v) { field = v; invalidate() } }
    /** Show the "Activate Workflow" pill at the top right. */
    var showWorkflowPill: Boolean = true
        set(v) { if (field != v) { field = v; invalidate() } }
    /** Incognito: a small eye-slash at the left of the bar says nothing is learned. */
    var incognito = false
        set(v) { if (field != v) { field = v; invalidate() } }

    private var theme: ThemeColors = ThemeColors.Light
    private val slots = arrayOf("", "", "")
    private var raw = ""
    private var autocorrectSlot = -1
    private var emojiSlot = -1
    private var quickPaste: String? = null
    private var quickPasteImage: ClipboardEntry? = null
    private var quickPasteThumb: Bitmap? = null
    private var quickPasteThumbPath: String? = null
    private var status: String? = null
    private var accentItems: List<String>? = null
    private var loupeBefore: String? = null
    private var loupeAfter = ""
    private var accentSelected = -1

    private val d = resources.displayMetrics.density
    private val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER }
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val rect = RectF()
    private val tmpArea = RectF()
    private val tmpPanel = RectF()
    private val tmpCell = RectF()
    private val tmpCaret = RectF()
    private val srcRect = Rect()
    private val thumbClipPath = Path()
    private val screenLoc = IntArray(2)
    private val slotRects = Array(3) { RectF() }
    private val orbRect = RectF()
    private val clipRect = RectF()
    private val pasteRect = RectF()
    private val toolsRect = RectF()
    private val workflowRect = RectF()
    private val incognitoRect = RectF()
    private val pillRimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val toolsIcon: Drawable? by lazy { drawable("ic_more_vert") }
    private val settingsIcon: Drawable? by lazy { drawable("ic_settings") }
    private val quillIcon: Drawable? by lazy { drawable("ic_quill_flow") }
    private val incognitoIcon: Drawable? by lazy { drawable("ic_t_incognito") }
    private var pressed: Int = NONE
    private val clipboardIcon: Drawable? = drawable("ic_clipboard")
    private val settingsRect = RectF()
    private val regular: Typeface = Typeface.create("sans-serif", Typeface.NORMAL)
    private val medium: Typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
    private val emojiTypeface: Typeface? get() = EmojiTextView.getBundledTypeface(context)
    private val thumbExecutor = Executors.newSingleThreadExecutor()

    private fun drawable(name: String): Drawable? {
        val id = resources.getIdentifier(name, "drawable", context.packageName)
        return if (id != 0) ContextCompat.getDrawable(context, id)?.mutate() else null
    }

    fun applyTheme(t: ThemeColors) {
        theme = t
        invalidate()
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
    }

    // ---------------------------------------------------------------- adaptive colors

    private fun barSurface(): Int = ColorMath.resolveSurface(theme.keyboardBackground, theme.keyboardBackground, theme.isDark)

    private fun pillSurface(isPressed: Boolean): Int {
        val fill = if (isPressed) theme.selectionFill else theme.topBarPillFill
        return ColorMath.resolveSurface(fill, barSurface(), theme.isDark)
    }

    private fun pillIconColor(isPressed: Boolean): Int {
        val bg = pillSurface(isPressed)
        return if (isPressed) {
            ColorMath.adaptiveAccent(bg, theme.accentBlue, minRatio = 3.0)
        } else {
            ColorMath.bestForeground(bg)
        }
    }

    // ---------------------------------------------------------------- API

    fun setSuggestions(result: AutocorrectResult) {
        raw = result.rawTypedWord
        slots[0] = result.leftCandidate
        slots[1] = result.centerCandidate
        slots[2] = result.suggestedEmoji ?: result.rightCandidate
        emojiSlot = if (result.suggestedEmoji != null) 2 else -1
        autocorrectSlot = if (result.isAutocorrectCandidate && result.centerCandidate.isNotBlank() &&
            !result.centerCandidate.equals(raw, ignoreCase = true)
        ) 1 else -1
        invalidate()
    }

    /** Tests: the three words currently in the bar. */
    fun visibleSuggestionsForTest(): List<String> = slots.toList()

    fun clearSuggestions() {
        slots.fill("")
        raw = ""
        autocorrectSlot = -1
        emojiSlot = -1
        invalidate()
    }

    /** The text clip the bar offers to paste right now, if any. */
    val quickPasteText: String? get() = quickPaste

    /** The image/screenshot clip the bar offers to paste right now, if any. */
    val quickPasteImageEntry: ClipboardEntry? get() = quickPasteImage

    fun showQuickPaste(text: String?) {
        quickPaste = text?.takeIf { it.isNotBlank() }
        if (quickPaste != null) {
            quickPasteImage = null
            quickPasteThumb = null
            quickPasteThumbPath = null
        }
        invalidate()
    }

    fun showQuickPasteImage(entry: ClipboardEntry?) {
        if (entry == null || !entry.isImage) {
            quickPasteImage = null
            quickPasteThumb = null
            quickPasteThumbPath = null
            invalidate()
            return
        }
        quickPaste = null
        quickPasteImage = entry
        val path = entry.imagePath
        if (path != null && path != quickPasteThumbPath) {
            quickPasteThumb = null
            quickPasteThumbPath = path
            loadMiniThumb(path)
        }
        invalidate()
    }

    private fun loadMiniThumb(path: String) {
        val target = (34f * d).toInt().coerceAtLeast(32)
        thumbExecutor.execute {
            val bmp = try {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(path, bounds)
                var sample = 1
                while (minOf(bounds.outWidth / sample, bounds.outHeight / sample) > target * 2) sample *= 2
                val opts = BitmapFactory.Options().apply { inSampleSize = sample }
                BitmapFactory.decodeFile(path, opts)
            } catch (_: Exception) {
                null
            }
            post {
                if (quickPasteThumbPath == path) {
                    quickPasteThumb = bmp
                    invalidate()
                } else {
                    bmp?.recycle()
                }
            }
        }
    }

    fun setDictationStatus(text: String?) {
        status = text
        invalidate()
    }

    /** Long-press accent bar; pass null to hide it. */
    fun showAccentBar(items: List<String>?, selected: Int) {
        accentItems = items
        accentSelected = selected
        invalidate()
    }

    /**
     * Cursor loupe (space-bar trackpad): the text around the cursor, magnified, with the
     * insertion point in it — like the iOS magnifier. Pass null to hide.
     */
    fun showLoupe(before: String?, after: String = "") {
        loupeBefore = before
        loupeAfter = after
        invalidate()
    }

    fun hasSuggestions() = slots.any { it.isNotBlank() }

    // ---------------------------------------------------------------- layout

    private fun effectiveTopLeft(): String = when (topLeftSlot) {
        "settings" -> "settings"
        "ai_orb" -> if (showAiLogo && showOrb) "ai_orb" else "settings"
        "clipboard" -> if (showClipboardButton) "clipboard" else "none"
        "refine_menu" -> if (showToolsButton) "refine_menu" else "none"
        else -> "none"
    }

    private fun computeRects() {
        val h = height.toFloat()
        val w = width.toFloat()
        val pillD = (38f * d).coerceAtMost(h - 6f * d).coerceAtLeast(28f * d)
        val gap = 10f * d
        var left = 12f * d
        var right = w - 12f * d
        orbRect.setEmpty(); clipRect.setEmpty(); toolsRect.setEmpty(); settingsRect.setEmpty(); workflowRect.setEmpty(); incognitoRect.setEmpty()

        val cy = h / 2f
        val top = cy - pillD / 2f
        val bot = cy + pillD / 2f

        val tl = effectiveTopLeft()
        val hasPred = hasSuggestions() && status == null && accentItems == null && loupeBefore == null
        val hasPaste = quickPaste != null || quickPasteImage != null
        val showingPaste = hasPaste && status == null && accentItems == null && loupeBefore == null && raw.isBlank()

        when (tl) {
            "settings" -> {
                settingsRect.set(left, top, left + pillD, bot)
                left += pillD + gap
            }
            "ai_orb" -> {
                orbRect.set(left, top, left + pillD, bot)
                left += pillD + gap
            }
            "refine_menu" -> {
                toolsRect.set(left, top, left + pillD, bot)
                left += pillD + gap
            }
            "clipboard" -> {
                clipRect.set(left, top, left + pillD, bot)
                left += pillD + gap
            }
        }

        if (showingPaste) {
            if (showClipboardButton && clipRect.isEmpty && w > 300f * d) {
                clipRect.set(right - pillD, top, right, bot)
                right -= pillD + 8f * d
            }
        } else if (!hasPred) {
            if (showClipboardButton && clipRect.isEmpty) {
                clipRect.set(left, top, left + pillD, bot)
                left += pillD + gap
            }
            if (showToolsButton && toolsRect.isEmpty && tl != "refine_menu") {
                toolsRect.set(left, top, left + pillD, bot)
                left += pillD + gap
            }
            if (showOrb && showAiLogo && orbRect.isEmpty && tl != "ai_orb") {
                orbRect.set(left, top, left + pillD, bot)
                left += pillD + gap
            }
            if (showWorkflowPill && status == null) {
                val availW = right - left - 6f * d
                val desiredW = (176f * d).coerceAtMost(availW)
                if (desiredW >= 96f * d) {
                    workflowRect.set(right - desiredW, top, right, bot)
                    right = workflowRect.left - gap
                }
            }
        } else {
            if (showClipboardButton && clipRect.isEmpty) {
                clipRect.set(right - pillD, top, right, bot)
                right -= pillD + 6f * d
            }
        }

        if (incognito) {
            incognitoRect.set(left, 0f, left + 26f * d, h)
            left += 26f * d
        }
        val slotW = ((right - left) / 3f).coerceAtLeast(1f)
        for (i in 0..2) slotRects[i].set(left + slotW * i, 0f, left + slotW * (i + 1), h)
        pasteRect.setEmpty()
        if (showingPaste && right - left > 72f * d) {
            pasteRect.set(left, top, right, bot)
        }
    }

    private fun drawGlassPill(canvas: Canvas, r: RectF, isPressed: Boolean) {
        val radius = r.height() / 2f
        val fill = if (isPressed) theme.selectionFill else theme.topBarPillFill
        fillPaint.color = fill
        canvas.drawRoundRect(r, radius, radius, fillPaint)
        val liq = theme.liquidIntensity.coerceIn(0f, 1f)
        val surface = pillSurface(isPressed)
        val lightSurface = ColorMath.luminance(surface) > 0.52
        val rimBase = if (lightSurface) 0x000000 else 0xFFFFFF
        val rimAlpha = ((if (lightSurface) 0x26 else 0x52) * (0.4f + 0.6f * liq)).toInt()
        pillRimPaint.color = (rimAlpha shl 24) or rimBase
        pillRimPaint.strokeWidth = 0.85f * d
        tmpArea.set(r); tmpArea.inset(0.5f * d, 0.5f * d)
        canvas.drawRoundRect(tmpArea, radius, radius, pillRimPaint)
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val w = MeasureSpec.getSize(widthMeasureSpec)
        val h = if (MeasureSpec.getMode(heightMeasureSpec) == MeasureSpec.EXACTLY)
            MeasureSpec.getSize(heightMeasureSpec) else (52f * d).toInt()
        setMeasuredDimension(w, h)
    }

    // ---------------------------------------------------------------- drawing

    override fun onDraw(canvas: Canvas) {
        computeRects()
        accentItems?.let { drawAccentBar(canvas, it); return }
        loupeBefore?.let { drawLoupe(canvas, it, loupeAfter); return }

        val barBg = barSurface()

        if (!settingsRect.isEmpty) settingsIcon?.let {
            val isPressed = pressed == SETTINGS
            drawGlassPill(canvas, settingsRect, isPressed)
            val s = (20f * d).toInt()
            val cx = settingsRect.centerX().toInt(); val cy = settingsRect.centerY().toInt()
            it.setBounds(cx - s / 2, cy - s / 2, cx + s / 2, cy + s / 2)
            it.setTint(pillIconColor(isPressed))
            it.draw(canvas)
        }
        if (!orbRect.isEmpty) {
            val isPressed = pressed == ORB
            drawGlassPill(canvas, orbRect, isPressed)
            val r = 11f * d
            SiriOrb.draw(
                canvas, orbRect.centerX(), orbRect.centerY(),
                if (isPressed) r * 0.9f else r,
                theme.isDark,
                pillIconColor(isPressed)
            )
        }
        if (!toolsRect.isEmpty) toolsIcon?.let {
            val isPressed = pressed == TOOLS
            drawGlassPill(canvas, toolsRect, isPressed)
            val s = (20f * d).toInt()
            val cx = toolsRect.centerX().toInt(); val cy = toolsRect.centerY().toInt()
            it.setBounds(cx - s / 2, cy - s / 2, cx + s / 2, cy + s / 2)
            it.setTint(pillIconColor(isPressed))
            it.draw(canvas)
        }
        if (!clipRect.isEmpty) clipboardIcon?.let {
            val isPressed = pressed == CLIP
            drawGlassPill(canvas, clipRect, isPressed)
            val s = (20f * d).toInt()
            val cx = clipRect.centerX().toInt(); val cy = clipRect.centerY().toInt()
            it.setBounds(cx - s / 2, cy - s / 2, cx + s / 2, cy + s / 2)
            it.setTint(pillIconColor(isPressed))
            it.draw(canvas)
            if (hasClipboardItems) {
                val dotR = 4.2f * d
                val dotX = clipRect.right - 2.5f * d
                val dotY = clipRect.top + 3.5f * d
                val dotColor = ColorMath.adaptiveAccent(barBg, theme.accentBlue, minRatio = 2.4)
                // Crisp outer ring so the unread dot is unmistakable on every theme
                badgePaint.color = barBg
                canvas.drawCircle(dotX, dotY, dotR + 1.1f * d, badgePaint)
                badgePaint.color = dotColor
                canvas.drawCircle(dotX, dotY, dotR, badgePaint)
            }
        }
        if (!workflowRect.isEmpty) {
            val radius = workflowRect.height() / 2f
            val baseBlue = theme.accentBlue
            val wfFill = if (pressed == WORKFLOW) ColorMath.mix(baseBlue, 0xFFFFFFFF.toInt(), 0.22f) else baseBlue
            val wfSurface = ColorMath.resolveSurface(wfFill, barBg, theme.isDark)
            val wfFg = ColorMath.bestForeground(wfSurface)
            fillPaint.color = wfFill
            canvas.drawRoundRect(workflowRect, radius, radius, fillPaint)
            pillRimPaint.color = ColorMath.withAlpha(wfFg, 0x3D)
            pillRimPaint.strokeWidth = 0.8f * d
            tmpArea.set(workflowRect); tmpArea.inset(0.5f * d, 0.5f * d)
            canvas.drawRoundRect(tmpArea, radius, radius, pillRimPaint)
            val iconSz = (16f * d).toInt()
            val label = if (workflowRect.width() >= 145f * d) "Activate Workflow" else "Workflow"
            textPaint.color = wfFg
            textPaint.textSize = (if (workflowRect.width() >= 145f * d) 13.5f else 13f) * d
            textPaint.typeface = medium
            textPaint.textAlign = Paint.Align.LEFT
            val textW = textPaint.measureText(label)
            val totalW = iconSz + 6f * d + textW
            val startX = workflowRect.centerX() - totalW / 2f
            quillIcon?.let {
                val ix = startX.toInt()
                val iy = (workflowRect.centerY() - iconSz / 2f).toInt()
                it.setBounds(ix, iy, ix + iconSz, iy + iconSz)
                it.setTint(wfFg)
                it.draw(canvas)
            }
            val fm = textPaint.fontMetrics
            val baseline = workflowRect.centerY() - (fm.ascent + fm.descent) / 2f
            canvas.drawText(label, startX + iconSz + 6f * d, baseline, textPaint)
            textPaint.textAlign = Paint.Align.CENTER
        }
        if (incognito) incognitoIcon?.let {
            val s = (18f * d).toInt()
            val cx = incognitoRect.centerX().toInt(); val cy = incognitoRect.centerY().toInt()
            it.setBounds(cx - s / 2, cy - s / 2, cx + s / 2, cy + s / 2)
            it.setTint(ColorMath.adaptiveColor(barBg, theme.textSecondary, minRatio = 2.8))
            it.draw(canvas)
        }

        val st = status
        if (st != null) {
            tmpArea.set(slotRects[0].left, 0f, slotRects[2].right, height.toFloat())
            drawText(
                canvas, st, tmpArea,
                ColorMath.adaptiveColor(barBg, theme.textSecondary, minRatio = 3.0),
                15.5f, bold = false, ellipsizeStart = true
            )
            return
        }

        if (!pasteRect.isEmpty) {
            drawSmartPastePill(canvas)
            return
        }

        if (!hasSuggestions()) return
        val stripTextFg = ColorMath.adaptiveColor(barBg, theme.suggestionStripText, minRatio = 3.4)
        linePaint.color = theme.separator
        linePaint.strokeWidth = maxOf(1f, 0.75f * d)
        for (i in 1..2) {
            val x = slotRects[i].left
            canvas.drawLine(x, height * 0.28f, x, height * 0.72f, linePaint)
        }
        for (i in 0..2) {
            val text = slots[i]
            if (text.isBlank()) continue
            val r = slotRects[i]
            val slotFg = if (i == autocorrectSlot || pressed == i) {
                val hlColor = if (pressed == i) theme.selectionFill else theme.suggestionAutocorrectBackground
                fillPaint.color = hlColor
                rect.set(r.left + 4f * d, r.top + 6f * d, r.right - 4f * d, r.bottom - 6f * d)
                canvas.drawRoundRect(rect, 9f * d, 9f * d, fillPaint)
                ColorMath.adaptiveColor(ColorMath.resolveSurface(hlColor, barBg, theme.isDark), theme.suggestionStripText, minRatio = 3.5)
            } else {
                stripTextFg
            }
            val quoted = raw.isNotEmpty() && i != autocorrectSlot && text.equals(raw, ignoreCase = true)
            val display = if (quoted) "“$text”" else text
            if (i == emojiSlot) drawText(canvas, display, r, slotFg, 21f, emoji = true)
            else drawText(canvas, display, r, slotFg, 16.5f)
        }
    }

    private fun drawSmartPastePill(canvas: Canvas) {
        val isPressed = pressed == PASTE
        val r = pasteRect.height() / 2f
        val pFill = if (isPressed) theme.selectionFill else theme.topBarPillFill
        val pSurface = ColorMath.resolveSurface(pFill, barSurface(), theme.isDark)
        val pFg = ColorMath.bestForeground(pSurface)
        val pAccent = ColorMath.adaptiveAccent(pSurface, theme.accentBlue, minRatio = 2.8)

        fillPaint.color = pFill
        canvas.drawRoundRect(pasteRect, r, r, fillPaint)
        pillRimPaint.color = ColorMath.withAlpha(pAccent, 0x99)
        pillRimPaint.strokeWidth = 1.0f * d
        tmpArea.set(pasteRect); tmpArea.inset(0.5f * d, 0.5f * d)
        canvas.drawRoundRect(tmpArea, r, r, pillRimPaint)

        val img = quickPasteImage
        if (img != null) {
            val thumbH = pasteRect.height() - 10f * d
            val thumbW = thumbH * 1.15f
            val tx = pasteRect.left + 8f * d
            val ty = pasteRect.centerY() - thumbH / 2f
            rect.set(tx, ty, tx + thumbW, ty + thumbH)
            val bmp = quickPasteThumb
            if (bmp != null && !bmp.isRecycled) {
                thumbClipPath.reset()
                thumbClipPath.addRoundRect(rect, 7f * d, 7f * d, Path.Direction.CW)
                canvas.save()
                canvas.clipPath(thumbClipPath)
                // Center-crop source rect
                val bw = bmp.width; val bh = bmp.height
                val dstRatio = rect.width() / rect.height()
                val srcRatio = bw.toFloat() / bh.coerceAtLeast(1)
                if (srcRatio > dstRatio) {
                    val cropW = (bh * dstRatio).toInt()
                    val x0 = ((bw - cropW) / 2).coerceAtLeast(0)
                    srcRect.set(x0, 0, (x0 + cropW).coerceAtMost(bw), bh)
                } else {
                    val cropH = (bw / dstRatio).toInt()
                    val y0 = ((bh - cropH) / 2).coerceAtLeast(0)
                    srcRect.set(0, y0, bw, (y0 + cropH).coerceAtMost(bh))
                }
                canvas.drawBitmap(bmp, srcRect, rect, bitmapPaint)
                canvas.restore()
                pillRimPaint.color = ColorMath.withAlpha(pFg, 0x33)
                pillRimPaint.strokeWidth = 0.7f * d
                canvas.drawRoundRect(rect, 7f * d, 7f * d, pillRimPaint)
            } else {
                fillPaint.color = ColorMath.withAlpha(pAccent, 0x26)
                canvas.drawRoundRect(rect, 7f * d, 7f * d, fillPaint)
                clipboardIcon?.let {
                    val s = (14f * d).toInt()
                    val cx = rect.centerX().toInt(); val cy = rect.centerY().toInt()
                    it.setBounds(cx - s / 2, cy - s / 2, cx + s / 2, cy + s / 2)
                    it.setTint(pAccent)
                    it.draw(canvas)
                }
            }
            val label = if (img.text.startsWith("Screenshot", ignoreCase = true)) "Paste screenshot" else "Paste image"
            tmpArea.set(rect.right + 8f * d, pasteRect.top, pasteRect.right - 10f * d, pasteRect.bottom)
            drawText(canvas, label, tmpArea, pFg, 14f, bold = true)
            return
        }

        val qp = quickPaste ?: return
        val iconSz = (16f * d).toInt()
        val ix = (pasteRect.left + 12f * d).toInt()
        val iy = (pasteRect.centerY() - iconSz / 2f).toInt()
        clipboardIcon?.let {
            it.setBounds(ix, iy, ix + iconSz, iy + iconSz)
            it.setTint(pAccent)
            it.draw(canvas)
        }
        tmpArea.set(pasteRect.left + 32f * d, pasteRect.top, pasteRect.right - 10f * d, pasteRect.bottom)
        val preview = qp.replace('\n', ' ').replace(Regex("\\s+"), " ").trim().take(120)
        drawText(canvas, preview, tmpArea, pFg, 14.5f, bold = false)
    }

    /** Left edge and width of the accent bar's cells (shared by drawing and hit testing). */
    private fun accentCells(n: Int): Pair<Float, Float> {
        val panelW = width - 8f * d
        val cellW = minOf((panelW - 8f * d) / n, 52f * d)
        return (width / 2f - cellW * n / 2f) to cellW
    }

    /**
     * Index of the accent under [screenX] (the finger), or null when the bar isn't
     * showing. Past either end it clamps to the first / last letter.
     */
    fun accentIndexAtScreenX(screenX: Float): Int? {
        val items = accentItems ?: return null
        if (width == 0) return null
        getLocationOnScreen(screenLoc)
        val (left, cellW) = accentCells(items.size)
        return ((screenX - screenLoc[0] - left) / cellW).toInt().coerceIn(0, items.lastIndex)
    }

    private fun drawAccentBar(canvas: Canvas, items: List<String>) {
        val h = height.toFloat()
        tmpPanel.set(4f * d, 2f * d, width - 4f * d, h - 2f * d)
        fillPaint.color = theme.popupShadow
        rect.set(tmpPanel); rect.offset(0f, 1f * d)
        canvas.drawRoundRect(rect, 14f * d, 14f * d, fillPaint)
        fillPaint.color = theme.popupBackground
        canvas.drawRoundRect(tmpPanel, 14f * d, 14f * d, fillPaint)
        val popupBg = ColorMath.resolveSurface(theme.popupBackground, barSurface(), theme.isDark)
        val fg = ColorMath.adaptiveColor(popupBg, theme.textPrimary, minRatio = 3.5)
        val (left, cellW) = accentCells(items.size)
        var x = left
        for ((i, s) in items.withIndex()) {
            tmpCell.set(x, tmpPanel.top + 4f * d, x + cellW, tmpPanel.bottom - 4f * d)
            if (i == accentSelected) {
                fillPaint.color = theme.selectionFill
                rect.set(tmpCell); rect.inset(2f * d, 0f)
                canvas.drawRoundRect(rect, 10f * d, 10f * d, fillPaint)
            }
            drawText(canvas, s, tmpCell, fg, 21f, emoji = EmojiTextView.isEmoji(s))
            x += cellW
        }
    }

    private val caretPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val loupeGlass = GlassBubble(resources.displayMetrics.density)

    private fun drawLoupe(canvas: Canvas, before: String, after: String) {
        val h = height.toFloat()
        val w = minOf(width * 0.82f, 360f * d)
        tmpPanel.set((width - w) / 2f, 3f * d, (width + w) / 2f, h - 3f * d)
        val r = tmpPanel.height() / 2f
        loupeGlass.draw(canvas, tmpPanel, theme, floating = false)

        val loupeSurface = ColorMath.resolveSurface(theme.popupBackground, barSurface(), theme.isDark)
        textPaint.textSize = 21f * d
        textPaint.typeface = regular
        textPaint.color = ColorMath.adaptiveColor(loupeSurface, theme.textPrimary, minRatio = 3.5)
        val fm = textPaint.fontMetrics
        val baseline = tmpPanel.centerY() - (fm.ascent + fm.descent) / 2f
        val cx = tmpPanel.centerX()
        canvas.save()
        canvas.clipRect(tmpPanel.left + r * 0.6f, tmpPanel.top, tmpPanel.right - r * 0.6f, tmpPanel.bottom)
        val left = before.replace('\n', ' ')
        val right = after.replace('\n', ' ')
        textPaint.textAlign = Paint.Align.RIGHT
        canvas.drawText(left, cx - 2f * d, baseline, textPaint)
        textPaint.textAlign = Paint.Align.LEFT
        canvas.drawText(right, cx + 2f * d, baseline, textPaint)
        textPaint.textAlign = Paint.Align.CENTER
        canvas.restore()
        caretPaint.color = ColorMath.adaptiveAccent(loupeSurface, theme.accentBlue, minRatio = 2.6)
        tmpCaret.set(cx - 1.2f * d, tmpPanel.top + 8f * d, cx + 1.2f * d, tmpPanel.bottom - 8f * d)
        canvas.drawRoundRect(tmpCaret, 1.2f * d, 1.2f * d, caretPaint)
    }

    private fun drawText(
        canvas: Canvas, text: String, area: RectF, color: Int, sizeSp: Float,
        bold: Boolean = false, emoji: Boolean = false, ellipsizeStart: Boolean = false
    ) {
        textPaint.color = color
        textPaint.textSize = sizeSp * d
        textPaint.typeface = when {
            emoji -> emojiTypeface ?: Typeface.DEFAULT
            bold -> medium
            else -> regular
        }
        val avail = area.width() - 10f * d
        val full = textPaint.textSize
        val src = if (text.length > 160) (if (ellipsizeStart) text.takeLast(160) else text.take(160)) else text
        while (textPaint.measureText(src) > avail && textPaint.textSize > full * 0.8f) textPaint.textSize -= 0.5f * d
        val fitted = if (src.length == text.length && textPaint.measureText(text) <= avail) text else {
            var lo = 0; var hi = src.length
            while (lo < hi) {
                val mid = (lo + hi + 1) / 2
                val cand = if (ellipsizeStart) "…" + src.takeLast(mid) else src.take(mid) + "…"
                if (textPaint.measureText(cand) <= avail) lo = mid else hi = mid - 1
            }
            if (ellipsizeStart) "…" + src.takeLast(lo) else src.take(lo) + "…"
        }
        val fm = textPaint.fontMetrics
        canvas.drawText(fitted, area.centerX(), area.centerY() - (fm.ascent + fm.descent) / 2f, textPaint)
    }

    // ---------------------------------------------------------------- touch

    private fun hit(x: Float, y: Float): Int {
        if (accentItems != null) return NONE
        if (status != null) return STATUS
        if (!settingsRect.isEmpty && settingsRect.contains(x, y)) return SETTINGS
        if (!orbRect.isEmpty && orbRect.contains(x, y)) return ORB
        if (!clipRect.isEmpty && clipRect.contains(x, y)) return CLIP
        if (!toolsRect.isEmpty && toolsRect.contains(x, y)) return TOOLS
        if (!workflowRect.isEmpty && workflowRect.contains(x, y)) return WORKFLOW
        if (!pasteRect.isEmpty && pasteRect.contains(x, y)) return PASTE
        for (i in 0..2) if (slotRects[i].contains(x, y) && slots[i].isNotBlank()) return i
        return NONE
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                computeRects()
                pressed = hit(e.x, e.y)
                swipeDownX = e.x; swipeDownY = e.y; swiped = false
                invalidate()
                return pressed != NONE || (onSwipe != null && accentItems == null)
            }
            MotionEvent.ACTION_MOVE -> {
                val dx = e.x - swipeDownX
                if (onSwipe != null && !swiped && kotlin.math.abs(dx) > 56 * resources.displayMetrics.density &&
                    kotlin.math.abs(dx) > 2 * kotlin.math.abs(e.y - swipeDownY)
                ) {
                    swiped = true
                    pressed = NONE
                    invalidate()
                }
                return true
            }
            MotionEvent.ACTION_UP -> {
                if (swiped) {
                    swiped = false
                    performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP)
                    onSwipe?.invoke(if (e.x < swipeDownX) -1 else 1)
                    return true
                }
                val p = pressed
                pressed = NONE
                invalidate()
                if (p != NONE && hit(e.x, e.y) == p) {
                    performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP)
                    when (p) {
                        SETTINGS -> onSettingsRequested?.invoke()
                        ORB -> onWritingToolsRequested?.invoke()
                        CLIP -> onClipboardRequested?.invoke()
                        TOOLS -> onToolsRequested?.invoke()
                        WORKFLOW -> (onWorkflowRequested ?: onWritingToolsRequested)?.invoke()
                        PASTE -> {
                            val img = quickPasteImage
                            if (img != null) onQuickPasteImageSelected?.invoke(img)
                            else quickPaste?.let { onQuickPasteSelected?.invoke(it) }
                        }
                        STATUS -> onStatusTapped?.invoke()
                        else -> slots[p].takeIf { it.isNotBlank() }?.let { onCandidateSelected?.invoke(it) }
                    }
                }
                return true
            }
            MotionEvent.ACTION_CANCEL -> { pressed = NONE; invalidate(); return true }
        }
        return true
    }

    companion object {
        private const val NONE = -1
        private const val ORB = 10
        private const val CLIP = 11
        private const val PASTE = 12
        private const val STATUS = 13
        private const val TOOLS = 14
        private const val WORKFLOW = 15
        private const val SETTINGS = 16
    }
}
