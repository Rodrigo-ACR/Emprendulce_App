package cl.emprendulce.app.ui.pantallas.carta

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.emprendulce.app.datos.catalogo.RepositorioCatalogo
import cl.emprendulce.app.datos.modelos.DetallePublico
import cl.emprendulce.app.datos.modelos.PerfilPublico
import cl.emprendulce.app.datos.modelos.TarjetaProducto
import cl.emprendulce.app.datos.red.comoErrorApi
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Lo que muestra Mi carta. abierto: el producto que se está mirando en detalle. */
data class EstadoCarta(
    val perfil: PerfilPublico? = null,
    val cargando: Boolean = true,
    val error: String? = null,
    val abierto: DetallePublico? = null,
    val cargandoDetalle: Boolean = false,
    val errorDetalle: String? = null,
) {
    /** Los productos agrupados por categoría, en el orden en que llegan (sin categoría van al final). */
    val porCategoria: List<Pair<String, List<TarjetaProducto>>>
        get() = perfil?.productos.orEmpty().groupBy { it.categoria ?: "Otros" }.toList().sortedBy { it.first == "Otros" }
}

/**
 * Mi carta: la tienda tal como la ve la clienta en la web (solo productos visibles).
 * Sirve para revisar fotos, precios y descripciones antes de que lleguen pedidos.
 */
class CartaViewModel(private val repo: RepositorioCatalogo) : ViewModel() {

    private val _estado = MutableStateFlow(EstadoCarta())
    val estado: StateFlow<EstadoCarta> = _estado.asStateFlow()
    private var detalle: Job? = null

    /** Carga (o recarga) la carta. */
    fun cargar() {
        viewModelScope.launch {
            _estado.update { it.copy(cargando = true, error = null) }
            try {
                val p = repo.carta()
                _estado.update { it.copy(perfil = p, cargando = false) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _estado.update { it.copy(cargando = false, error = e.comoErrorApi().message) }
            }
        }
    }

    /** Abre el detalle de un producto (tamaños, alérgenos, descripción). */
    fun abrir(id: String) {
        detalle?.cancel()
        _estado.update { it.copy(cargandoDetalle = true, errorDetalle = null, abierto = null) }
        detalle = viewModelScope.launch {
            try {
                val d = repo.detallePublico(id)
                _estado.update { it.copy(abierto = d, cargandoDetalle = false) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _estado.update { it.copy(cargandoDetalle = false, errorDetalle = e.comoErrorApi().message) }
            }
        }
    }

    /** Cierra el detalle. */
    fun cerrar() {
        detalle?.cancel()
        _estado.update { it.copy(abierto = null, cargandoDetalle = false, errorDetalle = null) }
    }
}
