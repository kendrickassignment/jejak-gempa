package id.jejakgempa.core.domain

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged

data class SearchResult(val items: List<Quake>, val total: Int, val lastSync: Long?)

class BrowseQuakes(private val repository: QuakeRepository) {
    operator fun invoke(type: CollectionType, search: Flow<Search>): Flow<SearchResult> =
        combine(repository.observe(type), search) { rows, criteria ->
            SearchResult(rows.filter(criteria::matches), rows.size, rows.maxOfOrNull { it.syncedAt })
        }.distinctUntilChanged()
}

class RefreshQuakes(private val repository: QuakeRepository) {
    operator fun invoke() = repository.refresh()
}

class ObserveQuake(private val repository: QuakeRepository) {
    operator fun invoke(id: String) = repository.observeById(id).distinctUntilChanged()
}

class SetFavorite(private val repository: QuakeRepository) {
    suspend operator fun invoke(id: String, saved: Boolean) = repository.setFavorite(id, saved)
}
