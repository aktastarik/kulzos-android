package com.kulzos.android.data.remote

import com.google.common.truth.Truth.assertThat
import com.kulzos.android.domain.EntrySpan
import com.kulzos.android.domain.KulzosNotFoundException
import org.junit.Test

class KulzosParserTest {
    private val parser = KulzosParser()

    @Test
    fun gundemFeed_parsesFlexibleFieldsAndMissingKeys() {
        val items = parser.parseFeed(fixture("feed-gundem.json"))
        assertThat(items).isNotEmpty()
        assertThat(items.first().title).isEqualTo("2027")
        assertThat(items.first().todayCount).isEqualTo(2)
        assertThat(items.first().slug).isEqualTo("2027")
        assertThat(items[1].kind).isNull()
        assertThat(items[1].link).contains("/42205/metal-storm/")
    }

    @Test
    fun guzelFeed_marksEntryLinks() {
        val items = parser.parseFeed(fixture("feed-guzel.json"))
        assertThat(items).hasSize(30)
        assertThat(items.first().isEntry).isTrue()
        assertThat(items.first().link).startsWith("/entry/")
        assertThat(items.first().id).isEqualTo(299664)
    }

    @Test
    fun topicPage_extractsEmbeddedJsonAndCleansHrefResidue() {
        val page = parser.parseTopicPage(fixture("topic.html"))
        assertThat(page.id).isEqualTo(137)
        assertThat(page.title).isEqualTo("ekşi sözlük")
        assertThat(page.totalEntries).isEqualTo(318)
        assertThat(page.totalPages).isEqualTo(13)
        assertThat(page.page).isEqualTo(1)
        assertThat(page.entries).hasSize(25)
        val first = page.entries.first()
        assertThat(first.id).isEqualTo(472)
        assertThat(first.author).isEqualTo("Monovas")
        assertThat(first.authorSlug).isEqualTo("monovas")
        assertThat(first.html).contains("gündem")
        assertThat(KulzosUrls.cleanHref("/entry/472/\" eid=\"472")).isEqualTo("/entry/472/")
    }

    @Test
    fun entryPage_parsesBkzLinks() {
        val page = parser.parseTopicPage(fixture("entry.html"))
        assertThat(page.entries).hasSize(1)
        val spans = parser.parseEntryHtml(page.entries.first().html)
        val links = spans.filterIsInstance<EntrySpan.InternalLink>()
        assertThat(links.map { it.label }).containsAtLeast("hogmanay", "ano viejo")
        assertThat(links.first { it.label == "hogmanay" }.href).isEqualTo("/57574/hogmanay")
    }

    @Test
    fun homePage_readsMansetGundemAndYearAgo() {
        val home = parser.parseHome(fixture("home.html"))
        assertThat(home.topicOfDay?.topicTitle).isEqualTo("2027")
        assertThat(home.topicOfDay?.author).isEqualTo("seanachie")
        assertThat(home.yearAgo?.topicTitle).isEqualTo("artık yıl")
        assertThat(home.agenda).isNotEmpty()
        assertThat(home.agenda.first().title).isEqualTo("metal storm")
        assertThat(home.agenda.first().topicId).isEqualTo(42205)
    }

    @Test
    fun authorPage_readsProfileStatsAndFeaturedEntry() {
        val author = parser.parseAuthor(fixture("author.html"), "seanachie")
        assertThat(author.nick).isEqualTo("seanachie")
        assertThat(author.stats.map { it.first }).contains("takipçi")
        assertThat(author.featured?.topicTitle).isEqualTo("Lady godiva")
        assertThat(author.previousNicks).contains("donggam")
    }

    @Test
    fun titleAndAuthorSearch_cleanHtmlResidue() {
        val titles = parser.parseTitleSearch(fixture("search-titles.json"))
        assertThat(titles).isNotEmpty()
        assertThat(titles.first().title).isEqualTo("seri eksilemek")
        val authors = parser.parseAuthorSearch(fixture("search-authors.json"))
        assertThat(authors).hasSize(1)
        assertThat(authors.first().nick).isEqualTo("seanachie")
        assertThat(authors.first().slug).isEqualTo("seanachie")
    }

    @Test
    fun notFoundHtml_isDetectedEvenOnSoft404() {
        val html = fixture("not-found.html")
        assertThat(parser.isNotFound(html)).isTrue()
        try {
            parser.parseTopicPage(html)
            throw AssertionError("expected not found")
        } catch (expected: KulzosNotFoundException) {
            assertThat(expected).hasMessageThat().contains("bulunamadı")
        }
    }

    @Test
    fun bugunTopic_usesFilteredEntryCount() {
        val page = parser.parseTopicPage(fixture("topic-bugun.html"))
        assertThat(page.id).isEqualTo(121805)
        assertThat(page.entries).hasSize(2)
        assertThat(page.totalEntries).isEqualTo(2)
    }

    private fun fixture(name: String): String {
        val stream = checkNotNull(javaClass.classLoader?.getResourceAsStream("fixtures/$name")) {
            "missing fixture $name"
        }
        return stream.bufferedReader().use { it.readText() }
    }
}
