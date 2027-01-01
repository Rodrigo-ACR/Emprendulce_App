package cl.emprendulce.app.datos.catalogo

import cl.emprendulce.app.datos.modelos.Alergeno
import cl.emprendulce.app.datos.modelos.CambiarVisible
import cl.emprendulce.app.datos.modelos.Categoria
import cl.emprendulce.app.datos.modelos.EdicionProducto
import cl.emprendulce.app.datos.modelos.FormProducto
import cl.emprendulce.app.datos.modelos.FormTienda
import cl.emprendulce.app.datos.modelos.NuevoCerrado
import cl.emprendulce.app.datos.modelos.ProductoPanel
import cl.emprendulce.app.datos.modelos.Tienda
import cl.emprendulce.app.datos.red.ApiCatalogo
import cl.emprendulce.app.datos.red.comoErrorApi
import retrofit2.HttpException
import retrofit2.Response

/**
 * Productos y Mi tienda de la pastelería, a través del BFF (microservicio Catálogo, las mismas rutas del panel web).
 * Todos los métodos lanzan ErrorApi con un mensaje para mostrar si algo falla.
 * Las categorías y alérgenos casi nunca cambian: se piden una vez y se guardan en memoria.
 */
class RepositorioCatalogo(private val api: ApiCatalogo) {

    private var categoriasGuardadas: List<Categoria>? = null
    private var alergenosGuardados: List<Alergeno>? = null

    /** Categorías (se piden una sola vez). */
    suspend fun categorias(): List<Categoria> = categoriasGuardadas ?: llamar { api.categorias() }.also { categoriasGuardadas = it }

    /** Alérgenos (se piden una sola vez). */
    suspend fun alergenos(): List<Alergeno> = alergenosGuardados ?: llamar { api.alergenos() }.also { alergenosGuardados = it }

    /** Mis productos. */
    suspend fun productos(): List<ProductoPanel> = llamar { api.productos() }

    /** Un producto para editar. */
    suspend fun producto(id: String): EdicionProducto = llamar { api.producto(id) }

    /** Crea (id null) o edita un producto. Devuelve su id. */
    suspend fun guardar(id: String?, f: FormProducto): String =
        if (id == null) llamar { api.crear(f) }.id else { sinCuerpo { api.editar(id, f) }; id }

    /** Muestra o pausa un producto. */
    suspend fun cambiarVisible(id: String, visible: Boolean) = sinCuerpo { api.visible(id, CambiarVisible(visible)) }

    /** Elimina un producto. */
    suspend fun eliminar(id: String) = sinCuerpo { api.eliminar(id) }

    /** Mi tienda. */
    suspend fun tienda(): Tienda = llamar { api.tienda() }

    /** Mi carta: busca la dirección corta de la tienda y trae su perfil público (lo que ve la clienta). */
    suspend fun carta(): cl.emprendulce.app.datos.modelos.PerfilPublico {
        val slug = tienda().slug
        // La dirección corta solo tiene minúsculas, números y guiones (igual que revisa el servidor)
        if (!Regex("^[a-z0-9-]{1,90}$").matches(slug)) throw cl.emprendulce.app.datos.red.ErrorApi("Tu tienda todavía no tiene dirección pública.")
        return llamar { api.perfilPublico(slug) }
    }

    /** Detalle público de un producto de la carta. */
    suspend fun detallePublico(id: String): cl.emprendulce.app.datos.modelos.DetallePublico = llamar { api.detallePublico(id) }

    /** Guarda Mi tienda. */
    suspend fun guardarTienda(f: FormTienda): Tienda = llamar { api.guardarTienda(f) }

    /** Agrega un período cerrado. */
    suspend fun agregarCerrado(desde: String, hasta: String, motivo: String?): Tienda = llamar { api.agregarCerrado(NuevoCerrado(desde, hasta, motivo)) }

    /** Borra un período cerrado. */
    suspend fun borrarCerrado(id: String): Tienda = llamar { api.borrarCerrado(id) }

    // ---------- Partes internas ----------

    /** Llama al servidor y convierte cualquier error en ErrorApi. */
    private suspend fun <T> llamar(bloque: suspend () -> T): T = runCatching { bloque() }.getOrElse { throw it.comoErrorApi() }

    /** Igual, para respuestas sin cuerpo (204): revisa que haya salido bien. */
    private suspend fun sinCuerpo(bloque: suspend () -> Response<Unit>) {
        val r = llamar(bloque)
        if (!r.isSuccessful) throw HttpException(r).comoErrorApi()
    }
}
