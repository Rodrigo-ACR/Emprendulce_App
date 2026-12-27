package cl.emprendulce.app.ui.pantallas.inventario

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.emprendulce.app.datos.modelos.FormInsumo
import cl.emprendulce.app.datos.modelos.Insumo
import cl.emprendulce.app.datos.modelos.ResumenInventario
import cl.emprendulce.app.datos.produccion.RepositorioProduccion
import cl.emprendulce.app.datos.red.comoErrorApi
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale

/** Un insumo mientras se agrega o edita (los números como texto, como se escriben). */
data class EditorInsumo(
    val id: String? = null,
    val nombre: String = "",
    val unidad: String = "unidad",
    val stock: String = "",
    val minimo: String = "",
    val costo: String = "",
    val guardando: Boolean = false,
    val confirmarEliminar: Boolean = false,
    val error: String? = null,
)

/** Todo lo que muestra Inventario. */
data class EstadoInventario(
    val resumen: ResumenInventario? = null,
    val cargando: Boolean = true,
    val error: String? = null,
    val buscar: String = "",
    val editor: EditorInsumo? = null,
    /** Insumo abierto para sumar o restar stock. */
    val ajustando: Insumo? = null,
    val aviso: String? = null,
) {
    /** Los insumos que coinciden con la búsqueda (sin importar tildes ni mayúsculas). */
    val filtrados: List<Insumo>
        get() {
            val lista = resumen?.insumos.orEmpty()
            val b = sinTildes(buscar.trim())
            return if (b.isEmpty()) lista else lista.filter { sinTildes(it.nombre).contains(b) }
        }
}

/** "Huevos" y "huevos" son lo mismo, y "azucar" encuentra "Azúcar". */
fun sinTildes(t: String): String = java.text.Normalizer.normalize(t, java.text.Normalizer.Form.NFD).replace(Regex("\\p{M}"), "").lowercase(Locale.ROOT)

/**
 * Inventario (boceto 08): lista con barras, aviso de lo que se acaba, sumar o restar stock,
 * agregar, editar y borrar insumos, y la lista para el proveedor.
 */
class InventarioViewModel(private val repo: RepositorioProduccion) : ViewModel() {

    private val _estado = MutableStateFlow(EstadoInventario())
    val estado: StateFlow<EstadoInventario> = _estado.asStateFlow()

    /** Carga (o recarga) el inventario. */
    fun cargar() {
        viewModelScope.launch {
            _estado.update { it.copy(cargando = true, error = null) }
            try {
                val r = repo.inventario()
                _estado.update { it.copy(resumen = r, cargando = false) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _estado.update { it.copy(cargando = false, error = e.comoErrorApi().message) }
            }
        }
    }

    /** Cambia el texto de búsqueda. */
    fun buscar(t: String) = _estado.update { it.copy(buscar = t.take(40)) }

    // ---------- Sumar o restar stock ----------

    /** Abre la hoja para sumar o restar a un insumo (null la cierra). */
    fun abrirAjuste(i: Insumo?) = _estado.update { it.copy(ajustando = i) }

    /** Suma (positivo) o resta (negativo) y recarga para que el aviso quede al día. */
    fun ajustar(cantidad: Double) {
        val i = _estado.value.ajustando ?: return
        if (cantidad == 0.0) return
        viewModelScope.launch {
            _estado.update { it.copy(ajustando = null) }
            try {
                val nuevo = repo.ajustarInsumo(i.id, cantidad)
                _estado.update { it.copy(aviso = "${i.nombre}: quedan ${numero(nuevo)} ${unidadCorta(i.unidad, nuevo)}.") }
                cargar()
            } catch (e: Exception) {
                _estado.update { it.copy(aviso = e.comoErrorApi().message) }
            }
        }
    }

    // ---------- Agregar, editar y borrar ----------

    /** Abre el formulario vacío. */
    fun nuevo() = _estado.update { it.copy(editor = EditorInsumo()) }

    /** Abre el formulario con los datos del insumo. */
    fun editar(i: Insumo) = _estado.update {
        it.copy(ajustando = null, editor = EditorInsumo(i.id, i.nombre, i.unidad, numero(i.stock), numero(i.minimo), if (i.costo > 0) i.costo.toString() else ""))
    }

    /** Cambia el formulario. */
    fun cambiar(f: (EditorInsumo) -> EditorInsumo) = _estado.update { e -> e.copy(editor = e.editor?.let { f(it).copy(error = null) }) }

    /** Cierra el formulario sin guardar. */
    fun cerrar() = _estado.update { it.copy(editor = null) }

    /** Revisa y guarda. */
    fun guardar() {
        val ed = _estado.value.editor ?: return
        if (ed.guardando) return
        val form = revisar(ed).getOrElse { err -> cambiarError(err.message); return }
        viewModelScope.launch {
            _estado.update { it.copy(editor = ed.copy(guardando = true)) }
            try {
                repo.guardarInsumo(ed.id, form)
                _estado.update { it.copy(editor = null, aviso = if (ed.id == null) "Insumo agregado." else "Cambios guardados.") }
                cargar()
            } catch (e: Exception) {
                _estado.update { it.copy(editor = ed.copy(guardando = false, error = e.comoErrorApi().message)) }
            }
        }
    }

    /** Muestra u oculta la confirmación para borrar. */
    fun pedirEliminar(si: Boolean) = _estado.update { e -> e.copy(editor = e.editor?.copy(confirmarEliminar = si)) }

    /** Borra el insumo abierto. */
    fun eliminar() {
        val ed = _estado.value.editor ?: return
        val id = ed.id ?: return
        viewModelScope.launch {
            _estado.update { it.copy(editor = ed.copy(confirmarEliminar = false, guardando = true)) }
            try {
                repo.eliminarInsumo(id)
                _estado.update { it.copy(editor = null, aviso = "${ed.nombre} se borró.") }
                cargar()
            } catch (e: Exception) {
                _estado.update { it.copy(editor = ed.copy(guardando = false, error = e.comoErrorApi().message)) }
            }
        }
    }

    /** Borra el aviso cuando ya se mostró. */
    fun avisoVisto() = _estado.update { it.copy(aviso = null) }

    private fun cambiarError(msg: String?) = _estado.update { e -> e.copy(editor = e.editor?.copy(error = msg)) }

    companion object {
        /** Unidades que acepta el servidor, con su nombre para mostrar. */
        val UNIDADES = listOf("unidad" to "Unidades", "kg" to "Kilos", "g" to "Gramos", "l" to "Litros", "ml" to "Mililitros")

        /** Revisa el formulario y arma lo que se manda. Acepta coma o punto en los decimales. */
        fun revisar(e: EditorInsumo): Result<FormInsumo> = runCatching {
            val nombre = e.nombre.trim()
            require(nombre.isNotEmpty()) { "Ponle nombre al insumo." }
            require(nombre.length <= 60) { "El nombre puede tener hasta 60 letras." }
            val stock = decimal(e.stock) ?: throw IllegalArgumentException("Escribe cuánto tienes (puede ser 0).")
            val minimo = decimal(e.minimo.ifBlank { "0" }) ?: throw IllegalArgumentException("Revisa el mínimo: solo números.")
            val costo = e.costo.filter(Char::isDigit).ifEmpty { "0" }.toInt()
            require(stock >= 0 && minimo >= 0) { "Los números no pueden ser negativos." }
            FormInsumo(nombre, e.unidad, stock, minimo, costo)
        }

        /** "1,5" o "1.5" a 1.5; null si no es número. */
        fun decimal(t: String): Double? = t.trim().replace(',', '.').toDoubleOrNull()?.takeIf { it.isFinite() }

        /** 12.0 a "12" y 0.5 a "0,5". */
        fun numero(v: Double): String = if (v == Math.rint(v)) v.toLong().toString() else String.format(Locale.forLanguageTag("es-CL"), "%.2f", v).trimEnd('0').trimEnd(',')

        /** Lo que se escribe al lado del número: "unidades", "kg", "l". */
        fun unidadCorta(u: String, v: Double = 2.0): String = if (u == "unidad") (if (v == 1.0) "unidad" else "unidades") else u

        /** La lista para el proveedor: lo que está por acabarse, cuánto pedir para llegar al doble del mínimo (o lo que falte mañana). */
        fun listaProveedor(insumos: List<Insumo>, quien: String): String? {
            val pedir = insumos.mapNotNull { i ->
                val meta = maxOf(i.minimo * 2 - i.stock, i.faltaManana)
                if (!i.porAcabarse && i.faltaManana <= 0) null
                else "- ${i.nombre}: ${numero(Math.ceil(maxOf(meta, 1.0)))} ${unidadCorta(i.unidad, Math.ceil(meta))}"
            }
            if (pedir.isEmpty()) return null
            return "Hola, soy $quien. Necesito:\n" + pedir.joinToString("\n") + "\n¿Me confirmas si tienes y cuándo podrías traerlo? Gracias."
        }
    }
}
