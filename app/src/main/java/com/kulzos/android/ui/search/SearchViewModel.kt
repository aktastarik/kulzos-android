package com.kulzos.android.ui.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kulzos.android.data.remote.AuthorSuggestion
import com.kulzos.android.data.remote.FeedItem
import com.kulzos.android.data.remote.TitleSuggestion
import com.kulzos.android.data.repository.KulzosRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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
    private var searchJob: Job? = null

    fun onQueryChange(query: String) {
        _state.value = _state.value.copy(query = query)
        searchJob?.cancel()
        if (query.trim().length < 2) {
            _state.value = _state.value.copy(titles = emptyList(), authors = emptyList(), entries = emptyList(), loading = false)
            return
        }
        searchJob = viewModelScope.launch {
            delay(400)
            search(query.trim())
        }
    }

    fun search(query: String = _state.value.query.trim()) {
        if (query.isBlank()) return
        viewModelScope.launch {
            _state.value = _state.value.copy(loading = true, error = null, query = query)
            runCatching {
                when {
                    query.startsWith("@") -> {
                        val authors = repository.searchAuthors(query.removePrefix("@"))
                        Triple(emptyList<TitleSuggestion>(), authors, emptyList<FeedItem>())
                    }
                    query.startsWith("#") -> Triple(emptyList(), emptyList(), emptyList())
                    else -> {
                        val titles = repository.searchTitles(query)
                        val authors = repository.searchAuthors(query)
                        val entries = runCatching { repository.searchEntries(query, 1) }.getOrDefault(emptyList())
                        Triple(titles, authors, entries)
                    }
                }
            }.onSuccess { (titles, authors, entries) ->
                _state.value = _state.value.copy(
                    loading = false,
                    titles = titles,
                    authors = authors,
                    entries = entries,
                )
            }.onFailure {
                _state.value = _state.value.copy(loading = false, error = it.message ?: "Arama başarısız")
            }
        }
    }
}
