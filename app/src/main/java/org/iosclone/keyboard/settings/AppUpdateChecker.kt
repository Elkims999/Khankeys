package org.iosclone.keyboard.settings

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/**
 * Update checker for KhanKeys.
 *
 * No external repository link is configured in this release — update checks report
 * that the app is up to date until a new release link is added in a future version.
 */
object AppUpdateChecker {

    private const val TAG = "AppUpdateChecker"

    /** The debug build (separate app, ".debug"): it checks only debug APKs. */
    fun isDebugBuild(context: Context): Boolean = context.packageName.endsWith(".debug")

    /** Empty until a new release page link is added in the next version. */
    const val RELEASES_PAGE_URL = ""

    data class UpdateInfo(
        val hasUpdate: Boolean,
        val latestVersion: String,
        val releaseNotes: String,
        val apkDownloadUrl: String?,
        /** Size of the APK for this phone, in bytes (0 = unknown). */
        val apkSizeBytes: Long = 0
    )

    /** Installed versionName, e.g. "1.6.3". */
    fun currentVersionName(context: Context): String = try {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "0"
    } catch (_: Exception) {
        "0"
    }

    /** Tests: answers [check] instead of the default offline response. */
    @Volatile var checkForTest: ((String) -> UpdateInfo)? = null

    fun check(
        currentVersion: String,
        onResult: (UpdateInfo) -> Unit,
        onError: (String) -> Unit,
        debug: Boolean = false
    ) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val info = checkForTest?.invoke(currentVersion) ?: checkBlocking(currentVersion, debug)
                withContext(Dispatchers.Main) { onResult(info) }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    onError(e.message ?: "Unable to check for updates")
                }
            }
        }
    }

    /** Synchronous check; reports up to date while no release link is configured. */
    fun checkBlocking(currentVersion: String, debug: Boolean = false): UpdateInfo = UpdateInfo(
        hasUpdate = false,
        latestVersion = "v$currentVersion",
        releaseNotes = "KhanKeys is up to date.",
        apkDownloadUrl = null,
        apkSizeBytes = 0L
    )

    fun parseDebugReleases(json: String, currentVersion: String): UpdateInfo {
        val arr = JSONArray(json)
        for (i in 0 until arr.length()) {
            val rel = arr.getJSONObject(i)
            if (rel.optBoolean("draft")) continue
            val info = parseRelease(rel.toString(), currentVersion, debug = true)
            if (info.apkDownloadUrl != null) return info
        }
        return UpdateInfo(
            hasUpdate = false,
            latestVersion = "v$currentVersion",
            releaseNotes = "",
            apkDownloadUrl = null,
            apkSizeBytes = 0L
        )
    }

    fun parseRelease(json: String, currentVersion: String, debug: Boolean = false): UpdateInfo {
        val obj = JSONObject(json)
        val tagName = obj.optString("tag_name", "").trim()
        val cleanTag = tagName.removePrefix("v").trim()
        val body = obj.optString("body", "").ifBlank { "Bug fixes and performance enhancements." }

        val list = ArrayList<Pair<String, String>>()
        val sizes = HashMap<String, Long>()
        val assets = obj.optJSONArray("assets")
        if (assets != null) for (i in 0 until assets.length()) {
            val asset = assets.getJSONObject(i)
            val url = asset.optString("browser_download_url", "").ifBlank { null } ?: continue
            list += asset.optString("name", "") to url
            sizes[url] = asset.optLong("size", 0L)
        }
        val picked = pickApk(list, Build.SUPPORTED_ABIS ?: emptyArray(), debug)
        return UpdateInfo(
            hasUpdate = compareVersions(cleanTag, currentVersion) > 0,
            latestVersion = if (tagName.isNotEmpty()) tagName else "v$cleanTag",
            releaseNotes = body,
            apkDownloadUrl = picked,
            apkSizeBytes = picked?.let { sizes[it] } ?: 0L
        )
    }

    /**
     * Picks the best APK asset for the device CPU ABI and build type.
     */
    fun pickApk(assets: List<Pair<String, String>>, abis: Array<String>, debug: Boolean = false): String? {
        val all = assets.filter { it.first.endsWith(".apk", ignoreCase = true) }
        val apks = all.filter { it.first.contains("debug", ignoreCase = true) == debug }
        val tag = when {
            abis.any { it == "arm64-v8a" } -> "arm64"
            abis.any { it.startsWith("armeabi") } -> "armv7"
            else -> null
        }
        val tagged = { n: String -> n.contains("arm64", true) || n.contains("armv7", true) }
        return (tag?.let { t -> apks.firstOrNull { it.first.contains(t, ignoreCase = true) } }
            ?: apks.firstOrNull { !tagged(it.first) }
            ?: apks.firstOrNull { it.first.contains("armv7", true) && tag == null }
            ?: apks.firstOrNull())?.second
    }

    fun openInBrowser(context: Context, url: String) {
        if (url.isBlank()) return
        try {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        } catch (e: Exception) {
            Log.e(TAG, "Failed to open browser", e)
        }
    }

    fun compareVersions(v1: String, v2: String): Int {
        val parts1 = v1.split(".").mapNotNull { it.takeWhile(Char::isDigit).toIntOrNull() }
        val parts2 = v2.split(".").mapNotNull { it.takeWhile(Char::isDigit).toIntOrNull() }
        val length = maxOf(parts1.size, parts2.size)
        for (i in 0 until length) {
            val num1 = parts1.getOrElse(i) { 0 }
            val num2 = parts2.getOrElse(i) { 0 }
            if (num1 != num2) return num1.compareTo(num2)
        }
        return 0
    }
}
