package com.kulzos.android.ui.topic

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.LoadState
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemKey
import com.kulzos.android.data.remote.KulzosUrls
import com.kulzos.android.ui.components.EmptyPane
import com.kulzos.android.ui.components.EntryCard
import com.kulzos.android.ui.components.ErrorPane
import com.kulzos.android.ui.components.FeedSkeleton
import com.kulzos.android.ui.components.shareText

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TopicScreen(
    onBack: () -> Unit,
    onInternalLink: (String) -> Unit,
    onAuthor: (String) -> Unit,
    onOpenEntry: (Int) -> Unit,
    showBack: Boolean = true,
    viewModel: TopicViewModel = hiltViewModel(),
) {
    val header by viewModel.header.collectAsStateWithLifecycle()
    val paging = viewModel.entries.collectAsLazyPagingItems()
    val context = LocalContext.current
    val refreshing = paging.loadState.refresh is LoadState.Loading && paging.itemCount > 0
    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                Column {
                    Text(header?.title ?: "başlık", maxLines = 2)
                    header?.let {
                        Text(
                            "${it.totalEntries} girdi · ${it.totalPages} sayfa",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            },
            navigationIcon = {
                if (showBack) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "geri")
                    }
                }
            },
            actions = {
                IconButton(onClick = {
                    val title = header?.title.orEmpty()
                    val link = header?.coreLink?.let { KulzosUrls.absolute(it) }.orEmpty()
                    shareText(context, "$title\n$link")
                }) {
                    Icon(Icons.Outlined.Share, contentDescription = "başlığı paylaş")
                }
            },
        )
        PullToRefreshBox(
            isRefreshing = refreshing,
            onRefresh = { paging.refresh() },
            modifier = Modifier.fillMaxSize(),
        ) {
            when (val refresh = paging.loadState.refresh) {
                is LoadState.Loading -> if (paging.itemCount == 0) FeedSkeleton() else EntryList(
                    paging = paging,
                    parser = viewModel.parser,
                    onInternalLink = onInternalLink,
                    onAuthor = onAuthor,
                    onOpenEntry = onOpenEntry,
                )
                is LoadState.Error -> ErrorPane(
                    refresh.error.message ?: "başlık yüklenemedi",
                    onRetry = { paging.retry() },
                )
                else -> if (paging.itemCount == 0) {
                    EmptyPane("bu başlıkta girdi yok", onRetry = { paging.refresh() })
                } else {
                    EntryList(
                        paging = paging,
                        parser = viewModel.parser,
                        onInternalLink = onInternalLink,
                        onAuthor = onAuthor,
                        onOpenEntry = onOpenEntry,
                    )
                }
            }
        }
    }
}

@Composable
private fun EntryList(
    paging: androidx.paging.compose.LazyPagingItems<com.kulzos.android.domain.Entry>,
    parser: com.kulzos.android.data.remote.KulzosParser,
    onInternalLink: (String) -> Unit,
    onAuthor: (String) -> Unit,
    onOpenEntry: (Int) -> Unit,
) {
    LazyColumn(Modifier.fillMaxSize()) {
        items(count = paging.itemCount, key = paging.itemKey { it.id }) { index ->
            val entry = paging[index] ?: return@items
            EntryCard(
                entry = entry,
                parser = parser,
                onInternalLink = onInternalLink,
                onAuthor = onAuthor,
                onOpenEntry = onOpenEntry,
            )
            HorizontalDivider()
        }
        if (paging.loadState.append is LoadState.Loading) {
            item { FeedSkeleton(rows = 2) }
        }
        val appendError = paging.loadState.append as? LoadState.Error
        if (appendError != null) {
            item {
                ErrorPane(
                    appendError.error.message ?: "devamı yüklenemedi",
                    onRetry = { paging.retry() },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EntryScreen(
    onBack: () -> Unit,
    onInternalLink: (String) -> Unit,
    onAuthor: (String) -> Unit,
    onOpenTopic: (Int, String) -> Unit,
    showBack: Boolean = true,
    viewModel: EntryViewModel = hiltViewModel(),
) {
    val page by viewModel.page.collectAsStateWithLifecycle()
    val loading by viewModel.loading.collectAsStateWithLifecycle()
    val error by viewModel.error.collectAsStateWithLifecycle()
    val context = LocalContext.current
    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(page?.title ?: "girdi") },
            navigationIcon = {
                if (showBack) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "geri")
                    }
                }
            },
            actions = {
                IconButton(onClick = {
                    val entry = page?.entries?.firstOrNull()
                    if (entry != null) {
                        shareText(context, "${page?.title.orEmpty()}\n${KulzosUrls.entry(entry.id)}")
                    }
                }) {
                    Icon(Icons.Outlined.Share, contentDescription = "paylaş")
                }
            },
        )
        when {
            loading -> FeedSkeleton(rows = 3)
            error != null -> ErrorPane(error ?: "hata", onRetry = viewModel::refresh)
            page == null -> ErrorPane("girdi yok", onRetry = viewModel::refresh)
            else -> {
                val current = page!!
                LazyColumn(Modifier.fillMaxSize()) {
                    item {
                        Text(
                            text = "başlığa git",
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .clickable {
                                    onOpenTopic(
                                        current.id,
                                        current.coreLink.trim('/').split('/').getOrNull(1).orEmpty(),
                                    )
                                }
                                .heightIn(min = 48.dp)
                                .padding(horizontal = 20.dp, vertical = 14.dp),
                        )
                    }
                    items(current.entries.size) { index ->
                        val entry = current.entries[index]
                        EntryCard(
                            entry = entry.copy(topicTitle = current.title, topicId = current.id),
                            parser = viewModel.parser,
                            onInternalLink = onInternalLink,
                            onAuthor = onAuthor,
                            onOpenEntry = {},
                        )
                    }
                }
            }
        }
    }
}
