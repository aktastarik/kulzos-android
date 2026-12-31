package com.kulzos.android.ui.search

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kulzos.android.data.remote.KulzosLink
import com.kulzos.android.data.remote.KulzosUrls
import com.kulzos.android.ui.components.EmptyState
import com.kulzos.android.ui.components.ErrorState
import com.kulzos.android.ui.components.LoadingState
import com.kulzos.android.ui.components.TopicRow

@Composable
fun SearchScreen(
    onOpenLink: (KulzosLink) -> Unit,
    viewModel: SearchViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxSize()) {
        OutlinedTextField(
            value = state.query,
            onValueChange = viewModel::onQueryChange,
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            singleLine = true,
            label = { Text("başlık, yazar veya #girdi") },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = {
                val q = state.query.trim()
                when {
                    q.startsWith("#") -> q.removePrefix("#").toIntOrNull()?.let { onOpenLink(KulzosLink.EntryLink(it)) }
                    q.startsWith("@") -> onOpenLink(KulzosLink.Author(q.removePrefix("@").replace(' ', '-')))
                    q.isNotBlank() -> onOpenLink(KulzosLink.Search(q))
                }
            }),
        )
        when {
            state.loading -> LoadingState()
            state.error != null -> ErrorState(state.error ?: "hata", onRetry = { viewModel.search() })
            state.query.length < 2 -> EmptyState("aramak için en az iki harf yaz")
            state.titles.isEmpty() && state.authors.isEmpty() && state.entries.isEmpty() ->
                EmptyState("sonuç yok")
            else -> LazyColumn(Modifier.fillMaxSize()) {
                if (state.titles.isNotEmpty()) {
                    item { SectionLabel("başlıklar") }
                    items(state.titles, key = { "t-${it.id}" }) { item ->
                        TopicRow(item.title, null, null) {
                            onOpenLink(KulzosUrls.parseLink(item.link).takeUnless { it is KulzosLink.Unknown } ?: KulzosLink.Topic(item.id, ""))
                        }
                    }
                }
                if (state.authors.isNotEmpty()) {
                    item { SectionLabel("yazarlar") }
                    items(state.authors, key = { "a-${it.slug}" }) { item ->
                        TopicRow(item.nick, "yazar", null) { onOpenLink(KulzosLink.Author(item.slug)) }
                    }
                }
                if (state.entries.isNotEmpty()) {
                    item { SectionLabel("girdiler") }
                    items(state.entries, key = { "e-${it.id}" }) { item ->
                        TopicRow(item.title, item.author, null) {
                            onOpenLink(KulzosUrls.parseLink(item.link))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
    )
}
