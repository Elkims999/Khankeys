package org.iosclone.keyboard.view

import org.iosclone.keyboard.i18n.tr

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.text.TextUtils
import android.text.format.DateUtils
import android.util.AttributeSet
import android.util.LruCache
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import org.iosclone.keyboard.clipboard.ClipboardEntry
import org.iosclone.keyboard.clipboard.ClipboardManagerHelper
import org.iosclone.keyboard.theme.ColorMath
import org.iosclone.keyboard.theme.ThemeColors
import java.util.concurrent.Executors

/** What a clip looks like, for its leading icon. */
enum class ClipKind(val icon: String, val tint: Int, val tint2: Int, val label: String) {
    // Graphite glass badges in a few shades (the icon tells the kinds apart).
    IMAGE("ic_clipboard", 0xFF0A84FF.toInt(), 0xFF5AC8FA.toInt(), "Image"),
    LINK("ic_link", 0xFF2C2C2E.toInt(), 0xFF636366.toInt(), "Link"),
    EMAIL("ic_mail", 0xFF3A3A3C.toInt(), 0xFF7C7C80.toInt(), "Email"),
    CODE("ic_number", 0xFF48484A.toInt(), 0xFF8E8E93.toInt(), "Code"),
    PHONE("ic_number", 0xFF3A3A3C.toInt(), 0xFF7C7C80.toInt(), "Phone"),
    NUMBER("ic_number", 0xFF48484A.toInt(), 0xFF8E8E93.toInt(), "Number"),
    TEXT("ic_text_doc", 0xFF8E8E93.toInt(), 0xFFAEAEB2.toInt(), "Text");

    companion object {
        private val url = Regex("""^(https?://|www\.)\S+$""", RegexOption.IGNORE_CASE)
        private val email = Regex("""^[\w.+-]+@[\w-]+\.[\w.-]+$""")
        private val number = Regex("""^[+\d][\d\s().,\-/#]{2,}$""")
        private val code = Regex("""^(?:\d{4,8}|[A-Z0-9]{6,8}|\d{3}[- ]\d{3})$""")
        private val phone = Regex("""^\+?[\d\s().\-]{7,}$""")

        fun of(text: String): ClipKind {
            if (text.length > 2000) return TEXT
            val t = text.trim()
            return when {
                url.matches(t) -> LINK
                email.matches(t) -> EMAIL
                code.matches(t) && t.any { it.isDigit() } -> CODE
                phone.matches(t) && t.count { it.isDigit() } in 7..15 && (t.startsWith("+") || t.contains(' ') || t.contains('-') || t.contains('(')) -> PHONE
                number.matches(t) && t.count { it.isDigit() } >= 3 -> NUMBER
                else -> TEXT
            }
        }

        /** "https://www.github.com/user/repo" → ("github.com", "/user/repo"). */
        fun splitLink(t: String): Pair<String, String> {
            val noScheme = t.trim().replace(Regex("^(?i)https?://"), "").removePrefix("www.")
            val slash = noScheme.indexOf('/')
            return if (slash < 0) noScheme to "" else noScheme.substring(0, slash) to noScheme.substring(slash).trimEnd('/')
        }
    }
}

/**
 * Clipboard history page shown in place of the keys. Supports text, links, codes,
 * copied images, and screenshots (with crisp cached rounded thumbnail previews).
 * All icons and text auto-adapt cleanly to any active keyboard theme.
 */
class ClipboardDrawerView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : LinearLayout(context, attrs, defStyleAttr) {

    var onClipSelected: ((String) -> Unit)? = null
    var onImageClipSelected: ((ClipboardEntry) -> Unit)? = null
    var onCloseRequested: (() -> Unit)? = null
    var onHistoryChanged: ((Boolean) -> Unit)? = null
    var historyEnabled: Boolean = true

    private var helper: ClipboardManagerHelper? = null
    private var theme: ThemeColors = ThemeColors.Light
    private val ui = GlassUi(context, theme)
    private val header = LinearLayout(context)
    private val list = LinearLayout(context)
    private val scroll = ScrollView(context)
    private val empty = LinearLayout(context)

    private val thumbCache = object : LruCache<String, Bitmap>(24) {}
    private val thumbExecutor = Executors.newFixedThreadPool(2)

    init {
        orientation = VERTICAL
        setBackgroundColor(Color.TRANSPARENT)
        header.orientation = HORIZONTAL
        header.gravity = Gravity.CENTER_VERTICAL
        header.setPadding(ui.dp(18f), ui.dp(10f), ui.dp(12f), ui.dp(6f))
        addView(header, LayoutParams(LayoutParams.MATCH_PARENT, ui.dp(56f)))

        val body = FrameLayout(context)
        list.orientation = VERTICAL
        list.setPadding(0, 0, 0, ui.dp(12f))
        scroll.isVerticalScrollBarEnabled = false
        scroll.overScrollMode = View.OVER_SCROLL_NEVER
        scroll.addView(list)
        body.addView(scroll, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
        empty.orientation = VERTICAL
        empty.gravity = Gravity.CENTER
        body.addView(empty, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
        addView(body, LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f))
    }

    fun bindHelper(h: ClipboardManagerHelper) {
        helper = h
        refreshClips()
    }

    fun applyTheme(t: ThemeColors) {
        theme = t
        ui.theme = t
        refreshClips()
    }

    private fun buildHeader(hasClearable: Boolean) {
        header.removeAllViews()
        header.addView(ui.text("Clipboard", 21f, ui.panelForeground(), bold = true), LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))
        if (hasClearable) header.addView(ui.circleButton("ic_trash", tr("Clear history")) { confirmClear() })
        header.addView(ui.circleButton("ic_xmark", tr("Close")) { onCloseRequested?.invoke() })
    }

    private fun confirmClear() {
        val loc = IntArray(2); header.getLocationInWindow(loc)
        val mine = IntArray(2); getLocationInWindow(mine)
        IOSContextMenu(context, theme)
            .item("Clear Unpinned Clips") {
                helper?.clearHistory()
                refreshClips()
            }
            .item("Cancel") {}
            .show(this, (width - ui.dp(230f)).toFloat(), (loc[1] - mine[1] + header.height + ui.dp(140f)).toFloat(), widthDp = 220)
    }

    fun refreshClips() {
        val clips = helper?.getRecentClips().orEmpty()
        onHistoryChanged?.invoke(clips.isNotEmpty())
        buildHeader(clips.any { !it.isPinned })
        list.removeAllViews()
        empty.removeAllViews()
        if (clips.isEmpty()) {
            scroll.visibility = View.GONE
            empty.visibility = View.VISIBLE
            empty.addView(ClipboardEmptyArt(context, theme), LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = ui.dp(6f)
            })
            empty.addView(
                ui.text(
                    if (historyEnabled) tr("Nothing Copied Yet") else tr("Clipboard History Is Off"),
                    19f,
                    ui.panelForeground(),
                    bold = true
                ).apply {
                    gravity = Gravity.CENTER; letterSpacing = -0.01f
                },
                LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
            )
            empty.addView(
                ui.text(
                    if (historyEnabled) tr("Copy text, images, or screenshots in any app and they’re ready to paste.")
                    else tr("Turn it on in Keyboard Settings › Clipboard."),
                    14f,
                    ui.panelForeground(theme.textSecondary)
                ).apply { gravity = Gravity.CENTER; setPadding(ui.dp(36f), ui.dp(5f), ui.dp(36f), 0) },
                LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
            )
            if (historyEnabled) {
                val tips = LinearLayout(context).apply { orientation = HORIZONTAL; gravity = Gravity.CENTER }
                tips.addView(tip("ic_pin", tr("Hold to pin")))
                tips.addView(tip("ic_link", tr("Links & images")).apply {
                    (layoutParams as LayoutParams).marginStart = ui.dp(8f)
                })
                empty.addView(tips, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply { topMargin = ui.dp(16f) })
            }
            return
        }
        scroll.visibility = View.VISIBLE
        empty.visibility = View.GONE
        val pinned = clips.filter { it.isPinned }
        val recent = clips.filter { !it.isPinned }
        if (pinned.isNotEmpty()) section("Pinned", pinned)
        if (recent.isNotEmpty()) section("Recent", recent)
    }

    /** Small glass capsule with an icon: a hint on the empty page. */
    private fun tip(icon: String, label: String) = LinearLayout(context).apply {
        val fg = ui.cardForeground()
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(ui.dp(10f), ui.dp(6f), ui.dp(12f), ui.dp(6f))
        background = ui.rounded(ui.cardColor(), 14f, ui.hairline())
        addView(ImageView(context).apply {
            setImageDrawable(ui.icon(icon))
            setColorFilter(ColorMath.adaptiveColor(ui.cardSurface(), theme.textSecondary, minRatio = 3.0))
            layoutParams = LayoutParams(ui.dp(14f), ui.dp(14f)).apply { marginEnd = ui.dp(6f) }
        })
        addView(ui.text(label, 13f, fg))
        layoutParams = LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT)
    }

    /** iOS-Settings-style icon tile: a vertical gradient square with a crisp white glyph. */
    private fun tile(kind: ClipKind, sizeDp: Float = 34f) = ImageView(context).apply {
        setImageDrawable(ui.icon(kind.icon)); setColorFilter(Color.WHITE)
        val p = ui.dp(sizeDp * 0.24f); setPadding(p, p, p, p)
        background = GradientDrawable(
            GradientDrawable.Orientation.TL_BR, intArrayOf(kind.tint2, kind.tint)
        ).apply { cornerRadius = ui.dp(sizeDp * 0.27f).toFloat() }
        elevation = ui.dp(1f).toFloat()
        layoutParams = LayoutParams(ui.dp(sizeDp), ui.dp(sizeDp))
    }

    private fun imageThumbnail(path: String): View {
        val w = ui.dp(54f)
        val h = ui.dp(44f)
        val card = FrameLayout(context).apply {
            background = ui.rounded(
                if (theme.isDark) 0xFF2C2C2E.toInt() else 0xFFE5E5EA.toInt(),
                10f,
                ui.hairline()
            )
            clipToOutline = true
            layoutParams = LayoutParams(w, h)
        }
        val iv = ImageView(context).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
            layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
            tag = path
        }
        val cached = thumbCache.get(path)
        if (cached != null && !cached.isRecycled) {
            iv.setImageBitmap(cached)
        } else {
            iv.setImageDrawable(ui.icon("ic_clipboard"))
            iv.setColorFilter(ui.cardForeground(theme.textSecondary))
            iv.setPadding(ui.dp(12f), ui.dp(10f), ui.dp(12f), ui.dp(10f))
            thumbExecutor.execute {
                val bmp = decodeThumb(path, w * 2, h * 2)
                if (bmp != null) {
                    thumbCache.put(path, bmp)
                    iv.post {
                        if (iv.tag == path) {
                            iv.clearColorFilter()
                            iv.setPadding(0, 0, 0, 0)
                            iv.setImageBitmap(bmp)
                        }
                    }
                }
            }
        }
        card.addView(iv)
        return card
    }

    private fun decodeThumb(path: String, reqW: Int, reqH: Int): Bitmap? {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(path, bounds)
            var sample = 1
            while (bounds.outWidth / sample > reqW && bounds.outHeight / sample > reqH) sample *= 2
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            BitmapFactory.decodeFile(path, opts)
        } catch (_: Exception) {
            null
        }
    }

    private fun section(title: String, clips: List<ClipboardEntry>) {
        list.addView(ui.caption(title))
        val group = LinearLayout(context).apply {
            orientation = VERTICAL
            background = ui.rounded(ui.cardColor(), 18f, ui.hairline())
            clipToOutline = true
        }
        clips.forEachIndexed { i, clip ->
            group.addView(row(clip))
            if (i < clips.lastIndex) group.addView(ui.separator(if (clip.isImage) 82f else 64f))
        }
        list.addView(group, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
            setMargins(ui.dp(12f), 0, ui.dp(12f), ui.dp(4f))
        })
    }

    private fun row(clip: ClipboardEntry): View {
        val primaryFg = ui.cardForeground()
        val secondaryFg = ColorMath.adaptiveColor(ui.cardSurface(), theme.textSecondary, minRatio = 2.8)
        val pinTint = ui.cardAccent()

        if (clip.isImage && clip.imagePath != null) {
            val parts = clip.text.split("·").map { it.trim() }
            val title = parts.firstOrNull().orEmpty().ifBlank { "Image" }
            val dims = parts.getOrNull(1).orEmpty()
            val subtitle = listOfNotNull(dims.takeIf { it.isNotBlank() }, tr(ago(clip.timestamp))).joinToString(" · ")
            return LinearLayout(context).apply {
                orientation = HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(ui.dp(14f), ui.dp(9f), ui.dp(14f), ui.dp(9f))
                minimumHeight = ui.dp(62f)
                background = android.graphics.drawable.RippleDrawable(
                    android.content.res.ColorStateList.valueOf(ui.pressColor()), null,
                    android.graphics.drawable.ColorDrawable(Color.WHITE)
                )
                addView(imageThumbnail(clip.imagePath))
                val texts = LinearLayout(context).apply {
                    orientation = VERTICAL
                    setPadding(ui.dp(14f), 0, ui.dp(8f), 0)
                }
                texts.addView(ui.text(title, 15.5f, primaryFg, bold = true).apply {
                    maxLines = 1; ellipsize = TextUtils.TruncateAt.END
                })
                texts.addView(ui.text(subtitle, 12.5f, secondaryFg).apply {
                    setPadding(0, ui.dp(4f), 0, 0)
                })
                addView(texts, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))
                if (clip.isPinned) addView(ImageView(context).apply {
                    setImageDrawable(ui.icon("ic_pin")); setColorFilter(pinTint)
                    layoutParams = LayoutParams(ui.dp(15f), ui.dp(15f))
                })
                isClickable = true
                setOnClickListener { onImageClipSelected?.invoke(clip) }
                setOnLongClickListener { showClipMenu(it, clip); true }
            }
        }

        val kind = ClipKind.of(clip.text)
        return LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(ui.dp(14f), ui.dp(10f), ui.dp(14f), ui.dp(10f))
            minimumHeight = ui.dp(58f)
            background = android.graphics.drawable.RippleDrawable(
                android.content.res.ColorStateList.valueOf(ui.pressColor()), null,
                android.graphics.drawable.ColorDrawable(Color.WHITE)
            )
            addView(tile(kind))
            val texts = LinearLayout(context).apply {
                orientation = VERTICAL
                setPadding(ui.dp(14f), 0, ui.dp(8f), 0)
            }
            val oneLine = clip.text.take(600).trim().replace(Regex("\\s+"), " ")
            if (kind == ClipKind.LINK) {
                val (host, path) = ClipKind.splitLink(oneLine)
                texts.addView(ui.text(host, 15.5f, primaryFg, bold = true).apply { maxLines = 1; ellipsize = TextUtils.TruncateAt.END })
                if (path.isNotEmpty()) texts.addView(ui.text(path, 13.5f, secondaryFg).apply {
                    maxLines = 1; ellipsize = TextUtils.TruncateAt.MIDDLE; setPadding(0, ui.dp(1f), 0, 0)
                })
            } else {
                texts.addView(ui.text(oneLine, 15.5f, primaryFg).apply {
                    maxLines = 2; ellipsize = TextUtils.TruncateAt.END
                    setLineSpacing(0f, 1.1f)
                    if (kind == ClipKind.CODE) {
                        letterSpacing = 0.12f
                        typeface = android.graphics.Typeface.create(typeface, android.graphics.Typeface.BOLD)
                    }
                })
            }
            texts.addView(ui.text("${tr(kind.label)} · ${tr(ago(clip.timestamp))}", 12.5f, secondaryFg).apply {
                setPadding(0, ui.dp(4f), 0, 0)
            })
            addView(texts, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))
            if (clip.isPinned) addView(ImageView(context).apply {
                setImageDrawable(ui.icon("ic_pin")); setColorFilter(pinTint)
                layoutParams = LayoutParams(ui.dp(15f), ui.dp(15f))
            })
            isClickable = true
            setOnClickListener { onClipSelected?.invoke(clip.text) }
            setOnLongClickListener { showClipMenu(it, clip); true }
        }
    }

    private fun ago(ts: Long): String {
        val now = System.currentTimeMillis()
        return if (now - ts < 60_000L) tr("Just now")
        else DateUtils.getRelativeTimeSpanString(ts, now, DateUtils.MINUTE_IN_MILLIS, DateUtils.FORMAT_ABBREV_RELATIVE).toString()
    }

    private fun showClipMenu(anchor: View, clip: ClipboardEntry) {
        val h = helper ?: return
        val loc = IntArray(2); anchor.getLocationInWindow(loc)
        val mine = IntArray(2); getLocationInWindow(mine)
        IOSContextMenu(context, theme)
            .item(if (clip.isPinned) tr("Unpin") else tr("Pin")) { h.pinClip(clip.id, !clip.isPinned); refreshClips() }
            .item("Copy") {
                if (clip.isImage) h.copyImageToClipboard(clip) else h.copyToClipboard(clip.text)
            }
            .item("Delete") { h.deleteClip(clip.id); refreshClips() }
            .show(this, (loc[0] - mine[0]).toFloat() + ui.dp(12f), (loc[1] - mine[1]).toFloat() + anchor.height / 2f, widthDp = 190)
    }
}
