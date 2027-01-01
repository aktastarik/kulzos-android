package com.kulzos.android.ui.topic

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kulzos.android.data.remote.KulzosUrls
import com.kulzos.android.data.settings.ThemeMode
import com.kulzos.android.domain.Entry
import com.kulzos.android.ui.components.EmptyPane
import com.kulzos.android.ui.components.EntryCard
import com.kulzos.android.ui.components.ErrorPane
import com.kulzos.android.ui.components.FeedSkeleton
import com.kulzos.android.ui.components.shareText
import com.kulzos.android.ui.settings.SettingsViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TopicScreen(
    onBack: () -> Unit,
    onInternalLink: (String) -> Unit,
    onAuthor: (String) -> Unit,
    onOpenEntry: (Int) -> Unit,
    showBack: Boolean = true,
    viewModel: TopicViewModel = hiltViewModel(),
    settingsViewModel: SettingsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val settings by settingsViewModel.settings.collectAsStateWithLifecycle()
    val page = state.page
    var sheet by remember { mutableStateOf(false) }
    var menuEntry by remember { mutableStateOf<Entry?>(null) }
    val context = LocalContext.current
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        TopAppBar(
            title = { Text(page?.title ?: "başlık", maxLines = 2, fontWeight = FontWeight.Bold) },
            navigationIcon = {
                if (showBack) IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "geri")
                }
            },
            actions = {
                IconButton(onClick = {
                    val link = page?.coreLink?.let(KulzosUrls::absolute) ?: return@IconButton
                    shareText(context, link)
                }) { Icon(Icons.Outlined.Edit, contentDescription = "sitede aç") }
            },
        )
        Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("${page?.totalEntries ?: 0} girdi", color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.weight(1f))
            listOf(ThemeMode.LIGHT to "açık", ThemeMode.SEPIA to "sepya", ThemeMode.DARK to "koyu").forEach { (mode, label) ->
                FilterChip(
                    selected = settings.themeMode == mode,
                    onClick = { settingsViewModel.setTheme(mode) },
                    label = { Text(label) },
                )
            }
        }
        if (page != null) {
            PagerBar(
                page = page.page,
                total = page.totalPages,
                onFirst = { viewModel.load(1) },
                onPrev = { viewModel.load((page.page - 1).coerceAtLeast(1)) },
                onNext = { viewModel.load((page.page + 1).coerceAtMost(page.totalPages)) },
                onLast = { viewModel.load(page.totalPages) },
                onPick = { sheet = true },
            )
        }
        PullToRefreshBox(
            isRefreshing = state.refreshing,
            onRefresh = { viewModel.load(page?.page ?: 1, force = true) },
            modifier = Modifier.fillMaxSize(),
        ) {
            when {
                state.loading -> FeedSkeleton()
                state.error != null && page == null -> ErrorPane(state.error ?: "hata", onRetry = { viewModel.load(1, force = true) })
                page == null || page.entries.isEmpty() -> EmptyPane("bu sayfada girdi yok", onRetry = { viewModel.load(page?.page ?: 1, true) })
                else -> LazyColumn(Modifier.fillMaxSize()) {
                    items(page.entries.size, key = { page.entries[it].id }) { index ->
                        val entry = page.entries[index]
                        EntryCard(
                            entry = entry,
                            parser = viewModel.parser,
                            onInternalLink = onInternalLink,
                            onAuthor = onAuthor,
                            onOpenEntry = onOpenEntry,
                            onLongPress = { menuEntry = entry },
                        )
                    }
                }
            }
        }
    }
    if (sheet && page != null) {
        ModalBottomSheet(onDismissRequest = { sheet = false }, sheetState = rememberModalBottomSheetState()) {
            Column(Modifier.padding(20.dp)) {
                Text("sayfa seç", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text("${page.totalPages} sayfa · ${page.totalEntries} girdi", color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(12.dp))
                LazyVerticalGrid(columns = GridCells.Fixed(6), modifier = Modifier.height(220.dp)) {
                    items((1..page.totalPages).toList()) { number ->
                        TextButton(onClick = {
                            sheet = false
                            viewModel.load(number)
                        }) { Text("$number", fontWeight = if (number == page.page) FontWeight.ExtraBold else FontWeight.Medium) }
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { sheet = false; viewModel.load(1) }, modifier = Modifier.weight(1f)) { Text("ilk sayfa") }
                    OutlinedButton(onClick = { sheet = false; viewModel.load(page.totalPages) }, modifier = Modifier.weight(1f)) { Text("son sayfa") }
                    OutlinedButton(onClick = {
                        sheet = false
                        viewModel.load((1..page.totalPages).random())
                    }, modifier = Modifier.weight(1f)) { Text("rastgele") }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
    menuEntry?.let { entry ->
        ModalBottomSheet(onDismissRequest = { menuEntry = null }) {
            Column(Modifier.padding(12.dp)) {
                TextButton(onClick = {
                    copyText(context, entryPlain(viewModel.parser, entry))
                    menuEntry = null
                }) { Text("kopyala") }
                TextButton(onClick = {
                    copyText(context, "(bkz: ${entry.topicTitle.orEmpty()}) #${entry.id}")
                    menuEntry = null
                }) { Text("alıntıla") }
                TextButton(onClick = {
                    shareText(context, KulzosUrls.entry(entry.id))
                    menuEntry = null
                }) { Text("paylaş") }
            }
        }
    }
}

@Composable
private fun PagerBar(
    page: Int,
    total: Int,
    onFirst: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onLast: () -> Unit,
    onPick: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(MaterialTheme.colorScheme.surface)
            .padding(4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        TextButton(onClick = onFirst) { Text("ilk") }
        TextButton(onClick = onPrev) { Text("‹") }
        TextButton(onClick = onPick) { Text("$page / $total ▾", fontWeight = FontWeight.ExtraBold) }
        TextButton(onClick = onNext) { Text("›") }
        TextButton(onClick = onLast) { Text("son") }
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
    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(page?.title ?: "girdi") },
            navigationIcon = {
                if (showBack) IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "geri")
                }
            },
        )
        when {
            loading -> FeedSkeleton(rows = 3)
            error != null -> ErrorPane(error ?: "hata", onRetry = viewModel::refresh)
            page == null -> ErrorPane("girdi yok", onRetry = viewModel::refresh)
            else -> {
                val current = page!!
                LazyColumn {
                    item {
                        TextButton(onClick = {
                            onOpenTopic(current.id, current.coreLink.trim('/').split('/').getOrNull(1).orEmpty())
                        }) { Text("başlığa git") }
                    }
                    items(current.entries.size) { index ->
                        EntryCard(
                            entry = current.entries[index].copy(topicTitle = current.title, topicId = current.id),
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

private fun copyText(context: Context, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboard.setPrimaryClip(ClipData.newPlainText("kulzos", text))
}

private fun entryPlain(parser: com.kulzos.android.data.remote.KulzosParser, entry: Entry): String =
    parser.parseEntryHtml(entry.html).joinToString("") {
        when (it) {
            is com.kulzos.android.domain.EntrySpan.Text -> it.value
            is com.kulzos.android.domain.EntrySpan.Break -> "\n"
            is com.kulzos.android.domain.EntrySpan.InternalLink -> it.label
            is com.kulzos.android.domain.EntrySpan.ExternalLink -> it.label
        }
    }
