package com.kulzos.android.ui.feed

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kulzos.android.data.auth.SessionStore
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
    BUGUN("bugün"),
    GUNDEM("gündem"),
    GUZEL("en beğenilenler"),
    GECENYIL("tarihte bugün"),
    TAKIP("takip"),
}

@HiltViewModel
class FeedViewModel @Inject constructor(
    private val repository: KulzosRepository,
    sessionStore: SessionStore,
) : ViewModel() {
    private val _state = MutableStateFlow(FeedUiState())
    val state: StateFlow<FeedUiState> = _state.asStateFlow()
    val session = sessionStore.state

    fun load(section: HomeSection = _state.value.section, force: Boolean = false) {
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
                val items = repository.feed(section.kind(), 1, force)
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

    fun loadMore() {
        val current = _state.value
        if (current.loading || current.endReached) return
        viewModelScope.launch {
            _state.update { it.copy(loading = true) }
            try {
                val next = current.page + 1
                val more = repository.feed(current.section.kind(), next)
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

private fun HomeSection.kind(): FeedKind = when (this) {
    HomeSection.BUGUN -> FeedKind.BUGUN
    HomeSection.GUNDEM -> FeedKind.GUNDEM
    HomeSection.GUZEL -> FeedKind.GUZEL
    HomeSection.GECENYIL -> FeedKind.GECENYIL
    HomeSection.TAKIP -> FeedKind.TAKIP
}
