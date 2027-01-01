package cl.emprendulce.app.datos.produccion

import cl.emprendulce.app.datos.modelos.AjusteStock
import cl.emprendulce.app.datos.modelos.FormInsumo
import cl.emprendulce.app.datos.modelos.MermaHoy
import cl.emprendulce.app.datos.modelos.ResumenInventario
import cl.emprendulce.app.datos.modelos.PackMerma
import cl.emprendulce.app.datos.modelos.PedidoPacks
import cl.emprendulce.app.datos.modelos.ProduccionHoy
import cl.emprendulce.app.datos.modelos.ResumenGanancias
import cl.emprendulce.app.datos.modelos.Tanda
import cl.emprendulce.app.datos.modelos.VistaPreviaPacks
import cl.emprendulce.app.datos.red.ApiProduccion
import cl.emprendulce.app.datos.red.comoErrorApi
import retrofit2.HttpException
import retrofit2.Response

/**
 * Producción del día, Merma Cero y Ganancias, a través del BFF (microservicio Producción).
 * Todos los métodos lanzan ErrorApi con un mensaje para mostrar si algo falla.
 */
class RepositorioProduccion(private val api: ApiProduccion) {

    /** Lo que hay que hornear hoy. */
    suspend fun hoy(): ProduccionHoy = llamar { api.hoy() }

    /** Guarda unidades y "listo" de un producto. */
    suspend fun guardar(productoId: String, unidades: Int, hecho: Boolean) = sinCuerpo { api.guardar(productoId, Tanda(unidades, hecho)) }

    /** Quita un producto agregado a mano. */
    suspend fun quitar(productoId: String) = sinCuerpo { api.quitar(productoId) }

    /** Marca todo lo de hoy como listo. */
    suspend fun todoListo() = sinCuerpo { api.todoListo() }

    /** Pantalla de Merma Cero. */
    suspend fun mermaHoy(): MermaHoy = llamar { api.mermaHoy() }

    /** Cómo quedarían los packs. */
    suspend fun vistaPrevia(pedido: PedidoPacks): VistaPreviaPacks = llamar { api.vistaPrevia(pedido) }

    /** Publica los packs. */
    suspend fun publicar(pedido: PedidoPacks): PackMerma = llamar { api.publicar(pedido) }

    /** Saca de la venta los packs que quedan. */
    suspend fun retirar(id: String) = sinCuerpo { api.retirar(id) }

    /** Ganancias de un mes ("2026-12"; null = el actual). */
    suspend fun ganancias(mes: String?): ResumenGanancias = llamar { api.ganancias(mes) }

    /** Inventario con su aviso. */
    suspend fun inventario(): ResumenInventario = llamar { api.inventario() }

    /** Agrega (id null) o edita un insumo. */
    suspend fun guardarInsumo(id: String?, f: FormInsumo) {
        if (id == null) llamar { api.crearInsumo(f) } else sinCuerpo { api.editarInsumo(id, f) }
    }

    /** Suma o resta al stock; devuelve el stock nuevo. */
    suspend fun ajustarInsumo(id: String, cantidad: Double): Double = llamar { api.ajustarInsumo(id, AjusteStock(cantidad)).stock }

    /** Borra un insumo. */
    suspend fun eliminarInsumo(id: String) = sinCuerpo { api.eliminarInsumo(id) }

    // ---------- Partes internas ----------

    /** Llama al servidor y convierte cualquier error en ErrorApi. */
    private suspend fun <T> llamar(bloque: suspend () -> T): T = runCatching { bloque() }.getOrElse { throw it.comoErrorApi() }

    /** Igual, para respuestas sin cuerpo (204): revisa que haya salido bien. */
    private suspend fun sinCuerpo(bloque: suspend () -> Response<Unit>) {
        val r = llamar(bloque)
        if (!r.isSuccessful) throw HttpException(r).comoErrorApi()
    }
}
