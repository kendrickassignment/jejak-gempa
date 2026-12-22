package id.jejakgempa.core.data.remote

import java.util.concurrent.TimeUnit
import okhttp3.CertificatePinner
import okhttp3.OkHttpClient

internal object BmkgTransport {
    const val HOST = "www.bmkg.go.id"

    const val BASE_URL = "https://$HOST/publik/gempa/"

    // Independent BMKG chains observed 2026-12-22. See the pin rotation procedure in README.
    private const val ECDSA_WE1 = "sha256/kIdp6NNEd8wsugYyyIYFsi1ylMCED3hZbSR8ZFsa/A4="
    private const val RSA_WR1 = "sha256/yDu9og255NN5GEf+Bwa9rTrqFQ0EydZ0r1FCh9TdAW4="

    fun client(): OkHttpClient = OkHttpClient.Builder()
        .certificatePinner(CertificatePinner.Builder().add(HOST, ECDSA_WE1, RSA_WR1).build())
        .followRedirects(false)
        .followSslRedirects(false)
        .callTimeout(20, TimeUnit.SECONDS)
        .build()
}
