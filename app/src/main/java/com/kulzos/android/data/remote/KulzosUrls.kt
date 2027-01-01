package com.kulzos.android.data.remote

import com.kulzos.android.domain.FeedKind
import com.kulzos.android.domain.TopicFilter
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

object KulzosUrls {
    const val BASE = "https://kulzos.com"
    const val USER_AGENT =
        "KulzosAndroid/0.1 (unofficial reader; +https://github.com/aktastarik/kulzos-android)"

    fun home(): String = "$BASE/"

    fun feed(kind: FeedKind, page: Int): String =
        "$BASE/json/canlilar.php?goster=${kind.query}&s=$page"

    fun authorTopics(nick: String, page: Int): String =
        "$BASE/json/canlilar.php?yazar=${enc(nick)}&s=$page"

    fun entrySearch(term: String, page: Int): String =
        "$BASE/json/canlilar.php?entry=${enc(term)}&s=$page"

    fun titleSearch(query: String): String =
        "$BASE/json/basliklar.php?q=${enc(query)}"

    fun authorSearch(query: String): String =
        "$BASE/json/yazarlar.php?a=${enc(query)}"

    fun topic(id: Int, slug: String?, page: Int, filter: TopicFilter): String {
        val slugPart = slug?.takeIf { it.isNotBlank() } ?: "-"
        val filterPart = filter.path?.let { "/$it" }.orEmpty()
        return if (page <= 1 && filter == TopicFilter.ALL) {
            "$BASE/$id/$slugPart/"
        } else if (page <= 1) {
            "$BASE/$id/$slugPart$filterPart/"
        } else {
            "$BASE/$id/$slugPart$filterPart/$page/"
        }
    }

    fun topicById(id: Int): String = "$BASE/$id/"

    fun entry(id: Int): String = "$BASE/entry/$id/"

    fun author(slug: String): String = "$BASE/yazar/${slug.trim('/')}/"

    fun resolve(term: String): String = "$BASE/ara/${encPath(term)}"

    fun absolute(href: String): String {
        val clean = cleanHref(href) ?: return BASE
        return when {
            clean.startsWith("http://") || clean.startsWith("https://") -> clean
            clean.startsWith("/") -> BASE + clean
            else -> "$BASE/$clean"
        }
    }

    fun cleanHref(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        return raw.substringBefore('"').substringBefore('\'').trim().ifBlank { null }
    }

    fun slugFromAuthorHref(href: String?): String? {
        val clean = cleanHref(href) ?: return null
        val marker = "/yazar/"
        val idx = clean.indexOf(marker)
        if (idx < 0) return null
        return clean.substring(idx + marker.length).trim('/').substringBefore('/').ifBlank { null }
    }

    fun nickToSlug(nick: String): String =
        nick.trim().lowercase()
            .replace('ı', 'i')
            .replace('İ', 'i')
            .replace('ş', 's')
            .replace('ğ', 'g')
            .replace('ü', 'u')
            .replace('ö', 'o')
            .replace('ç', 'c')
            .replace(Regex("[^a-z0-9]+"), "-")
            .trim('-')

    private fun enc(value: String): String =
        URLEncoder.encode(value, StandardCharsets.UTF_8.name())

    private fun encPath(value: String): String =
        URLEncoder.encode(value, StandardCharsets.UTF_8.name()).replace("+", "%20")
}
