package com.kulzos.android.data.local

import com.kulzos.android.domain.AuthorProfile
import com.kulzos.android.domain.Entry
import com.kulzos.android.domain.FeedItem
import com.kulzos.android.domain.HomeAgendaItem
import com.kulzos.android.domain.HomeHighlight
import com.kulzos.android.domain.HomeSnapshot
import com.kulzos.android.domain.TopicPage
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val cacheJson = Json { ignoreUnknownKeys = true }

@Serializable
private data class FeedItemDto(
    val id: Int,
    val title: String,
    val author: String? = null,
    val link: String,
    val todayCount: Int? = null,
    val totalCount: Int? = null,
    val hits: Int? = null,
    val info: String? = null,
    val kind: String? = null,
    val isEntry: Boolean = false,
    val topicId: Int? = null,
    val slug: String? = null,
)

@Serializable
private data class EntryDto(
    val id: Int,
    val author: String,
    val authorSlug: String,
    val createdAtEpochSec: Long,
    val editedAtEpochSec: Long? = null,
    val html: String,
    val likes: Int,
    val dislikes: Int,
    val favorites: Int,
    val commentCount: Int,
    val topicId: Int? = null,
    val topicTitle: String? = null,
)

@Serializable
private data class TopicPageDto(
    val id: Int,
    val title: String,
    val coreLink: String,
    val totalEntries: Int,
    val totalPages: Int,
    val page: Int,
    val hit: Int? = null,
    val entries: List<EntryDto>,
)

@Serializable
private data class HighlightDto(
    val topicId: Int? = null,
    val topicTitle: String,
    val topicLink: String,
    val entryId: Int? = null,
    val excerpt: String,
    val author: String? = null,
    val authorSlug: String? = null,
    val score: String? = null,
)

@Serializable
private data class AgendaDto(
    val rank: Int? = null,
    val topicId: Int,
    val title: String,
    val link: String,
    val authorCountLabel: String? = null,
    val author: String? = null,
    val authorSlug: String? = null,
    val entryId: Int? = null,
    val excerpt: String? = null,
)

@Serializable
private data class HomeDto(
    val topicOfDay: HighlightDto? = null,
    val yearAgo: HighlightDto? = null,
    val agenda: List<AgendaDto> = emptyList(),
)

@Serializable
private data class AuthorDto(
    val nick: String,
    val slug: String,
    val avatarUrl: String? = null,
    val generation: String? = null,
    val scoreLabel: String? = null,
    val previousNicks: List<String> = emptyList(),
    val stats: List<List<String>> = emptyList(),
    val featured: HighlightDto? = null,
)

object CacheCodec {
    fun encodeFeed(items: List<FeedItem>): String =
        cacheJson.encodeToString(items.map { it.toDto() })

    fun decodeFeed(raw: String): List<FeedItem> =
        cacheJson.decodeFromString<List<FeedItemDto>>(raw).map { it.toDomain() }

    fun encodeTopic(page: TopicPage): String =
        cacheJson.encodeToString(page.toDto())

    fun decodeTopic(raw: String): TopicPage =
        cacheJson.decodeFromString<TopicPageDto>(raw).toDomain()

    fun encodeHome(home: HomeSnapshot): String =
        cacheJson.encodeToString(home.toDto())

    fun decodeHome(raw: String): HomeSnapshot =
        cacheJson.decodeFromString<HomeDto>(raw).toDomain()

    fun encodeAuthor(author: AuthorProfile): String =
        cacheJson.encodeToString(author.toDto())

    fun decodeAuthor(raw: String): AuthorProfile =
        cacheJson.decodeFromString<AuthorDto>(raw).toDomain()
}

private fun FeedItem.toDto() = FeedItemDto(id, title, author, link, todayCount, totalCount, hits, info, kind, isEntry, topicId, slug)
private fun FeedItemDto.toDomain() = FeedItem(id, title, author, link, todayCount, totalCount, hits, info, kind, isEntry, topicId, slug)
private fun Entry.toDto() = EntryDto(id, author, authorSlug, createdAtEpochSec, editedAtEpochSec, html, likes, dislikes, favorites, commentCount, topicId, topicTitle)
private fun EntryDto.toDomain() = Entry(id, author, authorSlug, createdAtEpochSec, editedAtEpochSec, html, likes, dislikes, favorites, commentCount, topicId, topicTitle)
private fun TopicPage.toDto() = TopicPageDto(id, title, coreLink, totalEntries, totalPages, page, hit, entries.map { it.toDto() })
private fun TopicPageDto.toDomain() = TopicPage(id, title, coreLink, totalEntries, totalPages, page, hit, entries.map { it.toDomain() })
private fun HomeHighlight.toDto() = HighlightDto(topicId, topicTitle, topicLink, entryId, excerpt, author, authorSlug, score)
private fun HighlightDto.toDomain() = HomeHighlight(topicId, topicTitle, topicLink, entryId, excerpt, author, authorSlug, score)
private fun HomeAgendaItem.toDto() = AgendaDto(rank, topicId, title, link, authorCountLabel, author, authorSlug, entryId, excerpt)
private fun AgendaDto.toDomain() = HomeAgendaItem(rank, topicId, title, link, authorCountLabel, author, authorSlug, entryId, excerpt)
private fun HomeSnapshot.toDto() = HomeDto(topicOfDay?.toDto(), yearAgo?.toDto(), agenda.map { it.toDto() })
private fun HomeDto.toDomain() = HomeSnapshot(topicOfDay?.toDomain(), yearAgo?.toDomain(), agenda.map { it.toDomain() })
private fun AuthorProfile.toDto() = AuthorDto(nick, slug, avatarUrl, generation, scoreLabel, previousNicks, stats.map { listOf(it.first, it.second) }, featured?.toDto())
private fun AuthorDto.toDomain() = AuthorProfile(nick, slug, avatarUrl, generation, scoreLabel, previousNicks, stats.mapNotNull { if (it.size >= 2) it[0] to it[1] else null }, featured?.toDomain())
