package com.kulzos.android.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.kulzos.android.R
import com.kulzos.android.domain.FeedItem
import com.kulzos.android.domain.HomeHighlight
import com.kulzos.android.ui.account.AccountViewModel
import com.kulzos.android.ui.account.LoginRequiredScreen
import com.kulzos.android.ui.account.ProfileGate
import com.kulzos.android.ui.author.AuthorScreen
import com.kulzos.android.ui.components.openExternal
import com.kulzos.android.ui.feed.HomeScreen
import com.kulzos.android.ui.link.AppDestination
import com.kulzos.android.ui.link.LinkHandler
import com.kulzos.android.ui.login.LoginScreen
import com.kulzos.android.ui.nav.AuthorRoute
import com.kulzos.android.ui.nav.EntryRoute
import com.kulzos.android.ui.nav.EventsRoute
import com.kulzos.android.ui.nav.HomeRoute
import com.kulzos.android.ui.nav.LoginRoute
import com.kulzos.android.ui.nav.MessagesRoute
import com.kulzos.android.ui.nav.ProfileRoute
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
fun KulzosRoot(settingsViewModel: SettingsViewModel = hiltViewModel()) {
    val settings by settingsViewModel.settings.collectAsStateWithLifecycle()
    KulzosTheme(settings) {
        val nav = rememberNavController()
        val backStack by nav.currentBackStackEntryAsState()
        val destination = backStack?.destination
        val showBar = destination?.hierarchy?.any {
            it.hasRoute<HomeRoute>() || it.hasRoute<SearchRoute>() || it.hasRoute<MessagesRoute>() ||
                it.hasRoute<EventsRoute>() || it.hasRoute<ProfileRoute>()
        } == true
        val context = LocalContext.current

        fun openHref(href: String) {
            when (val dest = LinkHandler.resolve(href)) {
                is AppDestination.Topic -> nav.navigate(dest.route)
                is AppDestination.Entry -> nav.navigate(dest.route)
                is AppDestination.Author -> nav.navigate(dest.route)
                is AppDestination.Search -> nav.navigate(SearchRoute)
                is AppDestination.External -> openExternal(context, dest.href)
            }
        }

        fun openFeedItem(item: FeedItem) {
            if (item.isEntry) nav.navigate(EntryRoute(item.id))
            else nav.navigate(
                TopicRoute(
                    id = item.topicId ?: item.id,
                    slug = item.slug.orEmpty(),
                    filter = when {
                        item.link.contains("/bugun") -> "bugun"
                        item.link.contains("/gecenyil") -> "gecenyil"
                        else -> ""
                    },
                    path = item.link,
                ),
            )
        }

        fun openHighlight(highlight: HomeHighlight) {
            if (highlight.topicLink.isNotBlank()) openHref(highlight.topicLink)
            else highlight.entryId?.let { nav.navigate(EntryRoute(it)) }
        }

        fun top(route: Any) {
            nav.navigate(route) {
                popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }

        Scaffold(
            bottomBar = {
                if (showBar) {
                    NavigationBar {
                        NavigationBarItem(
                            selected = destination?.hasRoute<HomeRoute>() == true,
                            onClick = { top(HomeRoute) },
                            icon = { Image(painterResource(R.drawable.ic_kulzos_mark), null, Modifier.size(22.dp).clip(RoundedCornerShape(7.dp))) },
                            label = { Text("ana sayfa") },
                        )
                        NavigationBarItem(
                            selected = destination?.hasRoute<SearchRoute>() == true,
                            onClick = { top(SearchRoute) },
                            icon = { Icon(Icons.Outlined.Search, null) },
                            label = { Text("ara") },
                        )
                        NavigationBarItem(
                            selected = destination?.hasRoute<MessagesRoute>() == true,
                            onClick = { top(MessagesRoute) },
                            icon = { Icon(Icons.Outlined.ChatBubbleOutline, null) },
                            label = { Text("mesajlar") },
                        )
                        NavigationBarItem(
                            selected = destination?.hasRoute<EventsRoute>() == true,
                            onClick = { top(EventsRoute) },
                            icon = { Icon(Icons.Outlined.Notifications, null) },
                            label = { Text("olay") },
                        )
                        NavigationBarItem(
                            selected = destination?.hasRoute<ProfileRoute>() == true,
                            onClick = { top(ProfileRoute) },
                            icon = { Icon(Icons.Outlined.Person, null) },
                            label = { Text("profil") },
                        )
                    }
                }
            },
        ) { padding ->
            NavHost(nav, startDestination = HomeRoute, modifier = Modifier.padding(padding)) {
                composable<HomeRoute> {
                    HomeScreen(::openFeedItem, ::openHighlight, onSearch = { top(SearchRoute) })
                }
                composable<SearchRoute> {
                    SearchScreen(
                        onOpenTitle = { title ->
                            nav.navigate(TopicRoute(title.id, title.link.trim('/').split('/').getOrNull(1).orEmpty(), path = title.link))
                        },
                        onOpenAuthor = { nav.navigate(AuthorRoute(it.slug)) },
                        onOpenFeedItem = ::openFeedItem,
                        onOpenEntryId = { nav.navigate(EntryRoute(it)) },
                    )
                }
                composable<MessagesRoute> {
                    LoginRequiredScreen(
                        title = "mesajlar",
                        message = "mesajlarını görmek ve yazarlara mesaj göndermek için kulzos hesabınla giriş yap.",
                        onLogin = { nav.navigate(LoginRoute) },
                    )
                }
                composable<EventsRoute> {
                    LoginRequiredScreen(
                        title = "olay",
                        message = "olayları görmek için kulzos hesabınla giriş yap.",
                        onLogin = { nav.navigate(LoginRoute) },
                    )
                }
                composable<ProfileRoute> {
                    ProfileGate(
                        onLogin = { nav.navigate(LoginRoute) },
                        onOpenOwnProfile = { nav.navigate(AuthorRoute(it)) },
                        onSettings = { nav.navigate(SettingsRoute) },
                    )
                }
                composable<SettingsRoute> { SettingsScreen() }
                composable<LoginRoute> {
                    LoginScreen(onBack = { nav.popBackStack() }, onLoggedIn = { nav.popBackStack() })
                }
                composable<TopicRoute> {
                    TopicScreen(
                        onBack = { nav.popBackStack() },
                        onInternalLink = ::openHref,
                        onAuthor = { nav.navigate(AuthorRoute(it)) },
                        onOpenEntry = { nav.navigate(EntryRoute(it)) },
                    )
                }
                composable<EntryRoute> {
                    EntryScreen(
                        onBack = { nav.popBackStack() },
                        onInternalLink = ::openHref,
                        onAuthor = { nav.navigate(AuthorRoute(it)) },
                        onOpenTopic = { id, slug -> nav.navigate(TopicRoute(id, slug)) },
                    )
                }
                composable<AuthorRoute> {
                    AuthorScreen(
                        onBack = { nav.popBackStack() },
                        onOpenFeedItem = ::openFeedItem,
                        onOpenEntry = { nav.navigate(EntryRoute(it)) },
                    )
                }
            }
        }
    }
}
