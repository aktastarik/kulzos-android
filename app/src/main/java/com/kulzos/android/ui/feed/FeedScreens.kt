package com.kulzos.android.ui.feed

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemKey
import com.kulzos.android.data.remote.FeedItem
import com.kulzos.android.data.remote.FeedItemKind
import com.kulzos.android.data.remote.KulzosLink
import com.kulzos.android.data.remote.KulzosUrls
import com.kulzos.android.ui.components.EmptyState
import com.kulzos.android.ui.components.ErrorState
import com.kulzos.android.ui.components.LoadingState
import com.kulzos.android.ui.components.TopicRow

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AgendaScreen(
    onOpenLink: (KulzosLink) -> Unit,
    viewModel: FeedViewModel = hiltViewModel(),
) {
    val tabs = listOf("gündem", "günün başlığı", "bir yıl önce", "en beğenilenler")
    var selected by rememberSaveable { mutableIntStateOf(0) }
    val homeState by viewModel.homeState.collectAsStateWithLifecycle()

    Column(Modifier.fillMaxSize()) {
        ScrollableTabRow(selectedTabIndex = selected, edgePadding = 12.dp) {
            tabs.forEachIndexed { index, title ->
                Tab(
                    selected = selected == index,
                    onClick = { selected = index },
                    text = { Text(title) },
                )
            }
        }
        when (selected) {
            0 -> FeedList(viewModel.agenda, onOpenLink)
            1 -> TopicOfTheDay(homeState, onOpenLink, viewModel::refreshHome)
            2 -> LastYearTab(homeState, viewModel, onOpenLink)
            else -> FeedList(viewModel.mostLiked, onOpenLink)
        }
    }
}

@Composable
fun TodayScreen(
    onOpenLink: (KulzosLink) -> Unit,
    viewModel: FeedViewModel = hiltViewModel(),
) {
    Column(Modifier.fillMaxSize()) {
        Text(
            "bugün",
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
        )
        FeedList(viewModel.today, onOpenLink)
    }
}

@Composable
private fun FeedList(
    flow: kotlinx.coroutines.flow.Flow<androidx.paging.PagingData<FeedItem>>,
    onOpenLink: (KulzosLink) -> Unit,
) {
    val items = flow.collectAsLazyPagingItems()
    when {
        items.loadState.refresh is androidx.paging.LoadState.Loading && items.itemCount == 0 -> LoadingState()
        items.loadState.refresh is androidx.paging.LoadState.Error && items.itemCount == 0 -> {
            val error = items.loadState.refresh as androidx.paging.LoadState.Error
            ErrorState(error.error.message ?: "Liste yüklenemedi", onRetry = { items.retry() })
        }
        items.itemCount == 0 -> EmptyState("şimdilik kayıt yok")
        else -> LazyColumn(Modifier.fillMaxSize()) {
            items(count = items.itemCount, key = items.itemKey { "${it.kind}-${it.id}" }) { index ->
                val item = items[index] ?: return@items
                val subtitle = buildString {
                    item.author?.let { append(it) }
                    if (item.totalEntryCount > 0) {
                        if (isNotEmpty()) append(" · ")
                        append("${item.totalEntryCount} girdi")
                    }
                }
                TopicRow(
                    title = item.title,
                    subtitle = subtitle.ifBlank { null },
                    trailing = if (item.todayEntryCount > 0) "${item.todayEntryCount}" else item.info,
                    onClick = { onOpenLink(KulzosUrls.parseLink(item.link).let { link ->
                        if (link is KulzosLink.Unknown && item.kind == FeedItemKind.TOPIC) {
                            KulzosLink.Topic(item.id, "")
                        } else if (link is KulzosLink.Unknown) {
                            KulzosLink.EntryLink(item.id)
                        } else link
                    }) },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TopicOfTheDay(
    state: HomeUiState,
    onOpenLink: (KulzosLink) -> Unit,
    onRefresh: () -> Unit,
) {
    PullToRefreshBox(isRefreshing = state.loading, onRefresh = onRefresh, modifier = Modifier.fillMaxSize()) {
        when {
            state.loading && state.home == null -> LoadingState()
            state.error != null && state.home == null -> ErrorState(state.error, onRefresh)
            state.home?.topicOfTheDay == null -> EmptyState("günün başlığı yok")
            else -> {
                val highlight = state.home.topicOfTheDay!!
                LazyColumn(Modifier.fillMaxSize()) {
                    item {
                        TopicRow(
                            title = highlight.title,
                            subtitle = highlight.excerpt,
                            trailing = highlight.meta,
                            onClick = {
                                highlight.topicId?.let {
                                    onOpenLink(KulzosUrls.parseLink(highlight.topicPath).takeUnless { l -> l is KulzosLink.Unknown }
                                        ?: KulzosLink.Topic(it, ""))
                                }
                            },
                        )
                        highlight.author?.let { author ->
                            TopicRow(
                                title = author,
                                subtitle = "yazar",
                                trailing = null,
                                onClick = { highlight.authorSlug?.let { onOpenLink(KulzosLink.Author(it)) } },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LastYearTab(
    state: HomeUiState,
    viewModel: FeedViewModel,
    onOpenLink: (KulzosLink) -> Unit,
) {
    val highlight = state.home?.oneYearAgo
    Column(Modifier.fillMaxSize()) {
        if (highlight != null) {
            TopicRow(
                title = highlight.title,
                subtitle = highlight.excerpt,
                trailing = highlight.meta ?: "bir yıl önce bugün",
                onClick = {
                    highlight.topicId?.let {
                        onOpenLink(
                            KulzosUrls.parseLink(highlight.topicPath).takeUnless { l -> l is KulzosLink.Unknown }
                                ?: KulzosLink.Topic(it, ""),
                        )
                    }
                },
            )
        }
        FeedList(viewModel.lastYear, onOpenLink)
    }
}
