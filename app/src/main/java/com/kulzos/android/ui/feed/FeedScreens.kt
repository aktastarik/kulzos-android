package com.kulzos.android.ui.feed

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kulzos.android.R
import com.kulzos.android.domain.FeedItem
import com.kulzos.android.domain.HomeHighlight
import com.kulzos.android.ui.components.EmptyPane
import com.kulzos.android.ui.components.ErrorPane
import com.kulzos.android.ui.components.FeedSkeleton
import kotlinx.coroutines.flow.distinctUntilChanged

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onOpenFeedItem: (FeedItem) -> Unit,
    onOpenHighlight: (HomeHighlight) -> Unit,
    onSearch: () -> Unit,
    viewModel: FeedViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val session by viewModel.session.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.load(HomeSection.GUNDEM) }
    val tabs = buildList {
        add(HomeSection.BUGUN)
        add(HomeSection.GUNDEM)
        add(HomeSection.GUZEL)
        add(HomeSection.GECENYIL)
        if (session.loggedIn) add(HomeSection.TAKIP)
    }
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Image(painterResource(R.drawable.ic_kulzos_mark), contentDescription = "kulzos", modifier = Modifier.size(32.dp).clip(RoundedCornerShape(10.dp)))
            Spacer(Modifier.width(10.dp))
            Text("kulzos", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
            Spacer(Modifier.weight(1f))
            IconButton(onClick = onSearch) { Icon(Icons.Outlined.Search, contentDescription = "ara") }
        }
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            tabs.forEach { section ->
                val selected = state.section == section
                Text(
                    section.label,
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (selected) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.background)
                        .clickable { viewModel.load(section) }
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
        PullToRefreshBox(
            isRefreshing = state.refreshing,
            onRefresh = { viewModel.load(force = true) },
            modifier = Modifier.fillMaxSize(),
        ) {
            when {
                state.loading && state.items.isEmpty() && state.home == null -> FeedSkeleton()
                state.error != null && state.items.isEmpty() -> ErrorPane(state.error ?: "hata", onRetry = { viewModel.load(force = true) })
                state.items.isEmpty() && state.section != HomeSection.GUNDEM -> EmptyPane("bu listede başlık yok", onRetry = { viewModel.load(force = true) })
                else -> TopicFeed(
                    items = state.items,
                    loadingMore = state.loading,
                    onOpen = onOpenFeedItem,
                    onEnd = viewModel::loadMore,
                    header = {
                        if (state.section == HomeSection.GUNDEM) {
                            state.home?.topicOfDay?.let { HeroCard(it, onOpenHighlight) }
                            Text(
                                "son 24 saatte öne çıkanlar",
                                modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun TopicFeed(
    items: List<FeedItem>,
    loadingMore: Boolean,
    onOpen: (FeedItem) -> Unit,
    onEnd: () -> Unit,
    header: @Composable () -> Unit,
) {
    val listState = rememberLazyListState()
    LaunchedEffect(listState, items.size) {
        snapshotFlow { listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0 }
            .distinctUntilChanged()
            .collect { last -> if (items.isNotEmpty() && last >= items.size) onEnd() }
    }
    LazyColumn(state = listState, contentPadding = PaddingValues(bottom = 20.dp)) {
        item { header() }
        itemsIndexed(items, key = { _, item -> "${item.id}-${item.link}" }) { index, item ->
            TopicRow(index + 1, item, onOpen)
        }
        if (loadingMore) item { FeedSkeleton(rows = 2) }
    }
}

@Composable
fun TopicRow(rank: Int, item: FeedItem, onOpen: (FeedItem) -> Unit) {
    val hot = rank <= 3
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 2.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable { onOpen(item) }
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (rank > 0) {
            Text(
                "$rank",
                modifier = Modifier.width(26.dp),
                color = if (hot) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.ExtraBold,
            )
        }
        Text(
            item.title,
            modifier = Modifier.weight(1f).padding(end = 10.dp),
            style = MaterialTheme.typography.titleMedium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        val count = item.todayCount?.takeIf { it > 0 } ?: item.totalCount
        if (count != null) {
            Text(
                "$count",
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(if (hot) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface)
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                color = if (hot) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 13.sp,
            )
        }
    }
}

@Composable
fun HeroCard(highlight: HomeHighlight, onOpen: (HomeHighlight) -> Unit) {
    Column(
        Modifier
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(MaterialTheme.colorScheme.surface)
            .clickable { onOpen(highlight) }
            .padding(18.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.Star, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("günün başlığı", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
        }
        Spacer(Modifier.height(10.dp))
        Text(highlight.topicTitle, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold)
        Spacer(Modifier.height(8.dp))
        Text(highlight.excerpt, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(24.dp).clip(CircleShape).background(MaterialTheme.colorScheme.secondary), contentAlignment = Alignment.Center) {
                Text(highlight.author?.take(1).orEmpty(), color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.Bold, fontSize = 11.sp)
            }
            Spacer(Modifier.width(8.dp))
            Text(highlight.author.orEmpty(), color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.weight(1f))
            Text("oku", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.ExtraBold)
        }
    }
}

@Composable
fun HighlightCard(highlight: HomeHighlight, onOpen: (HomeHighlight) -> Unit) = HeroCard(highlight, onOpen)

@Composable
fun FeedRow(item: FeedItem, onOpen: (FeedItem) -> Unit) = TopicRow(0, item, onOpen)
