package com.kulzos.android.ui.feed

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.PagingSource
import androidx.paging.PagingState
import androidx.paging.cachedIn
import com.kulzos.android.data.remote.FeedItem
import com.kulzos.android.data.remote.HomePage
import com.kulzos.android.data.repository.KulzosRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class HomeUiState(
    val loading: Boolean = true,
    val error: String? = null,
    val home: HomePage? = null,
)

@HiltViewModel
class FeedViewModel @Inject constructor(
    private val repository: KulzosRepository,
) : ViewModel() {
    private val _homeState = MutableStateFlow(HomeUiState())
    val homeState: StateFlow<HomeUiState> = _homeState.asStateFlow()

    val agenda: Flow<PagingData<FeedItem>> = pager("gundem")
    val today: Flow<PagingData<FeedItem>> = pager("bugun")
    val mostLiked: Flow<PagingData<FeedItem>> = pager("guzel")
    val lastYear: Flow<PagingData<FeedItem>> = pager("gecenyil")

    init {
        refreshHome()
    }

    fun refreshHome() {
        viewModelScope.launch {
            _homeState.value = _homeState.value.copy(loading = true, error = null)
            runCatching { repository.home(forceRefresh = true) }
                .onSuccess { _homeState.value = HomeUiState(loading = false, home = it) }
                .onFailure {
                    _homeState.value = HomeUiState(
                        loading = false,
                        error = it.message ?: "Ana sayfa yüklenemedi",
                    )
                }
        }
    }

    private fun pager(filter: String): Flow<PagingData<FeedItem>> =
        Pager(PagingConfig(pageSize = 30, enablePlaceholders = false)) {
            FeedPagingSource(repository, filter)
        }.flow.cachedIn(viewModelScope)
}

class FeedPagingSource(
    private val repository: KulzosRepository,
    private val filter: String,
) : PagingSource<Int, FeedItem>() {
    override fun getRefreshKey(state: PagingState<Int, FeedItem>): Int? =
        state.anchorPosition?.let { anchor ->
            state.closestPageToPosition(anchor)?.prevKey?.plus(1)
                ?: state.closestPageToPosition(anchor)?.nextKey?.minus(1)
        }

    override suspend fun load(params: LoadParams<Int>): LoadResult<Int, FeedItem> {
        val page = params.key ?: 1
        return try {
            val items = repository.feed(filter, page)
            LoadResult.Page(
                data = items,
                prevKey = if (page == 1) null else page - 1,
                nextKey = if (items.size < 30) null else page + 1,
            )
        } catch (error: Exception) {
            LoadResult.Error(error)
        }
    }
}
