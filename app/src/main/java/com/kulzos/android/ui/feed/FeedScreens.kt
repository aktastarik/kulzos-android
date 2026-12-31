package com.kulzos.android.ui.feed

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kulzos.android.domain.FeedItem
import com.kulzos.android.domain.HomeHighlight
import com.kulzos.android.ui.components.BrandTitle
import com.kulzos.android.ui.components.EmptyPane
import com.kulzos.android.ui.components.ErrorPane
import com.kulzos.android.ui.components.FeedSkeleton
import kotlinx.coroutines.flow.distinctUntilChanged

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GundemScreen(
    onOpenFeedItem: (FeedItem) -> Unit,
    onOpenHighlight: (HomeHighlight) -> Unit,
    viewModel: FeedViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.loadHome() }
    Column(Modifier.fillMaxSize()) {
        TopAppBar(title = { BrandTitle("kulzos") })
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            HomeSection.entries.forEach { section ->
                FilterChip(
                    selected = state.section == section,
                    onClick = { viewModel.loadHome(section) },
                    label = { Text(section.label) },
                    modifier = Modifier.heightIn(min = 40.dp),
                )
            }
        }
        PullToRefreshBox(
            isRefreshing = state.refreshing,
            onRefresh = { viewModel.loadHome(force = true) },
            modifier = Modifier.fillMaxSize(),
        ) {
            when {
                state.loading && state.items.isEmpty() && state.home == null -> FeedSkeleton()
                state.error != null && state.items.isEmpty() && state.home == null ->
                    ErrorPane(state.error ?: "hata", onRetry = { viewModel.loadHome(force = true) })
                state.section == HomeSection.GUNUN -> {
                    val highlight = state.home?.topicOfDay
                    if (highlight == null) {
                        EmptyPane("günün başlığı yok", onRetry = { viewModel.loadHome(force = true) })
                    } else {
                        HighlightCard(highlight, onOpenHighlight)
                    }
                }
                state.items.isEmpty() && state.section != HomeSection.GUNUN ->
                    EmptyPane("bu listede başlık yok", onRetry = { viewModel.loadHome(force = true) })
                else -> FeedList(
                    items = state.items,
                    loadingMore = state.loading,
                    onOpen = onOpenFeedItem,
                    onEnd = { viewModel.loadMoreHome() },
                    header = {
                        if (state.section == HomeSection.GUNDEM) {
                            state.home?.topicOfDay?.let { HighlightCard(it, onOpenHighlight) }
                        }
                        if (state.section == HomeSection.GECENYIL) {
                            state.home?.yearAgo?.let { HighlightCard(it, onOpenHighlight) }
                        }
                    },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BugunScreen(
    onOpenFeedItem: (FeedItem) -> Unit,
    viewModel: FeedViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.loadBugun() }
    Column(Modifier.fillMaxSize()) {
        TopAppBar(title = { BrandTitle("bugün") })
        PullToRefreshBox(
            isRefreshing = state.refreshing,
            onRefresh = { viewModel.loadBugun(force = true) },
            modifier = Modifier.fillMaxSize(),
        ) {
            when {
                state.loading && state.items.isEmpty() -> FeedSkeleton()
                state.error != null && state.items.isEmpty() ->
                    ErrorPane(state.error ?: "hata", onRetry = { viewModel.loadBugun(force = true) })
                state.items.isEmpty() -> EmptyPane("bugün başlık yok", onRetry = { viewModel.loadBugun(force = true) })
                else -> FeedList(
                    items = state.items,
                    loadingMore = state.loading,
                    onOpen = onOpenFeedItem,
                    onEnd = { viewModel.loadMoreBugun() },
                )
            }
        }
    }
}

@Composable
private fun FeedList(
    items: List<FeedItem>,
    loadingMore: Boolean,
    onOpen: (FeedItem) -> Unit,
    onEnd: () -> Unit,
    header: @Composable (() -> Unit)? = null,
) {
    val listState = rememberLazyListState()
    LaunchedEffect(listState, items.size) {
        snapshotFlow { listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0 }
            .distinctUntilChanged()
            .collect { last ->
                if (items.isNotEmpty() && last >= items.lastIndex - 2) onEnd()
            }
    }
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp),
    ) {
        if (header != null) item { header() }
        items(items, key = { "${it.id}-${it.link}" }) { item ->
            FeedRow(item, onOpen)
            HorizontalDivider()
        }
        if (loadingMore) {
            item { FeedSkeleton(rows = 2) }
        }
    }
}

@Composable
fun FeedRow(item: FeedItem, onOpen: (FeedItem) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clickable { onOpen(item) }
            .padding(horizontal = 20.dp, vertical = 14.dp),
    ) {
        Text(item.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(4.dp))
        val meta = buildList {
            item.author?.let { add(it) }
            item.todayCount?.takeIf { it > 0 }?.let { add("$it bugün") }
            item.totalCount?.let { add("$it girdi") }
            item.info?.let { add(it) }
        }.joinToString(" · ")
        if (meta.isNotBlank()) {
            Text(
                meta,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
            )
        }
    }
}

@Composable
fun HighlightCard(highlight: HomeHighlight, onOpen: (HomeHighlight) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onOpen(highlight) }
            .padding(20.dp),
    ) {
        Text("öne çıkan", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(6.dp))
        Text(highlight.topicTitle, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text(highlight.excerpt, style = MaterialTheme.typography.bodyLarge)
        Spacer(Modifier.height(8.dp))
        Text(
            listOfNotNull(highlight.author, highlight.score?.let { "$it artı" }).joinToString(" · "),
            style = MaterialTheme.typography.bodySmall,
        )
    }
}
