package cl.emprendulce.app

import cl.emprendulce.app.datos.modelos.CambioEstado
import cl.emprendulce.app.datos.modelos.PedidoPanel
import cl.emprendulce.app.datos.modelos.Resumen
import cl.emprendulce.app.datos.pedidos.RepositorioPedidos
import cl.emprendulce.app.datos.red.ApiPedidos
import cl.emprendulce.app.ui.pantallas.pedidos.PedidosViewModel
import cl.emprendulce.app.ui.pantallas.pedidos.Pestana
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Response

/** Pruebas de la sección Pedidos con un servidor falso (no sale a internet). */
@OptIn(ExperimentalCoroutinesApi::class)
class PedidosViewModelTest {

    /** Servidor falso: guarda los pedidos en memoria y aplica las mismas reglas de paso que el microservicio. */
    private class ApiFalsa : ApiPedidos {
        val pedidos = mutableListOf(
            PedidoPanel("ED-1", "pagado", "retiro", clienta = "Camila", total = 19990),
            PedidoPanel("ED-2", "preparando", "despacho", clienta = "Javiera", total = 29990),
            PedidoPanel("ED-3", "entregado", "retiro", clienta = "Ignacia", total = 4990),
        )
        val cambios = mutableListOf<Pair<String, CambioEstado>>()
        var caido = false

        override suspend fun resumen(): Resumen = error("no se usa")

        /** Devuelve la lista, o falla como si no hubiera internet. */
        override suspend fun tablero(): List<PedidoPanel> {
            if (caido) throw java.io.IOException("sin red")
            return pedidos.toList()
        }

        /** Cambia el estado; si el paso no vale, responde 409 con mensaje como el servidor real. */
        override suspend fun cambiarEstado(codigo: String, cambio: CambioEstado): Response<Unit> {
            cambios += codigo to cambio
            val i = pedidos.indexOfFirst { it.codigo == codigo }
            val valido = mapOf("pagado" to setOf("aceptado", "cancelado"), "preparando" to setOf("listo"))[pedidos[i].estado].orEmpty()
            if (cambio.estado !in valido) {
                return Response.error(409, """{"mensaje":"Ese pedido ya cambió."}""".toResponseBody())
            }
            pedidos[i] = pedidos[i].copy(estado = cambio.estado, motivoRechazo = cambio.motivo)
            return Response.success(Unit)
        }
    }

    private lateinit var api: ApiFalsa
    private lateinit var vm: PedidosViewModel

    /** Antes de cada prueba: corrutinas inmediatas y un ViewModel nuevo con la lista cargada. */
    @Before
    fun preparar() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        api = ApiFalsa()
        vm = PedidosViewModel(RepositorioPedidos(api))
        vm.cargar()
    }

    /** Después de cada prueba se devuelve el despachador normal. */
    @After
    fun limpiar() = Dispatchers.resetMain()

    /** Las pestañas cuentan bien y Nuevos muestra solo los pagados. */
    @Test
    fun pestanasCuentanBien() {
        val e = vm.estado.value
        assertEquals(1, e.cuantos(Pestana.Nuevos))
        assertEquals(1, e.cuantos(Pestana.EnPreparacion))
        assertEquals(1, e.cuantos(Pestana.Terminados))
        assertEquals(listOf("ED-1"), e.deLaPestana.map { it.codigo })
    }

    /** Aceptar manda "aceptado", recarga y avisa. */
    @Test
    fun aceptarMueveYAvisa() {
        vm.avanzar(vm.estado.value.pedidos.first { it.codigo == "ED-1" })
        assertEquals("aceptado", api.cambios.single().second.estado)
        assertEquals("aceptado", vm.estado.value.pedidos.first { it.codigo == "ED-1" }.estado)
        assertTrue(vm.estado.value.aviso!!.startsWith("Pedido aceptado"))
        assertTrue(vm.estado.value.moviendo.isEmpty())
    }

    /** Rechazar sin motivo suficiente no llama al servidor; con motivo, sí, y cierra la hoja. */
    @Test
    fun rechazarPideMotivo() {
        vm.pedirRechazo("ED-1")
        vm.rechazar("ED-1", "  no ")
        assertTrue(api.cambios.isEmpty())
        vm.rechazar("ED-1", "Me faltan ingredientes")
        assertEquals(CambioEstado("cancelado", "Me faltan ingredientes"), api.cambios.single().second)
        assertNull(vm.estado.value.rechazando)
        assertEquals("cancelado", vm.estado.value.pedidos.first { it.codigo == "ED-1" }.estado)
    }

    /** Si el servidor rechaza el paso, se muestra su mensaje y la lista queda como está en el servidor. */
    @Test
    fun errorDelServidorSeMuestra() {
        val p = vm.estado.value.pedidos.first { it.codigo == "ED-1" }
        api.pedidos[0] = api.pedidos[0].copy(estado = "aceptado")   // otro teléfono lo aceptó antes
        vm.avanzar(p)
        assertEquals("Ese pedido ya cambió.", vm.estado.value.aviso)
        assertEquals("aceptado", vm.estado.value.pedidos.first { it.codigo == "ED-1" }.estado)
    }

    /** Sin internet: la revisión silenciosa no borra la lista ni muestra error. */
    @Test
    fun revisionSilenciosaSinRed() {
        api.caido = true
        vm.cargar(silencioso = true)
        assertEquals(3, vm.estado.value.pedidos.size)
        assertNull(vm.estado.value.error)
        vm.cargar()
        assertEquals("No pudimos conectarnos. Revisa tu internet e intenta de nuevo.", vm.estado.value.error)
    }

    /** Abrir un pedido desde Inicio lo deja en detalle; cerrar vuelve a la lista. */
    @Test
    fun abrirYCerrarDetalle() {
        vm.abrir("ED-2")
        assertEquals("Javiera", vm.estado.value.pedidoAbierto?.clienta)
        vm.cerrar()
        assertNull(vm.estado.value.pedidoAbierto)
    }
}
