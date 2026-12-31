package com.kulzos.android.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material.icons.outlined.Whatshot
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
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
import com.kulzos.android.ui.nav.DetailPlaceholderRoute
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
    KulzosTheme(settings = settings) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val wide = maxWidth >= 840.dp
            val rail = maxWidth >= 600.dp
            KulzosScaffold(wide = wide, useRail = rail)
        }
    }
}

@Composable
private fun KulzosScaffold(wide: Boolean, useRail: Boolean) {
    val listNav = rememberNavController()
    val detailNav = rememberNavController()
    val listEntry by listNav.currentBackStackEntryAsState()
    val detailEntry by detailNav.currentBackStackEntryAsState()
    val destination = listEntry?.destination
    val topLevel = destination?.hierarchy?.any {
        it.hasRoute<GundemRoute>() || it.hasRoute<BugunRoute>() ||
            it.hasRoute<SearchRoute>() || it.hasRoute<SettingsRoute>()
    } == true
    val context = LocalContext.current
    val detailOpen = wide && detailEntry?.destination?.hasRoute<DetailPlaceholderRoute>() != true

    LaunchedEffect(wide, destination) {
        if (wide && destination != null && !topLevel) {
            listNav.popBackStack(listNav.graph.findStartDestination().id, inclusive = false)
        }
    }

    fun contentNav(): NavHostController = if (wide) detailNav else listNav

    fun openHref(href: String) {
        when (val dest = LinkHandler.resolve(href)) {
            is AppDestination.Topic -> contentNav().navigate(dest.route)
            is AppDestination.Entry -> contentNav().navigate(dest.route)
            is AppDestination.Author -> contentNav().navigate(dest.route)
            is AppDestination.Search -> listNav.navigate(SearchRoute) { launchSingleTop = true }
            is AppDestination.External -> openExternal(context, dest.href)
        }
    }

    fun openFeedItem(item: FeedItem) {
        if (item.isEntry) {
            contentNav().navigate(EntryRoute(item.id))
        } else {
            val filter = when {
                item.link.contains("/bugun") -> "bugun"
                item.link.contains("/gecenyil") -> "gecenyil"
                else -> ""
            }
            contentNav().navigate(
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
        else highlight.entryId?.let { contentNav().navigate(EntryRoute(it)) }
    }

    fun goTop(route: Any) {
        listNav.navigate(route) {
            popUpTo(listNav.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    BackHandler(enabled = detailOpen) {
        if (!detailNav.popBackStack()) {
            detailNav.navigate(DetailPlaceholderRoute) { launchSingleTop = true }
        }
    }

    Scaffold(
        bottomBar = {
            if (!useRail && (topLevel || wide)) {
                KulzosBottomBar(destinationHas = { destination?.hasRoute(it) == true }, onSelect = ::goTop)
            }
        },
    ) { padding ->
        Row(Modifier.fillMaxSize().padding(padding)) {
            if (useRail) {
                KulzosRail(destinationHas = { destination?.hasRoute(it) == true }, onSelect = ::goTop)
            }
            if (wide) {
                Box(Modifier.weight(0.42f).fillMaxHeight()) {
                    ListNavHost(
                        navController = listNav,
                        onOpenFeedItem = ::openFeedItem,
                        onOpenHighlight = ::openHighlight,
                        onOpenTitle = { title ->
                            contentNav().navigate(
                                TopicRoute(
                                    id = title.id,
                                    slug = title.link.trim('/').split('/').getOrNull(1).orEmpty(),
                                    path = title.link,
                                ),
                            )
                        },
                        onOpenAuthor = { contentNav().navigate(AuthorRoute(it)) },
                        onOpenEntryId = { contentNav().navigate(EntryRoute(it)) },
                    )
                }
                VerticalDivider(Modifier.fillMaxHeight().width(1.dp))
                Box(Modifier.weight(0.58f).fillMaxHeight()) {
                    DetailNavHost(
                        navController = detailNav,
                        onHref = ::openHref,
                        onAuthor = { detailNav.navigate(AuthorRoute(it)) },
                        onEntry = { detailNav.navigate(EntryRoute(it)) },
                        onTopic = { id, slug -> detailNav.navigate(TopicRoute(id = id, slug = slug)) },
                        onFeedItem = ::openFeedItem,
                    )
                }
            } else {
                CompactNavHost(
                    navController = listNav,
                    onOpenFeedItem = ::openFeedItem,
                    onOpenHighlight = ::openHighlight,
                    onHref = ::openHref,
                )
            }
        }
    }
}

@Composable
private fun ListNavHost(
    navController: NavHostController,
    onOpenFeedItem: (FeedItem) -> Unit,
    onOpenHighlight: (HomeHighlight) -> Unit,
    onOpenTitle: (com.kulzos.android.domain.TitleSuggestion) -> Unit,
    onOpenAuthor: (String) -> Unit,
    onOpenEntryId: (Int) -> Unit,
) {
    NavHost(navController, startDestination = GundemRoute, modifier = Modifier.fillMaxSize()) {
        composable<GundemRoute> { GundemScreen(onOpenFeedItem, onOpenHighlight) }
        composable<BugunRoute> { BugunScreen(onOpenFeedItem) }
        composable<SearchRoute> {
            SearchScreen(
                onOpenTitle = onOpenTitle,
                onOpenAuthor = { onOpenAuthor(it.slug) },
                onOpenFeedItem = onOpenFeedItem,
                onOpenEntryId = onOpenEntryId,
            )
        }
        composable<SettingsRoute> { SettingsScreen() }
    }
}

@Composable
private fun DetailNavHost(
    navController: NavHostController,
    onHref: (String) -> Unit,
    onAuthor: (String) -> Unit,
    onEntry: (Int) -> Unit,
    onTopic: (Int, String) -> Unit,
    onFeedItem: (FeedItem) -> Unit,
) {
    NavHost(
        navController = navController,
        startDestination = DetailPlaceholderRoute,
        modifier = Modifier.fillMaxSize(),
        enterTransition = { fadeIn() + slideInHorizontally { it / 10 } },
        exitTransition = { fadeOut() + slideOutHorizontally { -it / 12 } },
    ) {
        composable<DetailPlaceholderRoute> {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    "okumak için bir başlık seç",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                )
            }
        }
        composable<TopicRoute> {
            TopicScreen(
                onBack = { navController.popBackStack() },
                onInternalLink = onHref,
                onAuthor = onAuthor,
                onOpenEntry = onEntry,
                showBack = navController.previousBackStackEntry != null,
            )
        }
        composable<EntryRoute> {
            EntryScreen(
                onBack = { navController.popBackStack() },
                onInternalLink = onHref,
                onAuthor = onAuthor,
                onOpenTopic = onTopic,
            )
        }
        composable<AuthorRoute> {
            AuthorScreen(
                onBack = { navController.popBackStack() },
                onOpenFeedItem = onFeedItem,
                onOpenEntry = onEntry,
            )
        }
    }
}

@Composable
private fun CompactNavHost(
    navController: NavHostController,
    onOpenFeedItem: (FeedItem) -> Unit,
    onOpenHighlight: (HomeHighlight) -> Unit,
    onHref: (String) -> Unit,
) {
    NavHost(
        navController = navController,
        startDestination = GundemRoute,
        modifier = Modifier.fillMaxSize(),
        enterTransition = { fadeIn() + slideInHorizontally { it / 12 } },
        exitTransition = { fadeOut() },
        popEnterTransition = { fadeIn() },
        popExitTransition = { fadeOut() + slideOutHorizontally { it / 12 } },
    ) {
        composable<GundemRoute> { GundemScreen(onOpenFeedItem, onOpenHighlight) }
        composable<BugunRoute> { BugunScreen(onOpenFeedItem) }
        composable<SearchRoute> {
            SearchScreen(
                onOpenTitle = { title ->
                    navController.navigate(
                        TopicRoute(
                            id = title.id,
                            slug = title.link.trim('/').split('/').getOrNull(1).orEmpty(),
                            path = title.link,
                        ),
                    )
                },
                onOpenAuthor = { navController.navigate(AuthorRoute(it.slug)) },
                onOpenFeedItem = onOpenFeedItem,
                onOpenEntryId = { navController.navigate(EntryRoute(it)) },
            )
        }
        composable<SettingsRoute> { SettingsScreen() }
        composable<TopicRoute> {
            TopicScreen(
                onBack = { navController.popBackStack() },
                onInternalLink = onHref,
                onAuthor = { navController.navigate(AuthorRoute(it)) },
                onOpenEntry = { navController.navigate(EntryRoute(it)) },
            )
        }
        composable<EntryRoute> {
            EntryScreen(
                onBack = { navController.popBackStack() },
                onInternalLink = onHref,
                onAuthor = { navController.navigate(AuthorRoute(it)) },
                onOpenTopic = { id, slug -> navController.navigate(TopicRoute(id = id, slug = slug)) },
            )
        }
        composable<AuthorRoute> {
            AuthorScreen(
                onBack = { navController.popBackStack() },
                onOpenFeedItem = onOpenFeedItem,
                onOpenEntry = { navController.navigate(EntryRoute(it)) },
            )
        }
    }
}

@Composable
private fun KulzosBottomBar(
    destinationHas: (kotlin.reflect.KClass<*>) -> Boolean,
    onSelect: (Any) -> Unit,
) {
    NavigationBar {
        topDestinations.forEach { item ->
            NavigationBarItem(
                selected = destinationHas(item.routeClass),
                onClick = { onSelect(item.route) },
                icon = { Icon(item.icon, contentDescription = item.label) },
                label = { Text(item.label) },
            )
        }
    }
}

@Composable
private fun KulzosRail(
    destinationHas: (kotlin.reflect.KClass<*>) -> Boolean,
    onSelect: (Any) -> Unit,
) {
    NavigationRail(Modifier.fillMaxHeight()) {
        topDestinations.forEach { item ->
            NavigationRailItem(
                selected = destinationHas(item.routeClass),
                onClick = { onSelect(item.route) },
                icon = { Icon(item.icon, contentDescription = item.label) },
                label = { Text(item.label) },
            )
        }
    }
}

private data class TopDestination(
    val route: Any,
    val routeClass: kotlin.reflect.KClass<*>,
    val label: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
)

private val topDestinations = listOf(
    TopDestination(GundemRoute, GundemRoute::class, "gündem", Icons.Outlined.Whatshot),
    TopDestination(BugunRoute, BugunRoute::class, "bugün", Icons.Outlined.Today),
    TopDestination(SearchRoute, SearchRoute::class, "ara", Icons.Outlined.Search),
    TopDestination(SettingsRoute, SettingsRoute::class, "ayarlar", Icons.Outlined.Settings),
)
