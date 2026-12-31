package com.kulzos.android.data.remote

import java.net.URLDecoder
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

object KulzosUrls {
    const val BASE = "https://kulzos.com"
    const val USER_AGENT =
        "KulzosAndroid/0.1 (unofficial reader; +https://github.com/aktastarik/kulzos-android)"

    fun feed(filter: String, page: Int): String =
        "$BASE/json/canlilar.php?goster=${enc(filter)}&s=$page"

    fun authorTopics(nick: String, page: Int): String =
        "$BASE/json/canlilar.php?yazar=${enc(nick)}&s=$page"

    fun titleSearch(query: String): String =
        "$BASE/json/basliklar.php?q=${enc(query)}"

    fun authorSearch(query: String): String =
        "$BASE/json/yazarlar.php?a=${enc(query)}"

    fun entrySearch(query: String, page: Int): String =
        "$BASE/json/canlilar.php?entry=${enc(query)}&s=$page"

    fun topic(topicId: Int, slug: String, page: Int = 1): String {
        val cleanSlug = slug.trim('/').ifBlank { "baslik" }
        return if (page <= 1) "$BASE/$topicId/$cleanSlug/" else "$BASE/$topicId/$cleanSlug/$page/"
    }

    fun topicToday(topicId: Int, slug: String): String =
        "$BASE/$topicId/${slug.trim('/')}/bugun/"

    fun entry(entryId: Int): String = "$BASE/entry/$entryId/"

    fun author(slug: String): String = "$BASE/yazar/${slug.trim('/')}/"

    fun resolve(term: String): String = "$BASE/ara/${encPath(term)}"

    fun home(): String = "$BASE/"

    fun absolute(pathOrUrl: String): String {
        val cleaned = sanitizeUrl(pathOrUrl)
        return when {
            cleaned.startsWith("http://") || cleaned.startsWith("https://") -> cleaned
            cleaned.startsWith("//") -> "https:$cleaned"
            cleaned.startsWith("/") -> BASE + cleaned
            else -> "$BASE/$cleaned"
        }
    }

    fun sanitizeUrl(raw: String?): String {
        if (raw.isNullOrBlank()) return ""
        var value = raw.trim()
        val quote = value.indexOf('"')
        if (quote >= 0) value = value.substring(0, quote)
        val space = value.indexOf(' ')
        if (space >= 0) value = value.substring(0, space)
        return value.trim()
    }

    fun parseLink(raw: String?): KulzosLink {
        val value = sanitizeUrl(raw)
        if (value.isBlank()) return KulzosLink.Unknown
        val absolute = absolute(value)
        val uri = runCatching { java.net.URI(absolute) }.getOrNull() ?: return KulzosLink.Unknown
        val host = uri.host.orEmpty()
        if (host.isNotBlank() && host != "kulzos.com" && host != "www.kulzos.com") {
            return KulzosLink.External(absolute)
        }
        val path = uri.path.orEmpty().trim('/')
        if (path.isBlank()) return KulzosLink.Unknown
        val parts = path.split('/')
        return when {
            parts[0] == "entry" && parts.size >= 2 -> {
                parts[1].toIntOrNull()?.let { KulzosLink.EntryLink(it) } ?: KulzosLink.Unknown
            }
            parts[0] == "yazar" && parts.size >= 2 -> KulzosLink.Author(parts[1])
            parts[0] == "ara" && parts.size >= 2 -> {
                val term = decode(parts.drop(1).joinToString("/")).replace("--", " ")
                KulzosLink.Search(term)
            }
            parts[0] == "yonlen" -> {
                val target = uri.query.orEmpty()
                    .split('&')
                    .firstOrNull { it.startsWith("u=") }
                    ?.removePrefix("u=")
                    ?.let { decode(it) }
                if (target.isNullOrBlank()) KulzosLink.Unknown else KulzosLink.External(target)
            }
            parts[0].toIntOrNull() != null -> {
                val id = parts[0].toInt()
                val slug = parts.getOrNull(1).orEmpty()
                val third = parts.getOrNull(2)
                val page = third?.toIntOrNull()
                val filter = third?.takeIf { page == null }
                KulzosLink.Topic(id, slug, page, filter)
            }
            else -> KulzosLink.External(absolute)
        }
    }

    fun slugFromAuthorLink(link: String?, nick: String?): String {
        val parsed = parseLink(link)
        if (parsed is KulzosLink.Author) return parsed.slug
        return nick.orEmpty().trim().lowercase().replace(' ', '-')
    }

    private fun enc(value: String): String =
        URLEncoder.encode(value, StandardCharsets.UTF_8.name())

    private fun encPath(value: String): String =
        URLEncoder.encode(value, StandardCharsets.UTF_8.name()).replace("+", "%20")

    private fun decode(value: String): String =
        URLDecoder.decode(value, StandardCharsets.UTF_8.name())
}
