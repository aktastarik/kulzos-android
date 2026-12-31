package com.kulzos.android.data.remote

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element

object KulzosParser {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    fun isNotFound(html: String): Boolean {
        if (html.contains("dört yüz dört")) return true
        val doc = Jsoup.parse(html)
        return doc.selectFirst(".n404-content") != null
    }

    fun parseFeed(body: String): List<FeedItem> {
        val root = parseJson(body)
        val array = root as? JsonArray ?: throw KulzosParseException("Akış JSON listesi bekleniyordu")
        return array.mapNotNull { element ->
            val obj = element as? JsonObject ?: return@mapNotNull null
            val id = obj.flexInt("id")
            val title = obj.flexString("baslik").orEmpty()
            if (id == 0 || title.isBlank()) return@mapNotNull null
            val link = KulzosUrls.sanitizeUrl(obj.flexString("link"))
            val kind = if (KulzosUrls.parseLink(link) is KulzosLink.EntryLink) {
                FeedItemKind.ENTRY
            } else {
                FeedItemKind.TOPIC
            }
            FeedItem(
                id = id,
                title = title,
                link = link,
                author = obj.flexString("yazar"),
                todayEntryCount = obj.flexInt("bugun_girdi"),
                totalEntryCount = obj.flexInt("toplam_girdi"),
                hit = obj.flexInt("hit"),
                info = obj.flexString("baslikbilgi"),
                kind = kind,
            )
        }
    }

    fun parseTitleSuggestions(body: String): List<TitleSuggestion> {
        val array = parseJson(body) as? JsonArray ?: return emptyList()
        return array.mapNotNull { element ->
            val obj = element as? JsonObject ?: return@mapNotNull null
            val id = obj.flexInt("id")
            val title = obj.flexString("baslik").orEmpty()
            if (id == 0 || title.isBlank()) return@mapNotNull null
            TitleSuggestion(id, title, KulzosUrls.sanitizeUrl(obj.flexString("link")))
        }
    }

    fun parseAuthorSuggestions(body: String): List<AuthorSuggestion> {
        val array = parseJson(body) as? JsonArray ?: return emptyList()
        return array.mapNotNull { element ->
            val obj = element as? JsonObject ?: return@mapNotNull null
            val nick = obj.flexString("nick").orEmpty()
            if (nick.isBlank()) return@mapNotNull null
            AuthorSuggestion(
                id = obj.flexInt("id"),
                nick = nick,
                slug = KulzosUrls.slugFromAuthorLink(obj.flexString("link"), nick),
            )
        }
    }

    fun parseTopicPage(html: String): TopicPage {
        if (isNotFound(html)) throw KulzosNotFoundException("Sayfa bulunamadı")
        val payload = extractDataToShow(html)
            ?: throw KulzosParseException("Sayfada datatoshow bulunamadı")
        val obj = parseJson(payload).jsonObject
        val topicId = obj.flexInt("bid")
        val title = obj.flexString("baslik") ?: obj.flexString("title").orEmpty()
        if (topicId == 0 || title.isBlank()) {
            throw KulzosParseException("Başlık kimliği veya adı eksik")
        }
        val path = KulzosUrls.sanitizeUrl(obj.flexString("core_link")).ifBlank { "/$topicId/" }
        val entries = (obj["entry_list"] as? JsonArray).orEmpty().mapNotNull { element ->
            val entry = element as? JsonObject ?: return@mapNotNull null
            parseEntry(entry)
        }
        return TopicPage(
            topicId = topicId,
            title = title,
            path = path,
            totalEntries = obj.flexInt("toplamentry"),
            totalPages = obj.flexInt("toplamsayfa", default = 1).coerceAtLeast(1),
            page = obj.flexInt("sayy", default = 1).coerceAtLeast(1),
            entries = entries,
        )
    }

    fun parseHome(html: String): HomePage {
        if (isNotFound(html)) throw KulzosNotFoundException("Ana sayfa bulunamadı")
        val doc = Jsoup.parse(html, KulzosUrls.BASE)
        val manset = doc.selectFirst("article.k-manset")
        val topicOfTheDay = manset?.let { article ->
            val titleLink = article.selectFirst("h1 a[bid], h1 a")
            val excerptLink = article.selectFirst("blockquote a")
            val authorLink = article.selectFirst("a.k-yazar")
            HomeHighlight(
                topicId = titleLink?.attr("bid")?.toIntOrNull()
                    ?: topicIdFromHref(titleLink?.attr("href")),
                title = titleLink?.text().orEmpty(),
                topicPath = KulzosUrls.sanitizeUrl(titleLink?.attr("href")),
                entryId = excerptLink?.attr("eid")?.toIntOrNull()
                    ?: entryIdFromHref(excerptLink?.attr("href")),
                excerpt = excerptLink?.text().orEmpty(),
                author = authorLink?.text(),
                authorSlug = authorSlug(authorLink),
                meta = article.selectFirst(".k-kicker")?.text(),
            )
        }?.takeIf { it.title.isNotBlank() }

        val agenda = doc.select("ol.k-gundem > li").mapNotNull { li ->
            val titleLink = li.selectFirst("a.k-gundem-baslik") ?: return@mapNotNull null
            val topicId = titleLink.attr("bid").toIntOrNull()
                ?: topicIdFromHref(titleLink.attr("href"))
                ?: return@mapNotNull null
            val excerptLink = li.selectFirst(".k-ozet a[eid], .k-ozet a[href^=/entry/]")
            val authorLink = li.selectFirst(".k-ozet a.k-yazar, a.k-yazar")
            HomeAgendaItem(
                rank = li.selectFirst(".k-sira")?.text()?.toIntOrNull(),
                topicId = topicId,
                title = titleLink.text(),
                topicPath = KulzosUrls.sanitizeUrl(titleLink.attr("href")),
                authorCountLabel = li.selectFirst(".k-gundem-say")?.text(),
                excerpt = excerptLink?.text(),
                entryId = excerptLink?.attr("eid")?.toIntOrNull()
                    ?: entryIdFromHref(excerptLink?.attr("href")),
                author = authorLink?.text(),
                authorSlug = authorSlug(authorLink),
            )
        }

        val gecmis = doc.selectFirst(".k-gecmis")
        val oneYearAgo = gecmis?.let { block ->
            val titleLink = block.selectFirst("a.k-gecmis-baslik")
            val excerptLink = block.selectFirst("blockquote a")
            val authorLink = block.selectFirst("a.k-yazar")
            HomeHighlight(
                topicId = titleLink?.attr("bid")?.toIntOrNull()
                    ?: topicIdFromHref(titleLink?.attr("href")),
                title = titleLink?.text().orEmpty(),
                topicPath = KulzosUrls.sanitizeUrl(titleLink?.attr("href")),
                entryId = excerptLink?.attr("eid")?.toIntOrNull()
                    ?: entryIdFromHref(excerptLink?.attr("href")),
                excerpt = excerptLink?.text().orEmpty(),
                author = authorLink?.text(),
                authorSlug = authorSlug(authorLink),
                meta = doc.selectFirst("section.k-bolum:has(.k-gecmis) .k-bolum-ust p")?.text(),
            )
        }?.takeIf { it.title.isNotBlank() }

        val mostLiked = parseDailyLiked(doc)
        return HomePage(topicOfTheDay, agenda, oneYearAgo, mostLiked)
    }

    fun parseDailyLiked(html: String): List<DailyLikedItem> =
        parseDailyLiked(Jsoup.parse(html, KulzosUrls.BASE))

    fun parseAuthor(html: String, slugHint: String): AuthorProfile {
        if (isNotFound(html)) throw KulzosNotFoundException("Yazar bulunamadı")
        val doc = Jsoup.parse(html, KulzosUrls.BASE)
        val page = doc.selectFirst(".k-yazar-sayfa")
            ?: throw KulzosParseException("Yazar sayfası işaretleri yok")
        val nameLink = page.selectFirst("h1.k-profil-ad a, h1.k-profil-ad")
        val nick = nameLink?.text()?.ifBlank { null } ?: slugHint.replace('-', ' ')
        val avatarStyle = page.selectFirst(".k-avatar")?.attr("style").orEmpty()
        val avatarUrl = Regex("""url\('([^']+)'\)""").find(avatarStyle)?.groupValues?.get(1)
        val stats = page.select("dl.k-profil-sayilar > div").mapNotNull { row ->
            val label = row.selectFirst("dt")?.text().orEmpty()
            val value = row.selectFirst("dd")?.text().orEmpty()
            if (label.isBlank()) null else label to value
        }
        val counts = page.select("dl.k-tablo > div").mapNotNull { row ->
            val label = row.selectFirst("dt")?.text().orEmpty()
            val value = row.selectFirst("dd")?.text().orEmpty()
            if (label.isBlank()) null else label to value
        }
        val badges = page.select(".k-profil-rozetler img[alt]").map { it.attr("alt") }.filter { it.isNotBlank() }
        val recent = sectionItems(doc, "son yazdıkları")
        val featured = sectionItems(doc, "öne çıkanlar")
        val first = doc.select("section.k-bolum").firstOrNull { section ->
            section.selectFirst(".k-bolum-ust h2")?.text() == "ilk girdisi"
        }?.selectFirst(".k-gecmis")?.let { block ->
            val titleLink = block.selectFirst("a.k-gecmis-baslik")
            val excerptLink = block.selectFirst("blockquote a")
            AuthorEntryPreview(
                topicId = titleLink?.attr("bid")?.toIntOrNull() ?: topicIdFromHref(titleLink?.attr("href")),
                topicTitle = titleLink?.text().orEmpty(),
                topicPath = KulzosUrls.sanitizeUrl(titleLink?.attr("href")),
                entryId = excerptLink?.attr("eid")?.toIntOrNull() ?: entryIdFromHref(excerptLink?.attr("href")),
                excerpt = excerptLink?.text().orEmpty(),
                meta = block.parent()?.selectFirst(".k-bolum-ust p")?.text(),
            )
        }
        return AuthorProfile(
            nick = nick,
            slug = slugHint,
            bio = page.selectFirst(".k-profil-ileti")?.text(),
            avatarUrl = avatarUrl,
            badges = badges,
            stats = stats,
            contentCounts = counts,
            recentEntries = recent,
            featuredEntries = featured,
            firstEntry = first,
        )
    }

    fun extractDataToShow(html: String): String? {
        val marker = "datatoshow"
        val startMarker = html.indexOf(marker)
        if (startMarker < 0) return null
        val eq = html.indexOf('=', startMarker)
        if (eq < 0) return null
        val brace = html.indexOf('{', eq)
        if (brace < 0) return null
        var depth = 0
        var inString = false
        var escape = false
        for (i in brace until html.length) {
            val c = html[i]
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
                    if (depth == 0) return html.substring(brace, i + 1)
                }
            }
        }
        return null
    }

    private fun parseEntry(obj: JsonObject): Entry? {
        val id = obj.flexInt("id")
        if (id == 0) return null
        val author = obj.flexString("yazar").orEmpty()
        val slug = obj.flexString("yazarLink")?.ifBlank { null }
            ?: author.lowercase().replace(' ', '-')
        return Entry(
            id = id,
            author = author,
            authorSlug = slug,
            createdAtEpochSec = obj.flexLong("tarih") ?: 0L,
            editedAtEpochSec = obj.flexLong("edittarih")?.takeIf { it > 0L },
            html = obj.flexString("entry").orEmpty(),
            category = obj.flexString("cateson"),
            upVotes = obj.flexInt("arti"),
            downVotes = obj.flexInt("eksi"),
            favoriteCount = obj.flexInt("favori"),
            commentCount = obj.flexInt("yorumsayi"),
        )
    }

    private fun parseDailyLiked(doc: Document): List<DailyLikedItem> {
        val items = doc.select("#gunun-liste > li, ol.k-gunun-liste > li, li:has(a.k-gunun-baslik)")
        return items.mapNotNull { li ->
            val titleLink = li.selectFirst("a.k-gunun-baslik") ?: return@mapNotNull null
            val entryId = titleLink.attr("eid").toIntOrNull()
                ?: entryIdFromHref(titleLink.attr("href"))
                ?: return@mapNotNull null
            val authorLink = li.selectFirst(".k-gunun-meta a")
            DailyLikedItem(
                entryId = entryId,
                title = titleLink.text(),
                author = authorLink?.text(),
                authorSlug = authorSlug(authorLink),
                score = li.selectFirst(".k-gunun-say")?.text()?.filter { it.isDigit() },
            )
        }
    }

    private fun sectionItems(doc: Document, heading: String): List<AuthorEntryPreview> {
        val section = doc.select("section.k-bolum").firstOrNull { section ->
            section.selectFirst(".k-bolum-ust h2")?.text() == heading
        } ?: return emptyList()
        return section.select("li").mapNotNull { li ->
            val titleLink = li.selectFirst("a.k-gundem-baslik") ?: return@mapNotNull null
            val excerptLink = li.selectFirst(".k-ozet a")
            AuthorEntryPreview(
                topicId = titleLink.attr("bid").toIntOrNull() ?: topicIdFromHref(titleLink.attr("href")),
                topicTitle = titleLink.text(),
                topicPath = KulzosUrls.sanitizeUrl(titleLink.attr("href")),
                entryId = excerptLink?.attr("eid")?.toIntOrNull() ?: entryIdFromHref(excerptLink?.attr("href")),
                excerpt = excerptLink?.text().orEmpty(),
                meta = li.selectFirst(".k-gundem-say")?.text(),
            )
        }
    }

    private fun parseJson(body: String) = try {
        json.parseToJsonElement(body.trim())
    } catch (e: Exception) {
        throw KulzosParseException("JSON ayrıştırılamadı", e)
    }

    private fun topicIdFromHref(href: String?): Int? {
        val link = KulzosUrls.parseLink(href)
        return (link as? KulzosLink.Topic)?.topicId
    }

    private fun entryIdFromHref(href: String?): Int? {
        val link = KulzosUrls.parseLink(href)
        return (link as? KulzosLink.EntryLink)?.entryId
    }

    private fun authorSlug(anchor: Element?): String? {
        if (anchor == null) return null
        val parsed = KulzosUrls.parseLink(anchor.attr("href"))
        return (parsed as? KulzosLink.Author)?.slug
            ?: anchor.attr("ajax").ifBlank { anchor.text() }.lowercase().replace(' ', '-')
    }
}
