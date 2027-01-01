package com.kulzos.android.ui.link

import com.kulzos.android.data.remote.KulzosUrls
import com.kulzos.android.ui.nav.AuthorRoute
import com.kulzos.android.ui.nav.EntryRoute
import com.kulzos.android.ui.nav.TopicRoute

sealed class AppDestination {
    data class Topic(val route: TopicRoute) : AppDestination()
    data class Entry(val route: EntryRoute) : AppDestination()
    data class Author(val route: AuthorRoute) : AppDestination()
    data class Search(val query: String) : AppDestination()
    data class External(val href: String) : AppDestination()
}

object LinkHandler {
    fun resolve(href: String): AppDestination {
        val clean = KulzosUrls.cleanHref(href).orEmpty()
        val path = when {
            clean.startsWith("http") -> {
                val withoutHost = clean.substringAfter("kulzos.com", clean)
                if (withoutHost == clean) return AppDestination.External(clean)
                withoutHost
            }
            else -> clean
        }
        val trimmed = path.substringBefore('?').trim()
        val parts = trimmed.trim('/').split('/').filter { it.isNotBlank() }
        if (parts.isEmpty()) return AppDestination.Search("")
        return when {
            parts[0] == "entry" && parts.size >= 2 -> {
                val id = parts[1].toIntOrNull() ?: return AppDestination.External(clean)
                AppDestination.Entry(EntryRoute(id))
            }
            parts[0] == "yazar" && parts.size >= 2 -> AppDestination.Author(AuthorRoute(parts[1]))
            parts[0] == "ara" && parts.size >= 2 -> AppDestination.Search(parts.drop(1).joinToString(" "))
            parts[0].toIntOrNull() != null -> {
                val id = parts[0].toInt()
                val slug = parts.getOrNull(1).orEmpty()
                val filter = parts.firstOrNull { it == "bugun" || it == "gecenyil" }.orEmpty()
                AppDestination.Topic(TopicRoute(id = id, slug = slug, filter = filter, path = trimmed))
            }
            else -> AppDestination.External(clean)
        }
    }
}
