package cl.emprendulce.app

import cl.emprendulce.app.datos.modelos.Insumo
import cl.emprendulce.app.datos.modelos.Horario
import cl.emprendulce.app.datos.modelos.Tienda
import cl.emprendulce.app.ui.pantallas.inventario.EditorInsumo
import cl.emprendulce.app.ui.pantallas.inventario.EstadoInventario
import cl.emprendulce.app.ui.pantallas.inventario.InventarioViewModel
import cl.emprendulce.app.ui.pantallas.inventario.sinTildes
import cl.emprendulce.app.ui.pantallas.productos.Editor
import cl.emprendulce.app.ui.pantallas.productos.ProductosViewModel
import cl.emprendulce.app.ui.pantallas.productos.TamanoEditable
import cl.emprendulce.app.ui.pantallas.tienda.TiendaViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Reglas de Productos, Mi tienda e Inventario que se revisan en el celular antes de mandar. */
class Parte5Test {

    // ---------- Productos ----------

    /** Un producto válido pasa; sin categoría, precio bajo o nombre con < no. */
    @Test
    fun reglasDelProducto() {
        val bueno = Editor(nombre = "Torta de piña", categoriaId = 1, tamanos = listOf(TamanoEditable(nombre = "15 personas", porciones = "15", precio = "20990")))
        assertNull(ProductosViewModel.revisar(bueno))
        assertEquals("Elige una categoría.", ProductosViewModel.revisar(bueno.copy(categoriaId = null)))
        assertEquals("El precio mínimo es \$500.", ProductosViewModel.revisar(bueno.copy(tamanos = listOf(TamanoEditable(nombre = "Uno", precio = "100")))))
        assertEquals("El nombre no puede tener < ni >.", ProductosViewModel.revisar(bueno.copy(nombre = "<b>Torta</b>")))
        assertEquals("Agrega al menos un tamaño con su precio.", ProductosViewModel.revisar(bueno.copy(tamanos = emptyList())))
    }

    // ---------- Mi tienda ----------

    /** Los días sin horario quedan cerrados y al guardar solo van los abiertos. */
    @Test
    fun horariosDeLaTienda() {
        val t = Tienda(nombre = "Doña Rosa", horarios = listOf(Horario(1, "09:00:00", "19:00:00"), Horario(6, "10:00", "14:00")))
        val f = TiendaViewModel.aFormulario(t)
        assertEquals(7, f.dias.size)
        assertTrue(f.dias.first { it.dia == 1 }.abierto)
        assertEquals("09:00", f.dias.first { it.dia == 1 }.abre)
        assertTrue(!f.dias.first { it.dia == 0 }.abierto)
        assertEquals(listOf(1, 6), TiendaViewModel.aEnvio(f).horarios.map { it.dia })
        assertNull(TiendaViewModel.revisar(f))
    }

    /** Hora mal escrita o cierre antes de abrir no se aceptan. */
    @Test
    fun horasMalas() {
        val f = TiendaViewModel.aFormulario(Tienda(nombre = "X", horarios = listOf(Horario(2, "18:00", "09:00"))))
        assertEquals("El martes la hora de cierre debe ser después de la de apertura.", TiendaViewModel.revisar(f))
        val g = f.copy(dias = f.dias.map { if (it.dia == 2) it.copy(abre = "9", cierra = "19:00") else it })
        assertEquals("Revisa las horas del martes: van como 09:00.", TiendaViewModel.revisar(g))
    }

    // ---------- Inventario ----------

    /** Coma o punto en decimales; nombre y stock obligatorios. */
    @Test
    fun formularioDelInsumo() {
        val f = InventarioViewModel.revisar(EditorInsumo(nombre = " Manjar ", unidad = "kg", stock = "1,5", minimo = "3", costo = "4.200")).getOrThrow()
        assertEquals("Manjar", f.nombre)
        assertEquals(1.5, f.stock, 0.0)
        assertEquals(4200, f.costo)
        assertEquals("Ponle nombre al insumo.", InventarioViewModel.revisar(EditorInsumo(stock = "1")).exceptionOrNull()?.message)
        assertEquals("Escribe cuánto tienes (puede ser 0).", InventarioViewModel.revisar(EditorInsumo(nombre = "Harina")).exceptionOrNull()?.message)
    }

    /** Números como se leen en Chile. */
    @Test
    fun numeros() {
        assertEquals("12", InventarioViewModel.numero(12.0))
        assertEquals("0,5", InventarioViewModel.numero(0.5))
        assertEquals("1,25", InventarioViewModel.numero(1.25))
        assertEquals("unidades", InventarioViewModel.unidadCorta("unidad", 12.0))
        assertEquals("unidad", InventarioViewModel.unidadCorta("unidad", 1.0))
        assertEquals("kg", InventarioViewModel.unidadCorta("kg"))
    }

    /** La búsqueda no distingue tildes ni mayúsculas. */
    @Test
    fun buscarSinTildes() {
        val e = EstadoInventario(resumen = cl.emprendulce.app.datos.modelos.ResumenInventario(listOf(
            Insumo("1", "Azúcar", "kg", 1.0, 1.0), Insumo("2", "Harina", "kg", 1.0, 1.0),
        )), buscar = "AZUCAR")
        assertEquals(listOf("Azúcar"), e.filtrados.map { it.nombre })
        assertEquals("cafe", sinTildes("Café"))
    }

    /** La lista del proveedor pide hasta el doble del mínimo (o lo que falta mañana). */
    @Test
    fun listaDelProveedor() {
        val texto = InventarioViewModel.listaProveedor(listOf(
            Insumo("1", "Huevos", "unidad", 12.0, 30.0, porAcabarse = true, faltaManana = 18.0),
            Insumo("2", "Manjar", "kg", 0.5, 3.0, porAcabarse = true),
            Insumo("3", "Azúcar", "kg", 9.0, 4.0),
        ), "Rosa")!!
        assertTrue(texto.startsWith("Hola, soy Rosa. Necesito:"))
        assertTrue(texto.contains("- Huevos: 48 unidades"))
        assertTrue(texto.contains("- Manjar: 6 kg"))
        assertTrue(!texto.contains("Azúcar"))
        assertNull(InventarioViewModel.listaProveedor(listOf(Insumo("3", "Azúcar", "kg", 9.0, 4.0)), "Rosa"))
    }
}
