package com.kulzos.android.ui.topic

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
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
import com.kulzos.android.ui.components.EntryCard
import com.kulzos.android.ui.components.ErrorPane
import com.kulzos.android.ui.components.LoadingPane
import com.kulzos.android.ui.components.shareText

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TopicScreen(
    onBack: () -> Unit,
    onInternalLink: (String) -> Unit,
    onAuthor: (String) -> Unit,
    onOpenEntry: (Int) -> Unit,
    viewModel: TopicViewModel = hiltViewModel(),
) {
    val header by viewModel.header.collectAsStateWithLifecycle()
    val paging = viewModel.entries.collectAsLazyPagingItems()
    val context = LocalContext.current
    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                Column {
                    Text(header?.title ?: "başlık")
                    header?.let {
                        Text(
                            "${it.totalEntries} girdi · ${it.totalPages} sayfa",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "geri")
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
        when (val refresh = paging.loadState.refresh) {
            is LoadState.Loading -> LoadingPane()
            is LoadState.Error -> ErrorPane(
                refresh.error.message ?: "başlık yüklenemedi",
                onRetry = { paging.retry() },
            )
            else -> LazyColumn(Modifier.fillMaxSize()) {
                items(count = paging.itemCount, key = paging.itemKey { it.id }) { index ->
                    val entry = paging[index] ?: return@items
                    EntryCard(
                        entry = entry,
                        parser = viewModel.parser,
                        onInternalLink = onInternalLink,
                        onAuthor = onAuthor,
                        onOpenEntry = onOpenEntry,
                    )
                    HorizontalDivider()
                }
                if (paging.loadState.append is LoadState.Loading) {
                    item { Text("yükleniyor…", modifier = Modifier.padding(16.dp)) }
                }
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
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "geri")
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
            loading -> LoadingPane()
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
                                .clickable { onOpenTopic(current.id, current.coreLink.trim('/').split('/').getOrNull(1).orEmpty()) }
                                .padding(16.dp),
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
