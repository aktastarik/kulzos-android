package com.kulzos.android.ui.author

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.kulzos.android.data.remote.AuthorProfile
import com.kulzos.android.data.repository.KulzosRepository
import com.kulzos.android.ui.navigation.AuthorRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AuthorUiState(
    val loading: Boolean = true,
    val error: String? = null,
    val profile: AuthorProfile? = null,
)

@HiltViewModel
class AuthorViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: KulzosRepository,
) : ViewModel() {
    private val slug = savedStateHandle.toRoute<AuthorRoute>().slug
    private val _state = MutableStateFlow(AuthorUiState())
    val state: StateFlow<AuthorUiState> = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _state.value = AuthorUiState(loading = true)
            runCatching { repository.author(slug) }
                .onSuccess { _state.value = AuthorUiState(loading = false, profile = it) }
                .onFailure { _state.value = AuthorUiState(loading = false, error = it.message ?: "Yazar yüklenemedi") }
        }
    }
}
