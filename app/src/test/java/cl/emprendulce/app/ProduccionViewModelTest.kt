package cl.emprendulce.app

import cl.emprendulce.app.datos.modelos.ItemProduccion
import cl.emprendulce.app.datos.modelos.LineaPack
import cl.emprendulce.app.datos.modelos.MermaHoy
import cl.emprendulce.app.datos.modelos.OpcionProducto
import cl.emprendulce.app.datos.modelos.PackMerma
import cl.emprendulce.app.datos.modelos.PedidoPacks
import cl.emprendulce.app.datos.modelos.ProduccionHoy
import cl.emprendulce.app.datos.modelos.ProductoMerma
import cl.emprendulce.app.datos.modelos.Tanda
import cl.emprendulce.app.datos.modelos.VistaPreviaPacks
import cl.emprendulce.app.datos.produccion.RepositorioProduccion
import cl.emprendulce.app.datos.red.ApiProduccion
import cl.emprendulce.app.ui.pantallas.merma.MermaViewModel
import cl.emprendulce.app.ui.pantallas.produccion.ProduccionViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Response

/** Pruebas de Producción y Merma Cero con un servidor falso (no sale a internet). */
@OptIn(ExperimentalCoroutinesApi::class)
class ProduccionViewModelTest {

    /** Servidor falso: guarda lo que llega y responde como el microservicio. */
    private class ApiFalsa : ApiProduccion {
        var items = listOf(
            ItemProduccion("p1", "Torta tres leches", pedidas = 3, sugerido = 4, unidades = 4),
            ItemProduccion("p2", "Pie de limón", pedidas = 2, sugerido = 2, unidades = 2, hecho = true),
        )
        val guardados = mutableListOf<Pair<String, Tanda>>()
        val vistas = mutableListOf<PedidoPacks>()
        var publicados = mutableListOf<PedidoPacks>()
        var fallarGuardar = false

        override suspend fun hoy() = ProduccionHoy("Sábado", items = items, otros = listOf(OpcionProducto("p3", "Kuchen")), listos = items.count { it.hecho })

        /** Guarda; si se pide, responde 500 como si el servidor fallara. */
        override suspend fun guardar(productoId: String, tanda: Tanda): Response<Unit> {
            if (fallarGuardar) return Response.error(500, """{"mensaje":"Algo salió mal."}""".toResponseBody())
            guardados += productoId to tanda
            items = items.map { if (it.productoId == productoId) it.copy(unidades = tanda.unidades, hecho = tanda.hecho) else it }
            return Response.success(Unit)
        }
        override suspend fun quitar(productoId: String): Response<Unit> = Response.success(Unit)
        override suspend fun todoListo(): Response<Unit> { items = items.map { it.copy(hecho = true) }; return Response.success(Unit) }
        override suspend fun mermaHoy() = MermaHoy(12.5, "oro", listOf(ProductoMerma("p1", "Torta tres leches", precio = 4000)), emptyList())
        override suspend fun vistaPrevia(pedido: PedidoPacks): VistaPreviaPacks {
            vistas += pedido
            return VistaPreviaPacks(listOf(LineaPack("Torta tres leches", 2)), "2 Torta tres leches por pack", pedido.packs, 8000, 3190, 60)
        }
        override suspend fun publicar(pedido: PedidoPacks): PackMerma {
            publicados += pedido
            return PackMerma("k1", "Pack sorpresa dulce", cantidad = pedido.packs, disponibles = pedido.packs, vigente = true)
        }
        override suspend fun retirar(id: String): Response<Unit> = Response.success(Unit)
        val mesesPedidos = mutableListOf<String?>()
        override suspend fun ganancias(mes: String?): cl.emprendulce.app.datos.modelos.ResumenGanancias {
            mesesPedidos += mes
            return cl.emprendulce.app.datos.modelos.ResumenGanancias(mes ?: "2026-12", ventas = if (mes == "2026-11") 100 else 200)
        }

        // Inventario en memoria
        val insumos = mutableListOf(cl.emprendulce.app.datos.modelos.Insumo("h", "Huevos", "unidad", 12.0, 30.0, porAcabarse = true))
        override suspend fun inventario() = cl.emprendulce.app.datos.modelos.ResumenInventario(insumos.toList(), insumos.count { it.porAcabarse })
        override suspend fun crearInsumo(f: cl.emprendulce.app.datos.modelos.FormInsumo): cl.emprendulce.app.datos.modelos.IdCreado {
            insumos += cl.emprendulce.app.datos.modelos.Insumo("n${insumos.size}", f.nombre, f.unidad, f.stock, f.minimo, f.costo, porAcabarse = f.stock <= f.minimo)
            return cl.emprendulce.app.datos.modelos.IdCreado("n")
        }
        override suspend fun editarInsumo(id: String, f: cl.emprendulce.app.datos.modelos.FormInsumo): Response<Unit> = Response.success(Unit)
        override suspend fun ajustarInsumo(id: String, a: cl.emprendulce.app.datos.modelos.AjusteStock): cl.emprendulce.app.datos.modelos.StockNuevo {
            val i = insumos.indexOfFirst { it.id == id }
            val nuevo = maxOf(0.0, insumos[i].stock + a.cantidad)
            insumos[i] = insumos[i].copy(stock = nuevo, porAcabarse = nuevo <= insumos[i].minimo)
            return cl.emprendulce.app.datos.modelos.StockNuevo(nuevo)
        }
        override suspend fun eliminarInsumo(id: String): Response<Unit> { insumos.removeAll { it.id == id }; return Response.success(Unit) }
    }

    private val despachador = StandardTestDispatcher()
    private lateinit var api: ApiFalsa

    /** Antes de cada prueba: despachador de prueba (el tiempo avanza a mano) y servidor nuevo. */
    @Before
    fun preparar() {
        Dispatchers.setMain(despachador)
        api = ApiFalsa()
    }

    /** Después de cada prueba se devuelve el despachador normal. */
    @After
    fun limpiar() = Dispatchers.resetMain()

    /** Marcar listo cambia en pantalla, lo guarda con las mismas unidades y suma a "listos". */
    @Test
    fun marcarListo() = runTest(despachador) {
        val vm = ProduccionViewModel(RepositorioProduccion(api))
        vm.cargar(); advanceUntilIdle()
        vm.alternar(vm.estado.value.hoy!!.items.first())
        assertTrue(vm.estado.value.hoy!!.items.first().hecho)       // al tiro, antes de que conteste
        advanceUntilIdle()
        assertEquals("p1" to Tanda(4, true), api.guardados.single())
        assertEquals(2, vm.estado.value.hoy!!.listos)
    }

    /** Si el servidor falla, el producto vuelve como estaba y se muestra el error. */
    @Test
    fun siFallaVuelveAtras() = runTest(despachador) {
        val vm = ProduccionViewModel(RepositorioProduccion(api))
        vm.cargar(); advanceUntilIdle()
        api.fallarGuardar = true
        vm.alternar(vm.estado.value.hoy!!.items.first())
        advanceUntilIdle()
        assertEquals(false, vm.estado.value.hoy!!.items.first().hecho)
        assertEquals("Algo salió mal.", vm.estado.value.aviso)
    }

    /** Cambiar unidades cierra la hoja y guarda solo si cambió. */
    @Test
    fun cambiarUnidades() = runTest(despachador) {
        val vm = ProduccionViewModel(RepositorioProduccion(api))
        vm.cargar(); advanceUntilIdle()
        val item = vm.estado.value.hoy!!.items.first()
        vm.editar(item.productoId)
        vm.cambiarUnidades(item, 4)               // igual: no llama
        advanceUntilIdle()
        assertTrue(api.guardados.isEmpty())
        assertNull(vm.estado.value.editando)
        vm.cambiarUnidades(item, 6)
        advanceUntilIdle()
        assertEquals(Tanda(6, false), api.guardados.single().second)
    }

    /** "Todo listo" deja todo marcado. */
    @Test
    fun todoListo() = runTest(despachador) {
        val vm = ProduccionViewModel(RepositorioProduccion(api))
        vm.cargar(); advanceUntilIdle()
        vm.todoListo(); advanceUntilIdle()
        assertTrue(vm.estado.value.hoy!!.items.all { it.hecho })
    }

    /** La vista previa se pide medio segundo después del último cambio (no en cada toque). */
    @Test
    fun vistaPreviaEspera() = runTest(despachador) {
        val vm = MermaViewModel(RepositorioProduccion(api))
        vm.cargar(); advanceUntilIdle()
        vm.cambiarSobra("p1", 1); vm.cambiarSobra("p1", 2); vm.cambiarSobra("p1", 4)
        advanceTimeBy(300)
        assertTrue(api.vistas.isEmpty())
        advanceUntilIdle()
        assertEquals(1, api.vistas.size)
        assertEquals(4, api.vistas.single().sobras.single().cantidad)
        assertEquals(3190, vm.estado.value.precioFinal)
    }

    /** Publicar manda lo contado, el precio elegido y la hora; después limpia el formulario. */
    @Test
    fun publicar() = runTest(despachador) {
        val vm = MermaViewModel(RepositorioProduccion(api))
        vm.cargar(); advanceUntilIdle()
        vm.cambiarSobra("p1", 4); vm.cambiarPacks(2); advanceUntilIdle()
        vm.cambiarPrecio(3690); vm.cambiarRetiro("20:00")
        vm.publicar(); advanceUntilIdle()
        val p = api.publicados.single()
        assertEquals(2, p.packs); assertEquals(3690, p.precio); assertEquals("20:00", p.retiroHasta)
        assertTrue(vm.estado.value.sobras.isEmpty())
        assertTrue(vm.estado.value.aviso!!.startsWith("Publicaste 2 packs"))
    }

    /** Ganancias: sin mes pide el actual; al cambiar de mes queda el nuevo. */
    @Test
    fun gananciasCambiaDeMes() = runTest(despachador) {
        val vm = cl.emprendulce.app.ui.pantallas.ganancias.GananciasViewModel(RepositorioProduccion(api))
        vm.cargar(); advanceUntilIdle()
        assertEquals("2026-12", vm.estado.value.mes)
        vm.cargar("2026-11"); advanceUntilIdle()
        assertEquals(100L, vm.estado.value.resumen!!.ventas)
        assertEquals(listOf(null, "2026-11"), api.mesesPedidos)
    }

    /** Inventario: sumar al stock recarga y saca el insumo de "por acabarse"; agregar valida y guarda. */
    @Test
    fun inventarioAjustaYAgrega() = runTest {
        val api = ApiFalsa()
        val vm = cl.emprendulce.app.ui.pantallas.inventario.InventarioViewModel(cl.emprendulce.app.datos.produccion.RepositorioProduccion(api))
        vm.cargar(); advanceUntilIdle()
        assertEquals(1, vm.estado.value.resumen?.porAcabarse)
        vm.abrirAjuste(vm.estado.value.resumen!!.insumos[0])
        vm.ajustar(30.0); advanceUntilIdle()
        assertEquals(42.0, vm.estado.value.resumen!!.insumos[0].stock, 0.0)
        assertEquals(0, vm.estado.value.resumen?.porAcabarse)
        assertEquals("Huevos: quedan 42 unidades.", vm.estado.value.aviso)
        // Sin nombre no se manda
        vm.nuevo(); vm.guardar(); advanceUntilIdle()
        assertEquals("Ponle nombre al insumo.", vm.estado.value.editor?.error)
        vm.cambiar { it.copy(nombre = "Manjar", unidad = "kg", stock = "0,5", minimo = "3") }
        vm.guardar(); advanceUntilIdle()
        assertEquals(null, vm.estado.value.editor)
        assertEquals(2, vm.estado.value.resumen?.insumos?.size)
    }
}
