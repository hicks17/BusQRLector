package jsapps.qr.lector.core.network

import okhttp3.HttpUrl.Companion.toHttpUrl
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ServerUrlTest {

    @Test
    fun `parse adds the trailing slash and rejects non http urls`() {
        assertEquals("http://10.0.2.2:8020/", ServerUrl.parse(" http://10.0.2.2:8020 ").toString())
        assertEquals("https://transporte.example.com/api/", ServerUrl.parse("https://transporte.example.com/api").toString())
        assertNull(ServerUrl.parse(""))
        assertNull(ServerUrl.parse("10.0.2.2:8020"))
        assertNull(ServerUrl.parse("ftp://10.0.2.2"))
    }

    @Test
    fun `rewrite keeps the app path and query`() {
        val rewritten = ServerUrlInterceptor.rewrite(
            url = "http://10.0.2.2:8020/app/viajes?fecha=2026-11-04".toHttpUrl(),
            from = "http://10.0.2.2:8020/".toHttpUrl(),
            to = "http://192.168.1.50:8020/".toHttpUrl(),
        )
        assertEquals("http://192.168.1.50:8020/app/viajes?fecha=2026-11-04", rewritten.toString())
    }

    @Test
    fun `rewrite supports a path prefix on the override`() {
        val rewritten = ServerUrlInterceptor.rewrite(
            url = "http://10.0.2.2:8020/app/login".toHttpUrl(),
            from = "http://10.0.2.2:8020/".toHttpUrl(),
            to = "https://demo.example.com/transporte/".toHttpUrl(),
        )
        assertEquals("https://demo.example.com/transporte/app/login", rewritten.toString())
    }

    @Test
    fun `rewrite ignores urls outside the build base url`() {
        assertNull(
            ServerUrlInterceptor.rewrite(
                url = "https://tiles.openfreemap.org/styles/liberty".toHttpUrl(),
                from = "http://10.0.2.2:8020/".toHttpUrl(),
                to = "http://192.168.1.50:8020/".toHttpUrl(),
            )
        )
    }
}
