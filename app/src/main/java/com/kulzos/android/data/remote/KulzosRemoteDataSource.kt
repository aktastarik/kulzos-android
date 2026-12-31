package com.kulzos.android.data.remote

import com.kulzos.android.domain.AuthorProfile
import com.kulzos.android.domain.AuthorSuggestion
import com.kulzos.android.domain.FeedItem
import com.kulzos.android.domain.FeedKind
import com.kulzos.android.domain.HomeSnapshot
import com.kulzos.android.domain.KulzosHttpException
import com.kulzos.android.domain.KulzosNotFoundException
import com.kulzos.android.domain.TitleSuggestion
import com.kulzos.android.domain.TopicFilter
import com.kulzos.android.domain.TopicPage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RateLimiter @Inject constructor() {
    private val mutex = Mutex()
    private var lastAt = 0L
    private val minIntervalMs = 1_000L

    suspend fun acquire() {
        mutex.withLock {
            val now = System.currentTimeMillis()
            val wait = minIntervalMs - (now - lastAt)
            if (wait > 0) delay(wait)
            lastAt = System.currentTimeMillis()
        }
    }
}

@Singleton
class KulzosRemoteDataSource @Inject constructor(
    private val client: OkHttpClient,
    private val parser: KulzosParser,
    private val rateLimiter: RateLimiter,
) {
    suspend fun fetchHome(): HomeSnapshot = parser.parseHome(get(KulzosUrls.home()))

    suspend fun fetchFeed(kind: FeedKind, page: Int): List<FeedItem> =
        parser.parseFeed(get(KulzosUrls.feed(kind, page)))

    suspend fun fetchTopic(
        id: Int,
        slug: String?,
        page: Int,
        filter: TopicFilter,
    ): TopicPage {
        val url = when {
            id <= 0 -> KulzosUrls.topicById(id)
            slug.isNullOrBlank() && page <= 1 && filter == TopicFilter.ALL -> KulzosUrls.topicById(id)
            else -> KulzosUrls.topic(id, slug, page, filter)
        }
        return parser.parseTopicPage(get(url))
    }

    suspend fun fetchTopicByPath(path: String): TopicPage {
        val url = if (path.startsWith("http")) path else KulzosUrls.absolute(path)
        return parser.parseTopicPage(get(url))
    }

    suspend fun fetchEntry(id: Int): TopicPage =
        parser.parseTopicPage(get(KulzosUrls.entry(id)))

    suspend fun fetchAuthor(slug: String): AuthorProfile =
        parser.parseAuthor(get(KulzosUrls.author(slug)), slug)

    suspend fun fetchAuthorTopics(nick: String, page: Int): List<FeedItem> =
        parser.parseFeed(get(KulzosUrls.authorTopics(nick, page)))

    suspend fun searchTitles(query: String): List<TitleSuggestion> =
        parser.parseTitleSearch(get(KulzosUrls.titleSearch(query)))

    suspend fun searchAuthors(query: String): List<AuthorSuggestion> =
        parser.parseAuthorSearch(get(KulzosUrls.authorSearch(query)))

    suspend fun searchEntries(term: String, page: Int): List<FeedItem> =
        parser.parseFeed(get(KulzosUrls.entrySearch(term, page)))

    suspend fun resolveTerm(term: String): String {
        rateLimiter.acquire()
        return withContext(Dispatchers.IO) {
            val request = Request.Builder()
                .url(KulzosUrls.resolve(term))
                .header("User-Agent", KulzosUrls.USER_AGENT)
                .header("Accept", "text/html,application/json")
                .get()
                .build()
            client.newBuilder().followRedirects(false).followSslRedirects(false).build()
                .newCall(request).execute().use { response ->
                    val location = response.header("Location")
                    when {
                        response.code in 300..399 && !location.isNullOrBlank() -> location
                        response.isSuccessful -> {
                            val body = response.body?.string().orEmpty()
                            if (parser.isNotFound(body)) {
                                throw KulzosNotFoundException("sonuç yok")
                            }
                            response.request.url.toString()
                        }
                        response.code == 404 -> throw KulzosNotFoundException("sonuç yok")
                        else -> throw KulzosHttpException(response.code, "çözümleme başarısız")
                    }
                }
        }
    }

    private suspend fun get(url: String): String {
        rateLimiter.acquire()
        return withContext(Dispatchers.IO) {
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", KulzosUrls.USER_AGENT)
                .header("Accept", "text/html,application/json;q=0.9,*/*;q=0.8")
                .get()
                .build()
            try {
                client.newCall(request).execute().use { response ->
                    val body = response.body?.string().orEmpty()
                    if (response.code == 429 || response.code == 403) {
                        throw KulzosHttpException(response.code, "site geçici olarak yanıt vermiyor")
                    }
                    if (response.code == 404 || parser.isNotFound(body)) {
                        throw KulzosNotFoundException("içerik bulunamadı")
                    }
                    if (!response.isSuccessful) {
                        throw KulzosHttpException(response.code, "istek başarısız (${response.code})")
                    }
                    body
                }
            } catch (io: IOException) {
                throw io
            }
        }
    }
}
