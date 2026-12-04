package com.animeglass.app

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

enum class Category(
    val label: String,
    val sort: String,
    val status: String? = null,
    val minPopularity: Int? = null
) {
    TOP("Top", "SCORE_DESC", minPopularity = 10_000),
    AIRING("Airing", "POPULARITY_DESC", status = "RELEASING"),
    POPULAR("Popular", "POPULARITY_DESC"),
    UPCOMING("Soon", "POPULARITY_DESC", status = "NOT_YET_RELEASED")
}

class HomeViewModel : ViewModel() {
    var category by mutableStateOf(Category.TOP); private set
    var query by mutableStateOf(""); private set
    var items by mutableStateOf<List<Anime>>(emptyList()); private set
    var loading by mutableStateOf(false); private set
    var error by mutableStateOf<String?>(null); private set

    private class Snapshot(val items: List<Anime>, val page: Int, val hasNext: Boolean)

    private val cache = HashMap<Category, Snapshot>()
    private val seen = HashSet<Int>()

    private var page = 1
    private var hasNext = true
    private var generation = 0
    private var job: Job? = null
    private var searchJob: Job? = null

    init { reset(useCache = false) }

    /** True the first time a card is shown, so it plays its entrance animation only once. */
    fun markSeen(id: Int): Boolean = seen.add(id)

    fun selectCategory(c: Category) {
        category = c
        query = ""
        searchJob?.cancel()
        reset(useCache = true)
    }

    fun onQueryChange(q: String) {
        if (q == query) return
        query = q
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            delay(450)
            reset(useCache = true)
        }
    }

    fun retry() {
        if (items.isEmpty()) reset(useCache = false) else loadMore()
    }

    private fun reset(useCache: Boolean) {
        job?.cancel()
        generation++
        seen.clear()
        error = null
        loading = false
        val snap = if (useCache && query.isBlank()) cache[category] else null
        if (snap != null) {
            items = snap.items
            page = snap.page
            hasNext = snap.hasNext
            return
        }
        items = emptyList()
        page = 1
        hasNext = true
        loadMore()
    }

    fun loadMore() {
        if (loading || !hasNext) return
        val gen = generation
        val q = query.trim()
        val cat = category
        val requestPage = page
        loading = true
        error = null
        job = viewModelScope.launch {
            try {
                val (list, next) =
                    if (q.isEmpty()) AniListApi.browse(cat, requestPage)
                    else AniListApi.search(q, requestPage)
                if (gen == generation) {
                    items = (items + list).distinctBy { it.id }
                    hasNext = next
                    page = requestPage + 1
                    if (q.isEmpty()) cache[cat] = Snapshot(items, page, hasNext)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (gen == generation) error = e.message ?: "Something went wrong"
            } finally {
                if (gen == generation) loading = false
            }
        }
    }
}
