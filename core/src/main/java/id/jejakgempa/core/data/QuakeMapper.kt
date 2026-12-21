package id.jejakgempa.core.data

import id.jejakgempa.core.data.local.QuakeEntity
import id.jejakgempa.core.data.remote.QuakeDto
import id.jejakgempa.core.domain.Quake
import java.time.OffsetDateTime
import java.time.format.DateTimeParseException

internal fun QuakeDto.toEntity(syncedAt: Long): QuakeEntity? {
    val location = region?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    val value = magnitude?.toDoubleOrNull()?.takeIf { it in 0.0..10.0 } ?: return null
    val coords = coordinates?.split(',')?.takeIf { it.size == 2 } ?: return null
    val lat = coords[0].trim().toDoubleOrNull()?.takeIf { it in -90.0..90.0 } ?: return null
    val lon = coords[1].trim().toDoubleOrNull()?.takeIf { it in -180.0..180.0 } ?: return null
    val instant = try {
        OffsetDateTime.parse(time ?: return null).toInstant()
    } catch (_: DateTimeParseException) {
        return null
    }
    return QuakeEntity(
        id = instant.toString(),
        region = location,
        felt = felt.orEmpty().trim(),
        magnitude = value,
        depth = depth.orEmpty().trim(),
        latitude = lat,
        longitude = lon,
        occurredAt = instant.toEpochMilli(),
        syncedAt = syncedAt
    )
}

internal fun QuakeEntity.toDomain() = Quake(
    id, region, felt, magnitude, depth, latitude, longitude, occurredAt, syncedAt, saved
)
