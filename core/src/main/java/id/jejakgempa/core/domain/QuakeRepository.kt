package id.jejakgempa.core.domain

import kotlinx.coroutines.flow.Flow

interface QuakeRepository {
    fun observe(type: CollectionType): Flow<List<Quake>>
    fun observeById(id: String): Flow<Quake?>
    fun refresh(): Flow<Unit>
    suspend fun setFavorite(id: String, saved: Boolean)
}
