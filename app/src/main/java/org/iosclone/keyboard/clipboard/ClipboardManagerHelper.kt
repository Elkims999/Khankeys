package org.iosclone.keyboard.clipboard

import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.util.Log
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import androidx.core.content.FileProvider
import androidx.core.view.inputmethod.EditorInfoCompat
import androidx.core.view.inputmethod.InputConnectionCompat
import androidx.core.view.inputmethod.InputContentInfoCompat
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.concurrent.Executors

class ClipboardManagerHelper(private val context: Context) {

    private val appContext = context.applicationContext
    private val clipboard = appContext.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    private val db = ClipboardDatabase(appContext)
    private val ioExecutor = Executors.newSingleThreadExecutor()

    var onNewClipAvailable: ((String) -> Unit)? = null
    var onNewImageClipAvailable: ((ClipboardEntry) -> Unit)? = null

    /** When false, copies are not saved to the history (quick paste still works). */
    var historyEnabled: () -> Boolean = { true }

    private var lastSuggestedText: String? = null
    private var lastSuggestedTime: Long = -1L
    private var lastSuggestedImagePath: String? = null
    private var lastSuggestedImageTime: Long = -1L

    private val clipListener = ClipboardManager.OnPrimaryClipChangedListener {
        checkCurrentClip(forceFresh = true)
    }

    fun startListening() {
        clipboard?.addPrimaryClipChangedListener(clipListener)
        checkCurrentClip(forceFresh = false)
    }

    /** Re-checks the system clipboard (e.g. when the keyboard opens) and offers newly copied text/images. */
    fun refreshCurrentClip() {
        checkCurrentClip(forceFresh = false)
    }

    fun stopListening() {
        clipboard?.removePrimaryClipChangedListener(clipListener)
    }

    fun shutdown() {
        stopListening()
        ioExecutor.shutdownNow()
    }

    fun getRecentClips(): List<ClipboardEntry> = db.getAllClips()

    fun hasAnyClips(): Boolean = db.hasAnyClips()

    fun pinClip(id: Long, isPinned: Boolean) {
        db.setPinned(id, isPinned)
    }

    fun deleteClip(id: Long) {
        db.deleteClip(id)
    }

    fun clearHistory() {
        db.clearAll()
    }

    fun copyToClipboard(text: String) {
        val clip = ClipData.newPlainText("Copied Text", text)
        clipboard?.setPrimaryClip(clip)
    }

    fun copyImageToClipboard(entry: ClipboardEntry): Boolean {
        val path = entry.imagePath ?: return false
        val file = File(path)
        if (!file.exists()) return false
        return try {
            val uri = FileProvider.getUriForFile(appContext, "${appContext.packageName}.fileprovider", file)
            val clip = ClipData.newUri(appContext.contentResolver, entry.text.ifBlank { "Image" }, uri)
            clipboard?.setPrimaryClip(clip)
            true
        } catch (e: Exception) {
            Log.e(TAG, "Error copying image to clipboard", e)
            false
        }
    }

    /** Commits a saved clipboard image/screenshot into the focused app using commitContent (zero storage permissions). */
    fun commitImageToEditor(ic: InputConnection?, editorInfo: EditorInfo?, entry: ClipboardEntry): Boolean {
        if (ic == null || editorInfo == null) return false
        val path = entry.imagePath ?: return false
        val file = File(path)
        if (!file.exists()) return false
        val mime = (entry.mimeType ?: guessMimeFromName(file.name)).lowercase()
        val accepted = EditorInfoCompat.getContentMimeTypes(editorInfo)
        val supportsImage = accepted.any { pattern ->
            val p = pattern.lowercase()
            p == "*/*" || p == "image/*" || p == mime ||
                (p.startsWith("image/") && mime == "image/png" && p == "image/png")
        }
        if (!supportsImage) return false
        return try {
            val contentUri = FileProvider.getUriForFile(appContext, "${appContext.packageName}.fileprovider", file)
            val desc = ClipDescription(entry.text.ifBlank { "Image" }, arrayOf(mime))
            val info = InputContentInfoCompat(contentUri, desc, null)
            InputConnectionCompat.commitContent(
                ic,
                editorInfo,
                info,
                InputConnectionCompat.INPUT_CONTENT_GRANT_READ_URI_PERMISSION,
                null
            )
        } catch (e: Exception) {
            Log.e(TAG, "Error committing image clip", e)
            false
        }
    }

    private fun checkCurrentClip(forceFresh: Boolean) {
        try {
            val clipData = clipboard?.primaryClip ?: return
            if (clipData.itemCount <= 0) return
            val description = clipboard.primaryClipDescription ?: return

            val isSensitive = if (Build.VERSION.SDK_INT >= 33) {
                description.extras?.getBoolean(ClipDescription.EXTRA_IS_SENSITIVE, false) == true
            } else false
            if (isSensitive) return

            val copiedAt = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                description.timestamp.takeIf { it > 0L }
            } else null
            val item = clipData.getItemAt(0) ?: return

            // 1. Check image / screenshot clips first (no broad storage permission required; uses granted clip URI).
            val uri = item.uri
            val uriMime = uri?.let { safeGetMimeType(it, description) }
            val hasImageMime = uriMime?.startsWith("image/") == true || hasImageDescription(description)
            if (uri != null && hasImageMime) {
                val label = description.label?.toString()?.takeIf { it.isNotBlank() }
                val mime = uriMime?.takeIf { it.startsWith("image/") } ?: firstImageMime(description) ?: "image/png"
                processImageClipAsync(uri, mime, label, copiedAt, forceFresh)
                return
            }

            // 2. Fallback to text clips.
            if (description.hasMimeType(ClipDescription.MIMETYPE_TEXT_PLAIN) ||
                description.hasMimeType(ClipDescription.MIMETYPE_TEXT_HTML) ||
                description.hasMimeType("text/*")
            ) {
                val text = item.coerceToText(appContext)?.toString()?.trim() ?: return
                if (text.isNotEmpty() && text.length <= MAX_CLIP_CHARS) {
                    val isNewClip = text != lastSuggestedText || (copiedAt != null && copiedAt != lastSuggestedTime)
                    if (isNewClip && historyEnabled()) {
                        db.addClip(text)
                    }
                    val age = copiedAt?.let { System.currentTimeMillis() - it } ?: 0L
                    val freshEnough = forceFresh || age in -5_000L..OFFER_FOR_MS
                    if (freshEnough && (forceFresh || isNewClip)) {
                        lastSuggestedText = text
                        lastSuggestedTime = copiedAt ?: System.currentTimeMillis()
                        onNewClipAvailable?.invoke(text)
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error checking primary clip", e)
        }
    }

    private fun processImageClipAsync(
        uri: Uri,
        mimeType: String,
        clipLabel: String?,
        copiedAt: Long?,
        forceFresh: Boolean
    ) {
        ioExecutor.execute {
            try {
                // Skip re-copying files that already live inside our own clipboard cache.
                val existingEntry = saveImageFromUri(uri, mimeType, clipLabel) ?: return@execute
                val isNewClip = existingEntry.imagePath != lastSuggestedImagePath ||
                    (copiedAt != null && copiedAt != lastSuggestedImageTime)
                val stored = if (historyEnabled() || isNewClip) {
                    if (historyEnabled()) {
                        existingEntry.imagePath?.let { path ->
                            db.addImageClip(existingEntry.text, path, existingEntry.mimeType ?: mimeType)
                        } ?: existingEntry
                    } else {
                        existingEntry
                    }
                } else {
                    existingEntry
                }
                val age = copiedAt?.let { System.currentTimeMillis() - it } ?: 0L
                val freshEnough = forceFresh || age in -5_000L..OFFER_FOR_MS
                if (freshEnough && (forceFresh || isNewClip)) {
                    lastSuggestedImagePath = stored.imagePath
                    lastSuggestedImageTime = copiedAt ?: System.currentTimeMillis()
                    onNewImageClipAvailable?.invoke(stored)
                }
            } catch (se: SecurityException) {
                Log.w(TAG, "No read access for image clip URI: $uri")
            } catch (e: Exception) {
                Log.e(TAG, "Error saving image clip", e)
            }
        }
    }

    private fun saveImageFromUri(uri: Uri, mimeType: String, clipLabel: String?): ClipboardEntry? {
        val dir = File(appContext.cacheDir, "clipboard_images").apply { mkdirs() }

        // Read bounded bytes from the temporary clip URI.
        val rawBytes = appContext.contentResolver.openInputStream(uri)?.use { stream ->
            val out = ByteArrayOutputStream()
            val buf = ByteArray(16 * 1024)
            var total = 0
            while (true) {
                val n = stream.read(buf)
                if (n <= 0) break
                total += n
                if (total > MAX_RAW_IMAGE_BYTES) return null
                out.write(buf, 0, n)
            }
            out.toByteArray()
        } ?: return null
        if (rawBytes.isEmpty()) return null

        val digest = MessageDigest.getInstance("SHA-256").digest(rawBytes)
        val hash = digest.take(12).joinToString("") { "%02x".format(it) }

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, bounds)
        val origW = bounds.outWidth
        val origH = bounds.outHeight
        if (origW <= 0 || origH <= 0) return null

        val normalizedMime = mimeType.lowercase()
        val keepRaw = normalizedMime == "image/gif" ||
            (origW <= MAX_IMAGE_DIM && origH <= MAX_IMAGE_DIM && rawBytes.size <= MAX_DIRECT_SAVE_BYTES &&
                normalizedMime in setOf("image/png", "image/jpeg", "image/webp"))

        val ext = when {
            keepRaw && normalizedMime == "image/gif" -> "gif"
            keepRaw && normalizedMime == "image/jpeg" -> "jpg"
            keepRaw && normalizedMime == "image/webp" -> "webp"
            normalizedMime == "image/jpeg" -> "jpg"
            else -> "png"
        }
        val outMime = when (ext) {
            "gif" -> "image/gif"
            "jpg" -> "image/jpeg"
            "webp" -> "image/webp"
            else -> "image/png"
        }
        val outFile = File(dir, "clip_$hash.$ext")

        if (!outFile.exists() || outFile.length() == 0L) {
            if (keepRaw) {
                FileOutputStream(outFile).use { it.write(rawBytes) }
            } else {
                var sample = 1
                while (maxOf(origW / sample, origH / sample) > MAX_IMAGE_DIM * 2) sample *= 2
                val opts = BitmapFactory.Options().apply { inSampleSize = sample }
                val decoded = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, opts) ?: return null
                val maxSide = maxOf(decoded.width, decoded.height)
                val finalBmp = if (maxSide > MAX_IMAGE_DIM) {
                    val scale = MAX_IMAGE_DIM.toFloat() / maxSide
                    val scaled = Bitmap.createScaledBitmap(
                        decoded,
                        (decoded.width * scale).toInt().coerceAtLeast(1),
                        (decoded.height * scale).toInt().coerceAtLeast(1),
                        true
                    )
                    if (scaled !== decoded) decoded.recycle()
                    scaled
                } else {
                    decoded
                }
                try {
                    FileOutputStream(outFile).use { fos ->
                        val fmt = if (ext == "jpg") Bitmap.CompressFormat.JPEG else Bitmap.CompressFormat.PNG
                        val quality = if (ext == "jpg") 90 else 100
                        finalBmp.compress(fmt, quality, fos)
                    }
                } finally {
                    finalBmp.recycle()
                }
            }
        }

        val hint = "${clipLabel.orEmpty()} ${uri.lastPathSegment.orEmpty()}".lowercase()
        val label = when {
            hint.contains("screenshot") || hint.contains("screen_shot") || hint.contains("scr_") -> "Screenshot"
            outMime == "image/gif" -> "GIF Image"
            else -> "Image"
        }
        val displayLabel = "$label · ${origW}×${origH}"
        return ClipboardEntry(
            id = 0,
            text = displayLabel,
            timestamp = System.currentTimeMillis(),
            isPinned = false,
            imagePath = outFile.absolutePath,
            mimeType = outMime
        )
    }

    private fun safeGetMimeType(uri: Uri, description: ClipDescription): String? {
        return try {
            appContext.contentResolver.getType(uri)
        } catch (_: Exception) {
            null
        } ?: firstImageMime(description)
    }

    private fun hasImageDescription(description: ClipDescription): Boolean {
        for (i in 0 until description.mimeTypeCount) {
            if (description.getMimeType(i).startsWith("image/", ignoreCase = true)) return true
        }
        return false
    }

    private fun firstImageMime(description: ClipDescription): String? {
        for (i in 0 until description.mimeTypeCount) {
            val m = description.getMimeType(i)
            if (m.startsWith("image/", ignoreCase = true)) return m
        }
        return null
    }

    private fun guessMimeFromName(name: String): String = when {
        name.endsWith(".jpg", true) || name.endsWith(".jpeg", true) -> "image/jpeg"
        name.endsWith(".webp", true) -> "image/webp"
        name.endsWith(".gif", true) -> "image/gif"
        else -> "image/png"
    }

    companion object {
        private const val TAG = "ClipboardManagerHelper"
        /** Longest copy kept in the history and offered for pasting. */
        const val MAX_CLIP_CHARS = 100_000
        /** How long after copying the bar offers to paste it. */
        const val OFFER_FOR_MS = 120_000L
        private const val MAX_RAW_IMAGE_BYTES = 18 * 1024 * 1024
        private const val MAX_DIRECT_SAVE_BYTES = 4 * 1024 * 1024
        private const val MAX_IMAGE_DIM = 1600
    }
}
