package com.kulzos.android.data.remote

import org.jsoup.Jsoup
import org.jsoup.nodes.Element
import org.jsoup.nodes.Node
import org.jsoup.nodes.TextNode

object EntryHtmlParser {
    fun parse(html: String): RichText {
        if (html.isBlank()) return RichText("", emptyList())
        val body = Jsoup.parseBodyFragment(html).body()
        val builder = StringBuilder()
        val spans = mutableListOf<RichSpan>()

        fun walk(node: Node) {
            when (node) {
                is TextNode -> builder.append(node.text())
                is Element -> when (node.normalName()) {
                    "br" -> builder.append('\n')
                    "a" -> {
                        val start = builder.length
                        val label = node.text()
                        builder.append(label)
                        val link = classifyAnchor(node)
                        if (link !is KulzosLink.Unknown && builder.length > start) {
                            spans += RichSpan(start, builder.length, link, label)
                        }
                    }
                    else -> {
                        val block = node.normalName() == "p" || node.normalName() == "div"
                        if (block && builder.isNotEmpty() && !builder.endsWith('\n')) builder.append('\n')
                        node.childNodes().forEach(::walk)
                        if (block && builder.isNotEmpty() && !builder.endsWith('\n')) builder.append('\n')
                    }
                }
            }
        }

        body.childNodes().forEach(::walk)
        val raw = builder.toString()
        val plain = raw.replace(Regex("[ \\t]+\n"), "\n").replace(Regex("\n{3,}"), "\n\n").trim()
        val leading = raw.indexOfFirst { !it.isWhitespace() }.coerceAtLeast(0)
        val adjusted = spans.mapNotNull { span ->
            val start = (span.start - leading).coerceAtLeast(0)
            val end = (span.end - leading).coerceAtMost(plain.length)
            if (start < end && end <= plain.length) span.copy(start = start, end = end) else null
        }
        return RichText(plain, adjusted)
    }

    private fun classifyAnchor(anchor: Element): KulzosLink {
        val href = anchor.attr("href")
        val parsed = KulzosUrls.parseLink(href)
        if (parsed !is KulzosLink.Unknown) return parsed
        val data = anchor.attr("data")
        if (data.isNotBlank()) return KulzosLink.Search(data)
        return KulzosLink.Unknown
    }
}
