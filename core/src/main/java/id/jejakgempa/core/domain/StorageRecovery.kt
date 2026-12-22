package id.jejakgempa.core.domain

import kotlinx.coroutines.flow.StateFlow

enum class StorageIssue { TEMPORARY, KEY_LOST, LEGACY_IMPORT }

interface StorageRecovery {
    val issue: StateFlow<StorageIssue?>
    suspend fun retry()
    suspend fun resetAfterConsent(expected: StorageIssue)
}
