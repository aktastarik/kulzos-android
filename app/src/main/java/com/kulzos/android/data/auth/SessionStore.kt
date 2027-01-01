package com.kulzos.android.data.auth

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl
import javax.inject.Inject
import javax.inject.Singleton

data class SessionState(
    val nick: String? = null,
    val loggedIn: Boolean = false,
)

@Singleton
class SessionStore @Inject constructor(
    @ApplicationContext context: Context,
) : CookieJar {
    private val prefs: SharedPreferences
    private val memory = mutableListOf<StoredCookie>()
    private val _state = MutableStateFlow(SessionState())
    val state: StateFlow<SessionState> = _state.asStateFlow()

    @Volatile
    var csrfToken: String = ""
        private set

    @Volatile
    private var persistCookies: Boolean = false

    init {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        prefs = EncryptedSharedPreferences.create(
            context,
            "kulzos_session",
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
        )
        persistCookies = prefs.getBoolean(KEY_REMEMBER, false)
        if (persistCookies) {
            memory += CookieCodec.decode(prefs.getString(KEY_COOKIES, "").orEmpty())
        }
        val nick = prefs.getString(KEY_NICK, null)
        if (!nick.isNullOrBlank() && memory.isNotEmpty()) {
            _state.value = SessionState(nick = nick, loggedIn = true)
        }
    }

    fun rememberPreference(): Boolean = persistCookies

    fun updateCsrf(token: String?) {
        if (!token.isNullOrBlank()) csrfToken = token
    }

    fun markLoggedIn(nick: String, remember: Boolean) {
        persistCookies = remember
        _state.value = SessionState(nick = nick, loggedIn = true)
        prefs.edit()
            .putBoolean(KEY_REMEMBER, remember)
            .putString(KEY_NICK, nick)
            .apply()
        persistIfNeeded()
    }

    fun clear() {
        memory.clear()
        csrfToken = ""
        persistCookies = false
        _state.value = SessionState()
        prefs.edit().clear().apply()
    }

    @Synchronized
    override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
        cookies.forEach { cookie ->
            memory.removeAll { it.name == cookie.name && it.domain == cookie.domain }
            if (cookie.expiresAt > System.currentTimeMillis()) {
                memory += StoredCookie(
                    name = cookie.name,
                    value = cookie.value,
                    domain = cookie.domain,
                    path = cookie.path,
                    expiresAt = cookie.expiresAt,
                    secure = cookie.secure,
                    httpOnly = cookie.httpOnly,
                )
            }
        }
        persistIfNeeded()
    }

    @Synchronized
    override fun loadForRequest(url: HttpUrl): List<Cookie> {
        val now = System.currentTimeMillis()
        memory.removeAll { cookie -> cookie.expiresAt != null && cookie.expiresAt < now }
        return memory.filter { cookie ->
            url.host.endsWith(cookie.domain.removePrefix(".")) && url.encodedPath.startsWith(cookie.path.ifBlank { "/" })
        }.mapNotNull { stored ->
            Cookie.Builder()
                .name(stored.name)
                .value(stored.value)
                .domain(stored.domain)
                .path(stored.path.ifBlank { "/" })
                .apply {
                    stored.expiresAt?.let { expiresAt(it) }
                    if (stored.secure) secure()
                    if (stored.httpOnly) httpOnly()
                }
                .build()
        }
    }

    @Synchronized
    fun snapshot(): List<StoredCookie> = memory.toList()

    @Synchronized
    fun restore(cookies: List<StoredCookie>) {
        memory.clear()
        memory += cookies
    }

    private fun persistIfNeeded() {
        if (!persistCookies) {
            prefs.edit().remove(KEY_COOKIES).apply()
            return
        }
        prefs.edit().putString(KEY_COOKIES, CookieCodec.encode(memory)).apply()
    }

    companion object {
        private const val KEY_COOKIES = "cookies"
        private const val KEY_NICK = "nick"
        private const val KEY_REMEMBER = "remember"
    }
}
