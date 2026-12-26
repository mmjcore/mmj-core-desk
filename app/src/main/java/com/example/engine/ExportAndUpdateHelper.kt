package com.example.engine

import android.content.Context
import android.content.Intent
import android.print.PrintAttributes
import android.print.PrintManager
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.net.URI
import java.util.Locale
import java.util.concurrent.TimeUnit

data class ReleaseCheckResult(
    val currentVersion: String,
    val latestVersion: String,
    val releaseName: String,
    val releaseNotes: String,
    val downloadUrl: String?,
    val htmlUrl: String?,
    val hasUpdate: Boolean,
    val error: String? = null,
)

object ExportAndUpdateHelper {
    private val REPO_SEGMENT_REGEX = Regex("^[A-Za-z0-9_.-]{1,100}$")
    private val HTML_TAG_REGEX = Regex("<[^>]*>")
    private val CONTROL_CHARS_REGEX = Regex("[\\x00-\\x08\\x0B\\x0C\\x0E-\\x1F\\x7F]")
    private val ALLOWED_RELEASE_HOSTS = setOf("github.com", "objects.githubusercontent.com")

    private val httpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .followRedirects(false)
            .followSslRedirects(false)
            .build()
    }

    fun isAllowedGitHubDownloadUrl(rawUrl: String?): Boolean {
        if (rawUrl.isNullOrBlank()) return false
        return runCatching {
            val uri = URI(rawUrl.trim())
            val scheme = uri.scheme?.lowercase(Locale.US) ?: return false
            val host = uri.host?.lowercase(Locale.US) ?: return false
            scheme == "https" &&
                uri.userInfo == null &&
                uri.port == -1 &&
                host in ALLOWED_RELEASE_HOSTS
        }.getOrDefault(false)
    }

    fun sanitizePlainText(raw: String, maxLen: Int = 600): String {
        return raw
            .replace(HTML_TAG_REGEX, "")
            .replace(CONTROL_CHARS_REGEX, "")
            .trim()
            .take(maxLen)
    }

    fun shareExportFile(
        context: Context,
        fileName: String,
        mimeType: String,
        content: String,
    ): Result<Unit> = runCatching {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val baseName = fileName
            .replace(Regex("[^a-zA-Z0-9._-]"), "_")
            .trimStart('.')
            .ifBlank { "export.txt" }
            .take(120)
        val file = File(dir, baseName)
        require(file.canonicalPath.startsWith(dir.canonicalPath + File.separator)) {
            "Invalid export file destination."
        }
        file.writeText(content, Charsets.UTF_8)
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, baseName)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, "Export $baseName").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    fun printHtmlDocument(context: Context, jobTitle: String, html: String) {
        val safeTitle = sanitizePlainText(jobTitle, maxLen = 80).ifBlank { "Document" }
        val webView = WebView(context).apply {
            settings.javaScriptEnabled = false
            settings.allowFileAccess = false
            settings.allowContentAccess = false
            settings.domStorageEnabled = false
        }
        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(
                view: WebView?,
                request: WebResourceRequest?,
            ): Boolean = true // Block all navigation inside print WebView.

            override fun onPageFinished(view: WebView?, url: String?) {
                val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
                val adapter = webView.createPrintDocumentAdapter(safeTitle)
                printManager.print(safeTitle, adapter, PrintAttributes.Builder().build())
            }
        }
        webView.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
    }

    suspend fun checkGitHubRelease(
        owner: String,
        repo: String,
        currentVersion: String,
    ): ReleaseCheckResult = withContext(Dispatchers.IO) {
        val cleanOwner = owner.trim()
        val cleanRepo = repo.trim()
        val validOwner = REPO_SEGMENT_REGEX.matches(cleanOwner) && !cleanOwner.contains("..")
        val validRepo = REPO_SEGMENT_REGEX.matches(cleanRepo) && !cleanRepo.contains("..")
        if (!validOwner || !validRepo) {
            return@withContext ReleaseCheckResult(
                currentVersion = currentVersion,
                latestVersion = "",
                releaseName = "",
                releaseNotes = "",
                downloadUrl = null,
                htmlUrl = null,
                hasUpdate = false,
                error = "Configure a valid GitHub repository owner and name."
            )
        }
        try {
            val url = "https://api.github.com/repos/$cleanOwner/$cleanRepo/releases/latest"
            val req = Request.Builder()
                .url(url)
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "MMJ-Core-Desk-27")
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    val hint = when (resp.code) {
                        404 -> "No published GitHub release found for $cleanOwner/$cleanRepo yet."
                        403 -> "GitHub API rate limit reached. Try again later."
                        else -> "GitHub returned HTTP ${resp.code}."
                    }
                    return@withContext ReleaseCheckResult(
                        currentVersion = currentVersion,
                        latestVersion = "",
                        releaseName = "",
                        releaseNotes = "",
                        downloadUrl = null,
                        htmlUrl = null,
                        hasUpdate = false,
                        error = hint
                    )
                }
                val body = resp.body?.string().orEmpty().take(256_000)
                val json = JSONObject(body)
                val tag = sanitizePlainText(json.optString("tag_name", currentVersion), 40)
                val name = sanitizePlainText(json.optString("name", tag), 80)
                val notes = sanitizePlainText(json.optString("body", "No release notes provided."), 500)
                val rawHtmlUrl = json.optString("html_url").takeIf { it.isNotBlank() }
                val safeHtmlUrl = rawHtmlUrl?.takeIf { isAllowedGitHubDownloadUrl(it) }

                var safeApkUrl: String? = null
                val assets = json.optJSONArray("assets")
                if (assets != null) {
                    for (i in 0 until assets.length()) {
                        val a = assets.optJSONObject(i) ?: continue
                        val assetName = a.optString("name")
                        if (assetName.endsWith(".apk", ignoreCase = true)) {
                            val candidate = a.optString("browser_download_url")
                            if (isAllowedGitHubDownloadUrl(candidate)) {
                                safeApkUrl = candidate.trim()
                                break
                            }
                        }
                    }
                }
                ReleaseCheckResult(
                    currentVersion = currentVersion,
                    latestVersion = tag,
                    releaseName = name,
                    releaseNotes = notes,
                    downloadUrl = safeApkUrl ?: safeHtmlUrl,
                    htmlUrl = safeHtmlUrl,
                    hasUpdate = isNewerVersion(tag, currentVersion),
                )
            }
        } catch (e: Exception) {
            ReleaseCheckResult(
                currentVersion = currentVersion,
                latestVersion = "",
                releaseName = "",
                releaseNotes = "",
                downloadUrl = null,
                htmlUrl = null,
                hasUpdate = false,
                error = "Unable to reach GitHub Releases API right now."
            )
        }
    }

    private fun isNewerVersion(latestRaw: String, currentRaw: String): Boolean {
        val latest = latestRaw.removePrefix("v").removePrefix("V").split(".").map { it.toIntOrNull() ?: 0 }
        val current = currentRaw.removePrefix("v").removePrefix("V").split(".").map { it.toIntOrNull() ?: 0 }
        val maxLen = maxOf(latest.size, current.size)
        for (i in 0 until maxLen) {
            val l = latest.getOrElse(i) { 0 }
            val c = current.getOrElse(i) { 0 }
            if (l != c) return l > c
        }
        return false
    }
}
