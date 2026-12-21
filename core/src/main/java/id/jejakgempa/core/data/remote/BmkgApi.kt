package id.jejakgempa.core.data.remote

import com.google.gson.annotations.SerializedName
import retrofit2.http.GET

internal interface BmkgApi {
    @GET("gempadirasakan.json")
    suspend fun feltQuakes(): BmkgResponse
}

internal data class BmkgResponse(@SerializedName("Infogempa") val info: Info?)
internal data class Info(@SerializedName("gempa") val reports: List<QuakeDto?>?)

internal data class QuakeDto(
    @SerializedName("DateTime") val time: String?,
    @SerializedName("Coordinates") val coordinates: String?,
    @SerializedName("Wilayah") val region: String?,
    @SerializedName("Dirasakan") val felt: String?,
    @SerializedName("Magnitude") val magnitude: String?,
    @SerializedName("Kedalaman") val depth: String?
)
