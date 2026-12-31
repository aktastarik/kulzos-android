package com.kulzos.android.ui.search

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.kulzos.android.data.repo.KulzosRepository
import com.kulzos.android.domain.AuthorSuggestion
import com.kulzos.android.domain.FeedItem
import com.kulzos.android.domain.TitleSuggestion
import com.kulzos.android.ui.components.ErrorPane
import com.kulzos.android.ui.feed.FeedRow
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SearchUiState(
    val query: String = "",
    val loading: Boolean = false,
    val error: String? = null,
    val titles: List<TitleSuggestion> = emptyList(),
    val authors: List<AuthorSuggestion> = emptyList(),
    val entries: List<FeedItem> = emptyList(),
)

@HiltViewModel
class SearchViewModel @Inject constructor(
    private val repository: KulzosRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(SearchUiState())
    val state: StateFlow<SearchUiState> = _state.asStateFlow()
    private var job: Job? = null

    fun onQuery(value: String) {
        _state.update { it.copy(query = value) }
        job?.cancel()
        job = viewModelScope.launch {
            delay(350)
            search(value)
        }
    }

    fun submit() {
        job?.cancel()
        viewModelScope.launch { search(_state.value.query) }
    }

    private suspend fun search(raw: String) {
        val query = raw.trim()
        if (query.length < 2) {
            _state.update { it.copy(titles = emptyList(), authors = emptyList(), entries = emptyList(), error = null) }
            return
        }
        _state.update { it.copy(loading = true, error = null) }
        try {
            when {
                query.startsWith("@") -> {
                    val authors = repository.searchAuthors(query.removePrefix("@"))
                    _state.update { it.copy(loading = false, authors = authors, titles = emptyList(), entries = emptyList()) }
                }
                query.startsWith("#") -> {
                    _state.update { it.copy(loading = false) }
                }
                else -> {
                    val titles = repository.searchTitles(query)
                    val authors = runCatching { repository.searchAuthors(query) }.getOrDefault(emptyList())
                    val entries = runCatching { repository.searchEntries(query) }.getOrDefault(emptyList())
                    _state.update {
                        it.copy(loading = false, titles = titles, authors = authors, entries = entries)
                    }
                }
            }
        } catch (error: Exception) {
            _state.update { it.copy(loading = false, error = error.message ?: "arama başarısız") }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(
    initialQuery: String = "",
    onOpenTitle: (TitleSuggestion) -> Unit,
    onOpenAuthor: (AuthorSuggestion) -> Unit,
    onOpenFeedItem: (FeedItem) -> Unit,
    onOpenEntryId: (Int) -> Unit,
    viewModel: SearchViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(initialQuery) {
        if (initialQuery.isNotBlank()) viewModel.onQuery(initialQuery)
    }
    Column(Modifier.fillMaxSize()) {
        TopAppBar(title = { com.kulzos.android.ui.components.BrandTitle("ara") })
        OutlinedTextField(
            value = state.query,
            onValueChange = viewModel::onQuery,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            placeholder = { Text("başlık, @yazar veya #girdi") },
            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = {
                val q = state.query.trim()
                if (q.startsWith("#")) q.removePrefix("#").toIntOrNull()?.let(onOpenEntryId)
                else viewModel.submit()
            }),
        )
        when {
            state.error != null -> ErrorPane(state.error ?: "hata", onRetry = viewModel::submit)
            else -> LazyColumn(Modifier.fillMaxSize()) {
                if (state.authors.isNotEmpty()) {
                    item { Text("yazarlar", modifier = Modifier.padding(16.dp)) }
                    items(state.authors, key = { "a-${it.slug}" }) { author ->
                        Text(
                            author.nick,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenAuthor(author) }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                        )
                        HorizontalDivider()
                    }
                }
                if (state.titles.isNotEmpty()) {
                    item { Text("başlıklar", modifier = Modifier.padding(16.dp)) }
                    items(state.titles, key = { "t-${it.id}" }) { title ->
                        Text(
                            title.title,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenTitle(title) }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                        )
                        HorizontalDivider()
                    }
                }
                if (state.entries.isNotEmpty()) {
                    item { Text("girdi geçen başlıklar", modifier = Modifier.padding(16.dp)) }
                    items(state.entries, key = { "e-${it.id}-${it.link}" }) { item ->
                        FeedRow(item, onOpenFeedItem)
                        HorizontalDivider()
                    }
                }
            }
        }
    }
}
