package com.kulzos.android.data.paging

import androidx.paging.PagingSource
import androidx.paging.PagingState
import com.kulzos.android.data.repo.KulzosRepository
import com.kulzos.android.domain.Entry
import com.kulzos.android.domain.TopicFilter
import com.kulzos.android.domain.TopicPage

class TopicPagingSource(
    private val repository: KulzosRepository,
    private val topicId: Int,
    private val slug: String?,
    private val filter: TopicFilter,
    private val path: String?,
    private val onHeader: (TopicPage) -> Unit,
) : PagingSource<Int, Entry>() {
    override fun getRefreshKey(state: PagingState<Int, Entry>): Int? {
        val anchor = state.anchorPosition ?: return null
        val page = state.closestPageToPosition(anchor) ?: return null
        return page.prevKey?.plus(1) ?: page.nextKey?.minus(1)
    }

    override suspend fun load(params: LoadParams<Int>): LoadResult<Int, Entry> {
        val page = params.key ?: 1
        return try {
            val topic = if (!path.isNullOrBlank() && page == 1) {
                repository.topicByPath(path)
            } else {
                repository.topic(topicId, slug, page, filter)
            }
            if (page == 1) onHeader(topic)
            LoadResult.Page(
                data = topic.entries,
                prevKey = if (page > 1) page - 1 else null,
                nextKey = if (page < topic.totalPages) page + 1 else null,
            )
        } catch (error: Exception) {
            LoadResult.Error(error)
        }
    }
}
