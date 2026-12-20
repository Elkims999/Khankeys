package org.iosclone.keyboard.view

import org.iosclone.keyboard.i18n.tr

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.os.Handler
import android.os.Looper
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import androidx.core.content.ContextCompat
import org.iosclone.keyboard.audio.AudioHapticFeedback
import org.iosclone.keyboard.audio.SoundType
import org.iosclone.keyboard.gesture.GesturePathMatcher
import org.iosclone.keyboard.gesture.GestureTrailRenderer
import org.iosclone.keyboard.layout.KeyDefinition
import org.iosclone.keyboard.layout.KeyType
import org.iosclone.keyboard.layout.KeyboardLayout
import org.iosclone.keyboard.layout.KeyboardMode
import org.iosclone.keyboard.layout.OneHandedMode
import org.iosclone.keyboard.service.KeyboardActionListener
import org.iosclone.keyboard.settings.KeyboardPreferences
import org.iosclone.keyboard.theme.AppearanceConfig
import org.iosclone.keyboard.theme.ColorMath
import org.iosclone.keyboard.theme.KeyIds
import org.iosclone.keyboard.theme.KeyImageCache
import org.iosclone.keyboard.theme.KeyStyle
import org.iosclone.keyboard.theme.KeyboardTheme
import org.iosclone.keyboard.theme.ThemeColors
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * The key area of the keyboard: draws the iOS 26/27 key pebbles straight onto the
 * canvas (no child views) and handles all touch input — taps, key repeat, the
 * space-bar trackpad, accent selection, glide typing and the globe/mic bar.
 *
 * Battery: nothing animates while idle. Drawing only happens on touch or state
 * changes, shaders and key images are cached, and no allocation happens per frame
 * except for the first draw after a layout or theme change.
 */
class IOSKeyboardView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    var actionListener: KeyboardActionListener? = null
    var audioHapticFeedback: AudioHapticFeedback? = null
    var preferences: KeyboardPreferences = KeyboardPreferences(context)

    private val themeResolver = KeyboardTheme(context)
    var currentTheme: ThemeColors = themeResolver.resolveTheme(preferences.themeMode)
        private set

    /** Per-key overrides (tint / image / glass) — ignored in stock mode. */
    var appearance: AppearanceConfig = AppearanceConfig()
        set(value) {
            field = value
            imageShaders.clear()
            invalidate()
        }

    /** Settings preview: taps pick a key instead of typing. */
    var previewMode: Boolean = false
    var onKeyPicked: ((KeyDefinition) -> Unit)? = null
    var highlightedKeyId: String? = null
        set(value) { field = value; invalidate() }

    /**
     * Layout Editor (preview only): hold a letter and drag it onto another; on release the
     * two are swapped by this callback. The dragged letter floats under the finger in a
     * glass bubble and the key it would land on is outlined.
     */
    var onKeySwap: ((KeyDefinition, KeyDefinition) -> Unit)? = null
    private var dragKey: KeyDefinition? = null
    private var dragTarget: KeyDefinition? = null
    private var dragX = 0f
    private var dragY = 0f
    private val dragGlass = GlassBubble(resources.displayMetrics.density)
    private val dragText = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER }
    private val dragRing = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val dragDim = Paint(Paint.ANTI_ALIAS_FLAG)
    private val dragRect = RectF()

    /** Tests: the letter being dragged and where it would land. */
    val dragForTest: Pair<String?, String?> get() = dragKey?.label to dragTarget?.label

    private fun dragEdit(event: MotionEvent): Boolean {
        val l = layout ?: return false
        fun letterAt(x: Float, y: Float) = l.findKeyAt(x, y)?.takeIf { it.keyType == KeyType.CHARACTER && it.label.isNotBlank() }
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                dragKey = letterAt(event.x, event.y) ?: return false
                dragTarget = null; dragX = event.x; dragY = event.y
                parent?.requestDisallowInterceptTouchEvent(true)
                performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS)
                invalidate()
            }
            MotionEvent.ACTION_MOVE -> {
                if (dragKey == null) return false
                dragX = event.x; dragY = event.y
                val t = letterAt(event.x, event.y)?.takeIf { it !== dragKey }
                if (t !== dragTarget) { dragTarget = t; if (t != null) performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK) }
                invalidate()
            }
            MotionEvent.ACTION_UP -> {
                val a = dragKey; val b = dragTarget
                dragKey = null; dragTarget = null
                parent?.requestDisallowInterceptTouchEvent(false)
                if (a != null && b != null) onKeySwap?.invoke(a, b)
                invalidate()
            }
            MotionEvent.ACTION_CANCEL -> { dragKey = null; dragTarget = null; invalidate() }
        }
        return true
    }

    override fun onDrawForeground(canvas: Canvas) {
        super.onDrawForeground(canvas)
        val k = dragKey ?: return
        val l = layout ?: return
        val d = density
        val t = currentTheme
        val radius = (l.rowHeight * 0.205f).coerceIn(6f * d, 11f * d)
        // The key it came from turns into an empty slot.
        dragDim.color = org.iosclone.keyboard.theme.ColorMath.withAlpha(t.keyboardBackground or 0xFF000000.toInt(), 0xD9)
        canvas.drawRoundRect(k.bounds, radius, radius, dragDim)
        dragTarget?.let { tk ->
            dragRing.color = t.accentBlue; dragRing.strokeWidth = 2.5f * d
            dragRect.set(tk.bounds); dragRect.inset(-1.5f * d, -1.5f * d)
            canvas.drawRoundRect(dragRect, radius + 1.5f * d, radius + 1.5f * d, dragRing)
        }
        // The letter, lifted into a glass bubble above the finger.
        val size = k.bounds.height() * 1.25f
        val cx = dragX.coerceIn(size / 2f, width - size / 2f)
        val cy = (dragY - k.bounds.height() * 0.95f).coerceAtLeast(size / 2f)
        dragRect.set(cx - size / 2f, cy - size / 2f, cx + size / 2f, cy + size / 2f)
        dragGlass.draw(canvas, dragRect, t)
        dragText.color = t.textPrimary
        dragText.textSize = size * 0.5f
        dragText.typeface = Motion.keyTypeface
        val fm = dragText.fontMetrics
        canvas.drawText(k.label, cx, cy - (fm.ascent + fm.descent) / 2f, dragText)
    }

    /** Mic in the bar is drawn on a dark disc while dictation runs (iOS). */
    var dictationActive: Boolean = false
        set(value) { if (field != value) { field = value; invalidate() } }

    var bottomInset: Float = 0f

    fun setBottomInset(insetPx: Int) {
        val newInset = insetPx.toFloat()
        if (bottomInset != newInset) {
            bottomInset = newInset
            requestLayout()
            invalidate()
        }
    }

    var layout: KeyboardLayout? = null
        set(value) {
            field = value
            value?.rowGapDp = rowGapDp()
            if (width > 0 && height > 0) value?.measure(width.toFloat(), height.toFloat(), density, effectiveBottomInset())
            // Re-measure whenever anything that decides the keyboard's height changed
            // (rows, bar, Keyboard Height, Bottom Offset, screen size) — not only rows.
            if (sizeKey() != measuredSizeKey) requestLayout()
            invalidate()
        }

    /** Inputs of the last onMeasure; a different value means the height must change. */
    private var measuredSizeKey: String? = null

    private fun sizeKey(): String {
        val c = resources.configuration
        return "${layout?.rows?.size}|${layout?.barHeightDp}|${layout?.keysBottomPaddingDp}|${heightFactor()}|${preferences.originalKeySize}|" +
            "${preferences.bottomSpacingDp}|$bottomInset|${c.screenWidthDp}x${c.screenHeightDp}|${c.orientation}"
    }

    /** Call after size settings change so the next frame uses them. */
    fun refreshSize() {
        if (sizeKey() != measuredSizeKey) requestLayout()
        layout?.let { if (width > 0 && height > 0) it.measure(width.toFloat(), height.toFloat(), density, effectiveBottomInset()) }
        invalidate()
    }

    private val density get() = resources.displayMetrics.density

    // Paints
    private val keyBgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val keyShadowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val glassPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val imagePaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val highlightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val discPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER }
    private val tagPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.RIGHT }

    private val shadowRect = RectF()
    private val tmpRect = RectF()
    private val tagTypeface = Typeface.create("sans-serif-condensed", Typeface.NORMAL)
    private val typewriterTypeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
    private val specialPath = android.graphics.Path()
    private val waveRightPath = android.graphics.Path()
    private val keyClipPath = android.graphics.Path()
    private val bevelPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val accentBadgePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val cornerMarkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.LEFT }
    private val spaceTextPaint = android.text.TextPaint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER }
    private val customRenderers = CustomKeyRenderers()
    private val pillowShaders = HashMap<Long, Pair<Shader, Shader>>()
    private val waveShaders = HashMap<Long, Pair<Shader, Shader>>()
    private val typewriterRect = RectF()
    private var lastWaveHeight = -1f
    private var lastWaveTop = -1f
    private var lastWaveWidth = -1f
    private var cachedSpaceLabel: String? = null
    private var cachedSpaceWidth: Float = -1f
    private var cachedSpaceShown: String = ""
    private var releasedPruneTick = 0

    // Caches
    private val iconCache = HashMap<String, Drawable>()
    private val iconTints = HashMap<String, Int>()
    private val glassShaders = HashMap<Long, Pair<Shader, Shader>>()
    private val imageShaders = HashMap<String, Pair<String, BitmapShader>>()

    // Popups (magnifier is drawn by the overlay above the prediction bar)
    var popupOverlay: KeyPopupOverlayView? = null
    private val magnifierPopup = KeyMagnifierPopup()

    // Glide typing
    private val gestureTrailRenderer = GestureTrailRenderer()
    private val gestureMatcher = GesturePathMatcher()
    private val gestureStrokePoints = mutableListOf<org.iosclone.keyboard.gesture.GesturePoint>()

    // Touch state
    private var pressedKey: KeyDefinition? = null
    /** Key the finger first landed on, and when (quick taps type this one). */
    private var downKey: KeyDefinition? = null
    private var downAt = 0L
    private var lastDrawnPressed: KeyDefinition? = null
    /** Keys still springing back / fading after release (fast typing has several). */
    private val released = java.util.IdentityHashMap<KeyDefinition, Long>()

    /** The iOS letter preview; Bounce, Glow and Classic Android replace it (it would cover the key). */
    private fun letterPreviewOn() = preferences.keyPopupsEnabled && (previewMode || preferences.keyPressAnimation == "ios")

    companion object {
        /** How far a key dips with the Bounce animation (subtle: 7%). */
        const val BOUNCE_DOWN = 0.93f
    }
    private val glowPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
    private val glowRect = RectF()

    /** Tests: the scale a key is drawn at right now (Bounce animation). */
    fun keyScaleForTest(key: KeyDefinition): Float {
        if (preferences.keyPressAnimation != "bounce") return 1f
        if (key === pressedKey) return BOUNCE_DOWN
        val since = Motion.progressMs(android.os.SystemClock.uptimeMillis() - (released[key] ?: return 1f))
        return if (since < 320) (1f - (1f - BOUNCE_DOWN) * kotlin.math.exp(-16f * since / 1000f) * kotlin.math.cos(26f * since / 1000f)) else 1f
    }
    private var isGliding = false
    private var downX = 0f
    private var downY = 0f

    // Key repeat
    private var backspaceRepeatCount = 0
    private val backspaceRepeatRunnable = object : Runnable {
        override fun run() {
            if (pressedKey?.keyType == KeyType.DELETE) {
                backspaceRepeatCount++
                actionListener?.onDelete()
                playFeedback(SoundType.DELETE)
                mainHandler.postDelayed(this, if (backspaceRepeatCount > 15) 35L else 70L)
            }
        }
    }

    /** Words selected by dragging left from ⌫ (-1 = not swiping). */
    private var deleteSwipeWords = -1

    // Space-bar trackpad
    var isTrackpadMode = false
        private set
    /** Trackpad with a second finger resting on the keys: the moving finger selects. */
    var isTrackpadSelecting = false
        private set
    private var trackpadLastX = 0f
    private var trackpadLastY = 0f
    private var trackpadDx = 0f
    private var trackpadDy = 0f

    // Accent bar (long-press)
    private var accentItems: List<String>? = null
    private var accentBaseIndex = 0
    private var accentSelected = 0
    private var accentStartX = 0f

    private val mainHandler = Handler(Looper.getMainLooper())
    private val longPressRunnable = Runnable { onLongPress() }

    init {
        isFocusable = true
        isHapticFeedbackEnabled = true
        setBackgroundColor(Color.TRANSPARENT)
        for (name in listOf(
            "ic_shift", "ic_shift_filled", "ic_shift_caps", "ic_backspace", "ic_globe", "ic_dictation", "ic_translate", "ic_more_vert",
            "ic_emoji", "ic_return", "ic_chevron_right", "ic_more"
        )) {
            val id = context.resources.getIdentifier(name, "drawable", context.packageName)
            if (id != 0) ContextCompat.getDrawable(context, id)?.mutate()?.let { iconCache[name] = it }
        }
    }

    /** Drops pending long-press / key-repeat callbacks (called when the keyboard hides). */
    fun cancelPendingTouchWork() {
        mainHandler.removeCallbacksAndMessages(null)
        endAccentBar()
        if (isTrackpadMode) { isTrackpadMode = false; actionListener?.onTrackpadStateChanged(false) }
        pressedKey = null
        isGliding = false
        popupOverlay?.hideMagnifier()
        invalidate()
    }

    override fun onDetachedFromWindow() {
        mainHandler.removeCallbacksAndMessages(null)
        super.onDetachedFromWindow()
    }

    fun applyTheme(theme: ThemeColors) {
        currentTheme = theme
        iconTints.clear()
        glassShaders.clear()
        pillowShaders.clear()
        waveShaders.clear()
        customRenderers.clearCaches()
        cachedSpaceWidth = -1f
        invalidate()
    }

    // ---------------------------------------------------------------- measuring

    private fun isWide() = resources.configuration.smallestScreenWidthDp >= 600
    private fun isShortLandscape() =
        resources.configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE &&
            resources.configuration.screenHeightDp < 500

    /** Gap between rows: shrinks with Keyboard Height so a lower keyboard keeps its keys tall. */
    private fun rowGapDp(): Float = when {
        isShortLandscape() -> 7f
        isWide() -> 9f
        else -> if (preferences.originalKeySize) 11f else 10f
    } * heightFactor().coerceIn(0.55f, 1f)

    /** Keyboard Height, or Landscape Height when the phone is sideways and one is set. */
    private fun heightFactor(): Float {
        val land = resources.configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
        val l = preferences.landscapeHeightFactor
        return if (land && l > 0f) l else preferences.keyboardHeightFactor
    }

    /** iOS key height for this device class, in dp. */
    private fun targetRowHeightDp(): Float {
        val hDp = resources.configuration.screenHeightDp
        return when {
            isShortLandscape() -> 34f
            isWide() -> if (resources.configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE) 50f else 54f
            hDp > 850 -> if (preferences.originalKeySize) 46f else 44f
            hDp > 740 -> if (preferences.originalKeySize) 44f else 43f
            else -> 41f
        }
    }

    private fun effectiveBottomInset(): Float = bottomInset + preferences.bottomSpacingDp * density

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        val l = layout
        val rows = l?.rows?.size ?: (if (preferences.showNumberRow) 5 else 4)
        val rowH = targetRowHeightDp() * density
        val gap = rowGapDp() * density
        val keysHeight = rows * rowH + (rows - 1) * gap + 8f * density + (l?.keysBottomPaddingDp ?: 6f) * density
        val bar = (l?.barHeightDp ?: 46f) * density
        val h = keysHeight * heightFactor() + bar + effectiveBottomInset()
        setMeasuredDimension(width, h.roundToInt())
        measuredSizeKey = sizeKey()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        glassShaders.clear()
        pillowShaders.clear()
        waveShaders.clear()
        customRenderers.clearCaches()
        imageShaders.clear()
        cachedSpaceWidth = -1f
        layout?.let {
            it.rowGapDp = rowGapDp()
            it.measure(w.toFloat(), h.toFloat(), density, effectiveBottomInset())
        }
    }

    // ---------------------------------------------------------------- drawing

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val l = layout ?: return
        val d = density
        val radius = customRenderers.cornerRadius(currentTheme.customStyle, l.rowHeight, d) ?: when (currentTheme.customStyle) {
            "pillow_3d" -> (l.rowHeight * 0.29f).coerceIn(11f * d, 16f * d)
            "typewriter" -> (4f * d)
            "split_wave" -> (l.rowHeight * 0.23f).coerceIn(8f * d, 12f * d)
            else -> (l.rowHeight * 0.205f).coerceIn(6f * d, 11f * d)
        }
        if (currentTheme.customStyle == "split_wave") {
            val contentParent = parent as? android.view.View
            val rootParent = contentParent?.parent as? android.view.View
            val topOffset = if (previewMode) 0f else (contentParent?.top ?: 0).toFloat()
            val totalH = if (previewMode) height.toFloat() else (rootParent?.height?.takeIf { it > 0 } ?: height).toFloat()
            val totalW = width.toFloat()
            if (totalW != lastWaveWidth || totalH != lastWaveHeight || topOffset != lastWaveTop) {
                lastWaveWidth = totalW
                lastWaveHeight = totalH
                lastWaveTop = topOffset
                org.iosclone.keyboard.service.LiquidGlassPanelDrawable.buildSplitWaveRightPath(
                    waveRightPath, 0f, -topOffset, totalW, totalH
                )
            }
        }

        // Key Press Animation (Settings): Bounce dips the key and springs it back,
        // Glow lights it up and fades out. iOS (default) draws nothing extra.
        val anim = if (previewMode) "ios" else preferences.keyPressAnimation
        val now = android.os.SystemClock.uptimeMillis()
        val cur = if (isTrackpadMode || isGliding) null else pressedKey
        lastDrawnPressed?.let { if (it !== cur) released[it] = now }
        lastDrawnPressed = cur
        if (released.isNotEmpty() && (++releasedPruneTick and 7) == 0) {
            released.entries.removeIf { now - it.value > 400 }
        }
        var animating = false
        for (row in l.rows) for (key in row) {
            val pressed = key === pressedKey && !isTrackpadMode
            // iOS: the letter preview does the work. Classic Android: just the key's own
            // press highlight, no preview bubble and no movement.
            if (anim == "ios" || anim == "classic" || key.keyType == KeyType.SPACE && isTrackpadMode) {
                drawKey(canvas, l, key, pressed, radius, d); continue
            }
            val sinceRelease = released[key]?.let { Motion.progressMs(now - it) } ?: Long.MAX_VALUE
            val b = key.bounds
            if (anim == "glow") {
                val a = when { key === cur -> 1f; sinceRelease < 260 -> 1f - sinceRelease / 260f; else -> 0f }
                if (a > 0f) {
                    if (key !== cur) animating = true
                    glowPaint.color = currentTheme.gestureTrailColor
                    glowPaint.alpha = (55 * a).toInt()
                    val g = 3.5f * d * a
                    glowRect.set(b.left - g, b.top - g, b.right + g, b.bottom + g)
                    canvas.drawRoundRect(glowRect, radius + g, radius + g, glowPaint)
                }
                drawKey(canvas, l, key, pressed, radius, d)
            } else {
                val scale = when {
                    key === cur -> BOUNCE_DOWN
                    sinceRelease < 320 -> {
                        animating = true
                        val t = sinceRelease / 1000f
                        (1f - (1f - BOUNCE_DOWN) * kotlin.math.exp(-16f * t) * kotlin.math.cos(26f * t))
                    }
                    else -> 1f
                }
                if (scale != 1f) {
                    canvas.save(); canvas.scale(scale, scale, b.centerX(), b.centerY())
                    drawKey(canvas, l, key, pressed, radius, d)
                    canvas.restore()
                } else drawKey(canvas, l, key, pressed, radius, d)
            }
        }
        if (animating) postInvalidateOnAnimation()

        drawBar(canvas, l, d)

        if (l.oneHandedMode != OneHandedMode.NORMAL && !l.oneHandedSideButtonBounds.isEmpty) {
            val b = l.oneHandedSideButtonBounds
            canvas.save()
            if (l.oneHandedMode == OneHandedMode.RIGHT_DOCKED) canvas.rotate(180f, b.centerX(), b.centerY())
            drawIcon(canvas, "ic_chevron_right", b.centerX(), b.centerY(), 24f * d, currentTheme.textSecondary)
            canvas.restore()
        }

        if (isGliding && preferences.gestureTypingEnabled) {
            if (preferences.showGlideTrail) gestureTrailRenderer.draw(canvas, currentTheme.gestureTrailColor, 8f * d)
        }

        // Without an overlay (settings preview) the magnifier is drawn here.
        if (popupOverlay == null && !previewMode) {
            val p = pressedKey
            if (p != null && letterPreviewOn() && !isGliding && !isTrackpadMode && accentItems == null) {
                magnifierPopup.draw(canvas, p, currentTheme, d, width.toFloat())
                if (magnifierPopup.isAnimating()) postInvalidateOnAnimation()
            }
        }
    }

    private fun styleFor(key: KeyDefinition): KeyStyle? =
        if (appearance.isStock) null else appearance.perKey[KeyIds.idFor(key)]

    private fun drawKey(canvas: Canvas, l: KeyboardLayout, key: KeyDefinition, pressed: Boolean, radius: Float, d: Float) {
        val b = key.bounds
        if (b.isEmpty) return
        val t = currentTheme
        val retLabel = l.returnKeyLabel.lowercase()
        val blueReturn = key.keyType == KeyType.RETURN && (retLabel == "search" || retLabel == "go" || retLabel == "send" || retLabel == "insert")
        val style = styleFor(key)

        if (isTrackpadMode) {
            keyBgPaint.color = t.trackpadKey
            canvas.drawRoundRect(b, radius, radius, keyBgPaint)
            return
        }

        val special = t.customStyle
        val isCustomSurface = customRenderers.handles(special) || special == "pillow_3d" || special == "typewriter"
        val customKeyAlpha = if (isCustomSurface && !blueReturn) ColorMath.alpha(t.keyBackground) else 255
        val savedLayer = if (customKeyAlpha < 248) {
            canvas.saveLayerAlpha(b.left - 4f * d, b.top - 4f * d, b.right + 4f * d, b.bottom + 6f * d, customKeyAlpha)
            true
        } else false
        when {
            customRenderers.handles(special) -> customRenderers.drawKey(
                canvas, special, key, b, radius, d, pressed, width.toFloat(), height.toFloat()
            )
            special == "pillow_3d" -> drawPillow3dKey(canvas, b, radius, d, pressed, blueReturn)
            special == "typewriter" -> drawTypewriterKey(canvas, b, radius, d, pressed, key)
            special == "split_wave" -> drawSplitWaveKey(canvas, b, radius, d, pressed, key, blueReturn)
            else -> {
                // Soft contact shadow under the pebble
                keyShadowPaint.color = t.keyShadow
                shadowRect.set(b.left, b.top + 1f * d, b.right, b.bottom + 1f * d)
                canvas.drawRoundRect(shadowRect, radius, radius, keyShadowPaint)

                var surface = when {
                    blueReturn -> t.returnKeyBlue
                    pressed -> if (key.isModifier()) t.modifierKeyBackgroundPressed else t.keyBackgroundPressed
                    key.isModifier() -> t.modifierKeyBackground
                    else -> t.keyBackground
                }
                if (style?.tint != null && !blueReturn) {
                    val a = ColorMath.alpha(surface).coerceAtMost(if (style.glass) 0xE0 else 0xFF)
                    surface = ColorMath.withAlpha(ColorMath.mix(surface, style.tint, style.tintStrength + if (pressed) 0.15f else 0f), a)
                }
                keyBgPaint.color = surface
                canvas.drawRoundRect(b, radius, radius, keyBgPaint)

                // User image, clipped to the pebble
                style?.imagePath?.let { path -> imageShaderFor(key, path)?.let { shader ->
                    imagePaint.shader = shader
                    imagePaint.alpha = if (pressed) 170 else 255
                    canvas.drawRoundRect(b, radius, radius, imagePaint)
                } }

                // Liquid Glass sheen + crisp specular rim on keys (matching dark glass theme)
                val glass = !blueReturn && ((t.glassKeys && t.liquidIntensity > 0.04f) || (style != null && style.glass && (style.tint != null || style.imagePath != null)))
                if (glass) drawGlass(canvas, b, radius, d)
            }
        }
        if (savedLayer) canvas.restore()
        if (isCustomSurface && !blueReturn && t.glassKeys && t.liquidIntensity > 0.04f) {
            drawGlass(canvas, b, radius, d)
        }

        if (previewMode && highlightedKeyId != null && highlightedKeyId == KeyIds.idFor(key)) {
            highlightPaint.color = t.accentBlue
            highlightPaint.strokeWidth = 2.5f * d
            tmpRect.set(b); tmpRect.inset(-1.5f * d, -1.5f * d)
            canvas.drawRoundRect(tmpRect, radius + 1.5f * d, radius + 1.5f * d, highlightPaint)
        }

        if (style?.hideLabel == true) return
        val effectiveSurface = when {
            blueReturn -> t.returnKeyBlue
            pressed -> if (key.isModifier()) t.modifierKeyBackgroundPressed else t.keyBackgroundPressed
            key.isModifier() -> t.modifierKeyBackground
            else -> t.keyBackground
        }
        val fg = style?.textColor ?: when {
            customRenderers.handles(special) -> customRenderers.foregroundColor(special, key, width.toFloat(), height.toFloat())
            blueReturn -> t.returnKeyText
            special == "split_wave" && isKeyOnDarkWave(b) -> 0xFFFFFFFF.toInt()
            special == "split_wave" -> 0xFF1C1C1E.toInt()
            style?.tint != null -> ColorMath.contrastText(ColorMath.withAlpha(effectiveSurface, 0xFF))
            else -> t.textPrimary
        }
        val iconSize = (l.rowHeight * 0.5f).coerceIn(18f * d, 26f * d)
        val labelTopShift = if (special == "typewriter") 2.2f * d else 0f
        if (special == "split_wave") {
            drawSplitWaveKeyContent(canvas, l, key, b, iconSize, fg, radius, d)
            return
        }
        when (key.keyType) {
            KeyType.SHIFT -> {
                val icon = when (l.mode) {
                    KeyboardMode.CAPS_LOCK -> "ic_shift_caps"
                    KeyboardMode.UPPERCASE -> "ic_shift_filled"
                    else -> "ic_shift"
                }
                drawIcon(canvas, icon, b.centerX(), b.centerY() - labelTopShift, iconSize, fg)
            }
            KeyType.DELETE -> drawIcon(canvas, "ic_backspace", b.centerX(), b.centerY() - labelTopShift, iconSize, fg)
            KeyType.GLOBE -> drawIcon(canvas, "ic_globe", b.centerX(), b.centerY() - labelTopShift, iconSize, fg)
            KeyType.EMOJI -> drawIcon(canvas, "ic_emoji", b.centerX(), b.centerY() - labelTopShift, iconSize * 1.02f, fg)
            KeyType.DICTATION -> drawIcon(canvas, if (l.micIsTools) "ic_more_vert" else if (l.micIsTranslate) "ic_translate" else "ic_dictation", b.centerX(), b.centerY() - labelTopShift, iconSize, fg)
            KeyType.RETURN -> {
                if (retLabel == "return" || l.returnKeyLabel == "↵" || special == "typewriter") {
                    drawIcon(canvas, "ic_return", b.centerX(), b.centerY() - labelTopShift, iconSize, fg)
                } else {
                    drawLabel(canvas, tr(l.returnKeyLabel), b, fg, (l.rowHeight * 0.37f).coerceAtMost(17f * d), labelTopShift)
                }
            }
            KeyType.SPACE -> {
                val spaceTxt = l.spaceText?.takeIf { it.isNotBlank() } ?: if (special == "pillow_3d") "English (US)" else if (special == "typewriter") "English" else null
                spaceTxt?.takeIf { key === l.rows.last().firstOrNull { k -> k.keyType == KeyType.SPACE } }?.let { txt ->
                    val size = (l.rowHeight * 0.34f).coerceAtMost(15f * d)
                    val spaceAlphaColor = if (special == "pillow_3d" || special == "typewriter" || customRenderers.handles(special)) fg
                        else (fg and 0x00FFFFFF) or ((android.graphics.Color.alpha(fg) * 0.7f).toInt() shl 24)
                    spaceTextPaint.color = spaceAlphaColor
                    spaceTextPaint.textSize = size
                    spaceTextPaint.typeface = if (special == "typewriter" || special == "rainy_day") typewriterTypeface else Motion.keyTypeface
                    val availW = b.width() - 16f * d
                    if (cachedSpaceLabel != txt || cachedSpaceWidth != availW) {
                        cachedSpaceLabel = txt
                        cachedSpaceWidth = availW
                        cachedSpaceShown = android.text.TextUtils.ellipsize(txt, spaceTextPaint, availW, android.text.TextUtils.TruncateAt.END).toString()
                    }
                    val fm = spaceTextPaint.fontMetrics
                    canvas.drawText(cachedSpaceShown, b.centerX(), b.centerY() - (fm.ascent + fm.descent) / 2f - labelTopShift, spaceTextPaint)
                }
                val tag = l.spaceTag
                if (!tag.isNullOrEmpty() && key === l.rows.last().firstOrNull { it.keyType == KeyType.SPACE }) {
                    tagPaint.color = customRenderers.secondaryColor(special, key, width.toFloat(), height.toFloat()) ?: t.textSecondary
                    tagPaint.textSize = 9.5f * d
                    tagPaint.typeface = tagTypeface
                    canvas.drawText(tag, b.right - 8f * d, b.bottom - 6f * d, tagPaint)
                }
            }
            KeyType.SWITCH_NUMERIC, KeyType.SWITCH_ALPHA, KeyType.SWITCH_SYMBOL ->
                drawLabel(canvas, key.label, b, fg, (l.rowHeight * 0.39f).coerceAtMost(18f * d), labelTopShift)
            else -> {
                val size = if (key.label.length > 1) l.rowHeight * 0.4f else (l.rowHeight * 0.54f).coerceAtMost(25f * d)
                // Lowercase letters sit a touch high on iOS (optical centring on x-height).
                val lift = (if (key.label.length == 1 && key.label[0].isLowerCase()) 1.2f * d else 0f) + labelTopShift
                drawLabel(canvas, key.label, b, fg, size, lift)
                // Long-press number hint (Settings › Long-Press for Numbers).
                key.secondaryLabel?.let { hint ->
                    tagPaint.color = customRenderers.secondaryColor(special, key, width.toFloat(), height.toFloat()) ?: t.textSecondary
                    tagPaint.textSize = 10f * d
                    tagPaint.typeface = tagTypeface
                    tagPaint.textAlign = Paint.Align.RIGHT
                    canvas.drawText(hint, b.right - 4f * d, b.top + 12f * d, tagPaint)
                }
            }
        }
    }

    /** Exact Image 1 renderer: puffy floating 3D white ceramic pillow keys. */
    private fun drawPillow3dKey(canvas: Canvas, b: RectF, radius: Float, d: Float, pressed: Boolean, blueReturn: Boolean) {
        // Multi-layer soft floating ambient shadow
        keyShadowPaint.color = if (pressed) 0x18000000 else 0x1E000000
        shadowRect.set(b.left + 0.5f * d, b.top + (if (pressed) 1.5f else 3.5f) * d, b.right - 0.5f * d, b.bottom + (if (pressed) 2.2f else 5.0f) * d)
        canvas.drawRoundRect(shadowRect, radius, radius, keyShadowPaint)

        keyShadowPaint.color = if (pressed) 0x16000000 else 0x1C000000
        shadowRect.set(b.left, b.top + 1.5f * d, b.right, b.bottom + (if (pressed) 1.6f else 2.6f) * d)
        canvas.drawRoundRect(shadowRect, radius, radius, keyShadowPaint)

        val key = (b.top.toBits().toLong() shl 32) or ((b.bottom.toBits().toLong() and 0x7fffffffL) xor (if (pressed) 1L else 0L) xor (if (blueReturn) 2L else 0L))
        val (bodyShader, rimShader) = pillowShaders.getOrPut(key) {
            val bodyColors = when {
                blueReturn -> intArrayOf(0xFF429CFF.toInt(), 0xFF1877F2.toInt(), 0xFF0E5EC4.toInt())
                pressed -> intArrayOf(0xFFE7E9EE.toInt(), 0xFFECEDF2.toInt(), 0xFFD9DCE4.toInt())
                else -> intArrayOf(0xFFFFFFFF.toInt(), 0xFFF9FAFC.toInt(), 0xFFE3E6EC.toInt())
            }
            val rimColors = intArrayOf(0xFFFFFFFF.toInt(), 0x88FFFFFF.toInt(), 0x22000000)
            Pair(
                LinearGradient(0f, b.top, 0f, b.bottom, bodyColors, floatArrayOf(0f, 0.58f, 1f), Shader.TileMode.CLAMP),
                LinearGradient(0f, b.top, 0f, b.bottom, rimColors, floatArrayOf(0f, 0.65f, 1f), Shader.TileMode.CLAMP)
            )
        }
        glassPaint.shader = bodyShader
        canvas.drawRoundRect(b, radius, radius, glassPaint)

        // Subtle inner pillow face dome
        if (!blueReturn) {
            tmpRect.set(b); tmpRect.inset(1.4f * d, 1.2f * d)
            rimPaint.shader = rimShader
            rimPaint.strokeWidth = 1.4f * d
            canvas.drawRoundRect(tmpRect, (radius - 1f * d).coerceAtLeast(2f * d), (radius - 1f * d).coerceAtLeast(2f * d), rimPaint)
        }
        // Crisp outer hairline edge
        rimPaint.shader = null
        rimPaint.color = if (blueReturn) 0x44FFFFFF else 0x26000000
        rimPaint.strokeWidth = 0.7f * d
        tmpRect.set(b); tmpRect.inset(0.35f * d, 0.35f * d)
        canvas.drawRoundRect(tmpRect, radius, radius, rimPaint)
    }

    /** Exact Image 3 renderer: raised 3D beveled mechanical vintage typewriter keycaps. */
    private fun drawTypewriterKey(canvas: Canvas, b: RectF, radius: Float, d: Float, pressed: Boolean, key: KeyDefinition) {
        val drop = if (pressed) 1.0f * d else 2.2f * d
        // Cast shadow onto warm grey chassis
        keyShadowPaint.color = 0x55000000
        shadowRect.set(b.left + 0.5f * d, b.top + drop + 1.2f * d, b.right + 0.5f * d, b.bottom + drop + 0.8f * d)
        canvas.drawRoundRect(shadowRect, radius, radius, keyShadowPaint)

        val bevelSide = 3.2f * d
        val bevelTop = 2.0f * d
        val bevelBot = if (pressed) 3.4f * d else 5.2f * d
        val shiftY = if (pressed) 1.2f * d else 0f

        // Base skirt fill (bottom dark lip)
        bevelPaint.color = 0xFF9F9D98.toInt()
        typewriterRect.set(b.left, b.top + shiftY, b.right, b.bottom + shiftY * 0.4f)
        canvas.drawRoundRect(typewriterRect, radius, radius, bevelPaint)

        val topFaceL = typewriterRect.left + bevelSide
        val topFaceT = typewriterRect.top + bevelTop
        val topFaceR = typewriterRect.right - bevelSide
        val topFaceB = typewriterRect.bottom - bevelBot

        // Left angled bevel polygon
        specialPath.reset()
        specialPath.moveTo(typewriterRect.left, typewriterRect.top + 1f * d)
        specialPath.lineTo(topFaceL, topFaceT)
        specialPath.lineTo(topFaceL, topFaceB)
        specialPath.lineTo(typewriterRect.left, typewriterRect.bottom - 1f * d)
        specialPath.close()
        bevelPaint.color = 0xFFD9D7D1.toInt()
        canvas.drawPath(specialPath, bevelPaint)

        // Right angled bevel polygon
        specialPath.reset()
        specialPath.moveTo(typewriterRect.right, typewriterRect.top + 1f * d)
        specialPath.lineTo(topFaceR, topFaceT)
        specialPath.lineTo(topFaceR, topFaceB)
        specialPath.lineTo(typewriterRect.right, typewriterRect.bottom - 1f * d)
        specialPath.close()
        bevelPaint.color = 0xFFC5C3BC.toInt()
        canvas.drawPath(specialPath, bevelPaint)

        // Top bright bevel polygon
        specialPath.reset()
        specialPath.moveTo(typewriterRect.left + 1f * d, typewriterRect.top)
        specialPath.lineTo(typewriterRect.right - 1f * d, typewriterRect.top)
        specialPath.lineTo(topFaceR, topFaceT)
        specialPath.lineTo(topFaceL, topFaceT)
        specialPath.close()
        bevelPaint.color = 0xFFFFFFFF.toInt()
        canvas.drawPath(specialPath, bevelPaint)

        // Flat matte ivory top key face
        keyBgPaint.color = if (pressed) 0xFFECEAE4.toInt() else 0xFFFAFAF8.toInt()
        tmpRect.set(topFaceL, topFaceT, topFaceR, topFaceB)
        canvas.drawRoundRect(tmpRect, 2.5f * d, 2.5f * d, keyBgPaint)

        // Subtle recessed inner rim on key face
        rimPaint.shader = null
        rimPaint.color = 0x22000000
        rimPaint.strokeWidth = 0.6f * d
        canvas.drawRoundRect(tmpRect, 2.5f * d, 2.5f * d, rimPaint)

        // Tiny playful embossed corner marks matching Image 3
        val mark = when (key.keyType) {
            KeyType.SHIFT -> "★"
            KeyType.DELETE -> "◆"
            KeyType.SWITCH_NUMERIC -> "■"
            KeyType.GLOBE, KeyType.EMOJI -> "●"
            KeyType.SPACE -> "♥"
            KeyType.RETURN -> "✳"
            else -> null
        }
        if (mark != null) {
            cornerMarkPaint.color = 0xFFC6C4BD.toInt()
            cornerMarkPaint.textSize = 7.5f * d
            canvas.drawText(mark, topFaceL + 2.5f * d, topFaceT + 8.5f * d, cornerMarkPaint)
        }
    }

    private fun isKeyOnDarkWave(b: RectF): Boolean {
        val cx = b.centerX()
        val cy = b.centerY()
        val w = width.toFloat().coerceAtLeast(1f)
        val contentParent = parent as? android.view.View
        val rootParent = contentParent?.parent as? android.view.View
        val topOffset = if (previewMode) 0f else (contentParent?.top ?: 0).toFloat()
        val totalH = (if (previewMode) height.toFloat() else (rootParent?.height?.takeIf { it > 0 } ?: height).toFloat()).coerceAtLeast(1f)
        val yNorm = ((cy + topOffset) / totalH).coerceIn(0f, 1f)
        // Approximation of our S-curve boundary x(y) matching buildSplitWaveRightPath
        val splitX = w * when {
            yNorm < 0.34f -> 0.45f + 0.14f * kotlin.math.sin((yNorm / 0.34f) * Math.PI).toFloat() + 0.05f * (yNorm / 0.34f)
            yNorm < 0.66f -> 0.50f - 0.08f * kotlin.math.sin(((yNorm - 0.34f) / 0.32f) * Math.PI).toFloat() - 0.07f * ((yNorm - 0.34f) / 0.32f)
            else -> 0.43f - 0.07f * kotlin.math.sin(((yNorm - 0.66f) / 0.34f) * Math.PI).toFloat() + 0.04f * ((yNorm - 0.66f) / 0.34f)
        }
        return cx >= splitX
    }

    /** Exact Image 2 renderer: frosted light glass on left, smoked obsidian glass on right, clipped seamlessly to S-curve wave. */
    private fun drawSplitWaveKey(canvas: Canvas, b: RectF, radius: Float, d: Float, pressed: Boolean, key: KeyDefinition, blueReturn: Boolean) {
        val cacheKey = (b.top.toBits().toLong() shl 32) or ((b.bottom.toBits().toLong() and 0x7fffffffL) xor (if (pressed) 1L else 0L))
        val (lightShader, darkShader) = waveShaders.getOrPut(cacheKey) {
            val lColors = if (pressed) intArrayOf(0xE8FFFFFF.toInt(), 0xD2E2E5EC.toInt()) else intArrayOf(0xD8FFFFFF.toInt(), 0xB8E6E9EF.toInt())
            val dColors = if (pressed) intArrayOf(0xAA404046.toInt(), 0xCC242428.toInt()) else intArrayOf(0x662C2C32.toInt(), 0xAA161619.toInt())
            Pair(
                LinearGradient(0f, b.top, 0f, b.bottom, lColors, floatArrayOf(0f, 1f), Shader.TileMode.CLAMP),
                LinearGradient(0f, b.top, 0f, b.bottom, dColors, floatArrayOf(0f, 1f), Shader.TileMode.CLAMP)
            )
        }

        // Light half background (full key rounded rect)
        glassPaint.shader = lightShader
        canvas.drawRoundRect(b, radius, radius, glassPaint)
        rimPaint.shader = null
        rimPaint.color = 0xAAFFFFFF.toInt()
        rimPaint.strokeWidth = 0.9f * d
        tmpRect.set(b); tmpRect.inset(0.45f * d, 0.45f * d)
        canvas.drawRoundRect(tmpRect, radius, radius, rimPaint)

        // Dark half clipped cleanly to the exact S-curve wave path
        keyClipPath.reset()
        keyClipPath.addRoundRect(b, radius, radius, android.graphics.Path.Direction.CW)
        canvas.save()
        canvas.clipPath(keyClipPath)
        canvas.clipPath(waveRightPath)
        glassPaint.shader = darkShader
        canvas.drawRoundRect(b, radius, radius, glassPaint)
        rimPaint.color = 0x55FFFFFF
        rimPaint.strokeWidth = 1.0f * d
        canvas.drawRoundRect(tmpRect, radius, radius, rimPaint)
        canvas.restore()

        // Signature colorful micro-badge washes on Shift, Delete, 123, and Return matching Image 2
        when {
            key.keyType == KeyType.SHIFT -> {
                accentBadgePaint.shader = android.graphics.RadialGradient(b.centerX(), b.centerY(), b.width() * 0.45f, 0x55FFB82E, 0x00FFB82E, Shader.TileMode.CLAMP)
                canvas.drawRoundRect(b, radius, radius, accentBadgePaint)
            }
            key.keyType == KeyType.DELETE -> {
                accentBadgePaint.shader = android.graphics.RadialGradient(b.centerX(), b.centerY(), b.width() * 0.45f, 0x55F2555A, 0x00F2555A, Shader.TileMode.CLAMP)
                canvas.drawRoundRect(b, radius, radius, accentBadgePaint)
            }
            key.keyType == KeyType.SWITCH_NUMERIC -> {
                accentBadgePaint.shader = android.graphics.RadialGradient(b.centerX(), b.centerY(), b.width() * 0.48f, 0x453ED660, 0x003ED660, Shader.TileMode.CLAMP)
                canvas.drawRoundRect(b, radius, radius, accentBadgePaint)
            }
            blueReturn || key.keyType == KeyType.RETURN -> {
                accentBadgePaint.shader = android.graphics.RadialGradient(b.centerX(), b.centerY(), b.width() * 0.55f, 0x701E75FF, 0x001E75FF, Shader.TileMode.CLAMP)
                canvas.drawRoundRect(b, radius, radius, accentBadgePaint)
            }
        }
        accentBadgePaint.shader = null
    }

    /** Renders Split Wave labels split cleanly into dark/white text across the wave + Image 2 colored badge icons. */
    private fun drawSplitWaveKeyContent(canvas: Canvas, l: KeyboardLayout, key: KeyDefinition, b: RectF, iconSize: Float, fg: Int, radius: Float, d: Float) {
        when (key.keyType) {
            KeyType.SHIFT -> {
                val badgeR = (b.height() * 0.27f).coerceIn(8f * d, 13f * d)
                accentBadgePaint.shader = null
                accentBadgePaint.color = 0xFFFFB82E.toInt()
                canvas.drawCircle(b.centerX(), b.centerY(), badgeR, accentBadgePaint)
                drawIcon(canvas, if (l.mode == KeyboardMode.CAPS_LOCK) "ic_shift_caps" else "ic_shift_filled", b.centerX(), b.centerY(), badgeR * 1.25f, 0xFFFFFFFF.toInt())
                return
            }
            KeyType.DELETE -> {
                val badgeR = (b.height() * 0.27f).coerceIn(8f * d, 13f * d)
                accentBadgePaint.shader = null
                accentBadgePaint.color = 0xFFF2555A.toInt()
                canvas.drawCircle(b.centerX(), b.centerY(), badgeR, accentBadgePaint)
                drawIcon(canvas, "ic_backspace", b.centerX(), b.centerY(), badgeR * 1.25f, 0xFFFFFFFF.toInt())
                return
            }
            KeyType.SWITCH_NUMERIC -> {
                accentBadgePaint.shader = null
                accentBadgePaint.color = 0xFF3ED660.toInt()
                val pw = b.width() * 0.72f
                val ph = b.height() * 0.50f
                tmpRect.set(b.centerX() - pw / 2f, b.centerY() - ph / 2f, b.centerX() + pw / 2f, b.centerY() + ph / 2f)
                canvas.drawRoundRect(tmpRect, ph / 2f, ph / 2f, accentBadgePaint)
                drawLabel(canvas, key.label, b, 0xFFFFFFFF.toInt(), (l.rowHeight * 0.30f).coerceAtMost(14f * d))
                return
            }
            KeyType.RETURN -> {
                accentBadgePaint.shader = null
                accentBadgePaint.color = 0xFF1E75FF.toInt()
                val pw = b.width() * 0.72f
                val ph = b.height() * 0.50f
                tmpRect.set(b.centerX() - pw / 2f, b.centerY() - ph / 2f, b.centerX() + pw / 2f, b.centerY() + ph / 2f)
                canvas.drawRoundRect(tmpRect, ph / 2f, ph / 2f, accentBadgePaint)
                drawIcon(canvas, "ic_return", b.centerX(), b.centerY(), iconSize * 0.85f, 0xFFFFFFFF.toInt())
                return
            }
            KeyType.GLOBE -> { drawIcon(canvas, "ic_globe", b.centerX(), b.centerY(), iconSize, fg); return }
            KeyType.EMOJI -> { drawIcon(canvas, "ic_emoji", b.centerX(), b.centerY(), iconSize, fg); return }
            KeyType.DICTATION -> { drawIcon(canvas, "ic_dictation", b.centerX(), b.centerY(), iconSize, fg); return }
            KeyType.SPACE -> { drawIcon(canvas, "ic_dictation", b.centerX(), b.centerY(), iconSize * 0.8f, fg); return }
            else -> {}
        }
        val size = if (key.label.length > 1) l.rowHeight * 0.4f else (l.rowHeight * 0.54f).coerceAtMost(25f * d)
        val lift = if (key.label.length == 1 && key.label[0].isLowerCase()) 1.2f * d else 0f
        // Draw dark label on light half
        drawLabel(canvas, key.label, b, 0xFF1C1C1E.toInt(), size, lift)
        // Draw white label clipped cleanly to dark wave half
        keyClipPath.reset()
        keyClipPath.addRoundRect(b, radius, radius, android.graphics.Path.Direction.CW)
        canvas.save()
        canvas.clipPath(keyClipPath)
        canvas.clipPath(waveRightPath)
        drawLabel(canvas, key.label, b, 0xFFFFFFFF.toInt(), size, lift)
        canvas.restore()
    }

    private fun drawGlass(canvas: Canvas, b: RectF, radius: Float, d: Float) {
        val liq = currentTheme.liquidIntensity.coerceIn(0f, 1f)
        val liqBucket = (liq * 20).toInt()
        val cacheKey = (b.top.toBits().toLong() shl 32) or ((b.bottom.toBits().toLong() and 0x7fffffffL) xor (liqBucket.toLong() shl 24))
        val (sheen, rim) = glassShaders.getOrPut(cacheKey) {
            val sTop = ((if (currentTheme.isDark) 0x38 else 0x5C) * liq).toInt().coerceIn(0, 0x80)
            val sMid = ((if (currentTheme.isDark) 0x0D else 0x16) * liq).toInt().coerceIn(0, 0x40)
            val rTop = ((if (currentTheme.isDark) 0x62 else 0xC8) * liq).toInt().coerceIn(0, 0xFF)
            val rMid = ((if (currentTheme.isDark) 0x1D else 0x40) * liq).toInt().coerceIn(0, 0xFF)
            val rBot = ((if (currentTheme.isDark) 0x32 else 0x55) * liq).toInt().coerceIn(0, 0xFF)
            Pair(
                LinearGradient(0f, b.top, 0f, b.bottom,
                    intArrayOf((sTop shl 24) or 0xFFFFFF, (sMid shl 24) or 0xFFFFFF, 0x00FFFFFF, 0x12000000),
                    floatArrayOf(0f, 0.42f, 0.72f, 1f), Shader.TileMode.CLAMP),
                LinearGradient(0f, b.top, 0f, b.bottom,
                    intArrayOf((rTop shl 24) or 0xFFFFFF, (rMid shl 24) or 0xFFFFFF, (rBot shl 24) or 0xFFFFFF),
                    floatArrayOf(0f, 0.5f, 1f), Shader.TileMode.CLAMP)
            )
        }
        glassPaint.shader = sheen
        canvas.drawRoundRect(b, radius, radius, glassPaint)
        rimPaint.shader = rim
        rimPaint.strokeWidth = (0.65f + 0.5f * liq) * d
        tmpRect.set(b); tmpRect.inset(0.5f * d, 0.5f * d)
        canvas.drawRoundRect(tmpRect, radius, radius, rimPaint)
    }

    private fun imageShaderFor(key: KeyDefinition, path: String): BitmapShader? {
        val b = key.bounds
        val id = KeyIds.idFor(key) + "@" + b.left.toInt() + "," + b.top.toInt()
        val sig = "$path:${b.width().toInt()}x${b.height().toInt()}"
        imageShaders[id]?.let { if (it.first == sig) return it.second }
        val bmp: Bitmap = KeyImageCache.get(path, b.width().toInt(), b.height().toInt()) ?: return null
        val shader = BitmapShader(bmp, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
        // Center-crop the picture into the key.
        val scale = maxOf(b.width() / bmp.width, b.height() / bmp.height)
        val m = Matrix()
        m.setScale(scale, scale)
        m.postTranslate(b.left + (b.width() - bmp.width * scale) / 2f, b.top + (b.height() - bmp.height * scale) / 2f)
        shader.setLocalMatrix(m)
        imageShaders[id] = Pair(sig, shader)
        return shader
    }

    private fun drawLabel(canvas: Canvas, text: String, b: RectF, color: Int, size: Float, lift: Float = 0f) {
        textPaint.color = color
        textPaint.textSize = size
        // Emoji on a key (remapped key, Your Symbols row) use the iOS emoji font like the picker.
        textPaint.typeface = when {
            org.iosclone.keyboard.emoji.EmojiTextView.isEmoji(text) ->
                org.iosclone.keyboard.emoji.EmojiTextView.getBundledTypeface(context) ?: Motion.keyTypeface
            currentTheme.customStyle == "typewriter" || currentTheme.customStyle == "rainy_day" -> typewriterTypeface
            else -> Motion.keyTypeface
        }
        val fm = textPaint.fontMetrics
        canvas.drawText(text, b.centerX(), b.centerY() - (fm.ascent + fm.descent) / 2f - lift, textPaint)
    }

    private fun drawIcon(canvas: Canvas, name: String, cx: Float, cy: Float, size: Float, tint: Int) {
        val dr = iconCache[name] ?: return
        val half = (size / 2f).roundToInt()
        dr.setBounds(cx.roundToInt() - half, cy.roundToInt() - half, cx.roundToInt() + half, cy.roundToInt() + half)
        if (iconTints[name] != tint) { dr.setTint(tint); iconTints[name] = tint }
        dr.draw(canvas)
    }

    private fun drawBar(canvas: Canvas, l: KeyboardLayout, d: Float) {
        val t = currentTheme
        val panelBg = ColorMath.resolveSurface(t.keyboardBackground, t.keyboardBackground, t.isDark)
        val idleTint = ColorMath.adaptiveColor(panelBg, t.bottomIcon, minRatio = 2.8)
        val pressedTint = ColorMath.adaptiveColor(panelBg, t.textSecondary, minRatio = 2.5)
        // Icons shrink with a tighter bar (Space Below the Keys), never below 20 dp.
        val k = (l.barHeightDp / 46f).coerceIn(0.74f, 1f)
        if (!l.globeButtonBounds.isEmpty) {
            val b = l.globeButtonBounds
            val icon = if (l.barLeftKey == KeyType.EMOJI) "ic_emoji" else "ic_globe"
            val pressed = pressedKey === l.barLeftKeyDefinition
            drawIcon(canvas, icon, b.centerX(), b.centerY(), 27f * d * k, if (pressed) pressedTint else idleTint)
        }
        if (!l.dictationButtonBounds.isEmpty) {
            val b = l.dictationButtonBounds
            if (dictationActive) {
                discPaint.color = t.dictationActiveFill
                canvas.drawCircle(b.centerX(), b.centerY(), 19f * d * k, discPaint)
                val activeBg = ColorMath.resolveSurface(t.dictationActiveFill, panelBg, t.isDark)
                drawIcon(canvas, "ic_dictation", b.centerX(), b.centerY(), 24f * d * k, ColorMath.adaptiveColor(activeBg, t.dictationActiveIcon, minRatio = 3.2))
            } else {
                val pressed = pressedKey === l.dictationKeyDefinition
                drawIcon(canvas, if (l.micIsTools) "ic_more_vert" else if (l.micIsTranslate) "ic_translate" else "ic_dictation", b.centerX(), b.centerY(), 26f * d * k, if (pressed) pressedTint else idleTint)
            }
        }
        if (!l.layoutMenuButtonBounds.isEmpty) {
            val b = l.layoutMenuButtonBounds
            drawIcon(canvas, "ic_more", b.centerX(), b.centerY(), 26f * d, idleTint)
        }
    }

    // ---------------------------------------------------------------- touch

    /**
     * The key's long-press choices plus the user's own (Customize Keys › Long-Press
     * Characters), e.g. "€£¥" on e: built-in accents first, then theirs.
     */
    private fun withCustomAccents(key: KeyDefinition): KeyDefinition =
        Popups.orderPopup(key, preferences.customLongPress[org.iosclone.keyboard.theme.KeyIds.idFor(key)].orEmpty(), preferences.popupOrder)

    object Popups {
        /**
         * A key's hold popup in the order picked in Settings › Popup Order: "hint" (the
         * number / symbol hint first, then accents, then yours: as before), "accents"
         * (accents first, the hint after) or "mine" (your characters first).
         */
        fun orderPopup(key: KeyDefinition, extra: String, order: String): KeyDefinition {
            if (key.keyType != KeyType.CHARACTER) return key
            val mine = extra.codePoints().toArray().map { String(Character.toChars(it)) }.filter { it.isNotBlank() }
            if (mine.isEmpty() && order == "hint") return key
            val hint = key.secondaryLabel?.takeIf { key.accents.firstOrNull() == it }
            val accents = key.accents.let { if (hint != null) it.drop(1) else it }.ifEmpty { listOf(key.label) }
            val parts = when (order) {
                "accents" -> listOf(accents, listOfNotNull(hint), mine)
                "mine" -> listOf(mine, listOfNotNull(hint), accents)
                else -> listOf(listOfNotNull(hint), accents, mine)
            }
            val all = parts.flatten().distinct()
            // The hint stays the default pick only while it's first.
            return key.copy(accents = all)
        }
    }

    private fun onLongPress() {
        val key = pressedKey?.let { withCustomAccents(it) } ?: return
        val l = layout ?: return
        when {
            key.keyType == KeyType.SPACE && preferences.spacebarTrackpadEnabled -> {
                isTrackpadMode = true
                trackpadLastX = downX; trackpadLastY = downY
                trackpadDx = 0f; trackpadDy = 0f
                popupOverlay?.hideMagnifier()
                longPressHaptic()
                actionListener?.onTrackpadStateChanged(true)
                invalidate()
            }
            key.keyType == KeyType.GLOBE || key.keyType == KeyType.EMOJI -> {
                longPressHaptic()
                val anchor = RectF(key.bounds)
                pressedKey = null
                invalidate()
                actionListener?.onGlobeLongPress(anchor)
            }
            key.accents.size > 1 -> {
                val items = key.accents
                accentItems = items
                accentBaseIndex = items.indexOf(key.label).let { if (it < 0) 0 else it }
                // Long-press numbers: the number is picked unless the finger slides.
                if (key.secondaryLabel != null && items.firstOrNull() == key.secondaryLabel) accentBaseIndex = 0
                // Popup Order "Yours first": your first character is the default pick.
                if (preferences.popupOrder == "mine" && !preferences.customLongPress[org.iosclone.keyboard.theme.KeyIds.idFor(key)].isNullOrEmpty()) accentBaseIndex = 0
                accentSelected = accentBaseIndex
                accentStartX = downX
                popupOverlay?.hideMagnifier()
                longPressHaptic()
                actionListener?.onAccentBar(items, accentSelected)
                invalidate()
            }
            key.accents.size == 1 -> {
                // Single alternative (e.g. "0" -> "°"): show it as a one-item bar.
                accentItems = listOf(key.label) + key.accents
                accentBaseIndex = 0; accentSelected = 1
                accentStartX = downX
                popupOverlay?.hideMagnifier()
                longPressHaptic()
                actionListener?.onAccentBar(accentItems, accentSelected)
            }
            else -> Unit
        }
        if (l.rows.isEmpty()) return
    }

    private fun endAccentBar() {
        if (accentItems != null) {
            accentItems = null
            actionListener?.onAccentBar(null, -1)
        }
    }

    private fun pressKey(key: KeyDefinition?) {
        pressedKey = key
        if (key == null) { popupOverlay?.hideMagnifier(); return }
        if (previewMode) return
        playFeedback(soundFor(key))
        if (key.keyType == KeyType.DELETE) {
            popupOverlay?.hideMagnifier()
            backspaceRepeatCount = 0
            deleteSwipeWords = -1
            // With swipe-to-delete on, a tap deletes on release (a drag may become a word swipe).
            if (!preferences.swipeToDeleteWords) actionListener?.onDelete()
            mainHandler.postDelayed(backspaceRepeatRunnable, 450L)
        } else {
            if (letterPreviewOn() && key.keyType == KeyType.CHARACTER) {
                popupOverlay?.showMagnifier(key, this) ?: magnifierPopup.onKeyDown(key)
            } else {
                popupOverlay?.hideMagnifier()
            }
            // Settings › Typing › Long-Press Delay (the space bar's trackpad is a touch quicker).
            val hold = preferences.longPressDelayMs.toLong()
            val delay = if (key.keyType == KeyType.SPACE) (hold - 50L).coerceAtLeast(200L) else hold
            mainHandler.postDelayed(longPressRunnable, delay)
        }
    }

    /** The finger being tracked; other fingers either already typed their key or are ignored. */
    private var activePointerId = MotionEvent.INVALID_POINTER_ID
    /** The tracked finger already typed its key (another finger came down / lifted first). */
    private var pointerDone = false

    /**
     * Multi-touch like iOS: fast two-thumb typing puts the next finger down before the last
     * one lifts. The new finger types the previous key straight away and becomes the one
     * tracked. (Ignoring it used to lose letters, and when the first finger lifted Android
     * made the second one "pointer 0", which looked like a long slide and started a glide.)
     */
    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (previewMode && onKeySwap != null) return dragEdit(event)
        val rawOffsetX = event.rawX - event.x
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                activePointerId = event.getPointerId(0); pointerDone = false
                return handleSingleTouch(MotionEvent.ACTION_DOWN, event.getX(0), event.getY(0), event.getX(0) + rawOffsetX)
            }
            MotionEvent.ACTION_POINTER_DOWN -> {
                // Trackpad + a second finger held on the keys: select text (iOS).
                if (isTrackpadMode && !isTrackpadSelecting) {
                    isTrackpadSelecting = true
                    longPressHaptic()
                    actionListener?.onTrackpadSelecting(true)
                    return true
                }
                // A glide, the trackpad, the accent bar or a delete swipe keep their finger.
                if (isGliding || isTrackpadMode || accentItems != null || deleteSwipeWords > 0) return true
                val active = event.findPointerIndex(activePointerId)
                if (active >= 0 && !pointerDone) {
                    val ax = event.getX(active)
                    handleSingleTouch(MotionEvent.ACTION_UP, ax, event.getY(active), ax + rawOffsetX)
                }
                val newIdx = event.actionIndex
                activePointerId = event.getPointerId(newIdx); pointerDone = false
                val nx = event.getX(newIdx)
                return handleSingleTouch(MotionEvent.ACTION_DOWN, nx, event.getY(newIdx), nx + rawOffsetX)
            }
            MotionEvent.ACTION_MOVE -> {
                if (pointerDone) return true
                val i = event.findPointerIndex(activePointerId)
                if (i < 0) return true
                val mx = event.getX(i)
                return handleSingleTouch(MotionEvent.ACTION_MOVE, mx, event.getY(i), mx + rawOffsetX)
            }
            MotionEvent.ACTION_POINTER_UP -> {
                // The resting finger lifts: the selection stays, moving goes back to the caret.
                if (isTrackpadSelecting && event.getPointerId(event.actionIndex) != activePointerId) {
                    isTrackpadSelecting = false
                    actionListener?.onTrackpadSelecting(false)
                    return true
                }
                val upIdx = event.actionIndex
                if (event.getPointerId(upIdx) == activePointerId && !pointerDone) {
                    val ux = event.getX(upIdx)
                    handleSingleTouch(MotionEvent.ACTION_UP, ux, event.getY(upIdx), ux + rawOffsetX)
                    pointerDone = true
                }
                return true
            }
            MotionEvent.ACTION_UP -> {
                val upIdx = event.actionIndex
                val mine = event.getPointerId(upIdx) == activePointerId && !pointerDone
                activePointerId = MotionEvent.INVALID_POINTER_ID; pointerDone = false
                if (!mine) return true
                val ux = event.getX(upIdx)
                return handleSingleTouch(MotionEvent.ACTION_UP, ux, event.getY(upIdx), ux + rawOffsetX)
            }
            MotionEvent.ACTION_CANCEL -> {
                return handleSingleTouch(MotionEvent.ACTION_CANCEL, event.x, event.y, event.rawX)
            }
            else -> return super.onTouchEvent(event)
        }
    }

    private fun handleSingleTouch(action: Int, x: Float, y: Float, rawX: Float): Boolean {
        val l = layout ?: return false
        val d = density

        when (action) {
            MotionEvent.ACTION_DOWN -> {
                downX = x; downY = y
                isGliding = false
                gestureTrailRenderer.clear()
                gestureStrokePoints.clear()
                gestureStrokePoints.add(org.iosclone.keyboard.gesture.GesturePoint(x, y, System.currentTimeMillis()))
                mainHandler.removeCallbacks(backspaceRepeatRunnable)
                mainHandler.removeCallbacks(longPressRunnable)

                // Tapping the empty side of a one-handed keyboard re-centres it (iOS).
                if (!previewMode && l.oneHandedMode != OneHandedMode.NORMAL && l.oneHandedSideButtonBounds.contains(x, y)) {
                    playFeedback(SoundType.STANDARD)
                    actionListener?.onOneHandedModeChange(OneHandedMode.NORMAL)
                    return true
                }
                pressKey(l.findKeyAt(x, y))
                downKey = pressedKey
                downAt = android.os.SystemClock.uptimeMillis()
                invalidate()
                return true
            }

            MotionEvent.ACTION_MOVE -> {
                if (isTrackpadMode) {
                    trackpadDx += x - trackpadLastX
                    trackpadDy += y - trackpadLastY
                    trackpadLastX = x; trackpadLastY = y
                    val stepX = 9f * d
                    val stepY = 22f * d
                    if (abs(trackpadDx) >= stepX) {
                        val steps = (trackpadDx / stepX).toInt()
                        actionListener?.onCursorMoved(steps)
                        trackpadDx -= steps * stepX
                    }
                    if (abs(trackpadDy) >= stepY) {
                        val lines = (trackpadDy / stepY).toInt()
                        actionListener?.onCursorMovedVertical(lines)
                        trackpadDy -= lines * stepY
                    }
                    return true
                }

                val items = accentItems
                if (items != null) {
                    // The letter drawn under the finger wins (the bar is spread across the
                    // prediction bar, not centred on the key). Until the finger really moves,
                    // the pressed letter stays selected.
                    val moved = abs(x - accentStartX) > 10f * d
                    val under = if (moved) actionListener?.accentIndexAt(rawX) else null
                    val idx = under
                        ?: if (!moved) accentSelected
                        else (accentBaseIndex + ((x - accentStartX) / (30f * d)).roundToInt()).coerceIn(0, items.lastIndex)
                    if (idx != accentSelected) {
                        accentSelected = idx
                        playFeedback(SoundType.STANDARD, soundToo = false)
                        actionListener?.onAccentBar(items, idx)
                    }
                    return true
                }

                if (previewMode) return true

                // Drag left from ⌫: select whole words to delete (release deletes them).
                val pk = pressedKey
                if (pk?.keyType == KeyType.DELETE && preferences.swipeToDeleteWords && backspaceRepeatCount == 0 &&
                    (deleteSwipeWords >= 0 || downX - x > 16f * d)) {
                    mainHandler.removeCallbacks(backspaceRepeatRunnable)
                    val pulled = downX - x
                    val words = if (pulled < 16f * d) 0 else ((pulled - 16f * d) / (24f * d)).toInt() + 1
                    if (words != deleteSwipeWords) {
                        deleteSwipeWords = words
                        playFeedback(SoundType.STANDARD, soundToo = false)
                        actionListener?.onDeleteSwipe(words)
                    }
                    return true
                }
                // Swipe along the space bar: move the cursor straight away.
                if (pk?.keyType == KeyType.SPACE && preferences.spaceSwipeCursor && preferences.spacebarTrackpadEnabled &&
                    abs(x - downX) > 14f * d && abs(x - downX) > abs(y - downY)) {
                    mainHandler.removeCallbacks(longPressRunnable)
                    onLongPress()
                    return true
                }

                if (isGliding) {
                    gestureStrokePoints.add(org.iosclone.keyboard.gesture.GesturePoint(x, y, System.currentTimeMillis()))
                    gestureTrailRenderer.addPoint(x, y)
                    invalidate()
                    return true
                }

                // A glide is a deliberate drag: about a key's width, onto another key. (A thumb
                // rolling a little while tapping used to start one after half a key.)
                val dist = kotlin.math.hypot(x - downX, y - downY)
                val p = pressedKey
                val keyW = p?.bounds?.width() ?: (32f * d)
                if (dist > maxOf(keyW * 0.85f, 26f * d) && preferences.gestureTypingEnabled && p != null && p.keyType == KeyType.CHARACTER &&
                    p.label.length == 1 && p.label[0].isLetter() && l.findKeyAt(x, y).let { it != null && it !== p }
                ) {
                    isGliding = true
                    popupOverlay?.hideMagnifier()
                    mainHandler.removeCallbacks(longPressRunnable)
                    gestureTrailRenderer.addPoint(downX, downY)
                    gestureTrailRenderer.addPoint(x, y)
                    gestureStrokePoints.add(org.iosclone.keyboard.gesture.GesturePoint(x, y, System.currentTimeMillis()))
                    invalidate()
                    return true
                }

                // A press that started on ⌫ stays on ⌫ (never slides onto a letter).
                if (pk?.keyType == KeyType.DELETE) return true
                // Sliding to another key (iOS commits the key under the finger on release)
                val key = l.findKeyAt(x, y)
                if (key !== pressedKey) {
                    mainHandler.removeCallbacks(longPressRunnable)
                    mainHandler.removeCallbacks(backspaceRepeatRunnable)
                    pressedKey = key
                    if (key != null && key.keyType == KeyType.CHARACTER && letterPreviewOn()) {
                        popupOverlay?.showMagnifier(key, this) ?: magnifierPopup.onKeyDown(key)
                    } else {
                        popupOverlay?.hideMagnifier()
                    }
                    // Holding the key slid onto still opens its accents / number (Character Preview or not).
                    if (key != null && key.keyType == KeyType.CHARACTER) mainHandler.postDelayed(longPressRunnable, preferences.longPressDelayMs.toLong())
                    invalidate()
                }
                return true
            }

            MotionEvent.ACTION_UP -> {
                mainHandler.removeCallbacks(longPressRunnable)
                mainHandler.removeCallbacks(backspaceRepeatRunnable)
                popupOverlay?.hideMagnifier()

                if (isTrackpadMode) {
                    isTrackpadMode = false
                    if (isTrackpadSelecting) { isTrackpadSelecting = false; actionListener?.onTrackpadSelecting(false) }
                    pressedKey = null
                    actionListener?.onTrackpadStateChanged(false)
                    invalidate()
                    return true
                }

                if (deleteSwipeWords >= 0) {
                    actionListener?.onDeleteSwipeEnd(deleteSwipeWords > 0)
                    deleteSwipeWords = -1
                    pressedKey = null
                    invalidate()
                    return true
                }

                val items = accentItems
                if (items != null) {
                    val chosen = items.getOrNull(accentSelected)
                    endAccentBar()
                    if (chosen != null) actionListener?.onText(chosen)
                    pressedKey = null
                    invalidate()
                    return true
                }

                if (isGliding) {
                    isGliding = false
                    // A quick, short flick is a tap that slid, not a word: type the key it started on.
                    val pts = gestureStrokePoints
                    var length = 0f
                    for (i in 1 until pts.size) length += kotlin.math.hypot(pts[i].x - pts[i - 1].x, pts[i].y - pts[i - 1].y)
                    length += if (pts.isNotEmpty()) kotlin.math.hypot(pts[0].x - downX, pts[0].y - downY) else 0f
                    val start = pressedKey
                    val keyW = start?.bounds?.width() ?: (32f * density)
                    val ms = if (pts.size >= 2) pts.last().timestamp - pts.first().timestamp else 0L
                    if (start != null && length < keyW * 1.6f && ms < 220) {
                        gestureStrokePoints.clear(); gestureTrailRenderer.clear()
                        pressedKey = null
                        dispatchKeyAction(start, downX, downY)
                        invalidate()
                        return true
                    }
                    val candidates = decodeGlide(l)
                    if (candidates.isNotEmpty()) actionListener?.onGlideTypingCompleted(candidates)
                    gestureStrokePoints.clear()
                    gestureTrailRenderer.clear()
                    pressedKey = null
                    invalidate()
                    return true
                }

                var key = pressedKey
                // A quick tap whose finger rolled a little onto the next key types the key it
                // landed on (fast typing); a slower, deliberate slide still picks the new key.
                val dk = downKey
                if (dk != null && key !== dk && key?.keyType == KeyType.CHARACTER && dk.keyType == KeyType.CHARACTER &&
                    android.os.SystemClock.uptimeMillis() - downAt < 240 &&
                    kotlin.math.hypot(x - downX, y - downY) < dk.bounds.width() * 0.95f) key = dk
                pressedKey = null
                if (key != null) {
                    if (previewMode) onKeyPicked?.invoke(key)
                    else if (key.keyType != KeyType.DELETE) dispatchKeyAction(key, x, y)
                    else if (preferences.swipeToDeleteWords && backspaceRepeatCount == 0) actionListener?.onDelete()
                }
                invalidate()
                return true
            }

            MotionEvent.ACTION_CANCEL -> {
                cancelPendingTouchWork()
                gestureStrokePoints.clear()
                gestureTrailRenderer.clear()
                return true
            }
        }
        return false
    }

    /** Shape decoder on letter pages; the simple key-sequence matcher for numbers/symbols. */
    private fun decodeGlide(l: KeyboardLayout): List<String> {
        val decoder = actionListener?.getGlideDecoder()
        val letters = l.mode == KeyboardMode.LOWERCASE || l.mode == KeyboardMode.UPPERCASE || l.mode == KeyboardMode.CAPS_LOCK
        if (decoder != null && letters && gestureStrokePoints.size >= 2) {
            val keyWidth = l.rows.flatten().firstOrNull { it.keyType == KeyType.CHARACTER && it.label.length == 1 && it.label[0].isLetter() }
                ?.bounds?.width() ?: (32f * density)
            val xs = FloatArray(gestureStrokePoints.size) { gestureStrokePoints[it].x }
            val ys = FloatArray(gestureStrokePoints.size) { gestureStrokePoints[it].y }
            val result = decoder.decode(xs, ys, l.keyMatrix, keyWidth, context = actionListener?.getGlideContext())
            if (result.isNotEmpty()) return result
        }
        return gestureMatcher.match(gestureStrokePoints, l, actionListener?.getDictionaryTrie())
    }

    private fun dispatchKeyAction(key: KeyDefinition, touchX: Float, touchY: Float) {
        val l = layout
        when (key.keyType) {
            KeyType.CHARACTER -> actionListener?.onText(key.label, touchX, touchY)
            KeyType.SHIFT -> actionListener?.onShiftToggle()
            KeyType.SWITCH_NUMERIC -> actionListener?.onModeChange(KeyboardMode.NUMERIC)
            KeyType.SWITCH_ALPHA -> actionListener?.onModeChange(KeyboardMode.LOWERCASE)
            KeyType.SWITCH_SYMBOL -> actionListener?.onModeChange(KeyboardMode.SYMBOL)
            KeyType.GLOBE -> actionListener?.onLanguageSwitch()
            KeyType.EMOJI -> actionListener?.onEmojiPickerRequested()
            KeyType.LAYOUT_MENU -> actionListener?.onLayoutMenuRequested(RectF(l?.layoutMenuButtonBounds ?: key.bounds))
            else -> actionListener?.onKey(key)
        }
    }

    private fun soundFor(key: KeyDefinition) = when (key.keyType) {
        KeyType.DELETE -> SoundType.DELETE
        KeyType.RETURN, KeyType.SPACE -> SoundType.RETURN_SPACE
        else -> SoundType.STANDARD
    }

    private fun playFeedback(type: SoundType, soundToo: Boolean = true) {
        if (previewMode) return
        if (soundToo) audioHapticFeedback?.playKeystrokeSound(type, preferences.soundEnabled, preferences.soundVolume, this)
        audioHapticFeedback?.performHapticFeedback(type, preferences.hapticsEnabled, preferences.hapticsIntensity, this)
    }

    private fun longPressHaptic() {
        if (!previewMode) audioHapticFeedback?.performLongPressHaptic(preferences.hapticsEnabled, preferences.hapticsIntensity, this)
    }
}
