package id.jejakgempa

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import id.jejakgempa.core.domain.ObserveQuake
import id.jejakgempa.core.domain.SetFavorite
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class DetailState(
    val quake: QuakeUi? = null,
    val loading: Boolean = true,
    val writing: Boolean = false,
    val writeFailed: Boolean = false,
    val readFailed: Boolean = false
)

class DetailViewModel(handle: SavedStateHandle, observe: ObserveQuake, private val setFavorite: SetFavorite) : ViewModel() {
    private val writing = MutableStateFlow(false)
    private val failed = MutableStateFlow(false)
    private val report = observe(ReportRoute.read(handle))
        .map { DetailState(quake = it?.asUi(), loading = false) }
        .catch { emit(DetailState(loading = false, readFailed = true)) }

    val state = combine(report, writing, failed) { result, busy, error ->
        result.copy(writing = busy, writeFailed = error)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DetailState())

    fun toggle() {
        val item = state.value.quake ?: return
        if (writing.value) return
        writing.value = true
        failed.value = false
        viewModelScope.launch {
            try {
                setFavorite(item.id, !item.saved)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                failed.value = true
            } finally {
                writing.value = false
            }
        }
    }
}
