package com.kulzos.android.data.repo

import com.kulzos.android.data.local.AuthorCacheEntity
import com.kulzos.android.data.local.CacheCodec
import com.kulzos.android.data.local.CacheDao
import com.kulzos.android.data.local.FeedCacheEntity
import com.kulzos.android.data.local.HomeCacheEntity
import com.kulzos.android.data.local.TopicCacheEntity
import com.kulzos.android.data.remote.KulzosRemoteDataSource
import com.kulzos.android.domain.AuthorProfile
import com.kulzos.android.domain.AuthorSuggestion
import com.kulzos.android.domain.FeedItem
import com.kulzos.android.domain.FeedKind
import com.kulzos.android.domain.HomeSnapshot
import com.kulzos.android.domain.TitleSuggestion
import com.kulzos.android.domain.TopicFilter
import com.kulzos.android.domain.TopicPage
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class KulzosRepository @Inject constructor(
    private val remote: KulzosRemoteDataSource,
    private val cache: CacheDao,
) {
    suspend fun home(force: Boolean = false): HomeSnapshot {
        if (!force) {
            cache.home()?.let { cached ->
                if (fresh(cached.savedAt, HOME_TTL)) return CacheCodec.decodeHome(cached.json)
            }
        }
        return try {
            val home = remote.fetchHome()
            cache.putHome(HomeCacheEntity(json = CacheCodec.encodeHome(home), savedAt = now()))
            home
        } catch (error: Exception) {
            cache.home()?.let { CacheCodec.decodeHome(it.json) } ?: throw error
        }
    }

    suspend fun feed(kind: FeedKind, page: Int, force: Boolean = false): List<FeedItem> {
        val key = "feed:${kind.query}:$page"
        if (!force) {
            cache.feed(key)?.let { cached ->
                if (fresh(cached.savedAt, FEED_TTL)) return CacheCodec.decodeFeed(cached.json)
            }
        }
        return try {
            val items = remote.fetchFeed(kind, page)
            cache.putFeed(FeedCacheEntity(key, CacheCodec.encodeFeed(items), now()))
            items
        } catch (error: Exception) {
            cache.feed(key)?.let { CacheCodec.decodeFeed(it.json) } ?: throw error
        }
    }

    suspend fun topic(
        id: Int,
        slug: String?,
        page: Int,
        filter: TopicFilter,
        force: Boolean = false,
    ): TopicPage {
        val key = "topic:$id:${slug.orEmpty()}:${filter.name}:$page"
        if (!force) {
            cache.topic(key)?.let { cached ->
                if (fresh(cached.savedAt, TOPIC_TTL)) return CacheCodec.decodeTopic(cached.json)
            }
        }
        return try {
            val topic = remote.fetchTopic(id, slug, page, filter)
            cache.putTopic(TopicCacheEntity(key, CacheCodec.encodeTopic(topic), now()))
            topic
        } catch (error: Exception) {
            cache.topic(key)?.let { CacheCodec.decodeTopic(it.json) } ?: throw error
        }
    }

    suspend fun topicByPath(path: String): TopicPage {
        val key = "path:$path"
        return try {
            val topic = remote.fetchTopicByPath(path)
            cache.putTopic(TopicCacheEntity(key, CacheCodec.encodeTopic(topic), now()))
            topic
        } catch (error: Exception) {
            cache.topic(key)?.let { CacheCodec.decodeTopic(it.json) } ?: throw error
        }
    }

    suspend fun entry(id: Int): TopicPage {
        val key = "entry:$id"
        return try {
            val topic = remote.fetchEntry(id)
            cache.putTopic(TopicCacheEntity(key, CacheCodec.encodeTopic(topic), now()))
            topic
        } catch (error: Exception) {
            cache.topic(key)?.let { CacheCodec.decodeTopic(it.json) } ?: throw error
        }
    }

    suspend fun author(slug: String, force: Boolean = false): AuthorProfile {
        if (!force) {
            cache.author(slug)?.let { cached ->
                if (fresh(cached.savedAt, AUTHOR_TTL)) return CacheCodec.decodeAuthor(cached.json)
            }
        }
        return try {
            val profile = remote.fetchAuthor(slug)
            cache.putAuthor(AuthorCacheEntity(slug, CacheCodec.encodeAuthor(profile), now()))
            profile
        } catch (error: Exception) {
            cache.author(slug)?.let { CacheCodec.decodeAuthor(it.json) } ?: throw error
        }
    }

    suspend fun authorTopics(nick: String, page: Int = 1): List<FeedItem> {
        val key = "author-topics:$nick:$page"
        return try {
            val items = remote.fetchAuthorTopics(nick, page)
            cache.putFeed(FeedCacheEntity(key, CacheCodec.encodeFeed(items), now()))
            items
        } catch (error: Exception) {
            cache.feed(key)?.let { CacheCodec.decodeFeed(it.json) } ?: throw error
        }
    }

    suspend fun searchTitles(query: String): List<TitleSuggestion> = remote.searchTitles(query)

    suspend fun searchAuthors(query: String): List<AuthorSuggestion> = remote.searchAuthors(query)

    suspend fun searchEntries(term: String, page: Int = 1): List<FeedItem> =
        remote.searchEntries(term, page)

    suspend fun resolveTerm(term: String): String = remote.resolveTerm(term)

    private fun now() = System.currentTimeMillis()

    private fun fresh(savedAt: Long, ttl: Long) = now() - savedAt < ttl

    companion object {
        private const val HOME_TTL = 3 * 60 * 1000L
        private const val FEED_TTL = 3 * 60 * 1000L
        private const val TOPIC_TTL = 10 * 60 * 1000L
        private const val AUTHOR_TTL = 15 * 60 * 1000L
    }
}
