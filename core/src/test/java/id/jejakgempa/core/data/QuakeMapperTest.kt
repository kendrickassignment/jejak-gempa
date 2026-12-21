package id.jejakgempa.core.data

import com.google.gson.Gson
import id.jejakgempa.core.data.remote.BmkgResponse
import id.jejakgempa.core.data.remote.QuakeDto
import id.jejakgempa.core.domain.MagnitudeFilter
import id.jejakgempa.core.domain.Search
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class QuakeMapperTest {
    private val dto = QuakeDto(
        "2025-01-01T07:00:00+07:00",
        "-8.1, 110.4",
        "Selatan Bantul",
        "II Pacitan",
        "4.0",
        "5 km"
    )

    @Test
    fun parsesBmkgFieldNamesAndNormalizesTime() {
        val json = """
            {"Infogempa":{"gempa":[{
              "DateTime":"2025-01-01T07:00:00+07:00", "Coordinates":"-8.1, 110.4",
              "Wilayah":"Selatan Bantul", "Dirasakan":"II Pacitan",
              "Magnitude":"4.0", "Kedalaman":"5 km"
            }]}}
        """.trimIndent()
        val item = Gson().fromJson(json, BmkgResponse::class.java).info?.reports?.single()
        assertEquals(dto, item)
        val report = checkNotNull(item?.toEntity(123)).toDomain()
        assertEquals("2025-01-01T00:00:00Z", report.id)
        assertEquals(123L, report.syncedAt)
        assertEquals(-8.1, report.latitude, 0.001)
        assertFalse(report.saved)
    }

    @Test
    fun invalidRecordsCannotEnterTheCache() {
        listOf(
            dto.copy(coordinates = "0,181"),
            dto.copy(coordinates = "92,0"),
            dto.copy(coordinates = "not a coordinate"),
            dto.copy(time = "unknown"),
            dto.copy(region = "  "),
            dto.copy(magnitude = "NaN"),
            dto.copy(magnitude = null)
        ).forEach { assertNull(it.toEntity(0)) }
    }

    @Test
    fun searchMatchesFeltLocationsAndIncludesTheBoundary() {
        val quake = checkNotNull(dto.toEntity(0)).toDomain()
        assertTrue(Search(" PACITAN ", MagnitudeFilter.FOUR).matches(quake))
        assertTrue(Search("bantul").matches(quake))
        assertFalse(Search("Bantul", MagnitudeFilter.FIVE).matches(quake))
        assertFalse(Search("Solo").matches(quake))
    }
}
