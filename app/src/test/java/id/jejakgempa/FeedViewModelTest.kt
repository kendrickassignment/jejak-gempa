package id.jejakgempa

import androidx.lifecycle.SavedStateHandle
import id.jejakgempa.core.domain.BrowseQuakes
import id.jejakgempa.core.domain.CollectionType
import id.jejakgempa.core.domain.Quake
import id.jejakgempa.core.domain.QuakeRepository
import id.jejakgempa.core.domain.RefreshQuakes
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class FeedViewModelTest {
    private val item = Quake("event", "Bantul", "III", 5.0, "5 km", 0.0, 105.0, 0, 42, false)
    private val rows = MutableStateFlow(emptyList<Quake>())
    private val states = mutableListOf<FeedState>()
    private var fail = false
    private var calls = 0

    @Before
    fun installMain() {
        Dispatchers.setMain(StandardTestDispatcher())
    }

    @After
    fun restoreMain() {
        Dispatchers.resetMain()
    }

    @Test
    fun firstLoadWaitsForTheCommittedRoomResult() = runTest {
        val model = observe()
        model.reload()
        runCurrent()
        assertEquals(1, calls)
        assertTrue(states.all { it.busy && !it.syncFailed })
        rows.value = listOf(item)
        runCurrent()
        assertFalse(states.last().busy)
        assertEquals("event", states.last().rows.single().id)
        assertTrue(states.none { !it.busy && it.total == 0 })
    }

    @Test
    fun staleCacheIsVisibleButDoesNotCompleteSync() = runTest {
        rows.value = listOf(item.copy(syncedAt = 10))
        val model = observe()
        assertTrue(states.last().busy)
        assertEquals(1, states.last().total)
        model.setQuery("Garut")
        rows.value = listOf(item)
        runCurrent()
        assertFalse(states.last().busy)
        assertTrue(states.last().rows.isEmpty())
        assertFalse(states.last().syncFailed)
    }

    @Test
    fun failurePreservesCachedDataAndRetryWaitsForUpdatedRows() = runTest {
        rows.value = listOf(item.copy(syncedAt = 11))
        fail = true
        val model = observe()
        assertTrue(states.last().syncFailed)
        assertEquals(1, states.last().total)
        fail = false
        model.reload()
        runCurrent()
        assertTrue(states.last().busy)
        rows.value = listOf(item)
        runCurrent()
        assertEquals(2, calls)
        assertFalse(states.last().syncFailed)
        assertFalse(states.last().busy)
    }

    @Test
    fun offlineFirstLoadShowsFailureOnlyAfterRequestFails() = runTest {
        fail = true
        observe()
        assertTrue(states.last().syncFailed)
        assertFalse(states.last().busy)
        assertEquals(0, states.last().total)
    }

    @Test
    fun favoritesNeverStartNetworkSync() = runTest {
        observe(CollectionType.FAVORITE).reload()
        runCurrent()
        assertFalse(states.last().busy)
        assertEquals(0, calls)
    }

    private fun TestScope.observe(type: CollectionType = CollectionType.RECENT): FeedViewModel {
        val repository = object : QuakeRepository {
            override fun observe(type: CollectionType) = rows
            override fun observeById(id: String) = flowOf(item)
            override fun refresh() = flow {
                calls++
                if (fail) throw IOException("offline")
                emit(item.syncedAt)
            }

            override suspend fun setFavorite(id: String, saved: Boolean) = error("Unexpected write for $id (saved=$saved)")
        }
        val model = FeedViewModel(type, SavedStateHandle(), BrowseQuakes(repository), RefreshQuakes(repository))
        backgroundScope.launch { model.state.collect { states.add(it) } }
        runCurrent()
        return model
    }
}
