package com.kulzos.android.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.kulzos.android.data.remote.KulzosLink
import com.kulzos.android.ui.author.AuthorScreen
import com.kulzos.android.ui.components.openKulzosLink
import com.kulzos.android.ui.feed.AgendaScreen
import com.kulzos.android.ui.feed.TodayScreen
import com.kulzos.android.ui.navigation.AuthorRoute
import com.kulzos.android.ui.navigation.EntryRoute
import com.kulzos.android.ui.navigation.FeedRoute
import com.kulzos.android.ui.navigation.ResolveRoute
import com.kulzos.android.ui.navigation.SearchRoute
import com.kulzos.android.ui.navigation.SettingsRoute
import com.kulzos.android.ui.navigation.TodayRoute
import com.kulzos.android.ui.navigation.TopicRoute
import com.kulzos.android.ui.search.SearchScreen
import com.kulzos.android.ui.settings.SettingsScreen
import com.kulzos.android.ui.topic.EntryScreen
import com.kulzos.android.ui.topic.ResolveScreen
import com.kulzos.android.ui.topic.TopicScreen

@Composable
fun KulzosRoot() {
    val navController = rememberNavController()
    val context = LocalContext.current
    val backStack by navController.currentBackStackEntryAsState()
    val destination = backStack?.destination
    val topLevel = listOf(FeedRoute, TodayRoute, SearchRoute, SettingsRoute)
    val showBottomBar = topLevel.any { route ->
        destination?.hierarchy?.any { it.hasRoute(route::class) } == true
    }

    fun open(link: KulzosLink) = openKulzosLink(navController, context, link)

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    NavigationBarItem(
                        selected = destination?.hierarchy?.any { it.hasRoute<FeedRoute>() } == true,
                        onClick = { navController.navigate(FeedRoute) { launchSingleTop = true } },
                        icon = { Icon(Icons.Default.Whatshot, contentDescription = "gündem") },
                        label = { Text("gündem") },
                    )
                    NavigationBarItem(
                        selected = destination?.hierarchy?.any { it.hasRoute<TodayRoute>() } == true,
                        onClick = { navController.navigate(TodayRoute) { launchSingleTop = true } },
                        icon = { Icon(Icons.Default.DateRange, contentDescription = "bugün") },
                        label = { Text("bugün") },
                    )
                    NavigationBarItem(
                        selected = destination?.hierarchy?.any { it.hasRoute<SearchRoute>() } == true,
                        onClick = { navController.navigate(SearchRoute) { launchSingleTop = true } },
                        icon = { Icon(Icons.Default.Search, contentDescription = "ara") },
                        label = { Text("ara") },
                    )
                    NavigationBarItem(
                        selected = destination?.hierarchy?.any { it.hasRoute<SettingsRoute>() } == true,
                        onClick = { navController.navigate(SettingsRoute) { launchSingleTop = true } },
                        icon = { Icon(Icons.Default.Settings, contentDescription = "ayarlar") },
                        label = { Text("ayarlar") },
                    )
                }
            }
        },
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = FeedRoute,
            modifier = Modifier.padding(padding),
        ) {
            composable<FeedRoute> { AgendaScreen(onOpenLink = ::open) }
            composable<TodayRoute> { TodayScreen(onOpenLink = ::open) }
            composable<SearchRoute> { SearchScreen(onOpenLink = ::open) }
            composable<SettingsRoute> { SettingsScreen() }
            composable<TopicRoute> {
                TopicScreen(onBack = { navController.popBackStack() }, onOpenLink = ::open)
            }
            composable<EntryRoute> {
                EntryScreen(
                    onBack = { navController.popBackStack() },
                    onOpenLink = ::open,
                    onOpenTopic = { id, path ->
                        navController.navigate(TopicRoute(topicId = id, path = path))
                    },
                )
            }
            composable<AuthorRoute> {
                AuthorScreen(onBack = { navController.popBackStack() }, onOpenLink = ::open)
            }
            composable<ResolveRoute> { entry ->
                val route = entry.toRoute<ResolveRoute>()
                ResolveScreen(
                    onBack = { navController.popBackStack() },
                    onResolved = { id, path ->
                        navController.navigate(TopicRoute(topicId = id, path = path)) {
                            popUpTo(route) { inclusive = true }
                        }
                    },
                )
            }
        }
    }
}
