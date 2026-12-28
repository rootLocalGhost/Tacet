package com.rootlocalghost.tacet.core.uad

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.InetAddress
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Optional manual GitHub sync client for Universal Android Debloat definitions.
 * Never runs automatically on startup and sends zero telemetry.
 */
@Singleton
class UadRemoteSyncClient @Inject constructor(
    private val okHttpClient: OkHttpClient,
) {
    companion object {
        const val UAD_NG_RAW_URL =
            "https://raw.githubusercontent.com/Universal-Debloater-Alliance/universal-android-debloater-next-generation/main/resources/assets/uad_lists.json"
        private const val MAX_RESPONSE_BYTES = 10L * 1024L * 1024L // 10 MiB safety cap
    }

    suspend fun fetchLatestUadJson(url: String = UAD_NG_RAW_URL): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val parsedUrl = url.trim().toHttpUrlOrNull()
                    ?: error("Invalid URL format")
                require(parsedUrl.isHttps) {
                    "Only HTTPS URLs are allowed for remote definition lists"
                }
                val host = parsedUrl.host
                require(!isBlockedLocalHost(host)) {
                    "Local or private network URLs are not allowed"
                }

                val request = Request.Builder()
                    .url(parsedUrl)
                    .get()
                    .build()

                okHttpClient.newCall(request).execute().use { response ->
                    if (!response.request.url.isHttps) {
                        error("Redirect downgraded connection from HTTPS")
                    }
                    if (isBlockedLocalHost(response.request.url.host)) {
                        error("Redirect to local or private host is blocked")
                    }
                    if (!response.isSuccessful) {
                        error("HTTP ${response.code}: ${response.message}")
                    }
                    val body = response.body
                    val contentLength = body.contentLength()
                    if (contentLength > MAX_RESPONSE_BYTES) {
                        error("Remote JSON exceeds 10 MB size limit ($contentLength bytes)")
                    }
                    val source = body.source()
                    source.request(MAX_RESPONSE_BYTES + 1)
                    if (source.buffer.size > MAX_RESPONSE_BYTES) {
                        error("Remote JSON exceeds 10 MB size limit")
                    }
                    source.readUtf8()
                }
            }
        }

    internal fun isBlockedLocalHost(host: String): Boolean {
        val normalized = host.trim().lowercase()
        if (normalized == "localhost" || normalized.endsWith(".local")) {
            return true
        }
        val address = runCatching { InetAddress.getByName(normalized) }.getOrNull()
            ?: return false
        return address.isLoopbackAddress ||
            address.isAnyLocalAddress ||
            address.isLinkLocalAddress ||
            address.isSiteLocalAddress
    }
}
