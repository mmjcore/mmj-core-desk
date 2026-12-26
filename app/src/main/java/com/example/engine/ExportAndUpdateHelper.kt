package com.example.engine

import android.content.Context
import android.content.Intent
import android.print.PrintAttributes
import android.print.PrintManager
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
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
    private val httpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .build()
    }

    fun shareExportFile(
        context: Context,
        fileName: String,
        mimeType: String,
        content: String,
    ): Result<Unit> = runCatching {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val safeName = fileName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val file = File(dir, safeName)
        file.writeText(content, Charsets.UTF_8)
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, safeName)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, "Export $safeName").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    fun printHtmlDocument(context: Context, jobTitle: String, html: String) {
        val webView = WebView(context)
        webView.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView?, url: String?) {
                val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
                val adapter = webView.createPrintDocumentAdapter(jobTitle)
                printManager.print(jobTitle, adapter, PrintAttributes.Builder().build())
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
        if (cleanOwner.isEmpty() || cleanRepo.isEmpty()) {
            return@withContext ReleaseCheckResult(
                currentVersion = currentVersion,
                latestVersion = currentVersion,
                releaseName = "",
                releaseNotes = "",
                downloadUrl = null,
                htmlUrl = null,
                hasUpdate = false,
                error = "Configure a valid GitHub repository owner and name first."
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
                val body = resp.body?.string().orEmpty()
                val json = JSONObject(body)
                val tag = json.optString("tag_name", currentVersion)
                val name = json.optString("name", tag)
                val notes = json.optString("body", "No release notes provided.")
                val htmlUrl = json.optString("html_url").takeIf { it.isNotBlank() }
                var apkUrl: String? = null
                val assets = json.optJSONArray("assets")
                if (assets != null) {
                    for (i in 0 until assets.length()) {
                        val a = assets.getJSONObject(i)
                        val assetName = a.optString("name")
                        if (assetName.endsWith(".apk", ignoreCase = true)) {
                            apkUrl = a.optString("browser_download_url").takeIf { it.isNotBlank() }
                            break
                        }
                    }
                }
                ReleaseCheckResult(
                    currentVersion = currentVersion,
                    latestVersion = tag,
                    releaseName = name,
                    releaseNotes = notes,
                    downloadUrl = apkUrl ?: htmlUrl,
                    htmlUrl = htmlUrl,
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
                error = "Unable to reach GitHub Releases API: ${e.localizedMessage ?: "Offline"}"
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
