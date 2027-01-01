package com.kulzos.android.data.remote

import com.kulzos.android.domain.AuthorProfile
import com.kulzos.android.domain.AuthorSuggestion
import com.kulzos.android.domain.Entry
import com.kulzos.android.domain.EntrySpan
import com.kulzos.android.domain.FeedItem
import com.kulzos.android.domain.HomeAgendaItem
import com.kulzos.android.domain.HomeHighlight
import com.kulzos.android.domain.HomeSnapshot
import com.kulzos.android.domain.KulzosNotFoundException
import com.kulzos.android.domain.TitleSuggestion
import com.kulzos.android.domain.TopicPage
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import org.jsoup.Jsoup
import org.jsoup.nodes.Element
import org.jsoup.nodes.Node
import org.jsoup.nodes.TextNode

class KulzosParser(
    private val json: Json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    },
) {
    fun isNotFound(html: String): Boolean {
        val lower = html.lowercase()
        return lower.contains("dört yüz dört") || lower.contains("dort yuz dort")
    }

    fun parseFeed(body: String): List<FeedItem> {
        val array = parseArray(body)
        return array.mapNotNull { element ->
            val obj = element as? JsonObject ?: return@mapNotNull null
            val id = obj.int("id") ?: return@mapNotNull null
            val title = obj.str("baslik").orEmpty()
            val link = KulzosUrls.cleanHref(obj.str("link")).orEmpty()
            val isEntry = link.startsWith("/entry/")
            val topicId = if (isEntry) null else id
            FeedItem(
                id = id,
                title = title,
                author = obj.str("yazar"),
                link = link,
                todayCount = obj.int("bugun_girdi"),
                totalCount = obj.int("toplam_girdi"),
                hits = obj.int("hit"),
                info = obj.str("baslikbilgi")?.ifBlank { null },
                kind = obj.str("c"),
                isEntry = isEntry,
                topicId = topicId,
                slug = slugFromLink(link),
            )
        }
    }

    fun parseTitleSearch(body: String): List<TitleSuggestion> {
        return parseArray(body).mapNotNull { element ->
            val obj = element as? JsonObject ?: return@mapNotNull null
            val id = obj.int("id") ?: return@mapNotNull null
            TitleSuggestion(
                id = id,
                title = obj.str("baslik").orEmpty(),
                link = KulzosUrls.cleanHref(obj.str("link")).orEmpty(),
            )
        }
    }

    fun parseAuthorSearch(body: String): List<AuthorSuggestion> {
        return parseArray(body).mapNotNull { element ->
            val obj = element as? JsonObject ?: return@mapNotNull null
            val nick = obj.str("nick") ?: return@mapNotNull null
            val slug = KulzosUrls.slugFromAuthorHref(obj.str("link"))
                ?: KulzosUrls.nickToSlug(nick)
            AuthorSuggestion(
                id = obj.int("id") ?: 0,
                nick = nick,
                slug = slug,
            )
        }
    }

    fun parseTopicPage(html: String): TopicPage {
        if (isNotFound(html)) throw KulzosNotFoundException("başlık bulunamadı")
        val obj = extractDataToShow(html)
        val entriesJson = obj["entry_list"] as? JsonArray ?: JsonArray(emptyList())
        val topicId = obj.int("bid")
        val title = obj.str("baslik") ?: obj.str("baslikisim").orEmpty()
        val entries = entriesJson.mapNotNull { element ->
            val entryObj = element as? JsonObject ?: return@mapNotNull null
            parseEntry(entryObj, topicId, title)
        }
        return TopicPage(
            id = topicId ?: 0,
            title = title,
            coreLink = KulzosUrls.cleanHref(obj.str("core_link")).orEmpty(),
            totalEntries = obj.int("toplamentry") ?: entries.size,
            totalPages = (obj.int("toplamsayfa") ?: 1).coerceAtLeast(1),
            page = obj.int("sayy") ?: 1,
            hit = obj.int("hit"),
            entries = entries,
        )
    }

    fun parseHome(html: String): HomeSnapshot {
        if (isNotFound(html)) throw KulzosNotFoundException("ana sayfa bulunamadı")
        val doc = Jsoup.parse(html, KulzosUrls.BASE)
        val manset = doc.selectFirst("article.k-manset")
        val topicOfDay = manset?.let { article ->
            val titleLink = article.selectFirst("h1 a[bid], h1 a")
            val excerptLink = article.selectFirst("blockquote a")
            val authorLink = article.selectFirst("a.k-yazar")
            HomeHighlight(
                topicId = titleLink?.attr("bid")?.toIntOrNull(),
                topicTitle = titleLink?.text().orEmpty(),
                topicLink = KulzosUrls.cleanHref(titleLink?.attr("href")).orEmpty(),
                entryId = excerptLink?.attr("eid")?.toIntOrNull(),
                excerpt = excerptLink?.text().orEmpty(),
                author = authorLink?.text(),
                authorSlug = KulzosUrls.slugFromAuthorHref(authorLink?.attr("href")),
                score = article.selectFirst(".k-oy")?.text()?.trim()?.ifBlank { null },
            )
        }
        val gecmis = doc.selectFirst(".k-gecmis")
        val yearAgo = gecmis?.let { block ->
            val titleLink = block.selectFirst("a.k-gecmis-baslik, a[bid]")
            val excerptLink = block.selectFirst("blockquote a")
            val authorLink = block.selectFirst("a.k-yazar")
            HomeHighlight(
                topicId = titleLink?.attr("bid")?.toIntOrNull(),
                topicTitle = titleLink?.text().orEmpty(),
                topicLink = KulzosUrls.cleanHref(titleLink?.attr("href")).orEmpty(),
                entryId = excerptLink?.attr("eid")?.toIntOrNull(),
                excerpt = excerptLink?.text().orEmpty(),
                author = authorLink?.text(),
                authorSlug = KulzosUrls.slugFromAuthorHref(authorLink?.attr("href")),
                score = block.selectFirst(".k-oy")?.text()?.trim()?.ifBlank { null },
            )
        }
        val agenda = doc.select("ol.k-gundem > li").map { li ->
            val titleLink = li.selectFirst("a.k-gundem-baslik")
            val excerpt = li.selectFirst(".k-ozet a[eid], .k-ozet a[href^=/entry/]")
            val authorLink = li.selectFirst(".k-ozet a.k-yazar, a.k-yazar")
            HomeAgendaItem(
                rank = li.selectFirst(".k-sira")?.text()?.toIntOrNull(),
                topicId = titleLink?.attr("bid")?.toIntOrNull() ?: 0,
                title = titleLink?.text().orEmpty(),
                link = KulzosUrls.cleanHref(titleLink?.attr("href")).orEmpty(),
                authorCountLabel = li.selectFirst(".k-gundem-say")?.text(),
                author = authorLink?.text(),
                authorSlug = KulzosUrls.slugFromAuthorHref(authorLink?.attr("href")),
                entryId = excerpt?.attr("eid")?.toIntOrNull(),
                excerpt = excerpt?.text(),
            )
        }.filter { it.topicId != 0 && it.title.isNotBlank() }
        return HomeSnapshot(topicOfDay, yearAgo, agenda)
    }

    fun parseAuthor(html: String, slugHint: String): AuthorProfile {
        if (isNotFound(html)) throw KulzosNotFoundException("yazar bulunamadı")
        val doc = Jsoup.parse(html, KulzosUrls.BASE)
        val nameLink = doc.selectFirst(".k-profil-ad a, h1.k-profil-ad, .k-profil-ad")
        val nick = nameLink?.text()?.ifBlank { null } ?: slugHint
        val avatarStyle = doc.selectFirst(".k-avatar-buyuk, .k-avatar")?.attr("style").orEmpty()
        val avatar = Regex("""url\(['"]?([^'")]+)""").find(avatarStyle)?.groupValues?.getOrNull(1)
        val stats = doc.select("dl.k-profil-sayilar > div").mapNotNull { row ->
            val label = row.selectFirst("dt")?.text()?.trim().orEmpty()
            val value = row.selectFirst("dd")?.text()?.trim().orEmpty()
            if (label.isBlank()) null else label to value
        }
        val featuredArticle = doc.selectFirst("#genel article.k-manset, article.k-manset")
        val featured = featuredArticle?.let { article ->
            val titleLink = article.selectFirst("h2 a[bid], h1 a[bid], h2 a, h1 a")
            val excerptLink = article.selectFirst("blockquote a")
            HomeHighlight(
                topicId = titleLink?.attr("bid")?.toIntOrNull(),
                topicTitle = titleLink?.text().orEmpty(),
                topicLink = KulzosUrls.cleanHref(titleLink?.attr("href")).orEmpty(),
                entryId = excerptLink?.attr("eid")?.toIntOrNull(),
                excerpt = excerptLink?.text().orEmpty(),
                author = nick,
                authorSlug = slugHint,
                score = article.selectFirst(".k-oy[title=nays], .k-oy")?.text()?.trim(),
            )
        }
        val generation = doc.select(".k-profil-etiket span")
            .map { it.text().trim() }
            .firstOrNull { it.isNotBlank() && it != "yazar" && !it.contains("puan") }
        val score = doc.select(".k-profil-etiket span")
            .map { it.text().trim() }
            .firstOrNull { it.contains("puan") }
        val previous = doc.select(".k-eski-nick").map { it.text().trim() }.filter { it.isNotBlank() }
        return AuthorProfile(
            nick = nick,
            slug = slugHint,
            avatarUrl = avatar,
            generation = generation,
            scoreLabel = score,
            previousNicks = previous,
            stats = stats,
            featured = featured,
        )
    }

    fun parseEntryHtml(html: String): List<EntrySpan> {
        val body = Jsoup.parseBodyFragment(html, KulzosUrls.BASE).body()
        val spans = mutableListOf<EntrySpan>()
        fun walk(node: Node) {
            when (node) {
                is TextNode -> {
                    val text = node.text()
                    if (text.isNotEmpty()) spans += EntrySpan.Text(text)
                }
                is Element -> {
                    when (node.tagName().lowercase()) {
                        "br" -> spans += EntrySpan.Break()
                        "p", "div" -> {
                            node.childNodes().forEach(::walk)
                            spans += EntrySpan.Break()
                        }
                        "a" -> {
                            val href = KulzosUrls.cleanHref(node.attr("href")).orEmpty()
                            val label = node.text().ifBlank { href }
                            if (isExternal(href)) {
                                spans += EntrySpan.ExternalLink(label, href)
                            } else {
                                spans += EntrySpan.InternalLink(label, href)
                            }
                        }
                        else -> node.childNodes().forEach(::walk)
                    }
                }
            }
        }
        body.childNodes().forEach(::walk)
        return collapseBreaks(spans)
    }

    fun extractDataToShow(html: String): JsonObject {
        val marker = html.indexOf("datatoshow")
        if (marker < 0) throw KulzosNotFoundException("sayfa verisi yok")
        val brace = html.indexOf('{', marker)
        if (brace < 0) throw KulzosNotFoundException("sayfa verisi yok")
        val jsonText = extractJsonObject(html, brace)
        val element = json.parseToJsonElement(jsonText)
        return element as? JsonObject ?: throw KulzosNotFoundException("sayfa verisi okunamadı")
    }

    private fun parseEntry(obj: JsonObject, topicId: Int?, topicTitle: String?): Entry? {
        val id = obj.int("id") ?: return null
        val author = obj.str("yazar").orEmpty()
        val slug = obj.str("yazarLink")?.ifBlank { null } ?: KulzosUrls.nickToSlug(author)
        return Entry(
            id = id,
            author = author,
            authorSlug = slug,
            createdAtEpochSec = obj.long("tarih") ?: 0L,
            editedAtEpochSec = obj.long("edittarih")?.takeIf { it > 0 },
            html = obj.str("entry").orEmpty(),
            likes = obj.int("arti") ?: 0,
            dislikes = obj.int("eksi") ?: 0,
            favorites = obj.int("favori") ?: 0,
            commentCount = obj.int("yorumsayi") ?: 0,
            topicId = topicId,
            topicTitle = topicTitle,
        )
    }

    private fun parseArray(body: String): JsonArray {
        val trimmed = body.trim()
        if (trimmed.isEmpty()) return JsonArray(emptyList())
        if (isNotFound(trimmed) || trimmed.startsWith("<")) {
            throw KulzosNotFoundException("json beklenirken html geldi")
        }
        val element = json.parseToJsonElement(trimmed)
        return element as? JsonArray ?: JsonArray(emptyList())
    }

    private fun extractJsonObject(source: String, start: Int): String {
        var depth = 0
        var inString = false
        var escape = false
        for (i in start until source.length) {
            val c = source[i]
            if (inString) {
                when {
                    escape -> escape = false
                    c == '\\' -> escape = true
                    c == '"' -> inString = false
                }
                continue
            }
            when (c) {
                '"' -> inString = true
                '{' -> depth++
                '}' -> {
                    depth--
                    if (depth == 0) return source.substring(start, i + 1)
                }
            }
        }
        throw KulzosNotFoundException("json nesnesi kapanmadı")
    }

    private fun slugFromLink(link: String): String? {
        val parts = link.trim('/').split('/')
        if (parts.size >= 2 && parts[0].toIntOrNull() != null) return parts[1]
        return null
    }

    private fun isExternal(href: String): Boolean {
        if (href.startsWith("http://") || href.startsWith("https://")) {
            return !href.contains("kulzos.com")
        }
        return href.startsWith("/yonlen")
    }

    private fun collapseBreaks(spans: List<EntrySpan>): List<EntrySpan> {
        val out = mutableListOf<EntrySpan>()
        var pendingBreaks = 0
        for (span in spans) {
            if (span is EntrySpan.Break) {
                pendingBreaks++
            } else {
                if (pendingBreaks > 0 && out.isNotEmpty()) {
                    out += EntrySpan.Break(pendingBreaks.coerceAtMost(2))
                }
                pendingBreaks = 0
                out += span
            }
        }
        return out
    }
}

internal fun JsonObject.str(key: String): String? {
    val value = this[key] ?: return null
    if (value is JsonNull) return null
    return (value as? JsonPrimitive)?.contentOrNull ?: value.jsonPrimitive.contentOrNull
}

internal fun JsonObject.int(key: String): Int? = str(key)?.toIntOrNull()
    ?: str(key)?.toDoubleOrNull()?.toInt()

internal fun JsonObject.long(key: String): Long? = str(key)?.toLongOrNull()
    ?: str(key)?.toDoubleOrNull()?.toLong()

@Suppress("unused")
private fun JsonElement.unused() = Unit
