package id.jejakgempa.core.data.local

import android.content.Context
import androidx.room.Room
import id.jejakgempa.core.domain.StorageIssue
import id.jejakgempa.core.domain.StorageRecovery
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory

internal fun interface QuakeStore {
    suspend fun dao(): QuakeDao
}

/** Initialized once on the repository IO dispatcher, including native code and Keystore. */
internal class EncryptedStore(
    private val context: Context,
    private val key: DatabaseKey,
    private val migration: LegacyMigration,
    private val io: CoroutineDispatcher
) : QuakeStore,
    StorageRecovery {
    private val lock = Mutex()
    private val problem = MutableStateFlow<StorageIssue?>(null)
    override val issue = problem.asStateFlow()
    private var database: QuakeDatabase? = null

    // One failed open blocks all readers until an explicit retry. No automatic reset.
    override suspend fun dao(): QuakeDao {
        while (true) {
            problem.first { it == null }
            val db = lock.withLock {
                if (problem.value == null && database == null) open()
                database
            }
            if (db != null) return db.quakes()
        }
    }

    override suspend fun retry() = withContext(io) {
        lock.withLock {
            if (problem.value != null) open()
        }
    }

    override suspend fun resetAfterConsent(expected: StorageIssue) = withContext(io) {
        lock.withLock {
            if (expected == StorageIssue.TEMPORARY || problem.value != expected) return@withLock
            // Recheck the failure before a destructive operation, even after confirmation.
            open()
            if (problem.value != expected) return@withLock
            try {
                when (expected) {
                    StorageIssue.KEY_LOST -> {
                        if (context.getDatabasePath(VAULT).exists()) check(context.deleteDatabase(VAULT))
                        key.discard()
                    }
                    StorageIssue.LEGACY_IMPORT -> migration.discardSource()
                    StorageIssue.TEMPORARY -> return@withLock
                }
            } catch (_: Exception) {
                problem.value = StorageIssue.TEMPORARY
                return@withLock
            }
            open()
        }
    }

    private fun open() {
        try {
            database = createDatabase()
            problem.value = null
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: LostVaultKey) {
            problem.value = StorageIssue.KEY_LOST
        } catch (_: ImportFailure) {
            problem.value = StorageIssue.LEGACY_IMPORT
        } catch (_: Exception) {
            problem.value = StorageIssue.TEMPORARY
        }
    }

    private fun createDatabase(): QuakeDatabase {
        System.loadLibrary("sqlcipher")
        val password = key.load(context.getDatabasePath(VAULT).exists())
        val db = Room.databaseBuilder(context, QuakeDatabase::class.java, VAULT)
            .openHelperFactory(SupportOpenHelperFactory(password))
            .build()
        try {
            db.openHelper.writableDatabase
            try {
                migration.importIfNeeded(db)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                throw ImportFailure(error)
            }
            return db
        } catch (error: Exception) {
            db.close()
            throw error
        }
    }

    private class ImportFailure(cause: Exception) : Exception(cause)

    private companion object {
        const val VAULT = "jejak-secure.db"
    }
}
