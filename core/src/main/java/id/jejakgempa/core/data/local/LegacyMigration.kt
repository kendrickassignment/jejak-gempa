package id.jejakgempa.core.data.local

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
internal interface LegacyImportDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    fun insert(rows: List<QuakeEntity>)

    @Query("SELECT * FROM quakes")
    fun snapshot(): List<QuakeEntity>
}

/** Upgrade from 1.0. Read the old file without changing it, then verify the committed copy. */
internal class LegacyMigration(private val context: Context) {
    fun discardSource() {
        if (context.getDatabasePath(LEGACY).exists()) check(context.deleteDatabase(LEGACY))
    }

    fun importIfNeeded(database: QuakeDatabase) {
        val source = context.getDatabasePath(LEGACY)
        if (!source.exists()) return
        val rows = SQLiteDatabase.openDatabase(source.path, null, SQLiteDatabase.OPEN_READONLY).use { old ->
            old.rawQuery(
                "SELECT id,region,felt,magnitude,depth,latitude,longitude,occurredAt,syncedAt,recent,saved FROM quakes",
                null
            ).use { cursor ->
                buildList {
                    while (cursor.moveToNext()) {
                        add(
                            QuakeEntity(
                                id = cursor.getString(0),
                                region = cursor.getString(1),
                                felt = cursor.getString(2),
                                magnitude = cursor.getDouble(3),
                                depth = cursor.getString(4),
                                latitude = cursor.getDouble(5),
                                longitude = cursor.getDouble(6),
                                occurredAt = cursor.getLong(7),
                                syncedAt = cursor.getLong(8),
                                recent = cursor.getInt(9) == 1,
                                saved = cursor.getInt(10) == 1
                            )
                        )
                    }
                }
            }
        }
        val target = database.imports()
        target.insert(rows)
        check(target.snapshot().toSet().containsAll(rows))
        check(context.deleteDatabase(LEGACY))
    }

    private companion object {
        const val LEGACY = "jejak.db"
    }
}
