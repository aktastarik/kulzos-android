package com.kulzos.android.ui.author

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kulzos.android.data.remote.AuthorEntryPreview
import com.kulzos.android.data.remote.KulzosLink
import com.kulzos.android.data.remote.KulzosUrls
import com.kulzos.android.ui.components.ErrorState
import com.kulzos.android.ui.components.LoadingState
import com.kulzos.android.ui.components.TopicRow

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuthorScreen(
    onBack: () -> Unit,
    onOpenLink: (KulzosLink) -> Unit,
    viewModel: AuthorViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val profile = state.profile
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(profile?.nick ?: "yazar") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "geri")
                    }
                },
            )
        },
    ) { padding ->
        when {
            state.loading && profile == null -> LoadingState(Modifier.padding(padding))
            state.error != null && profile == null ->
                ErrorState(state.error ?: "hata", viewModel::refresh, Modifier.padding(padding))
            profile != null -> LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
            ) {
                item {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(profile.nick, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                        profile.bio?.let { Text(it, style = MaterialTheme.typography.bodyLarge) }
                        if (profile.badges.isNotEmpty()) {
                            Text(profile.badges.joinToString(" · "), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        profile.stats.chunked(2).forEach { row ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                row.forEach { (label, value) ->
                                    Text("$label: $value", style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                        profile.contentCounts.take(4).forEach { (label, value) ->
                            Text("$label: $value", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
                if (profile.recentEntries.isNotEmpty()) {
                    item { Text("son yazdıkları", modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp), style = MaterialTheme.typography.titleMedium) }
                    items(profile.recentEntries) { preview -> PreviewRow(preview, onOpenLink) }
                }
                if (profile.featuredEntries.isNotEmpty()) {
                    item { Text("öne çıkanlar", modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp), style = MaterialTheme.typography.titleMedium) }
                    items(profile.featuredEntries) { preview -> PreviewRow(preview, onOpenLink) }
                }
                profile.firstEntry?.let { first ->
                    item { Text("ilk girdisi", modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp), style = MaterialTheme.typography.titleMedium) }
                    item { PreviewRow(first, onOpenLink) }
                }
            }
        }
    }
}

@Composable
private fun PreviewRow(preview: AuthorEntryPreview, onOpenLink: (KulzosLink) -> Unit) {
    TopicRow(
        title = preview.topicTitle,
        subtitle = preview.excerpt,
        trailing = preview.meta,
        onClick = {
            preview.entryId?.let { onOpenLink(KulzosLink.EntryLink(it)) }
                ?: preview.topicId?.let {
                    onOpenLink(
                        KulzosUrls.parseLink(preview.topicPath).takeUnless { link -> link is KulzosLink.Unknown }
                            ?: KulzosLink.Topic(it, ""),
                    )
                }
        },
    )
}
