package com.kulzos.android.data.repository

import com.kulzos.android.data.local.CachedDocument
import com.kulzos.android.data.local.CachedDocumentDao
import com.kulzos.android.data.remote.AuthorProfile
import com.kulzos.android.data.remote.AuthorSuggestion
import com.kulzos.android.data.remote.FeedItem
import com.kulzos.android.data.remote.HomePage
import com.kulzos.android.data.remote.KulzosParser
import com.kulzos.android.data.remote.KulzosRemoteDataSource
import com.kulzos.android.data.remote.KulzosUrls
import com.kulzos.android.data.remote.TitleSuggestion
import com.kulzos.android.data.remote.TopicPage
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class KulzosRepository @Inject constructor(
    private val remote: KulzosRemoteDataSource,
    private val cache: CachedDocumentDao,
) {
    suspend fun home(forceRefresh: Boolean = false): HomePage =
        load("home", KulzosUrls.home(), forceRefresh, KulzosParser::parseHome)

    suspend fun feed(filter: String, page: Int, forceRefresh: Boolean = false): List<FeedItem> =
        load("feed:$filter:$page", KulzosUrls.feed(filter, page), forceRefresh, KulzosParser::parseFeed)

    suspend fun topic(topicId: Int, slug: String, page: Int, forceRefresh: Boolean = false): TopicPage =
        load(
            "topic:$topicId:$page",
            KulzosUrls.topic(topicId, slug, page),
            forceRefresh,
            KulzosParser::parseTopicPage,
        )

    suspend fun topicByPath(path: String, forceRefresh: Boolean = false): TopicPage =
        load("path:$path", KulzosUrls.absolute(path), forceRefresh, KulzosParser::parseTopicPage)

    suspend fun entry(entryId: Int, forceRefresh: Boolean = false): TopicPage =
        load("entry:$entryId", KulzosUrls.entry(entryId), forceRefresh, KulzosParser::parseTopicPage)

    suspend fun author(slug: String, forceRefresh: Boolean = false): AuthorProfile =
        load("author:$slug", KulzosUrls.author(slug), forceRefresh) { html ->
            KulzosParser.parseAuthor(html, slug)
        }

    suspend fun searchTitles(query: String): List<TitleSuggestion> =
        KulzosParser.parseTitleSuggestions(remote.get(KulzosUrls.titleSearch(query)))

    suspend fun searchAuthors(query: String): List<AuthorSuggestion> =
        KulzosParser.parseAuthorSuggestions(remote.get(KulzosUrls.authorSearch(query)))

    suspend fun searchEntries(query: String, page: Int): List<FeedItem> =
        KulzosParser.parseFeed(remote.get(KulzosUrls.entrySearch(query, page)))

    suspend fun resolveTerm(term: String): TopicPage =
        KulzosParser.parseTopicPage(remote.get(KulzosUrls.resolve(term)))

    suspend fun authorTopics(nick: String, page: Int): List<FeedItem> =
        KulzosParser.parseFeed(remote.get(KulzosUrls.authorTopics(nick, page)))

    private suspend fun <T> load(
        key: String,
        url: String,
        forceRefresh: Boolean,
        parse: (String) -> T,
    ): T {
        if (!forceRefresh) {
            cache.get(key)?.let { stored ->
                if (System.currentTimeMillis() - stored.storedAt < CACHE_TTL_MS) {
                    return parse(stored.body)
                }
            }
        }
        return try {
            val body = remote.get(url)
            cache.upsert(CachedDocument(key, body, System.currentTimeMillis()))
            parse(body)
        } catch (error: Exception) {
            cache.get(key)?.let { return parse(it.body) }
            throw error
        }
    }

    companion object {
        const val CACHE_TTL_MS = 10 * 60 * 1000L
    }
}
