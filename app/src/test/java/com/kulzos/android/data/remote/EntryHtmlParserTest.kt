package com.kulzos.android.data.remote

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class EntryHtmlParserTest {
    @Test
    fun parsesBkzAndTopicLinks() {
        val html = """miladi takvim<a class='permalink' data='miladi takvim' href='/53105/miladi-takvim' title='miladi takvim'>miladi takvim</a>in 365 gün"""
        val rich = EntryHtmlParser.parse(html)
        assertThat(rich.plain).contains("miladi takvim")
        assertThat(rich.spans).isNotEmpty()
        val link = rich.spans.first().link
        assertThat(link).isInstanceOf(KulzosLink.Topic::class.java)
        assertThat((link as KulzosLink.Topic).topicId).isEqualTo(53105)
    }

    @Test
    fun parsesUnresolvedBkzAsSearch() {
        val html = """ecnebicede <a class='permalink' data='leap year' href='/ara/leap--year' title='leap year'>leap year</a> olarak bilinir."""
        val rich = EntryHtmlParser.parse(html)
        val link = rich.spans.single().link
        assertThat(link).isInstanceOf(KulzosLink.Search::class.java)
        assertThat((link as KulzosLink.Search).term).isEqualTo("leap year")
    }

    @Test
    fun convertsBreaksToNewlines() {
        val rich = EntryHtmlParser.parse("bir<br>iki<br><br>üç")
        assertThat(rich.plain).isEqualTo("bir\niki\n\nüç")
    }

    @Test
    fun sanitizesDirtyEntryHref() {
        val link = KulzosUrls.parseLink("/entry/148987/\" eid=\"148987")
        assertThat(link).isEqualTo(KulzosLink.EntryLink(148987))
    }
}
