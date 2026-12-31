package com.kulzos.android.ui.topic

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.cachedIn
import com.kulzos.android.data.paging.TopicPagingSource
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

data class TopicHeader(
    val id: Int,
    val title: String,
    val totalEntries: Int,
    val totalPages: Int,
    val coreLink: String,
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

    private val _header = MutableStateFlow<TopicHeader?>(null)
    val header: StateFlow<TopicHeader?> = _header.asStateFlow()

    val entries = Pager(PagingConfig(pageSize = 25, enablePlaceholders = false)) {
        TopicPagingSource(
            repository = repository,
            topicId = route.id,
            slug = route.slug.ifBlank { null },
            filter = filter,
            path = route.path.ifBlank { null },
            onHeader = { page -> _header.value = page.toHeader() },
        )
    }.flow.cachedIn(viewModelScope)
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

    init {
        refresh()
    }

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

private fun TopicPage.toHeader() = TopicHeader(id, title, totalEntries, totalPages, coreLink)
