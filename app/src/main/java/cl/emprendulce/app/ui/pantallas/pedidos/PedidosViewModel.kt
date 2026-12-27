package cl.emprendulce.app.ui.pantallas.pedidos

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.emprendulce.app.datos.modelos.PedidoPanel
import cl.emprendulce.app.datos.pedidos.RepositorioPedidos
import cl.emprendulce.app.datos.red.comoErrorApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Todo lo que muestra la sección Pedidos. */
data class EstadoPedidos(
    val pedidos: List<PedidoPanel> = emptyList(),
    val cargando: Boolean = true,
    val cargadoUnaVez: Boolean = false,
    val error: String? = null,
    val pestana: Pestana = Pestana.Nuevos,
    val abierto: String? = null,                 // código del pedido que se ve en detalle
    val moviendo: Set<String> = emptySet(),      // pedidos que están cambiando de estado (botón cargando)
    val aviso: String? = null,                   // mensaje corto abajo ("Pedido aceptado")
    val rechazando: String? = null,              // pedido con la hoja de rechazo abierta
) {
    /** Los pedidos de la pestaña elegida. */
    val deLaPestana: List<PedidoPanel> get() = pedidos.filter { it.estado in pestana.estados }

    /** El pedido abierto en detalle (si sigue en la lista). */
    val pedidoAbierto: PedidoPanel? get() = abierto?.let { c -> pedidos.firstOrNull { it.codigo == c } }

    /** Cuántos hay en cada pestaña (para los numeritos). */
    fun cuantos(p: Pestana): Int = pedidos.count { it.estado in p.estados }
}

/**
 * Maneja el tablero de pedidos de la pastelería: cargar, cambiar de pestaña, abrir el detalle,
 * mover de estado y rechazar con motivo. Después de cada cambio vuelve a pedir la lista al servidor,
 * así lo que se ve siempre es lo que está guardado.
 */
class PedidosViewModel(private val repo: RepositorioPedidos) : ViewModel() {

    private val _estado = MutableStateFlow(EstadoPedidos())
    val estado: StateFlow<EstadoPedidos> = _estado.asStateFlow()

    /** Carga (o recarga) la lista. silencioso: no muestra la ruedita (se usa al revisar cada 30 segundos). */
    fun cargar(silencioso: Boolean = false) {
        viewModelScope.launch {
            if (!silencioso) _estado.update { it.copy(cargando = true, error = null) }
            try {
                val lista = repo.tablero()
                _estado.update { it.copy(pedidos = lista, cargando = false, cargadoUnaVez = true, error = null) }
            } catch (e: Exception) {
                // En la revisión silenciosa un error no tapa la lista: se reintenta en la siguiente vuelta
                if (!silencioso) _estado.update { it.copy(cargando = false, error = e.comoErrorApi().message) }
            }
        }
    }

    /** Cambia de pestaña. */
    fun elegir(p: Pestana) = _estado.update { it.copy(pestana = p) }

    /** Abre el detalle de un pedido (también desde Inicio). Si no está en la lista, la recarga. */
    fun abrir(codigo: String) {
        _estado.update { it.copy(abierto = codigo) }
        if (_estado.value.pedidos.none { it.codigo == codigo }) cargar()
    }

    /** Cierra el detalle y vuelve a la lista. */
    fun cerrar() = _estado.update { it.copy(abierto = null) }

    /** Avanza el pedido al siguiente paso (aceptar, preparar, listo, despacho o entregado). */
    fun avanzar(p: PedidoPanel) {
        val paso = siguientePaso(p) ?: return
        mover(p.codigo, paso.estado, null, avisoListo(paso.estado))
    }

    /** Abre o cierra la hoja para rechazar un pedido. */
    fun pedirRechazo(codigo: String?) = _estado.update { it.copy(rechazando = codigo) }

    /** Rechaza con motivo (mínimo 5 letras, igual que el servidor). Pedidos devuelve la plata a la clienta. */
    fun rechazar(codigo: String, motivo: String) {
        val limpio = motivo.trim()
        if (limpio.length < 5) return
        _estado.update { it.copy(rechazando = null) }
        mover(codigo, "cancelado", limpio, "Pedido rechazado. Le devolvemos la plata a la clienta.")
    }

    /** Borra el aviso de abajo cuando ya se mostró. */
    fun avisoVisto() = _estado.update { it.copy(aviso = null) }

    // ---------- Partes internas ----------

    /** Manda el cambio al servidor, muestra el resultado y recarga la lista. Un pedido no se puede mover dos veces a la vez. */
    private fun mover(codigo: String, nuevo: String, motivo: String?, textoListo: String) {
        if (codigo in _estado.value.moviendo) return
        viewModelScope.launch {
            _estado.update { it.copy(moviendo = it.moviendo + codigo) }
            val aviso = try {
                repo.cambiarEstado(codigo, nuevo, motivo)
                textoListo
            } catch (e: Exception) {
                // Por ejemplo: otro dispositivo ya lo movió, o venció el tiempo para aceptar
                e.comoErrorApi().message
            }
            runCatching { repo.tablero() }.onSuccess { lista -> _estado.update { it.copy(pedidos = lista) } }
            _estado.update { it.copy(moviendo = it.moviendo - codigo, aviso = aviso) }
        }
    }

    /** El mensaje que se muestra después de cada paso. */
    private fun avisoListo(estado: String) = when (estado) {
        "aceptado" -> "Pedido aceptado. Le avisamos a la clienta."
        "preparando" -> "Pedido en preparación."
        "listo" -> "Pedido listo."
        "en_camino" -> "Pedido en camino. Le avisamos a la clienta."
        "entregado" -> "Pedido entregado. La clienta va a poder opinar."
        else -> "Listo."
    }
}
