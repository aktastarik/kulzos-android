package com.kulzos.android.ui.topic

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.kulzos.android.data.remote.KulzosParser
import com.kulzos.android.data.repo.KulzosRepository
import com.kulzos.android.domain.TopicFilter
import com.kulzos.android.domain.TopicPage
import com.kulzos.android.ui.nav.EntryRoute
import com.kulzos.android.ui.nav.TopicRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class TopicUiState(
    val loading: Boolean = true,
    val refreshing: Boolean = false,
    val error: String? = null,
    val page: TopicPage? = null,
)

@HiltViewModel
class TopicViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: KulzosRepository,
    val parser: KulzosParser,
) : ViewModel() {
    private val route = savedStateHandle.toRoute<TopicRoute>()
    private val filter = when (route.filter) {
        "bugun" -> TopicFilter.BUGUN
        "gecenyil" -> TopicFilter.GECENYIL
        else -> TopicFilter.ALL
    }
    private val _state = MutableStateFlow(TopicUiState())
    val state: StateFlow<TopicUiState> = _state.asStateFlow()

    init {
        load(1)
    }

    fun load(page: Int, force: Boolean = false) {
        viewModelScope.launch {
            _state.value = _state.value.copy(loading = _state.value.page == null, refreshing = force, error = null)
            try {
                val topic = if (page == 1 && route.path.isNotBlank() && _state.value.page == null) {
                    repository.topicByPath(route.path)
                } else {
                    repository.topic(route.id, route.slug.ifBlank { null }, page, filter, force)
                }
                _state.value = TopicUiState(loading = false, page = topic)
            } catch (error: Exception) {
                _state.value = _state.value.copy(loading = false, refreshing = false, error = error.message ?: "başlık yüklenemedi")
            }
        }
    }
}

@HiltViewModel
class EntryViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: KulzosRepository,
    val parser: KulzosParser,
) : ViewModel() {
    private val route = savedStateHandle.toRoute<EntryRoute>()
    private val _page = MutableStateFlow<TopicPage?>(null)
    val page: StateFlow<TopicPage?> = _page.asStateFlow()
    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()
    private val _loading = MutableStateFlow(true)
    val loading: StateFlow<Boolean> = _loading.asStateFlow()

    init { refresh() }

    fun refresh() {
        viewModelScope.launch {
            _loading.value = true
            _error.value = null
            try {
                _page.value = repository.entry(route.id)
            } catch (error: Exception) {
                _error.value = error.message ?: "girdi yüklenemedi"
            } finally {
                _loading.value = false
            }
        }
    }
}
