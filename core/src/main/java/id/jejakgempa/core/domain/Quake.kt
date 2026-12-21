package id.jejakgempa.core.domain

data class Quake(
    val id: String,
    val region: String,
    val felt: String,
    val magnitude: Double,
    val depth: String,
    val latitude: Double,
    val longitude: Double,
    val occurredAt: Long,
    val syncedAt: Long,
    val saved: Boolean
)

enum class CollectionType { RECENT, FAVORITE }

enum class MagnitudeFilter(val minimum: Double) {
    ALL(0.0),
    FOUR(4.0),
    FIVE(5.0)
}

data class Search(val query: String = "", val magnitude: MagnitudeFilter = MagnitudeFilter.ALL) {
    fun matches(quake: Quake): Boolean {
        val term = query.trim()
        return quake.magnitude >= magnitude.minimum &&
            (quake.region.contains(term, ignoreCase = true) || quake.felt.contains(term, ignoreCase = true))
    }
}
