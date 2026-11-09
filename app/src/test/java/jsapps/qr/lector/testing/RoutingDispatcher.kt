package jsapps.qr.lector.testing

import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.RecordedRequest
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.CopyOnWriteArrayList

/** Respuestas por "MÉTODO /ruta" y registro de lo que llegó (con su cuerpo ya leído). */
class RoutingDispatcher : Dispatcher() {

    data class Call(val method: String, val path: String, val query: String?, val body: String, val authorization: String?)

    private val routes = ConcurrentHashMap<String, ConcurrentLinkedQueue<MockResponse>>()
    val calls = CopyOnWriteArrayList<Call>()

    /** Lo que se contesta cuando una ruta no tiene respuestas en cola (por defecto 503: la recarga falla y la caché queda). */
    @Volatile
    var fallback: MockResponse = MockResponse().setResponseCode(503)

    /** Respuesta calculada a partir de la petición (p. ej. 413 según el tamaño del lote); null = usar las rutas. */
    @Volatile
    var responder: ((Call) -> MockResponse?)? = null

    fun on(method: String, path: String, vararg responses: MockResponse) {
        routes.getOrPut("$method $path") { ConcurrentLinkedQueue() }.addAll(responses)
    }

    fun callsTo(method: String, path: String) = calls.filter { it.method == method && it.path == path }

    override fun dispatch(request: RecordedRequest): MockResponse {
        val path = request.requestUrl?.encodedPath.orEmpty()
        val call = Call(
            method = request.method.orEmpty(),
            path = path,
            query = request.requestUrl?.encodedQuery,
            body = request.body.readUtf8(),
            authorization = request.getHeader("Authorization"),
        )
        calls += call
        return responder?.invoke(call) ?: routes["${request.method} $path"]?.poll() ?: fallback
    }
}
