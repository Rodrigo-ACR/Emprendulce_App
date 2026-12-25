package cl.emprendulce.app.datos.pedidos

import cl.emprendulce.app.datos.modelos.CambioEstado
import cl.emprendulce.app.datos.modelos.PedidoPanel
import cl.emprendulce.app.datos.modelos.Resumen
import cl.emprendulce.app.datos.red.ApiPedidos
import cl.emprendulce.app.datos.red.comoErrorApi

/** Los pedidos de la pastelería, a través del BFF (el mismo microservicio que usa la web). */
class RepositorioPedidos(private val api: ApiPedidos) {

    /** Resumen del día para la pantalla de Inicio. Lanza ErrorApi con un mensaje para mostrar. */
    suspend fun resumen(): Resumen = runCatching { api.resumen() }.getOrElse { throw it.comoErrorApi() }

    /** Todos los pedidos del tablero. Lanza ErrorApi con un mensaje para mostrar. */
    suspend fun tablero(): List<PedidoPanel> = runCatching { api.tablero() }.getOrElse { throw it.comoErrorApi() }

    /**
     * Mueve el pedido a "nuevo" (aceptado, preparando, listo, en_camino, entregado o cancelado).
     * El servidor revisa que el paso sea válido; si no, devuelve el motivo y se lanza como ErrorApi.
     */
    suspend fun cambiarEstado(codigo: String, nuevo: String, motivo: String? = null) {
        val r = runCatching { api.cambiarEstado(codigo, CambioEstado(nuevo, motivo)) }.getOrElse { throw it.comoErrorApi() }
        if (!r.isSuccessful) throw retrofit2.HttpException(r).comoErrorApi()
    }
}
