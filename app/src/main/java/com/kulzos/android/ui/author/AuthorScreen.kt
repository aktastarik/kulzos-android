package com.kulzos.android.ui.author

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.kulzos.android.data.repo.KulzosRepository
import com.kulzos.android.domain.AuthorProfile
import com.kulzos.android.domain.FeedItem
import com.kulzos.android.ui.components.ErrorPane
import com.kulzos.android.ui.components.FeedSkeleton
import com.kulzos.android.ui.feed.FeedRow
import com.kulzos.android.ui.feed.HighlightCard
import com.kulzos.android.ui.nav.AuthorRoute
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
    val recent: List<FeedItem> = emptyList(),
)

@HiltViewModel
class AuthorViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: KulzosRepository,
) : ViewModel() {
    private val route = savedStateHandle.toRoute<AuthorRoute>()
    private val _state = MutableStateFlow(AuthorUiState())
    val state: StateFlow<AuthorUiState> = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _state.value = AuthorUiState(loading = true)
            try {
                val profile = repository.author(route.slug)
                val recent = runCatching { repository.authorTopics(profile.nick) }.getOrDefault(emptyList())
                _state.value = AuthorUiState(loading = false, profile = profile, recent = recent)
            } catch (error: Exception) {
                _state.value = AuthorUiState(loading = false, error = error.message ?: "yazar yüklenemedi")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuthorScreen(
    onBack: () -> Unit,
    onOpenFeedItem: (FeedItem) -> Unit,
    onOpenEntry: (Int) -> Unit,
    viewModel: AuthorViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { if (state.profile == null && !state.loading) viewModel.refresh() }
    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(state.profile?.nick ?: "yazar") },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "geri")
                }
            },
        )
        when {
            state.loading -> FeedSkeleton(rows = 5)
            state.error != null -> ErrorPane(state.error ?: "hata", onRetry = viewModel::refresh)
            state.profile == null -> ErrorPane("yazar yok", onRetry = viewModel::refresh)
            else -> {
                val profile = state.profile!!
                LazyColumn(Modifier.fillMaxSize()) {
                    item {
                        Column(Modifier.padding(16.dp)) {
                            Text(profile.nick, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                            profile.generation?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
                            profile.scoreLabel?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
                            if (profile.previousNicks.isNotEmpty()) {
                                Text(
                                    "önceki nickler: ${profile.previousNicks.joinToString()}",
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                            Spacer(Modifier.height(12.dp))
                            profile.stats.chunked(2).forEach { row ->
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    row.forEach { (label, value) ->
                                        Text("$label: $value", modifier = Modifier.padding(vertical = 4.dp))
                                    }
                                }
                            }
                        }
                    }
                    profile.featured?.let { featured ->
                        item {
                            HighlightCard(featured) {
                                featured.entryId?.let(onOpenEntry)
                            }
                            HorizontalDivider()
                        }
                    }
                    item {
                        Text(
                            "son başlıkları",
                            modifier = Modifier.padding(16.dp),
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                    items(state.recent, key = { "${it.id}-${it.link}" }) { item ->
                        FeedRow(item, onOpenFeedItem)
                        HorizontalDivider()
                    }
                }
            }
        }
    }
}
