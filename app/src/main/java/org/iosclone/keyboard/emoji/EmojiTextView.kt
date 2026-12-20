package org.iosclone.keyboard.emoji

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.text.TextPaint
import android.util.AttributeSet
import android.widget.TextView
import java.util.concurrent.atomic.AtomicInteger

/**
 * Custom TextView that applies the user's imported Apple Color Emoji font (when present)
 * and safely falls back to the system emoji font while filtering out unsupported glyphs
 * so users never see blank boxes or raw Unicode tofu.
 */
class EmojiTextView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : TextView(context, attrs, defStyleAttr) {

    private var appliedVersion = -1

    companion object {
        @Volatile private var bundledEmojiTypeface: Typeface? = null
        @Volatile private var typefaceLoaded = false
        private val versionCounter = AtomicInteger(0)
        @Volatile private var cachedFilterVersion = -1
        @Volatile private var cachedGlyphMap = HashMap<String, Boolean>()

        /** Increments every time the emoji font changes or is toggled. */
        val fontVersion: Int get() = versionCounter.get()

        /** True when [s] is an emoji (drawn with the emoji font rather than the text font). */
        fun isEmoji(s: String): Boolean {
            if (s.isEmpty()) return false
            val cp = s.codePointAt(0)
            return cp >= 0x1F000 ||
                cp in 0x1F1E6..0x1F1FF ||
                cp in 0x2600..0x27BF ||
                cp in 0x2300..0x23FF ||
                cp in 0x2B00..0x2BFF ||
                cp in 0x3030..0x329F && s.contains('\uFE0F') ||
                cp in 0x2190..0x2BFF && s.contains('\uFE0F') ||
                s.contains('\u200D') ||
                s.contains('\u20E3') ||
                s.contains('\uFE0F')
        }

        /** Normalizes emoji presentation for dingbats/symbols that otherwise render as text glyphs. */
        fun withEmojiPresentation(s: String): String {
            if (s.isEmpty() || s.contains('\uFE0F') || s.contains('\u200D') || s.contains('\u20E3')) return s
            if (s.codePointCount(0, s.length) != 1) return s
            val cp = s.codePointAt(0)
            val needsVs16 = cp in 0x2600..0x27BF || cp in 0x2B00..0x2BFF || cp == 0x231A || cp == 0x231B || cp == 0x2328 || cp == 0x23F0 || cp == 0x23F3
            return if (needsVs16) s + "\uFE0F" else s
        }

        /** Forget the loaded font (imported, deleted or switched off in Settings). */
        fun reset() {
            typefaceLoaded = false
            bundledEmojiTypeface = null
            cachedFilterVersion = -1
            cachedGlyphMap = HashMap()
            versionCounter.incrementAndGet()
        }

        /** The emoji font if something already loaded it (for drawing code without a Context). */
        fun loadedTypeface(): Typeface? = if (typefaceLoaded) bundledEmojiTypeface else null

        /** True when the imported iOS emoji font file is currently present and enabled. */
        fun hasActiveIosFont(context: Context): Boolean {
            val tf = getBundledTypeface(context)
            return tf != null && tf != Typeface.DEFAULT
        }

        fun getBundledTypeface(context: Context): Typeface? {
            if (!typefaceLoaded) {
                val file = org.iosclone.keyboard.settings.Packs.file(context, org.iosclone.keyboard.settings.Packs.EMOJI_FONT)
                if (file == null || !org.iosclone.keyboard.settings.KeyboardPreferences(context).iosEmojiFont) return null
                bundledEmojiTypeface = try {
                    val tf = Typeface.createFromFile(file)
                    if (drawsEmoji(tf)) tf else Typeface.DEFAULT
                } catch (_: Exception) {
                    Typeface.DEFAULT
                }
                typefaceLoaded = true
            }
            return bundledEmojiTypeface
        }

        /** Filters [items] to only emoji that the active font can actually render as a real glyph. */
        fun filterSupported(context: Context, items: List<EmojiItem>): List<EmojiItem> {
            val v = fontVersion
            if (cachedFilterVersion != v) {
                cachedGlyphMap = HashMap()
                cachedFilterVersion = v
            }
            val tf = getBundledTypeface(context)
            val useTf = if (tf != null && tf != Typeface.DEFAULT) tf else Typeface.DEFAULT
            val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = useTf
                textSize = 48f
            }
            val map = cachedGlyphMap
            return items.filter { item ->
                val u = item.unicode
                if (u.isEmpty()) return@filter true
                map.getOrPut(u) { canRenderGlyph(paint, u) }
            }
        }

        /**
         * Verifies that [paint]'s typeface has a real glyph (or complete ZWJ/emoji sequence)
         * for [unicode], avoiding tofu/missing-glyph boxes on Android 8–16.
         */
        fun canRenderGlyph(paint: TextPaint, unicode: String): Boolean {
            if (unicode.isEmpty()) return false
            return try {
                if (paint.hasGlyph(unicode)) return true
                // Some Android fonts return false for VS16-suffixed symbols that still render without VS16
                val stripped = unicode.replace("\uFE0F", "")
                if (stripped != unicode && stripped.isNotEmpty() && paint.hasGlyph(stripped)) return true
                // Fallback: single base codepoint check only for non-ZWJ emoji (never pass broken ZWJ pairs)
                false
            } catch (_: Throwable) {
                true
            }
        }

        /** True when [tf] puts coloured pixels on screen for 😀 (bitmap emoji fonts can fail silently). */
        fun drawsEmoji(tf: Typeface): Boolean = try {
            val size = 48
            val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = tf; textSize = 36f }
            Canvas(bmp).drawText("\uD83D\uDE00", 4f, 40f, p)
            val px = IntArray(size * size); bmp.getPixels(px, 0, size, 0, 0, size, size)
            bmp.recycle()
            px.count { Color.alpha(it) > 128 && Color.red(it) > 150 && Color.blue(it) < 120 } > 30
        } catch (_: Throwable) { true }
    }

    init {
        syncTypeface()
    }

    /** Re-applies the current emoji typeface if the user imported or toggled the font. */
    fun syncTypeface() {
        val v = fontVersion
        if (appliedVersion == v) return
        appliedVersion = v
        val tf = getBundledTypeface(context)
        typeface = if (tf != null && tf != Typeface.DEFAULT) tf else Typeface.DEFAULT
    }
}
