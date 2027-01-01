package com.kulzos.android.ui.nav

import kotlinx.serialization.Serializable

@Serializable
data object HomeRoute

@Serializable
data object SearchRoute

@Serializable
data object MessagesRoute

@Serializable
data object EventsRoute

@Serializable
data object ProfileRoute

@Serializable
data object SettingsRoute

@Serializable
data object LoginRoute

@Serializable
data class TopicRoute(
    val id: Int,
    val slug: String = "",
    val filter: String = "",
    val path: String = "",
)

@Serializable
data class EntryRoute(val id: Int)

@Serializable
data class AuthorRoute(val slug: String)

@Serializable
data object DetailPlaceholderRoute
