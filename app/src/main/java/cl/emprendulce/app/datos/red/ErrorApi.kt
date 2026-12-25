package cl.emprendulce.app.datos.red

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import retrofit2.HttpException
import java.io.IOException
import java.net.SocketTimeoutException

/** Error con un mensaje que se puede mostrar tal cual a la pastelería, y el número de estado (401, 409...). */
class ErrorApi(mensaje: String, val estado: Int = 0) : Exception(mensaje)

/**
 * Convierte cualquier error de red en un ErrorApi con un mensaje en español.
 * Si el servidor mandó { "mensaje": "..." } se usa ese; si no, uno genérico según el caso.
 */
fun Throwable.comoErrorApi(): ErrorApi = when (this) {
    is ErrorApi -> this
    // El servidor respondió con un error: se lee su mensaje
    is HttpException -> {
        val cuerpo = runCatching { response()?.errorBody()?.string() }.getOrNull()
        val mensaje = cuerpo?.let { texto ->
            runCatching { Json.parseToJsonElement(texto).jsonObject["mensaje"]?.jsonPrimitive?.content }.getOrNull()
        }
        ErrorApi(mensaje ?: porEstado(code()), code())
    }
    // El servidor no contestó a tiempo
    is SocketTimeoutException -> ErrorApi("El servidor está demorando. Intenta de nuevo.")
    // Sin internet o el servidor apagado
    is IOException -> ErrorApi("No pudimos conectarnos. Revisa tu internet e intenta de nuevo.")
    else -> ErrorApi("Algo salió mal. Intenta de nuevo.")
}

/** Mensaje por defecto según el número de estado, cuando el servidor no mandó uno. */
private fun porEstado(estado: Int) = when (estado) {
    401 -> "Tu sesión venció. Ingresa de nuevo."
    403 -> "No tienes permiso para hacer esto."
    404 -> "No encontramos lo que buscabas."
    429 -> "Demasiados intentos. Espera un momento."
    in 500..599 -> "El servidor tuvo un problema. Intenta en un rato."
    else -> "Algo salió mal. Intenta de nuevo."
}
