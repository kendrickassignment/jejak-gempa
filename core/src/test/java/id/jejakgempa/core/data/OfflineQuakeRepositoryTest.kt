package id.jejakgempa.core.data

import id.jejakgempa.core.data.local.QuakeDao
import id.jejakgempa.core.data.local.QuakeEntity
import id.jejakgempa.core.data.local.QuakeStore
import id.jejakgempa.core.data.remote.BmkgApi
import id.jejakgempa.core.data.remote.BmkgResponse
import id.jejakgempa.core.data.remote.Info
import id.jejakgempa.core.data.remote.QuakeDto
import id.jejakgempa.core.domain.BrowseQuakes
import id.jejakgempa.core.domain.CollectionType.FAVORITE
import id.jejakgempa.core.domain.CollectionType.RECENT
import id.jejakgempa.core.domain.Search
import java.io.IOException
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.single
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OfflineQuakeRepositoryTest {
    private val first = QuakeDto("2025-01-01T00:00:00Z", "0,100", "A", "II Kota", "4.0", "10 km")
    private val next = first.copy(time = "2025-01-02T00:00:00Z", region = "B")
    private var reports: List<QuakeDto?> = listOf(first)
    private var calls = 0
    private val api = object : BmkgApi {
        override suspend fun feltQuakes(): BmkgResponse {
            calls++
            return BmkgResponse(Info(reports))
        }
    }

    private fun TestScope.repository() = OfflineQuakeRepository(
        api,
        MemoryDao(),
        Clock.fixed(Instant.EPOCH, ZoneOffset.UTC),
        StandardTestDispatcher(testScheduler)
    )

    @Test
    fun networkIsColdAndReadingFavoritesDoesNotFetch() = runTest {
        val repository = repository()
        val request = repository.refresh()
        assertTrue(repository.observe(FAVORITE).first().isEmpty())
        assertEquals(0, calls)
        request.single()
        assertEquals(1, calls)
    }

    @Test
    fun favoriteSurvivesUpdatesAndFeedRotationAndCanBeRemoved() = runTest {
        val repository = repository()
        repository.refresh().single()
        val id = repository.observe(RECENT).first().single().id
        repository.setFavorite(id, true)
        reports = listOf(first.copy(magnitude = "4.1"))
        repository.refresh().single()
        assertEquals(4.1, repository.observe(FAVORITE).first().single().magnitude, 0.0)
        reports = listOf(next)
        repository.refresh().single()
        assertEquals("B", repository.observe(RECENT).first().single().region)
        assertEquals(id, repository.observe(FAVORITE).first().single().id)
        repository.setFavorite(id, false)
        assertTrue(repository.observe(FAVORITE).first().isEmpty())
    }

    @Test
    fun invalidResponseDoesNotReplaceLastSuccessfulFeed() = runTest {
        val repository = repository()
        repository.refresh().single()
        reports = listOf(null, next.copy(time = null))
        val failure = runCatching { repository.refresh().single() }.exceptionOrNull()
        assertTrue(failure is IOException)
        assertEquals("A", repository.observe(RECENT).first().single().region)
    }

    @Test
    fun partialResponseSkipsDuplicatesAndInvalidRows() = runTest {
        val repository = repository()
        reports = listOf(first, first, null, next, next.copy(region = null))
        repository.refresh().single()
        val result = BrowseQuakes(repository)(RECENT, flowOf(Search("B"))).first()
        assertEquals(2, result.total)
        assertEquals("B", result.items.single().region)
    }
}

// Exercise the production replaceFeed transaction logic with in-memory query substitutes.
private class MemoryDao :
    QuakeDao(),
    QuakeStore {
    override suspend fun dao(): QuakeDao = this
    private val rows = MutableStateFlow<List<QuakeEntity>>(emptyList())
    override fun recent() = rows.map { it.filter(QuakeEntity::recent) }
    override fun favorites() = rows.map { it.filter(QuakeEntity::saved) }
    override fun byId(id: String) = rows.map { it.find { row -> row.id == id } }

    override suspend fun setSaved(id: String, saved: Boolean): Int {
        rows.value = rows.value.map { if (it.id == id) it.copy(saved = saved) else it }
        return rows.value.count { it.id == id }
    }

    override suspend fun savedIds() = rows.value.filter { it.saved }.map { it.id }
    override suspend fun retireFeed() {
        rows.value = rows.value.map { it.copy(recent = false) }
    }

    override suspend fun prune() {
        rows.value = rows.value.filter { it.recent || it.saved }
    }

    override suspend fun insert(items: List<QuakeEntity>) {
        rows.value = (items + rows.value).distinctBy { it.id }
    }
}
