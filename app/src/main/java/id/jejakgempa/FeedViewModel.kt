package id.jejakgempa

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import id.jejakgempa.core.domain.BrowseQuakes
import id.jejakgempa.core.domain.CollectionType
import id.jejakgempa.core.domain.MagnitudeFilter
import id.jejakgempa.core.domain.RefreshQuakes
import id.jejakgempa.core.domain.Search
import id.jejakgempa.core.domain.SearchResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.single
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

private sealed interface Sync {
    data object Idle : Sync
    data object Active : Sync
    data object Failed : Sync
    data class Committed(val timestamp: Long) : Sync
}

private sealed interface Snapshot {
    data class Loaded(val result: SearchResult) : Snapshot
    data object ReadError : Snapshot
}

@OptIn(ExperimentalCoroutinesApi::class)
class FeedViewModel(
    private val type: CollectionType,
    private val handle: SavedStateHandle,
    browse: BrowseQuakes,
    private val refresh: RefreshQuakes
) : ViewModel() {
    val query = handle.getStateFlow("query", "")
    val filter = handle.getStateFlow("filter", MagnitudeFilter.ALL)
    private val sync = MutableStateFlow<Sync>(Sync.Idle)
    private val search = combine(query, filter, ::Search)
    private val attempt = MutableStateFlow(0)
    private val results = attempt.flatMapLatest {
        browse(type, search)
            .map<SearchResult, Snapshot> { Snapshot.Loaded(it) }
            .catch { emit(Snapshot.ReadError) }
    }

    val state = combine(results, sync) { snapshot, status ->
        when (snapshot) {
            Snapshot.ReadError -> FeedState(busy = false, readFailed = true)
            is Snapshot.Loaded -> with(snapshot.result) {
                FeedState(
                    rows = items.map { it.asUi() },
                    total = total,
                    lastSync = lastSync?.asSyncTime(),
                    // Room can deliver the previous snapshot after the transaction completes.
                    busy = status == Sync.Active || (status is Sync.Committed && lastSync != status.timestamp),
                    syncFailed = status == Sync.Failed
                )
            }
        }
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
        if (type != CollectionType.RECENT || sync.value == Sync.Active) return
        if (sync.value is Sync.Committed && state.value.busy) return
        if (state.value.readFailed) attempt.value++
        sync.value = Sync.Active
        viewModelScope.launch {
            try {
                sync.value = Sync.Committed(refresh().single())
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                sync.value = Sync.Failed
            }
        }
    }
}
