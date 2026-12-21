package id.jejakgempa

import id.jejakgempa.core.domain.Quake
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

data class QuakeUi(
    val id: String,
    val title: String,
    val felt: String,
    val magnitude: String,
    val depth: String,
    val coordinates: String,
    val date: String,
    val saved: Boolean,
    val mapUri: String
)

private val wib = ZoneId.of("Asia/Jakarta")
private val indonesian = Locale.forLanguageTag("id-ID")
private val eventFormat = DateTimeFormatter.ofPattern("d MMM yyyy  ·  HH.mm.ss 'WIB'", indonesian).withZone(wib)
private val syncFormat = DateTimeFormatter.ofPattern("d MMM, HH.mm 'WIB'", indonesian).withZone(wib)

fun Long.asSyncTime(): String = syncFormat.format(Instant.ofEpochMilli(this))

fun Quake.asUi() = QuakeUi(
    id = id,
    title = region.removePrefix("Pusat gempa berada di ").replaceFirstChar { it.titlecase(indonesian) },
    felt = felt.ifBlank { "—" },
    magnitude = String.format(indonesian, "%.1f", magnitude),
    depth = depth.ifBlank { "—" },
    coordinates = "$latitude, $longitude",
    date = eventFormat.format(Instant.ofEpochMilli(occurredAt)),
    saved = saved,
    mapUri = "https://www.google.com/maps/search/?api=1&query=$latitude,$longitude"
)
