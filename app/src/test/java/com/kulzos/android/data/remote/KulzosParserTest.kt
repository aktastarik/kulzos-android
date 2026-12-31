package com.kulzos.android.data.remote

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class KulzosParserTest {
    @Test
    fun parseGundemFeed_readsFlexibleFieldsAndLinks() {
        val items = KulzosParser.parseFeed(fixture("canlilar-gundem.json"))
        assertThat(items).isNotEmpty()
        val first = items.first()
        assertThat(first.id).isEqualTo(121805)
        assertThat(first.title).isEqualTo("2027")
        assertThat(first.todayEntryCount).isEqualTo(2)
        assertThat(first.totalEntryCount).isEqualTo(2)
        assertThat(first.link).isEqualTo("/121805/2027/bugun/")
        assertThat(first.kind).isEqualTo(FeedItemKind.TOPIC)
    }

    @Test
    fun parseGuzelFeed_treatsEntryLinksAsEntries() {
        val items = KulzosParser.parseFeed(fixture("canlilar-guzel.json"))
        assertThat(items).hasSize(30)
        assertThat(items.first().kind).isEqualTo(FeedItemKind.ENTRY)
        assertThat(items.first().link).startsWith("/entry/")
        assertThat(items.first().todayEntryCount).isEqualTo(0)
    }

    @Test
    fun parseTitleSuggestions_fromBasliklarEndpoint() {
        val items = KulzosParser.parseTitleSuggestions(fixture("basliklar-rock.json"))
        assertThat(items.map { it.title }).contains("rocketman")
        assertThat(items.first().link).isEqualTo("/100136/rocketman/")
    }

    @Test
    fun parseAuthorSuggestions_stripsHtmlRemnantsFromLink() {
        val items = KulzosParser.parseAuthorSuggestions(fixture("yazarlar-sean.json"))
        assertThat(items).hasSize(1)
        assertThat(items.first().nick).isEqualTo("seanachie")
        assertThat(items.first().slug).isEqualTo("seanachie")
    }

    @Test
    fun parseTopicPage_readsEmbeddedDataToShow() {
        val page = KulzosParser.parseTopicPage(fixture("topic-eksi-sozluk.html"))
        assertThat(page.topicId).isEqualTo(137)
        assertThat(page.title).isEqualTo("ekşi sözlük")
        assertThat(page.totalEntries).isEqualTo(318)
        assertThat(page.totalPages).isEqualTo(13)
        assertThat(page.entries).hasSize(25)
        assertThat(page.entries.first().id).isEqualTo(472)
        assertThat(page.entries.first().authorSlug).isEqualTo("monovas")
    }

    @Test
    fun parseSmallTopic_readsAllEntriesAndDirtyHref() {
        val page = KulzosParser.parseTopicPage(fixture("topic-artik-yil.html"))
        assertThat(page.topicId).isEqualTo(66500)
        assertThat(page.entries).hasSize(5)
        assertThat(page.entries.map { it.authorSlug }).contains("mahallenin-delegesi")
    }

    @Test
    fun parseEntryPage_returnsSingleEntryTopic() {
        val page = KulzosParser.parseTopicPage(fixture("entry-297515.html"))
        assertThat(page.entries).hasSize(1)
        assertThat(page.entries.first().id).isEqualTo(297515)
        assertThat(page.entries.first().html).contains("leap year")
    }

    @Test
    fun parseHome_readsAgendaMansetAndHistory() {
        val home = KulzosParser.parseHome(fixture("home.html"))
        assertThat(home.topicOfTheDay).isNotNull()
        assertThat(home.topicOfTheDay!!.title).isEqualTo("2027")
        assertThat(home.agenda).isNotEmpty()
        assertThat(home.agenda.first().topicId).isEqualTo(42205)
        assertThat(home.oneYearAgo).isNotNull()
        assertThat(home.oneYearAgo!!.title).isEqualTo("artık yıl")
        assertThat(home.mostLikedToday).isNotEmpty()
        assertThat(home.mostLikedToday.first().entryId).isEqualTo(299689)
    }

    @Test
    fun parseAuthor_readsProfileAndRecentEntries() {
        val profile = KulzosParser.parseAuthor(fixture("author-mahallenin-delegesi.html"), "mahallenin-delegesi")
        assertThat(profile.nick).isEqualTo("mahallenin delegesi")
        assertThat(profile.bio).isEqualTo("hayata gülümse")
        assertThat(profile.recentEntries).isNotEmpty()
        assertThat(profile.recentEntries.first().entryId).isEqualTo(299682)
        assertThat(profile.featuredEntries).isNotEmpty()
        assertThat(profile.firstEntry?.topicTitle).isEqualTo("misfits")
        assertThat(profile.contentCounts.map { it.first }).contains("girdi")
    }

    @Test
    fun notFoundPage_isDetectedEvenWithHttp200Body() {
        assertThat(KulzosParser.isNotFound(fixture("not-found.html"))).isTrue()
    }

    @Test
    fun parseDailyLikedFragment() {
        val items = KulzosParser.parseDailyLiked(fixture("gunun-begenilen.html"))
        assertThat(items).isNotEmpty()
        assertThat(items.first().title).isEqualTo("2027")
    }

    private fun fixture(name: String): String =
        checkNotNull(javaClass.classLoader?.getResource(name) ?: javaClass.classLoader?.getResource("fixtures/$name")) {
            "missing fixture $name"
        }.readText()
}
