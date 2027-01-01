package cl.emprendulce.app.datos.avisos

import android.os.Build
import cl.emprendulce.app.datos.modelos.DispositivoPush
import cl.emprendulce.app.datos.modelos.HistorialAvisos
import cl.emprendulce.app.datos.red.ApiNotificaciones
import cl.emprendulce.app.datos.red.comoErrorApi
import retrofit2.HttpException
import retrofit2.Response

/**
 * Avisos al celular: registrar este celular, quitarlo al salir y leer el historial.
 * tokenCelular: cómo conseguir el token de Firebase de este celular (null si Firebase no está configurado).
 * borrarToken: le pide a Firebase un token nuevo (al cerrar sesión, así el viejo deja de servir).
 */
class RepositorioAvisos(
    private val api: ApiNotificaciones,
    private val tokenCelular: suspend () -> String?,
    private val borrarToken: suspend () -> Unit = {},
) {

    /** El último token que se registró en el servidor (para no mandarlo dos veces seguidas). */
    @Volatile private var registrado: String? = null

    /** Registra este celular. Si falla (sin internet, servidor caído) no pasa nada: se reintenta en el próximo ingreso. */
    suspend fun registrarEsteCelular(token: String? = null): Boolean {
        val t = token ?: runCatching { tokenCelular() }.getOrNull() ?: return false
        if (t == registrado) return true
        val ok = runCatching { api.registrar(DispositivoPush(t, modelo())).isSuccessful }.getOrDefault(false)
        if (ok) registrado = t
        return ok
    }

    /** Quita este celular del servidor y pide a Firebase olvidar el token. Nunca impide salir. */
    suspend fun quitarEsteCelular() {
        val t = registrado ?: runCatching { tokenCelular() }.getOrNull()
        if (t != null) runCatching { api.quitar(DispositivoPush(t)) }
        runCatching { borrarToken() }
        registrado = null
    }

    /** Los últimos avisos. */
    suspend fun historial(): HistorialAvisos = runCatching { api.historial() }.getOrElse { throw it.comoErrorApi() }

    /** Marca todos como leídos. */
    suspend fun marcarLeidas() {
        val r: Response<Unit> = runCatching { api.marcarLeidas() }.getOrElse { throw it.comoErrorApi() }
        if (!r.isSuccessful) throw HttpException(r).comoErrorApi()
    }

    /** "Samsung SM-S938B": ayuda a la pastelería a reconocer sus celulares. */
    private fun modelo(): String = "${Build.MANUFACTURER.replaceFirstChar { it.uppercase() }} ${Build.MODEL}".take(80)
}
