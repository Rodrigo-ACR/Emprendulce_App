package cl.emprendulce.app.ui.pantallas.produccion

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.emprendulce.app.datos.modelos.ItemProduccion
import cl.emprendulce.app.datos.modelos.ProduccionHoy
import cl.emprendulce.app.datos.produccion.RepositorioProduccion
import cl.emprendulce.app.datos.red.comoErrorApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Lo que muestra Producción. editando: producto con la hoja de unidades abierta; agregando: hoja para agregar uno. */
data class EstadoProduccion(
    val hoy: ProduccionHoy? = null,
    val cargando: Boolean = true,
    val error: String? = null,
    val guardando: Set<String> = emptySet(),
    val editando: String? = null,
    val agregando: Boolean = false,
    val aviso: String? = null,
) {
    /** El producto que se está editando. */
    val itemEditando: ItemProduccion? get() = editando?.let { id -> hoy?.items?.firstOrNull { it.productoId == id } }
}

/**
 * Producción del día: marcar listo, cambiar unidades, agregar o quitar productos y "todo listo".
 * Al marcar se cambia en pantalla al tiro (así se siente rápido) y, si el servidor falla, se vuelve atrás.
 */
class ProduccionViewModel(private val repo: RepositorioProduccion) : ViewModel() {

    private val _estado = MutableStateFlow(EstadoProduccion())
    val estado: StateFlow<EstadoProduccion> = _estado.asStateFlow()

    /** Carga (o recarga) la producción de hoy. */
    fun cargar() {
        viewModelScope.launch {
            _estado.update { it.copy(cargando = true, error = null) }
            try {
                val h = repo.hoy()
                _estado.update { it.copy(hoy = h, cargando = false) }
            } catch (e: Exception) {
                _estado.update { it.copy(cargando = false, error = e.comoErrorApi().message) }
            }
        }
    }

    /** Marca o desmarca un producto como listo (cambia en pantalla antes de que conteste el servidor). */
    fun alternar(item: ItemProduccion) = guardar(item.productoId, item.unidades, !item.hecho, null)

    /** Cambia las unidades de un producto (desde la hoja) y la cierra. */
    fun cambiarUnidades(item: ItemProduccion, unidades: Int) {
        _estado.update { it.copy(editando = null) }
        if (unidades != item.unidades) guardar(item.productoId, unidades, item.hecho, "Unidades guardadas.")
    }

    /** Agrega a mano un producto a la producción de hoy (por ejemplo, para la vitrina). */
    fun agregar(productoId: String, unidades: Int) {
        _estado.update { it.copy(agregando = false) }
        viewModelScope.launch {
            try {
                repo.guardar(productoId, unidades, false)
                recargarCon("Producto agregado.")
            } catch (e: Exception) {
                _estado.update { it.copy(aviso = e.comoErrorApi().message) }
            }
        }
    }

    /** Quita un producto agregado a mano. */
    fun quitar(item: ItemProduccion) {
        _estado.update { it.copy(editando = null) }
        viewModelScope.launch {
            try {
                repo.quitar(item.productoId)
                recargarCon(if (item.pedidas > 0 || item.sugerido > 0) "Vuelve a la sugerencia." else "Producto quitado.")
            } catch (e: Exception) {
                _estado.update { it.copy(aviso = e.comoErrorApi().message) }
            }
        }
    }

    /** "Marcar todo como listo". */
    fun todoListo() {
        viewModelScope.launch {
            try {
                repo.todoListo()
                recargarCon("Todo listo. Si te sobró algo, arma packs en Merma Cero.")
            } catch (e: Exception) {
                _estado.update { it.copy(aviso = e.comoErrorApi().message) }
            }
        }
    }

    /** Abre o cierra la hoja de unidades. */
    fun editar(productoId: String?) = _estado.update { it.copy(editando = productoId) }

    /** Abre o cierra la hoja para agregar un producto. */
    fun pedirAgregar(abrir: Boolean) = _estado.update { it.copy(agregando = abrir) }

    /** Borra el aviso cuando ya se mostró. */
    fun avisoVisto() = _estado.update { it.copy(aviso = null) }

    // ---------- Partes internas ----------

    /** Cambia el producto en pantalla, lo manda al servidor y, si falla, lo devuelve como estaba. */
    private fun guardar(productoId: String, unidades: Int, hecho: Boolean, aviso: String?) {
        val antes = _estado.value.hoy ?: return
        _estado.update { e ->
            val items = antes.items.map { if (it.productoId == productoId) it.copy(unidades = unidades, hecho = hecho) else it }
            e.copy(hoy = antes.copy(items = items, listos = items.count { it.hecho }), guardando = e.guardando + productoId)
        }
        viewModelScope.launch {
            try {
                repo.guardar(productoId, unidades, hecho)
                _estado.update { it.copy(guardando = it.guardando - productoId, aviso = aviso) }
            } catch (e: Exception) {
                _estado.update { it.copy(hoy = antes, guardando = it.guardando - productoId, aviso = e.comoErrorApi().message) }
            }
        }
    }

    /** Vuelve a pedir la lista y deja un aviso. */
    private suspend fun recargarCon(aviso: String) {
        runCatching { repo.hoy() }.onSuccess { h -> _estado.update { it.copy(hoy = h) } }
        _estado.update { it.copy(aviso = aviso) }
    }
}
