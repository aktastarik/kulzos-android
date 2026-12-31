package com.kulzos.android.ui.feed

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kulzos.android.data.repo.KulzosRepository
import com.kulzos.android.domain.FeedItem
import com.kulzos.android.domain.FeedKind
import com.kulzos.android.domain.HomeSnapshot
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class FeedUiState(
    val loading: Boolean = true,
    val refreshing: Boolean = false,
    val error: String? = null,
    val items: List<FeedItem> = emptyList(),
    val home: HomeSnapshot? = null,
    val page: Int = 1,
    val endReached: Boolean = false,
    val section: HomeSection = HomeSection.GUNDEM,
)

enum class HomeSection(val label: String) {
    GUNDEM("gündem"),
    GUNUN("günün başlığı"),
    GECENYIL("bir yıl önce"),
    GUZEL("en beğenilenler"),
}

@HiltViewModel
class FeedViewModel @Inject constructor(
    private val repository: KulzosRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(FeedUiState())
    val state: StateFlow<FeedUiState> = _state.asStateFlow()

    fun loadHome(section: HomeSection = _state.value.section, force: Boolean = false) {
        viewModelScope.launch {
            _state.update {
                it.copy(
                    loading = it.items.isEmpty() && it.home == null,
                    refreshing = force,
                    error = null,
                    section = section,
                )
            }
            try {
                val home = repository.home(force)
                val items = when (section) {
                    HomeSection.GUNDEM -> repository.feed(FeedKind.GUNDEM, 1, force)
                    HomeSection.GECENYIL -> repository.feed(FeedKind.GECENYIL, 1, force)
                    HomeSection.GUZEL -> repository.feed(FeedKind.GUZEL, 1, force)
                    HomeSection.GUNUN -> emptyList()
                }
                _state.update {
                    it.copy(
                        loading = false,
                        refreshing = false,
                        home = home,
                        items = items,
                        page = 1,
                        endReached = items.size < 30,
                        error = null,
                    )
                }
            } catch (error: Exception) {
                _state.update {
                    it.copy(loading = false, refreshing = false, error = error.message ?: "yüklenemedi")
                }
            }
        }
    }

    fun loadBugun(force: Boolean = false) {
        viewModelScope.launch {
            _state.update { it.copy(loading = it.items.isEmpty(), refreshing = force, error = null) }
            try {
                val items = repository.feed(FeedKind.BUGUN, 1, force)
                _state.update {
                    it.copy(
                        loading = false,
                        refreshing = false,
                        items = items,
                        page = 1,
                        endReached = items.size < 30,
                        error = null,
                    )
                }
            } catch (error: Exception) {
                _state.update { it.copy(loading = false, refreshing = false, error = error.message ?: "yüklenemedi") }
            }
        }
    }

    fun loadMoreHome() {
        val current = _state.value
        if (current.loading || current.endReached || current.section == HomeSection.GUNUN) return
        val kind = when (current.section) {
            HomeSection.GUNDEM -> FeedKind.GUNDEM
            HomeSection.GECENYIL -> FeedKind.GECENYIL
            HomeSection.GUZEL -> FeedKind.GUZEL
            HomeSection.GUNUN -> return
        }
        loadMore(kind)
    }

    fun loadMoreBugun() = loadMore(FeedKind.BUGUN)

    private fun loadMore(kind: FeedKind) {
        val current = _state.value
        if (current.loading || current.endReached) return
        viewModelScope.launch {
            _state.update { it.copy(loading = true) }
            try {
                val next = current.page + 1
                val more = repository.feed(kind, next)
                _state.update {
                    it.copy(
                        loading = false,
                        items = it.items + more,
                        page = next,
                        endReached = more.isEmpty() || more.size < 30,
                    )
                }
            } catch (error: Exception) {
                _state.update { it.copy(loading = false, error = error.message ?: "yüklenemedi") }
            }
        }
    }
}
