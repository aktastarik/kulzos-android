package com.kulzos.android.ui.topic

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemKey
import com.kulzos.android.data.remote.Entry
import com.kulzos.android.data.remote.KulzosLink
import com.kulzos.android.ui.components.ErrorState
import com.kulzos.android.ui.components.LoadingState
import com.kulzos.android.ui.components.RichEntryText
import com.kulzos.android.ui.components.entryShareUrl
import com.kulzos.android.ui.components.shareText
import com.kulzos.android.ui.components.topicShareUrl
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TopicScreen(
    onBack: () -> Unit,
    onOpenLink: (KulzosLink) -> Unit,
    viewModel: TopicViewModel = hiltViewModel(),
) {
    val header by viewModel.header.collectAsStateWithLifecycle()
    val entries = viewModel.entries.collectAsLazyPagingItems()
    val context = LocalContext.current
    val page = header.page

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(page?.title ?: "başlık") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "geri")
                    }
                },
                actions = {
                    if (page != null) {
                        IconButton(onClick = {
                            shareText(context, "${page.title}\n${topicShareUrl(page.topicId, page.path.trim('/').substringAfter('/').substringBefore('/'))}")
                        }) {
                            Icon(Icons.Default.Share, contentDescription = "başlığı paylaş")
                        }
                    }
                },
            )
        },
    ) { padding ->
        when {
            header.loading && page == null && entries.itemCount == 0 -> LoadingState(Modifier.padding(padding))
            header.error != null && page == null && entries.itemCount == 0 ->
                ErrorState(header.error ?: "hata", viewModel::refreshHeader, Modifier.padding(padding))
            else -> LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
            ) {
                item {
                    Text(
                        text = "${page?.totalEntries ?: entries.itemCount} girdi",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                }
                items(count = entries.itemCount, key = entries.itemKey { it.id }) { index ->
                    val entry = entries[index] ?: return@items
                    EntryCard(entry = entry, onOpenLink = onOpenLink)
                    HorizontalDivider()
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EntryScreen(
    onBack: () -> Unit,
    onOpenLink: (KulzosLink) -> Unit,
    onOpenTopic: (Int, String) -> Unit,
    viewModel: EntryViewModel = hiltViewModel(),
) {
    val header by viewModel.header.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val page = header.page
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(page?.title ?: "girdi") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "geri")
                    }
                },
                actions = {
                    page?.entries?.firstOrNull()?.let { entry ->
                        IconButton(onClick = { shareText(context, entryShareUrl(entry.id)) }) {
                            Icon(Icons.Default.Share, contentDescription = "girdiyi paylaş")
                        }
                    }
                },
            )
        },
    ) { padding ->
        when {
            header.loading && page == null -> LoadingState(Modifier.padding(padding))
            header.error != null && page == null ->
                ErrorState(header.error ?: "hata", viewModel::refresh, Modifier.padding(padding))
            page != null -> LazyColumn(Modifier.fillMaxSize().padding(padding)) {
                item {
                    Text(
                        "başlığa git",
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .clickable { onOpenTopic(page.topicId, page.path) }
                            .padding(16.dp),
                    )
                }
                items(page.entries.size) { index ->
                    EntryCard(page.entries[index], onOpenLink)
                }
            }
        }
    }
}

@Composable
fun ResolveScreen(
    onBack: () -> Unit,
    onResolved: (Int, String) -> Unit,
    viewModel: ResolveViewModel = hiltViewModel(),
) {
    val header by viewModel.header.collectAsStateWithLifecycle()
    when {
        header.loading -> LoadingState()
        header.page != null -> {
            val page = header.page!!
            androidx.compose.runtime.LaunchedEffect(page.topicId) {
                onResolved(page.topicId, page.path)
            }
            LoadingState()
        }
        else -> ErrorState(header.error ?: "başlık bulunamadı", onRetry = onBack)
    }
}

@Composable
fun EntryCard(
    entry: Entry,
    onOpenLink: (KulzosLink) -> Unit,
) {
    val context = LocalContext.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        RichEntryText(html = entry.html, onLink = onOpenLink)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                Text(
                    entry.author,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clickable { onOpenLink(KulzosLink.Author(entry.authorSlug)) }
                        .padding(vertical = 6.dp),
                )
                Text(
                    formatDate(entry.createdAtEpochSec),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Column {
                Text(
                    "#${entry.id}",
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .clickable { shareText(context, entryShareUrl(entry.id)) }
                        .padding(vertical = 6.dp),
                )
                Text(
                    "↑${entry.upVotes}  ♥${entry.favoriteCount}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

private fun formatDate(epochSec: Long): String {
    if (epochSec <= 0L) return ""
    return SimpleDateFormat("d MMMM yyyy HH:mm", Locale.forLanguageTag("tr-TR")).format(Date(epochSec * 1000))
}
