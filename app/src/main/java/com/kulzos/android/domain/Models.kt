package com.kulzos.android.domain

enum class FeedKind(val query: String, val title: String) {
    GUNDEM("gundem", "gündem"),
    BUGUN("bugun", "bugün"),
    GECENYIL("gecenyil", "bir yıl önce bugün"),
    GUZEL("guzel", "en beğenilenler"),
    TAKIP("basliktakip", "takip"),
}

enum class TopicFilter(val path: String?) {
    ALL(null),
    BUGUN("bugun"),
    GECENYIL("gecenyil"),
}

data class FeedItem(
    val id: Int,
    val title: String,
    val author: String?,
    val link: String,
    val todayCount: Int?,
    val totalCount: Int?,
    val hits: Int?,
    val info: String?,
    val kind: String?,
    val isEntry: Boolean,
    val topicId: Int?,
    val slug: String?,
)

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

data class TopicPage(
    val id: Int,
    val title: String,
    val coreLink: String,
    val totalEntries: Int,
    val totalPages: Int,
    val page: Int,
    val hit: Int?,
    val entries: List<Entry>,
)

data class Entry(
    val id: Int,
    val author: String,
    val authorSlug: String,
    val createdAtEpochSec: Long,
    val editedAtEpochSec: Long?,
    val html: String,
    val likes: Int,
    val dislikes: Int,
    val favorites: Int,
    val commentCount: Int,
    val topicId: Int?,
    val topicTitle: String?,
)

data class HomeHighlight(
    val topicId: Int?,
    val topicTitle: String,
    val topicLink: String,
    val entryId: Int?,
    val excerpt: String,
    val author: String?,
    val authorSlug: String?,
    val score: String?,
)

data class HomeAgendaItem(
    val rank: Int?,
    val topicId: Int,
    val title: String,
    val link: String,
    val authorCountLabel: String?,
    val author: String?,
    val authorSlug: String?,
    val entryId: Int?,
    val excerpt: String?,
)

data class HomeSnapshot(
    val topicOfDay: HomeHighlight?,
    val yearAgo: HomeHighlight?,
    val agenda: List<HomeAgendaItem>,
)

data class AuthorProfile(
    val nick: String,
    val slug: String,
    val avatarUrl: String?,
    val generation: String?,
    val scoreLabel: String?,
    val previousNicks: List<String>,
    val stats: List<Pair<String, String>>,
    val featured: HomeHighlight?,
)

sealed class EntrySpan {
    data class Text(val value: String) : EntrySpan()
    data class Break(val count: Int = 1) : EntrySpan()
    data class InternalLink(val label: String, val href: String) : EntrySpan()
    data class ExternalLink(val label: String, val href: String) : EntrySpan()
}

class KulzosNotFoundException(message: String) : Exception(message)
class KulzosHttpException(val code: Int, message: String) : Exception(message)
