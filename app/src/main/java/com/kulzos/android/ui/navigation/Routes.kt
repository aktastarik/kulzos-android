package com.kulzos.android.ui.navigation

import kotlinx.serialization.Serializable

@Serializable
data object FeedRoute

@Serializable
data object TodayRoute

@Serializable
data object SearchRoute

@Serializable
data object SettingsRoute

@Serializable
data class TopicRoute(
    val topicId: Int,
    val slug: String = "",
    val page: Int = 1,
    val path: String = "",
)

@Serializable
data class EntryRoute(val entryId: Int)

@Serializable
data class AuthorRoute(val slug: String)

@Serializable
data class ResolveRoute(val term: String)
