package cl.emprendulce.app.datos.pedidos

import cl.emprendulce.app.datos.modelos.Resumen
import cl.emprendulce.app.datos.red.ApiPedidos
import cl.emprendulce.app.datos.red.comoErrorApi

/** Los pedidos de la pastelería, a través del BFF (el mismo microservicio que usa la web). */
class RepositorioPedidos(private val api: ApiPedidos) {

    /** Resumen del día para la pantalla de Inicio. Lanza ErrorApi con un mensaje para mostrar. */
    suspend fun resumen(): Resumen = runCatching { api.resumen() }.getOrElse { throw it.comoErrorApi() }
}
