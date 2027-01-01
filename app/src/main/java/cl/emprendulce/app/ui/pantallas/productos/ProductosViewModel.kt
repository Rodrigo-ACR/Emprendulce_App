package cl.emprendulce.app.ui.pantallas.productos

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.emprendulce.app.datos.catalogo.RepositorioCatalogo
import cl.emprendulce.app.datos.modelos.Alergeno
import cl.emprendulce.app.datos.modelos.Categoria
import cl.emprendulce.app.datos.modelos.FormProducto
import cl.emprendulce.app.datos.modelos.ProductoPanel
import cl.emprendulce.app.datos.modelos.TamanoProducto
import cl.emprendulce.app.datos.red.comoErrorApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Filtros de la lista de productos. */
enum class FiltroProductos(val titulo: String) { Todos("Todos"), Visibles("Visibles"), Pausados("Pausados") }

/** Un tamaño mientras se escribe (precio y porciones como texto, para poder borrar y escribir). */
data class TamanoEditable(val id: String? = null, val nombre: String = "", val porciones: String = "", val precio: String = "")

/** El formulario de un producto (id null = nuevo). */
data class Editor(
    val id: String? = null,
    val cargando: Boolean = false,
    val nombre: String = "",
    val descripcion: String = "",
    val categoriaId: Int? = null,
    val esVegano: Boolean = false,
    val sinGluten: Boolean = false,
    val personalizable: Boolean = false,
    val diasAnticipo: Int = 0,
    val tamanos: List<TamanoEditable> = listOf(TamanoEditable(nombre = "Normal")),
    val alergenos: Set<Int> = emptySet(),
    val foto: String? = null,
    val guardando: Boolean = false,
    val error: String? = null,
    val confirmarEliminar: Boolean = false,
)

/** Todo lo que muestra Productos. editor: el formulario abierto (null = la lista). */
data class EstadoProductos(
    val productos: List<ProductoPanel> = emptyList(),
    val cargando: Boolean = true,
    val cargadoUnaVez: Boolean = false,
    val error: String? = null,
    val filtro: FiltroProductos = FiltroProductos.Todos,
    val categorias: List<Categoria> = emptyList(),
    val alergenos: List<Alergeno> = emptyList(),
    val editor: Editor? = null,
    val cambiando: Set<String> = emptySet(),
    val aviso: String? = null,
) {
    /** Los productos según el filtro. */
    val filtrados: List<ProductoPanel>
        get() = when (filtro) {
            FiltroProductos.Todos -> productos
            FiltroProductos.Visibles -> productos.filter { it.visible }
            FiltroProductos.Pausados -> productos.filter { !it.visible }
        }
}

/**
 * Productos de la pastelería: lista con filtros, mostrar o pausar, crear, editar y eliminar.
 * Las reglas (nombre, precio mínimo $500, hasta 6 tamaños...) se revisan aquí para avisar al tiro
 * y otra vez en Catálogo, que es el que manda.
 */
class ProductosViewModel(private val repo: RepositorioCatalogo) : ViewModel() {

    private val _estado = MutableStateFlow(EstadoProductos())
    val estado: StateFlow<EstadoProductos> = _estado.asStateFlow()

    /** Carga productos, categorías y alérgenos. */
    fun cargar() {
        viewModelScope.launch {
            _estado.update { it.copy(cargando = true, error = null) }
            try {
                val lista = repo.productos()
                val cats = runCatching { repo.categorias() }.getOrDefault(_estado.value.categorias)
                val alerg = runCatching { repo.alergenos() }.getOrDefault(_estado.value.alergenos)
                _estado.update { it.copy(productos = lista, categorias = cats, alergenos = alerg, cargando = false, cargadoUnaVez = true) }
            } catch (e: Exception) {
                _estado.update { it.copy(cargando = false, error = e.comoErrorApi().message) }
            }
        }
    }

    /** Cambia el filtro. */
    fun filtrar(f: FiltroProductos) = _estado.update { it.copy(filtro = f) }

    /** Muestra o pausa un producto (cambia en pantalla al tiro; si falla, vuelve atrás). */
    fun alternarVisible(p: ProductoPanel) {
        if (p.id in _estado.value.cambiando) return
        val nuevo = !p.visible
        _estado.update { e -> e.copy(productos = e.productos.map { if (it.id == p.id) it.copy(visible = nuevo) else it }, cambiando = e.cambiando + p.id) }
        viewModelScope.launch {
            val aviso = try {
                repo.cambiarVisible(p.id, nuevo)
                if (nuevo) "${p.nombre} ya se ve en tu tienda." else "${p.nombre} quedó pausado."
            } catch (e: Exception) {
                _estado.update { s -> s.copy(productos = s.productos.map { if (it.id == p.id) it.copy(visible = p.visible) else it }) }
                e.comoErrorApi().message
            }
            _estado.update { it.copy(cambiando = it.cambiando - p.id, aviso = aviso) }
        }
    }

    /** Abre el formulario vacío para un producto nuevo. */
    fun nuevo() = _estado.update { it.copy(editor = Editor(categoriaId = it.categorias.firstOrNull()?.id)) }

    /** Abre el formulario de un producto y trae sus datos completos. */
    fun editar(id: String) {
        _estado.update { it.copy(editor = Editor(id = id, cargando = true)) }
        viewModelScope.launch {
            try {
                val p = repo.producto(id)
                _estado.update {
                    it.copy(editor = Editor(
                        id = id, nombre = p.nombre, descripcion = p.descripcion.orEmpty(), categoriaId = p.categoriaId,
                        esVegano = p.esVegano, sinGluten = p.sinGluten, personalizable = p.personalizable, diasAnticipo = p.diasAnticipo,
                        tamanos = p.tamanos.map { t -> TamanoEditable(t.id, t.nombre, t.porciones?.toString().orEmpty(), t.precio.toString()) }
                            .ifEmpty { listOf(TamanoEditable(nombre = "Normal")) },
                        alergenos = p.alergenos.toSet(), foto = p.foto,
                    ))
                }
            } catch (e: Exception) {
                _estado.update { it.copy(editor = null, aviso = e.comoErrorApi().message) }
            }
        }
    }

    /** Cambia campos del formulario (borra el error al escribir). */
    fun cambiar(f: (Editor) -> Editor) = _estado.update { e -> e.copy(editor = e.editor?.let { f(it).copy(error = null) }) }

    /** Cierra el formulario sin guardar. */
    fun cerrar() = _estado.update { it.copy(editor = null) }

    /** Revisa y guarda el producto (crea o edita). */
    fun guardar() {
        val ed = _estado.value.editor ?: return
        if (ed.guardando) return
        val error = revisar(ed)
        if (error != null) { _estado.update { e -> e.copy(editor = e.editor?.copy(error = error)) }; return }
        val form = FormProducto(
            nombre = ed.nombre.trim(), descripcion = ed.descripcion.trim().ifEmpty { null }, categoriaId = ed.categoriaId!!,
            esVegano = ed.esVegano, sinGluten = ed.sinGluten, personalizable = ed.personalizable, diasAnticipo = ed.diasAnticipo,
            tamanos = ed.tamanos.map { TamanoProducto(it.id, it.nombre.trim(), it.porciones.trim().toIntOrNull(), it.precio.trim().toInt()) },
            alergenos = ed.alergenos.toList(),
        )
        viewModelScope.launch {
            _estado.update { e -> e.copy(editor = e.editor?.copy(guardando = true)) }
            try {
                repo.guardar(ed.id, form)
                val lista = runCatching { repo.productos() }.getOrDefault(_estado.value.productos)
                _estado.update { it.copy(productos = lista, editor = null, aviso = if (ed.id == null) "Producto publicado." else "Cambios guardados.") }
            } catch (e: Exception) {
                _estado.update { s -> s.copy(editor = s.editor?.copy(guardando = false, error = e.comoErrorApi().message)) }
            }
        }
    }

    /** Pide confirmar antes de eliminar (boceto 18), o cierra la pregunta. */
    fun pedirEliminar(si: Boolean) = _estado.update { e -> e.copy(editor = e.editor?.copy(confirmarEliminar = si)) }

    /** Elimina el producto del formulario. */
    fun eliminar() {
        val id = _estado.value.editor?.id ?: return
        viewModelScope.launch {
            _estado.update { e -> e.copy(editor = e.editor?.copy(confirmarEliminar = false, guardando = true)) }
            try {
                repo.eliminar(id)
                _estado.update { s -> s.copy(productos = s.productos.filter { it.id != id }, editor = null, aviso = "Producto eliminado.") }
            } catch (e: Exception) {
                _estado.update { s -> s.copy(editor = s.editor?.copy(guardando = false, error = e.comoErrorApi().message)) }
            }
        }
    }

    /** Borra el aviso cuando ya se mostró. */
    fun avisoVisto() = _estado.update { it.copy(aviso = null) }

    companion object {
        /** Las mismas reglas de Catálogo, para avisar antes de llamar al servidor. Devuelve el primer problema o null. */
        fun revisar(e: Editor): String? {
            val nombre = e.nombre.trim()
            if (nombre.length !in 2..80) return "El nombre debe tener entre 2 y 80 letras."
            if (nombre.contains('<') || nombre.contains('>')) return "El nombre no puede tener < ni >."
            if (e.categoriaId == null) return "Elige una categoría."
            if (e.descripcion.length > 1000) return "La descripción puede tener hasta 1000 letras."
            if (e.tamanos.isEmpty()) return "Agrega al menos un tamaño con su precio."
            if (e.tamanos.size > 6) return "Máximo 6 tamaños."
            for (t in e.tamanos) {
                if (t.nombre.isBlank()) return "Cada tamaño necesita un nombre."
                val precio = t.precio.trim().toIntOrNull() ?: return "Cada tamaño necesita precio."
                if (precio < 500) return "El precio mínimo es \$500."
                if (precio > 1_000_000) return "El precio máximo es \$1.000.000."
                if (t.porciones.isNotBlank() && (t.porciones.trim().toIntOrNull() ?: 0) !in 1..500) return "Las porciones deben ser entre 1 y 500."
            }
            return null
        }
    }
}
