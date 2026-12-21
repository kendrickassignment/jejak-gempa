package id.jejakgempa.core.data.remote

import java.util.concurrent.TimeUnit
import okhttp3.CertificatePinner
import okhttp3.OkHttpClient

internal object BmkgTransport {
    const val HOST = "www.bmkg.go.id"

    const val BASE_URL = "https://$HOST/publik/gempa/"

    // SHA-256 SPKI. Recheck the BMKG leaf and Google Trust Services WE1 intermediate before renewal.
    private const val LEAF = "sha256/SZae3x3O/sUJUhfP1X2hA5hLO97YkSyIRQdb6N382iQ="
    private const val ISSUER = "sha256/kIdp6NNEd8wsugYyyIYFsi1ylMCED3hZbSR8ZFsa/A4="

    fun client(): OkHttpClient = OkHttpClient.Builder()
        .certificatePinner(CertificatePinner.Builder().add(HOST, LEAF, ISSUER).build())
        .followRedirects(false)
        .followSslRedirects(false)
        .callTimeout(20, TimeUnit.SECONDS)
        .build()
}
