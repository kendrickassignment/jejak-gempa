package id.jejakgempa.core.data.remote

import java.security.KeyStore
import javax.net.ssl.SSLPeerUnverifiedException
import javax.net.ssl.TrustManagerFactory
import javax.net.ssl.X509TrustManager
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Test

class BmkgTransportTest {
    @Test
    fun unrelatedTrustedCertificateCannotSatisfyBmkgPins() {
        val roots = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm())
        roots.init(null as KeyStore?)
        val trust = roots.trustManagers.filterIsInstance<X509TrustManager>().single()
        val unrelated = trust.acceptedIssuers.first { "Google Trust Services" !in it.subjectX500Principal.name }
        val pinner = BmkgTransport.client().certificatePinner
        assertThrows(SSLPeerUnverifiedException::class.java) {
            pinner.check("www.bmkg.go.id", listOf(unrelated))
        }
    }

    @Test
    fun redirectsCannotMoveRequestsToAnUnpinnedHost() {
        val client = BmkgTransport.client()
        assertFalse(client.followRedirects)
        assertFalse(client.followSslRedirects)
    }
}
