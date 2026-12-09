package dev.tacet.debloater.core.uad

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
    }

    suspend fun fetchLatestUadJson(url: String = UAD_NG_RAW_URL): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val request = Request.Builder()
                    .url(url)
                    .get()
                    .build()

                okHttpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        error("HTTP ${response.code}: ${response.message}")
                    }
                    response.body.string()
                }
            }
        }
}
