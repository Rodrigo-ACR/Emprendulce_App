package cl.emprendulce.app.ui.pantallas.ganancias

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.emprendulce.app.datos.modelos.ResumenGanancias
import cl.emprendulce.app.datos.produccion.RepositorioProduccion
import cl.emprendulce.app.datos.red.comoErrorApi
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Lo que muestra Ganancias: el resumen del mes elegido. */
data class EstadoGanancias(
    val resumen: ResumenGanancias? = null,
    val mes: String? = null,      // null = el actual
    val cargando: Boolean = true,
    val error: String? = null,
)

/** Pide las ganancias de un mes al microservicio Producción. Si se cambia de mes rápido, solo vale la última respuesta. */
class GananciasViewModel(private val repo: RepositorioProduccion) : ViewModel() {

    private val _estado = MutableStateFlow(EstadoGanancias())
    val estado: StateFlow<EstadoGanancias> = _estado.asStateFlow()
    private var pedido: Job? = null

    /** Carga el mes elegido (o el actual). */
    fun cargar(mes: String? = _estado.value.mes) {
        pedido?.cancel()
        _estado.update { it.copy(mes = mes, cargando = true, error = null) }
        pedido = viewModelScope.launch {
            try {
                val r = repo.ganancias(mes)
                _estado.update { it.copy(resumen = r, mes = r.mes, cargando = false) }
            } catch (e: CancellationException) {
                throw e   // se cambió de mes: esta respuesta ya no importa
            } catch (e: Exception) {
                _estado.update { it.copy(cargando = false, error = e.comoErrorApi().message) }
            }
        }
    }
}
