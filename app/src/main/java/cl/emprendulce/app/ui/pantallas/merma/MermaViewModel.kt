package cl.emprendulce.app.ui.pantallas.merma

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.emprendulce.app.datos.modelos.MermaHoy
import cl.emprendulce.app.datos.modelos.PedidoPacks
import cl.emprendulce.app.datos.modelos.Sobra
import cl.emprendulce.app.datos.modelos.VistaPreviaPacks
import cl.emprendulce.app.datos.produccion.RepositorioProduccion
import cl.emprendulce.app.datos.red.comoErrorApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Horas de retiro que se ofrecen (la de hoy tiene que ser al menos 30 minutos después de ahora; el servidor lo revisa). */
val HORAS_RETIRO = listOf("19:00", "20:00", "21:00", "22:00")

/** Todo lo que muestra Merma Cero. */
data class EstadoMerma(
    val hoy: MermaHoy? = null,
    val cargando: Boolean = true,
    val error: String? = null,
    val sobras: Map<String, Int> = emptyMap(),   // producto -> cuánto sobró
    val packs: Int = 1,
    val precio: Int? = null,                      // null = el sugerido
    val retiroHasta: String = "21:00",
    val vista: VistaPreviaPacks? = null,
    val errorVista: String? = null,
    val calculando: Boolean = false,
    val publicando: Boolean = false,
    val aviso: String? = null,
) {
    /** Cuántas unidades sobraron en total. */
    val totalSobras: Int get() = sobras.values.sum()

    /** El precio que se va a publicar (el elegido o el sugerido). */
    val precioFinal: Int? get() = precio ?: vista?.precioSugerido
}

/**
 * Merma Cero: contar lo que sobró, ver cómo queda el pack (lo calcula el servidor) y publicarlo.
 * La vista previa se pide medio segundo después del último cambio, para no llamar al servidor en cada toque.
 */
class MermaViewModel(private val repo: RepositorioProduccion) : ViewModel() {

    private val _estado = MutableStateFlow(EstadoMerma())
    val estado: StateFlow<EstadoMerma> = _estado.asStateFlow()
    private var calculo: Job? = null

    /** Carga productos, kilos salvados y packs recientes. */
    fun cargar() {
        viewModelScope.launch {
            _estado.update { it.copy(cargando = true, error = null) }
            try {
                val h = repo.mermaHoy()
                _estado.update { it.copy(hoy = h, cargando = false) }
            } catch (e: Exception) {
                _estado.update { it.copy(cargando = false, error = e.comoErrorApi().message) }
            }
        }
    }

    /** Cambia lo que sobró de un producto. */
    fun cambiarSobra(productoId: String, cantidad: Int) {
        _estado.update { e ->
            val nuevas = if (cantidad <= 0) e.sobras - productoId else e.sobras + (productoId to cantidad)
            e.copy(sobras = nuevas, precio = null)
        }
        recalcular()
    }

    /** Cambia cuántos packs se arman (1 a 20). */
    fun cambiarPacks(n: Int) {
        _estado.update { it.copy(packs = n.coerceIn(1, 20), precio = null) }
        recalcular()
    }

    /** Cambia el precio del pack (null vuelve al sugerido). */
    fun cambiarPrecio(precio: Int?) = _estado.update { it.copy(precio = precio) }

    /** Cambia la hora límite de retiro. */
    fun cambiarRetiro(hora: String) = _estado.update { it.copy(retiroHasta = hora) }

    /** Publica los packs. Si sale bien, limpia lo contado y recarga la lista de packs. */
    fun publicar() {
        val e = _estado.value
        if (e.publicando || e.vista == null) return
        viewModelScope.launch {
            _estado.update { it.copy(publicando = true) }
            try {
                val pack = repo.publicar(pedido(e).copy(precio = e.precio, retiroHasta = e.retiroHasta))
                val h = runCatching { repo.mermaHoy() }.getOrNull()
                _estado.update {
                    it.copy(
                        hoy = h ?: it.hoy, sobras = emptyMap(), packs = 1, precio = null, vista = null, publicando = false,
                        aviso = "Publicaste ${pack.cantidad} ${if (pack.cantidad == 1) "pack" else "packs"}. Ya están a la venta en la web.",
                    )
                }
            } catch (ex: Exception) {
                _estado.update { it.copy(publicando = false, aviso = ex.comoErrorApi().message) }
            }
        }
    }

    /** Saca de la venta los packs que quedan de una publicación. */
    fun retirar(id: String) {
        viewModelScope.launch {
            try {
                repo.retirar(id)
                val h = runCatching { repo.mermaHoy() }.getOrNull()
                _estado.update { it.copy(hoy = h ?: it.hoy, aviso = "Pack sacado de la venta.") }
            } catch (ex: Exception) {
                _estado.update { it.copy(aviso = ex.comoErrorApi().message) }
            }
        }
    }

    /** Borra el aviso cuando ya se mostró. */
    fun avisoVisto() = _estado.update { it.copy(aviso = null) }

    // ---------- Partes internas ----------

    /** Pide la vista previa al servidor medio segundo después del último cambio. */
    private fun recalcular() {
        calculo?.cancel()
        val e = _estado.value
        if (e.sobras.isEmpty()) {
            _estado.update { it.copy(vista = null, errorVista = null, calculando = false) }
            return
        }
        calculo = viewModelScope.launch {
            _estado.update { it.copy(calculando = true) }
            delay(500)
            try {
                val v = repo.vistaPrevia(pedido(_estado.value))
                _estado.update { it.copy(vista = v, errorVista = null, calculando = false) }
            } catch (ex: Exception) {
                _estado.update { it.copy(vista = null, errorVista = ex.comoErrorApi().message, calculando = false) }
            }
        }
    }

    /** Lo que se manda al servidor con lo contado. */
    private fun pedido(e: EstadoMerma) = PedidoPacks(sobras = e.sobras.map { (id, n) -> Sobra(id, n) }, packs = e.packs)
}
