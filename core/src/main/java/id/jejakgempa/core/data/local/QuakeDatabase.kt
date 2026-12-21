package id.jejakgempa.core.data.local

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "quakes")
internal data class QuakeEntity(
    @PrimaryKey val id: String,
    val region: String,
    val felt: String,
    val magnitude: Double,
    val depth: String,
    val latitude: Double,
    val longitude: Double,
    val occurredAt: Long,
    val syncedAt: Long,
    val recent: Boolean = true,
    val saved: Boolean = false
)

@Dao
internal abstract class QuakeDao {
    @Query("SELECT * FROM quakes WHERE recent = 1 ORDER BY occurredAt DESC")
    abstract fun recent(): Flow<List<QuakeEntity>>

    @Query("SELECT * FROM quakes WHERE saved = 1 ORDER BY occurredAt DESC")
    abstract fun favorites(): Flow<List<QuakeEntity>>

    @Query("SELECT * FROM quakes WHERE id = :id")
    abstract fun byId(id: String): Flow<QuakeEntity?>

    @Query("UPDATE quakes SET saved = :saved WHERE id = :id")
    abstract suspend fun setSaved(id: String, saved: Boolean): Int

    @Query("SELECT id FROM quakes WHERE saved = 1")
    protected abstract suspend fun savedIds(): List<String>

    @Query("UPDATE quakes SET recent = 0 WHERE recent = 1")
    protected abstract suspend fun retireFeed()

    @Query("DELETE FROM quakes WHERE recent = 0 AND saved = 0")
    protected abstract suspend fun prune()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    protected abstract suspend fun insert(items: List<QuakeEntity>)

    // Preserve favorites even after BMKG rotates an event out of its 15-item feed.
    @Transaction
    open suspend fun replaceFeed(items: List<QuakeEntity>) {
        require(items.isNotEmpty())
        val saved = savedIds().toHashSet()
        retireFeed()
        insert(items.map { it.copy(saved = it.id in saved) })
        prune()
    }
}

@Database(entities = [QuakeEntity::class], version = 1, exportSchema = true)
internal abstract class QuakeDatabase : RoomDatabase() {
    abstract fun quakes(): QuakeDao
    abstract fun imports(): LegacyImportDao
}
