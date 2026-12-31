package com.kulzos.android.data.remote

data class FeedItem(
    val id: Int,
    val title: String,
    val link: String,
    val author: String?,
    val todayEntryCount: Int,
    val totalEntryCount: Int,
    val hit: Int,
    val info: String?,
    val kind: FeedItemKind,
)

enum class FeedItemKind { TOPIC, ENTRY }

data class TitleSuggestion(
    val id: Int,
    val title: String,
    val link: String,
)

data class AuthorSuggestion(
    val id: Int,
    val nick: String,
    val slug: String,
)

data class HomePage(
    val topicOfTheDay: HomeHighlight?,
    val agenda: List<HomeAgendaItem>,
    val oneYearAgo: HomeHighlight?,
    val mostLikedToday: List<DailyLikedItem>,
)

data class HomeHighlight(
    val topicId: Int?,
    val title: String,
    val topicPath: String,
    val entryId: Int?,
    val excerpt: String,
    val author: String?,
    val authorSlug: String?,
    val meta: String?,
)

data class HomeAgendaItem(
    val rank: Int?,
    val topicId: Int,
    val title: String,
    val topicPath: String,
    val authorCountLabel: String?,
    val excerpt: String?,
    val entryId: Int?,
    val author: String?,
    val authorSlug: String?,
)

data class DailyLikedItem(
    val entryId: Int,
    val title: String,
    val author: String?,
    val authorSlug: String?,
    val score: String?,
)

data class TopicPage(
    val topicId: Int,
    val title: String,
    val path: String,
    val totalEntries: Int,
    val totalPages: Int,
    val page: Int,
    val entries: List<Entry>,
)

data class Entry(
    val id: Int,
    val author: String,
    val authorSlug: String,
    val createdAtEpochSec: Long,
    val editedAtEpochSec: Long?,
    val html: String,
    val category: String?,
    val upVotes: Int,
    val downVotes: Int,
    val favoriteCount: Int,
    val commentCount: Int,
)

data class AuthorProfile(
    val nick: String,
    val slug: String,
    val bio: String?,
    val avatarUrl: String?,
    val badges: List<String>,
    val stats: List<Pair<String, String>>,
    val contentCounts: List<Pair<String, String>>,
    val recentEntries: List<AuthorEntryPreview>,
    val featuredEntries: List<AuthorEntryPreview>,
    val firstEntry: AuthorEntryPreview?,
)

data class AuthorEntryPreview(
    val topicId: Int?,
    val topicTitle: String,
    val topicPath: String,
    val entryId: Int?,
    val excerpt: String,
    val meta: String?,
)

sealed class KulzosLink {
    data class Topic(val topicId: Int, val slug: String, val page: Int? = null, val filter: String? = null) : KulzosLink()
    data class EntryLink(val entryId: Int) : KulzosLink()
    data class Author(val slug: String) : KulzosLink()
    data class Search(val term: String) : KulzosLink()
    data class External(val url: String) : KulzosLink()
    data object Unknown : KulzosLink()
}

data class RichText(
    val plain: String,
    val spans: List<RichSpan>,
)

data class RichSpan(
    val start: Int,
    val end: Int,
    val link: KulzosLink,
    val label: String,
)

class KulzosNotFoundException(message: String) : Exception(message)
class KulzosParseException(message: String, cause: Throwable? = null) : Exception(message, cause)
