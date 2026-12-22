package id.jejakgempa.core.data

import id.jejakgempa.core.data.local.QuakeEntity
import id.jejakgempa.core.data.local.QuakeStore
import id.jejakgempa.core.data.remote.BmkgApi
import id.jejakgempa.core.domain.CollectionType
import id.jejakgempa.core.domain.QuakeRepository
import java.io.IOException
import java.time.Clock
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

internal class OfflineQuakeRepository(
    private val api: BmkgApi,
    private val store: QuakeStore,
    private val clock: Clock,
    private val io: CoroutineDispatcher
) : QuakeRepository {
    override fun observe(type: CollectionType) = flow {
        val dao = store.dao()
        val source = when (type) {
            CollectionType.RECENT -> dao.recent()
            CollectionType.FAVORITE -> dao.favorites()
        }
        emitAll(source.map { rows -> rows.map(QuakeEntity::toDomain) })
    }.flowOn(io)

    override fun observeById(id: String) = flow {
        emitAll(store.dao().byId(id).map { it?.toDomain() })
    }.flowOn(io)

    override fun refresh() = flow {
        val dao = store.dao()
        val reports = api.feltQuakes().info?.reports.orEmpty()
        val now = clock.millis()
        val rows = reports.mapNotNull { it?.toEntity(now) }.distinctBy { it.id }
        if (rows.isEmpty()) throw IOException("Empty or invalid BMKG response")
        dao.replaceFeed(rows)
        emit(now)
    }.flowOn(io)

    override suspend fun setFavorite(id: String, saved: Boolean) = withContext(io) {
        check(store.dao().setSaved(id, saved) == 1) { "Report no longer available" }
    }
}
