package com.example.util

import com.example.data.model.BarberCatalog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class WebAppUpdateInfo(
    val versionCode: Long = 0L,
    val versionName: String = "",
    val apkUrl: String = BarberCatalog.APK_DOWNLOAD_URL,
    val webAppUrl: String = BarberCatalog.WEB_APP_URL,
    val releaseNotes: String = "",
    val checkedSuccessfully: Boolean = false
)

object WebAppUpdateChecker {
    suspend fun fetchLatestManifest(baseWebUrl: String? = null): WebAppUpdateInfo = withContext(Dispatchers.IO) {
        val candidateUrls = buildList {
            val cleanBase = baseWebUrl?.trim()?.trimEnd('/')
            if (!cleanBase.isNullOrBlank() && cleanBase.startsWith("http", ignoreCase = true)) {
                add("$cleanBase/version.json?t=${System.currentTimeMillis()}")
            }
            add("${BarberCatalog.VERSION_MANIFEST_URL}?t=${System.currentTimeMillis()}")
        }.distinct()

        for (manifestUrl in candidateUrls) {
            var connection: HttpURLConnection? = null
            try {
                connection = (URL(manifestUrl).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 6000
                    readTimeout = 6000
                    useCaches = false
                    setRequestProperty("Cache-Control", "no-cache")
                    setRequestProperty("Accept", "application/json")
                }
                if (connection.responseCode in 200..299) {
                    val body = connection.inputStream.bufferedReader().use { it.readText() }
                    val json = JSONObject(body)
                    val versionCode = json.optLong("versionCode", 0L)
                    val versionName = json.optString("versionName", "").trim()
                    val apkUrl = BarberCatalog.resolveDirectApkUrl(json.optString("apkUrl", ""))
                    val webAppUrl = json.optString("webAppUrl", BarberCatalog.WEB_APP_URL)
                        .trim()
                        .ifEmpty { BarberCatalog.WEB_APP_URL }
                    val notes = json.optString("releaseNotes", "").trim()
                    if (versionCode > 0L) {
                        return@withContext WebAppUpdateInfo(
                            versionCode = versionCode,
                            versionName = versionName,
                            apkUrl = apkUrl,
                            webAppUrl = webAppUrl,
                            releaseNotes = notes,
                            checkedSuccessfully = true
                        )
                    }
                }
            } catch (_: Exception) {
                // Fall back cleanly to next candidate or offline state
            } finally {
                connection?.disconnect()
            }
        }
        WebAppUpdateInfo(checkedSuccessfully = false)
    }
}
