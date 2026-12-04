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

enum class Category(val label: String, val path: String) {
    TOP("Top", "/top/anime"),
    AIRING("Airing", "/top/anime?filter=airing"),
    POPULAR("Popular", "/top/anime?filter=bypopularity"),
    UPCOMING("Soon", "/top/anime?filter=upcoming")
}

class HomeViewModel : ViewModel() {
    var category by mutableStateOf(Category.TOP); private set
    var query by mutableStateOf(""); private set
    var items by mutableStateOf<List<Anime>>(emptyList()); private set
    var loading by mutableStateOf(false); private set
    var error by mutableStateOf<String?>(null); private set

    private var page = 1
    private var hasNext = true
    private var generation = 0
    private var job: Job? = null
    private var searchJob: Job? = null

    init { reload() }

    fun selectCategory(c: Category) {
        category = c
        query = ""
        reload()
    }

    fun onQueryChange(q: String) {
        query = q
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            delay(550)
            reload()
        }
    }

    fun reload() {
        job?.cancel()
        generation++
        items = emptyList()
        page = 1
        hasNext = true
        loading = false
        error = null
        loadMore()
    }

    fun loadMore() {
        if (loading || !hasNext) return
        val gen = generation
        job = viewModelScope.launch {
            loading = true
            error = null
            try {
                val (list, next) =
                    if (query.isBlank()) JikanApi.list(category.path, page)
                    else JikanApi.search(query.trim(), page)
                if (gen == generation) {
                    items = (items + list).distinctBy { it.id }
                    hasNext = next
                    page++
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (gen == generation) error = e.message ?: "Network error"
            } finally {
                if (gen == generation) loading = false
            }
        }
    }
}
