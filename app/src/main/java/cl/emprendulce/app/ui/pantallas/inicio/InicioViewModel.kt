package cl.emprendulce.app.ui.pantallas.inicio

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.emprendulce.app.datos.modelos.Resumen
import cl.emprendulce.app.datos.pedidos.RepositorioPedidos
import cl.emprendulce.app.datos.red.comoErrorApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Lo que muestra Inicio: el resumen, si está cargando y si hubo un error. */
data class EstadoInicio(
    val resumen: Resumen? = null,
    val cargando: Boolean = true,
    val error: String? = null,
)

/** Pide el resumen del día al microservicio de Pedidos (a través del BFF). */
class InicioViewModel(private val pedidos: RepositorioPedidos) : ViewModel() {

    private val _estado = MutableStateFlow(EstadoInicio())
    val estado: StateFlow<EstadoInicio> = _estado.asStateFlow()

    init {
        cargar()
    }

    /** Carga (o recarga al tirar hacia abajo). Si falla, se mantiene lo último que se vio y se muestra el error. */
    fun cargar() {
        viewModelScope.launch {
            _estado.update { it.copy(cargando = true, error = null) }
            try {
                val r = pedidos.resumen()
                _estado.update { it.copy(resumen = r, cargando = false) }
            } catch (e: Exception) {
                _estado.update { it.copy(cargando = false, error = e.comoErrorApi().message) }
            }
        }
    }
}
