package com.kulzos.android.ui.topic

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.PagingSource
import androidx.paging.PagingState
import androidx.paging.cachedIn
import com.kulzos.android.data.remote.Entry
import com.kulzos.android.data.remote.TopicPage
import com.kulzos.android.data.repository.KulzosRepository
import com.kulzos.android.ui.navigation.EntryRoute
import com.kulzos.android.ui.navigation.ResolveRoute
import com.kulzos.android.ui.navigation.TopicRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class TopicHeaderState(
    val loading: Boolean = true,
    val error: String? = null,
    val page: TopicPage? = null,
)

@HiltViewModel
class TopicViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: KulzosRepository,
) : ViewModel() {
    private val route = savedStateHandle.toRoute<TopicRoute>()
    private val _header = MutableStateFlow(TopicHeaderState())
    val header: StateFlow<TopicHeaderState> = _header.asStateFlow()

    val entries: Flow<PagingData<Entry>> = Pager(
        PagingConfig(pageSize = 25, enablePlaceholders = false),
    ) {
        TopicPagingSource(repository, route)
    }.flow.cachedIn(viewModelScope)

    init {
        refreshHeader()
    }

    fun refreshHeader() {
        viewModelScope.launch {
            _header.value = TopicHeaderState(loading = true)
            runCatching { loadPage(route.page.coerceAtLeast(1)) }
                .onSuccess { _header.value = TopicHeaderState(loading = false, page = it) }
                .onFailure { _header.value = TopicHeaderState(loading = false, error = it.message ?: "Başlık yüklenemedi") }
        }
    }

    private suspend fun loadPage(page: Int): TopicPage {
        return if (route.path.isNotBlank()) {
            repository.topicByPath(route.path)
        } else {
            repository.topic(route.topicId, route.slug.ifBlank { "baslik" }, page)
        }
    }
}

class TopicPagingSource(
    private val repository: KulzosRepository,
    private val route: TopicRoute,
) : PagingSource<Int, Entry>() {
    override fun getRefreshKey(state: PagingState<Int, Entry>): Int? =
        state.anchorPosition?.let { anchor ->
            state.closestPageToPosition(anchor)?.prevKey?.plus(1)
                ?: state.closestPageToPosition(anchor)?.nextKey?.minus(1)
        }

    override suspend fun load(params: LoadParams<Int>): LoadResult<Int, Entry> {
        val page = params.key ?: route.page.coerceAtLeast(1)
        return try {
            val topic = if (page == 1 && route.path.isNotBlank()) {
                repository.topicByPath(route.path)
            } else {
                repository.topic(route.topicId, route.slug.ifBlank { "baslik" }, page)
            }
            LoadResult.Page(
                data = topic.entries,
                prevKey = if (page <= 1) null else page - 1,
                nextKey = if (page >= topic.totalPages) null else page + 1,
            )
        } catch (error: Exception) {
            LoadResult.Error(error)
        }
    }
}

@HiltViewModel
class EntryViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: KulzosRepository,
) : ViewModel() {
    private val route = savedStateHandle.toRoute<EntryRoute>()
    private val _header = MutableStateFlow(TopicHeaderState())
    val header: StateFlow<TopicHeaderState> = _header.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _header.value = TopicHeaderState(loading = true)
            runCatching { repository.entry(route.entryId) }
                .onSuccess { _header.value = TopicHeaderState(loading = false, page = it) }
                .onFailure { _header.value = TopicHeaderState(loading = false, error = it.message ?: "Girdi yüklenemedi") }
        }
    }
}

@HiltViewModel
class ResolveViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: KulzosRepository,
) : ViewModel() {
    val term: String = savedStateHandle.toRoute<ResolveRoute>().term
    private val _header = MutableStateFlow(TopicHeaderState())
    val header: StateFlow<TopicHeaderState> = _header.asStateFlow()

    init {
        viewModelScope.launch {
            runCatching { repository.resolveTerm(term) }
                .onSuccess { _header.value = TopicHeaderState(loading = false, page = it) }
                .onFailure { _header.value = TopicHeaderState(loading = false, error = it.message ?: "Başlık çözülemedi") }
        }
    }
}
