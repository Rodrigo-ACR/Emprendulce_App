package cl.emprendulce.app.datos.miga

import cl.emprendulce.app.datos.modelos.InicioMiga
import cl.emprendulce.app.datos.modelos.MensajeMiga
import cl.emprendulce.app.datos.modelos.RespuestaMiga
import cl.emprendulce.app.datos.red.ApiMiga
import cl.emprendulce.app.datos.red.comoErrorApi

/** Conversación con Miga: saludo inicial, mensajes y empezar de nuevo. */
class RepositorioMiga(private val api: ApiMiga) {

    /** Saludo, sugerencias y cupo del día. */
    suspend fun inicio(): InicioMiga = llamar { api.inicio() }

    /** Le escribe a Miga (el servidor acepta hasta 2000 letras). */
    suspend fun escribir(texto: String): RespuestaMiga = llamar { api.mensaje(MensajeMiga(texto.trim().take(MAX_LETRAS))) }

    /** Miga olvida la conversación (la próxima pregunta parte de cero). Si falla, no importa. */
    suspend fun nuevaConversacion() {
        runCatching { api.nuevaConversacion() }
    }

    /** Traduce cualquier error de red al mensaje para la persona. */
    private suspend fun <T> llamar(bloque: suspend () -> T): T = runCatching { bloque() }.getOrElse { throw it.comoErrorApi() }

    companion object {
        const val MAX_LETRAS = 2000
    }
}
