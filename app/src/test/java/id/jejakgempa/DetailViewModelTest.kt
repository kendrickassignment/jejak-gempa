package id.jejakgempa

import androidx.lifecycle.SavedStateHandle
import id.jejakgempa.core.domain.CollectionType
import id.jejakgempa.core.domain.ObserveQuake
import id.jejakgempa.core.domain.Quake
import id.jejakgempa.core.domain.QuakeRepository
import id.jejakgempa.core.domain.SetFavorite
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DetailViewModelTest {
    @Before
    fun installMain() {
        Dispatchers.setMain(StandardTestDispatcher())
    }

    @After
    fun restoreMain() {
        Dispatchers.resetMain()
    }

    @Test
    fun missingRecordDoesNotShowDatabaseError() = runTest {
        val state = model(flowOf(null)).state.first { !it.loading }
        assertNull(state.quake)
        assertFalse(state.readFailed)
    }

    @Test
    fun readFailureIsDistinctFromMissingRecord() = runTest {
        val state = model(flow { throw IOException("read") }).state.first { !it.loading }
        assertTrue(state.readFailed)
        assertFalse(state.writeFailed)
    }

    @Test
    fun failedWriteKeepsTheOriginalReportVisible() = runTest {
        val item = Quake("event", "Bantul", "III", 5.0, "5 km", 0.0, 105.0, 0, 0, false)
        val model = model(flowOf(item))
        model.state.first { it.quake != null }
        model.toggle()
        val state = model.state.first { it.writeFailed }
        assertEquals("Bantul", state.quake?.title)
        assertFalse(state.writing)
        assertFalse(state.readFailed)
    }

    private fun model(source: Flow<Quake?>): DetailViewModel {
        val repository = object : QuakeRepository {
            override fun observeById(id: String): Flow<Quake?> {
                assertEquals("event", id)
                return source
            }

            override fun observe(type: CollectionType) = flowOf(emptyList<Quake>())
            override fun refresh() = flowOf(Unit)

            override suspend fun setFavorite(id: String, saved: Boolean): Unit = throw IOException("write")
        }
        val handle = SavedStateHandle(mapOf("quakeId" to "event"))
        return DetailViewModel(handle, ObserveQuake(repository), SetFavorite(repository))
    }
}
