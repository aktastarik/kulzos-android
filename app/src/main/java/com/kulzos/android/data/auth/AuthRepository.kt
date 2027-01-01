package com.kulzos.android.data.auth

import com.kulzos.android.data.remote.KulzosUrls
import com.kulzos.android.data.remote.RateLimiter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthRepository @Inject constructor(
    private val client: OkHttpClient,
    private val session: SessionStore,
    private val rateLimiter: RateLimiter,
) {
    val sessionState = session.state

    suspend fun login(nick: String, password: String, remember: Boolean): LoginResult {
        rateLimiter.acquire()
        return withContext(Dispatchers.IO) {
            harvestCsrf()
            val spec = LoginProtocol.buildLoginRequest(nick, password, remember, session.csrfToken)
            client.newCall(LoginProtocol.toOkHttp(spec)).execute().use { response ->
                session.updateCsrf(response.header(LoginProtocol.CSRF_HEADER))
                val body = response.body?.string().orEmpty()
                when (val result = LoginProtocol.parseLoginResponse(body)) {
                    LoginResult.Success -> {
                        val resolved = resolveNick(nick)
                        session.markLoggedIn(resolved, remember)
                        result
                    }
                    is LoginResult.Failure -> result
                }
            }
        }
    }

    suspend fun logout() {
        rateLimiter.acquire()
        withContext(Dispatchers.IO) {
            runCatching {
                val request = Request.Builder().url(LoginProtocol.LOGOUT_URL).get().build()
                client.newCall(request).execute().close()
            }
            session.clear()
        }
    }

    private fun harvestCsrf() {
        if (session.csrfToken.isNotBlank()) return
        val request = Request.Builder()
            .url(KulzosUrls.home())
            .get()
            .header("User-Agent", KulzosUrls.USER_AGENT)
            .build()
        client.newCall(request).execute().use { response ->
            session.updateCsrf(response.header(LoginProtocol.CSRF_HEADER))
            response.body?.close()
        }
    }

    private fun resolveNick(fallback: String): String {
        val request = Request.Builder().url(KulzosUrls.home()).get().build()
        return client.newCall(request).execute().use { response ->
            session.updateCsrf(response.header(LoginProtocol.CSRF_HEADER))
            val html = response.body?.string().orEmpty()
            LoginProtocol.parseSessionNick(html) ?: fallback.trim()
        }
    }
}
