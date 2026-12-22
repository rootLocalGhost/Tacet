package com.rootlocalghost.tacet.core.uad

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Optional manual GitHub sync client for Universal Android Debloat definitions.
 * Never runs automatically on startup and transmits zero telemetry.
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
                val trimmed = url.trim()
                require(trimmed.startsWith("https://", ignoreCase = true)) {
                    "Only HTTPS URLs are permitted for remote definition lists"
                }

                val request = Request.Builder()
                    .url(trimmed)
                    .get()
                    .build()

                okHttpClient.newCall(request).execute().use { response ->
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
}
