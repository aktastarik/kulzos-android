package com.kulzos.android.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material.icons.outlined.Whatshot
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.kulzos.android.data.remote.KulzosUrls
import com.kulzos.android.domain.FeedItem
import com.kulzos.android.domain.HomeHighlight
import com.kulzos.android.ui.author.AuthorScreen
import com.kulzos.android.ui.components.openExternal
import com.kulzos.android.ui.feed.BugunScreen
import com.kulzos.android.ui.feed.GundemScreen
import com.kulzos.android.ui.link.AppDestination
import com.kulzos.android.ui.link.LinkHandler
import com.kulzos.android.ui.nav.AuthorRoute
import com.kulzos.android.ui.nav.BugunRoute
import com.kulzos.android.ui.nav.EntryRoute
import com.kulzos.android.ui.nav.GundemRoute
import com.kulzos.android.ui.nav.SearchRoute
import com.kulzos.android.ui.nav.SettingsRoute
import com.kulzos.android.ui.nav.TopicRoute
import com.kulzos.android.ui.search.SearchScreen
import com.kulzos.android.ui.settings.SettingsScreen
import com.kulzos.android.ui.settings.SettingsViewModel
import com.kulzos.android.ui.theme.KulzosTheme
import com.kulzos.android.ui.topic.EntryScreen
import com.kulzos.android.ui.topic.TopicScreen

@Composable
fun KulzosRoot(
    settingsViewModel: SettingsViewModel = hiltViewModel(),
) {
    val settings by settingsViewModel.settings.collectAsStateWithLifecycle()
    KulzosTheme(themeMode = settings.themeMode, fontScale = settings.fontScale) {
        val navController = rememberNavController()
        val backStack by navController.currentBackStackEntryAsState()
        val destination = backStack?.destination
        val showBar = destination?.hierarchy?.any {
            it.hasRoute<GundemRoute>() || it.hasRoute<BugunRoute>() ||
                it.hasRoute<SearchRoute>() || it.hasRoute<SettingsRoute>()
        } == true
        val context = LocalContext.current

        fun openHref(href: String) {
            when (val dest = LinkHandler.resolve(href)) {
                is AppDestination.Topic -> navController.navigate(dest.route)
                is AppDestination.Entry -> navController.navigate(dest.route)
                is AppDestination.Author -> navController.navigate(dest.route)
                is AppDestination.Search -> navController.navigate(SearchRoute)
                is AppDestination.External -> openExternal(context, dest.href)
            }
        }

        fun openFeedItem(item: FeedItem) {
            if (item.isEntry) {
                navController.navigate(EntryRoute(item.id))
            } else {
                val filter = when {
                    item.link.contains("/bugun") -> "bugun"
                    item.link.contains("/gecenyil") -> "gecenyil"
                    else -> ""
                }
                navController.navigate(
                    TopicRoute(
                        id = item.topicId ?: item.id,
                        slug = item.slug.orEmpty(),
                        filter = filter,
                        path = item.link,
                    ),
                )
            }
        }

        fun openHighlight(highlight: HomeHighlight) {
            if (highlight.topicLink.isNotBlank()) openHref(highlight.topicLink)
            else highlight.entryId?.let { navController.navigate(EntryRoute(it)) }
        }

        Scaffold(
            bottomBar = {
                if (showBar) {
                    NavigationBar {
                        NavigationBarItem(
                            selected = destination?.hasRoute<GundemRoute>() == true,
                            onClick = { navController.navigate(GundemRoute) { launchSingleTop = true } },
                            icon = { Icon(Icons.Outlined.Whatshot, contentDescription = null) },
                            label = { Text("gündem") },
                        )
                        NavigationBarItem(
                            selected = destination?.hasRoute<BugunRoute>() == true,
                            onClick = { navController.navigate(BugunRoute) { launchSingleTop = true } },
                            icon = { Icon(Icons.Outlined.Today, contentDescription = null) },
                            label = { Text("bugün") },
                        )
                        NavigationBarItem(
                            selected = destination?.hasRoute<SearchRoute>() == true,
                            onClick = { navController.navigate(SearchRoute) { launchSingleTop = true } },
                            icon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                            label = { Text("ara") },
                        )
                        NavigationBarItem(
                            selected = destination?.hasRoute<SettingsRoute>() == true,
                            onClick = { navController.navigate(SettingsRoute) { launchSingleTop = true } },
                            icon = { Icon(Icons.Outlined.Settings, contentDescription = null) },
                            label = { Text("ayarlar") },
                        )
                    }
                }
            },
        ) { padding ->
            NavHost(
                navController = navController,
                startDestination = GundemRoute,
                modifier = Modifier.padding(padding),
            ) {
                composable<GundemRoute> {
                    GundemScreen(onOpenFeedItem = ::openFeedItem, onOpenHighlight = ::openHighlight)
                }
                composable<BugunRoute> {
                    BugunScreen(onOpenFeedItem = ::openFeedItem)
                }
                composable<SearchRoute> {
                    SearchScreen(
                        onOpenTitle = { title ->
                            navController.navigate(
                                TopicRoute(id = title.id, slug = title.link.trim('/').split('/').getOrNull(1).orEmpty(), path = title.link),
                            )
                        },
                        onOpenAuthor = { navController.navigate(AuthorRoute(it.slug)) },
                        onOpenFeedItem = ::openFeedItem,
                        onOpenEntryId = { navController.navigate(EntryRoute(it)) },
                    )
                }
                composable<SettingsRoute> { SettingsScreen() }
                composable<TopicRoute> {
                    TopicScreen(
                        onBack = { navController.popBackStack() },
                        onInternalLink = ::openHref,
                        onAuthor = { navController.navigate(AuthorRoute(it)) },
                        onOpenEntry = { navController.navigate(EntryRoute(it)) },
                    )
                }
                composable<EntryRoute> {
                    EntryScreen(
                        onBack = { navController.popBackStack() },
                        onInternalLink = ::openHref,
                        onAuthor = { navController.navigate(AuthorRoute(it)) },
                        onOpenTopic = { id, slug ->
                            navController.navigate(TopicRoute(id = id, slug = slug))
                        },
                    )
                }
                composable<AuthorRoute> {
                    AuthorScreen(
                        onBack = { navController.popBackStack() },
                        onOpenFeedItem = ::openFeedItem,
                        onOpenEntry = { navController.navigate(EntryRoute(it)) },
                    )
                }
            }
        }
    }
}
