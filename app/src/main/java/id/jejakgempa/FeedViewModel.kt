package id.jejakgempa

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import id.jejakgempa.core.domain.BrowseQuakes
import id.jejakgempa.core.domain.CollectionType
import id.jejakgempa.core.domain.MagnitudeFilter
import id.jejakgempa.core.domain.RefreshQuakes
import id.jejakgempa.core.domain.Search
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class FeedState(
    val rows: List<QuakeUi> = emptyList(),
    val total: Int = 0,
    val lastSync: String? = null,
    val busy: Boolean = true,
    val syncFailed: Boolean = false,
    val readFailed: Boolean = false
)

private enum class Sync { IDLE, ACTIVE, FAILED }

class FeedViewModel(
    private val type: CollectionType,
    private val handle: SavedStateHandle,
    browse: BrowseQuakes,
    private val refresh: RefreshQuakes
) : ViewModel() {
    val query = handle.getStateFlow("query", "")
    val filter = handle.getStateFlow("filter", MagnitudeFilter.ALL)
    private val sync = MutableStateFlow(Sync.IDLE)
    private val search = combine(query, filter, ::Search)
    private val results = browse(type, search).map { result ->
        FeedState(result.items.map { it.asUi() }, result.total, result.lastSync?.asSyncTime(), busy = false)
    }.catch { emit(FeedState(busy = false, readFailed = true)) }

    val state = combine(results, sync) { result, status ->
        result.copy(busy = status == Sync.ACTIVE, syncFailed = status == Sync.FAILED)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), FeedState())

    init {
        if (type == CollectionType.RECENT) reload()
    }

    fun setQuery(value: String) {
        handle["query"] = value
    }

    fun setFilter(value: MagnitudeFilter) {
        handle["filter"] = value
    }

    fun reload() {
        if (type != CollectionType.RECENT || sync.value == Sync.ACTIVE) return
        sync.value = Sync.ACTIVE
        viewModelScope.launch {
            refresh().catch { sync.value = Sync.FAILED }.collect { sync.value = Sync.IDLE }
        }
    }
}
