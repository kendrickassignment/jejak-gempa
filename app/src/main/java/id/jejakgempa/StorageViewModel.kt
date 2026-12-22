package id.jejakgempa

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import id.jejakgempa.core.domain.StorageIssue
import id.jejakgempa.core.domain.StorageRecovery
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class StorageViewModel(private val storage: StorageRecovery) : ViewModel() {
    val issue = storage.issue
    private val working = MutableStateFlow(false)
    val busy = working.asStateFlow()

    fun retry() = runOnce { storage.retry() }

    fun confirmReset(expected: StorageIssue) = runOnce { storage.resetAfterConsent(expected) }

    private fun runOnce(action: suspend () -> Unit) {
        if (!working.compareAndSet(expect = false, update = true)) return
        viewModelScope.launch {
            try {
                action()
            } finally {
                working.value = false
            }
        }
    }
}
