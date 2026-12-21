package id.jejakgempa.core.data.local

import android.content.Context
import androidx.room.Room
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory

internal fun interface QuakeStore {
    fun dao(): QuakeDao
}

/** Initialized once on the repository IO dispatcher, including native code and Keystore. */
internal class EncryptedStore(
    private val context: Context,
    private val key: DatabaseKey,
    private val migration: LegacyMigration
) : QuakeStore {
    private val database by lazy {
        System.loadLibrary("sqlcipher")
        val password = key.load(context.getDatabasePath(VAULT).exists())
        val db = Room.databaseBuilder(context, QuakeDatabase::class.java, VAULT)
            .openHelperFactory(SupportOpenHelperFactory(password))
            .build()
        try {
            db.openHelper.writableDatabase
            migration.importIfNeeded(db)
            db
        } catch (error: Exception) {
            db.close()
            throw error
        }
    }

    override fun dao() = database.quakes()

    private companion object {
        const val VAULT = "jejak-secure.db"
    }
}
