package com.kulzos.android.data.auth

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.FormBody
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.Request

data class LoginRequestSpec(
    val url: String,
    val method: String,
    val form: Map<String, String>,
    val csrfHeader: String?,
)

sealed class LoginResult {
    data object Success : LoginResult()
    data class Failure(val message: String) : LoginResult()
}

object LoginProtocol {
    const val LOGIN_URL = "https://kulzos.com/inc/reglogin.php"
    const val LOGOUT_URL = "https://kulzos.com/inc/cikis.php"
    const val CSRF_HEADER = "X-Kulzos-Csrf"
    const val REGISTER_URL = "https://kulzos.com/kayit/"
    const val FORGOT_URL = "https://kulzos.com/"

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    fun buildLoginRequest(nick: String, password: String, remember: Boolean, csrfToken: String?): LoginRequestSpec {
        return LoginRequestSpec(
            url = LOGIN_URL,
            method = "POST",
            form = linkedMapOf(
                "islem" to "giris",
                "nick" to nick.trim(),
                "sifre" to password,
                "aciktut" to if (remember) "1" else "0",
            ),
            csrfHeader = csrfToken?.takeIf { it.isNotBlank() },
        )
    }

    fun toOkHttp(spec: LoginRequestSpec): Request {
        val body = FormBody.Builder().apply {
            spec.form.forEach { (key, value) -> add(key, value) }
        }.build()
        val builder = Request.Builder()
            .url(spec.url.toHttpUrl())
            .post(body)
            .header("Accept", "application/json, text/javascript, */*;q=0.8")
            .header("X-Requested-With", "XMLHttpRequest")
        spec.csrfHeader?.let { builder.header(CSRF_HEADER, it) }
        return builder.build()
    }

    fun parseLoginResponse(body: String): LoginResult {
        val trimmed = body.trim()
        if (trimmed.isEmpty()) return LoginResult.Failure("giriş başarısız")
        val element = runCatching { json.parseToJsonElement(trimmed) }.getOrNull()
        val value = (element as? JsonObject)?.get("return")?.jsonPrimitive?.contentOrNull
            ?: trimmed.trim('"')
        return if (value == "success") LoginResult.Success
        else LoginResult.Failure(value.ifBlank { "giriş başarısız" })
    }

    fun parseSessionNick(html: String): String? {
        val match = Regex("""var\s+sessionNick\s*=\s*"([^"]*)"""").find(html) ?: return null
        return match.groupValues[1].ifBlank { null }
    }
}

data class StoredCookie(
    val name: String,
    val value: String,
    val domain: String,
    val path: String,
    val expiresAt: Long?,
    val secure: Boolean,
    val httpOnly: Boolean,
)

object CookieCodec {
    fun encode(cookies: List<StoredCookie>): String =
        cookies.joinToString("\n") { cookie ->
            listOf(
                cookie.name,
                cookie.value,
                cookie.domain,
                cookie.path,
                cookie.expiresAt?.toString().orEmpty(),
                if (cookie.secure) "1" else "0",
                if (cookie.httpOnly) "1" else "0",
            ).joinToString("\t")
        }

    fun decode(raw: String): List<StoredCookie> {
        if (raw.isBlank()) return emptyList()
        return raw.lineSequence().mapNotNull { line ->
            val parts = line.split('\t')
            if (parts.size < 7 || parts[0].isBlank()) return@mapNotNull null
            StoredCookie(
                name = parts[0],
                value = parts[1],
                domain = parts[2],
                path = parts[3].ifBlank { "/" },
                expiresAt = parts[4].toLongOrNull(),
                secure = parts[5] == "1",
                httpOnly = parts[6] == "1",
            )
        }.toList()
    }

    fun fromSetCookie(header: String, fallbackDomain: String = "kulzos.com"): StoredCookie? {
        val pieces = header.split(';').map { it.trim() }.filter { it.isNotEmpty() }
        val first = pieces.firstOrNull() ?: return null
        val eq = first.indexOf('=')
        if (eq <= 0) return null
        var domain = fallbackDomain
        var path = "/"
        var expires: Long? = null
        var secure = false
        var httpOnly = false
        pieces.drop(1).forEach { part ->
            val key = part.substringBefore('=').trim().lowercase()
            val value = part.substringAfter('=', "").trim()
            when (key) {
                "domain" -> domain = value.removePrefix(".")
                "path" -> path = value.ifBlank { "/" }
                "max-age" -> expires = value.toLongOrNull()?.let { System.currentTimeMillis() + it * 1000 }
                "secure" -> secure = true
                "httponly" -> httpOnly = true
            }
        }
        return StoredCookie(first.substring(0, eq), first.substring(eq + 1), domain, path, expires, secure, httpOnly)
    }
}
