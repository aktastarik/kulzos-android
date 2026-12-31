package com.kulzos.android.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException

class KulzosRemoteDataSource(
    private val client: OkHttpClient,
    private val rateLimiter: RateLimiter,
) {
    suspend fun get(url: String): String = rateLimiter.withPermit {
        withContext(Dispatchers.IO) {
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", KulzosUrls.USER_AGENT)
                .header("Accept", "text/html,application/json;q=0.9,*/*;q=0.8")
                .header("Accept-Language", "tr-TR,tr;q=0.9")
                .get()
                .build()
            client.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (response.code == 404 || KulzosParser.isNotFound(body)) {
                    throw KulzosNotFoundException("Bulunamadı: $url")
                }
                if (response.code == 429 || response.code == 403) {
                    throw IOException("Site geçici olarak isteği reddetti (${response.code})")
                }
                if (!response.isSuccessful) {
                    throw IOException("HTTP ${response.code} for $url")
                }
                body
            }
        }
    }
}
