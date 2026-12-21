package id.jejakgempa.core.data.remote

import java.util.concurrent.TimeUnit
import okhttp3.CertificatePinner
import okhttp3.OkHttpClient

internal object BmkgTransport {
    const val HOST = "data.bmkg.go.id"

    // SHA-256 SPKI. Recheck the BMKG leaf and GeoTrust intermediate before renewal.
    private const val LEAF = "sha256/Azz7zwatTrhUj6RwOH+3KFgQHFlPga8NNUr8KuYDhoI="
    private const val ISSUER = "sha256/SDG5orEv8iX6MNenIAxa8nQFNpROB/6+llsZdXHZNqs="

    fun client(): OkHttpClient = OkHttpClient.Builder()
        .certificatePinner(CertificatePinner.Builder().add(HOST, LEAF, ISSUER).build())
        .followRedirects(false)
        .followSslRedirects(false)
        .callTimeout(20, TimeUnit.SECONDS)
        .build()
}
