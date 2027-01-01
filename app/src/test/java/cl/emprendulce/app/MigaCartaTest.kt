package cl.emprendulce.app

import cl.emprendulce.app.datos.miga.RepositorioMiga
import cl.emprendulce.app.datos.modelos.FuenteMiga
import cl.emprendulce.app.datos.modelos.InicioMiga
import cl.emprendulce.app.datos.modelos.MensajeMiga
import cl.emprendulce.app.datos.modelos.PerfilPublico
import cl.emprendulce.app.datos.modelos.RecetaMiga
import cl.emprendulce.app.datos.modelos.RespuestaMiga
import cl.emprendulce.app.datos.modelos.TarjetaProducto
import cl.emprendulce.app.datos.red.ApiMiga
import cl.emprendulce.app.ui.pantallas.carta.EstadoCarta
import cl.emprendulce.app.ui.pantallas.miga.MigaViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Response

/** Chat con Miga y Mi carta, sin servidor. */
@OptIn(ExperimentalCoroutinesApi::class)
class MigaCartaTest {

    private val despachador = StandardTestDispatcher()

    @Before fun antes() = Dispatchers.setMain(despachador)
    @After fun despues() = Dispatchers.resetMain()

    /** Miga de mentira: responde con una tarjeta y una receta; "falla" simula un error del servidor. */
    class MigaFalsa(var restantes: Int = 20) : ApiMiga {
        val recibidos = mutableListOf<String>()
        var olvidos = 0
        override suspend fun inicio() = InicioMiga("Hola, Rosa. Soy Miga.", listOf("¿Cuántos pedidos tengo?"), "ia", restantes)
        override suspend fun mensaje(m: MensajeMiga): RespuestaMiga {
            recibidos += m.texto
            if (m.texto == "falla") throw retrofit2.HttpException(Response.error<Any>(500, okhttp3.ResponseBody.create(null, """{"mensaje":"Algo salió mal. Intenta de nuevo."}""")))
            restantes--
            return RespuestaMiga("Encontré esto.", listOf(TarjetaProducto("c1", "Torta tres leches", precioDesde = 19990)),
                listOf(FuenteMiga("Recetario", "receta")), RecetaMiga("Torta tres leches", ingredientes = listOf("3 huevos")), restantes = restantes)
        }
        override suspend fun nuevaConversacion(): Response<Unit> { olvidos++; return Response.success(Unit) }
    }

    /** Saludo, mensaje con tarjetas y receta, y el cupo que baja. */
    @Test
    fun conversar() = runTest(despachador) {
        val api = MigaFalsa()
        val vm = MigaViewModel(RepositorioMiga(api))
        vm.cargar(); advanceUntilIdle()
        assertEquals("Hola, Rosa. Soy Miga.", vm.estado.value.saludo)
        vm.enviar("  Dame la receta de tres leches  ")
        assertTrue(vm.estado.value.escribiendo)          // el mensaje aparece al tiro
        assertEquals(1, vm.estado.value.mensajes.size)
        advanceUntilIdle()
        assertEquals("Dame la receta de tres leches", api.recibidos.single())
        val r = vm.estado.value.mensajes.last()
        assertTrue(r.deMiga)
        assertEquals("Torta tres leches", r.receta?.titulo)
        assertEquals(1, r.tarjetas.size)
        assertEquals(19, vm.estado.value.restantes)
        assertFalse(vm.estado.value.escribiendo)
    }

    /** Vacío no se manda; un error queda como mensaje de Miga; "Nueva" borra y avisa al servidor. */
    @Test
    fun erroresYNueva() = runTest(despachador) {
        val api = MigaFalsa()
        val vm = MigaViewModel(RepositorioMiga(api))
        vm.enviar("   "); advanceUntilIdle()
        assertTrue(api.recibidos.isEmpty())
        vm.enviar("falla"); advanceUntilIdle()
        val m = vm.estado.value.mensajes.last()
        assertTrue(m.error)
        assertEquals("Algo salió mal. Intenta de nuevo.", m.texto)
        vm.nuevaConversacion(); advanceUntilIdle()
        assertTrue(vm.estado.value.mensajes.isEmpty())
        assertEquals(1, api.olvidos)
    }

    /** Sin cupo no deja mandar más. */
    @Test
    fun sinCupo() = runTest(despachador) {
        val api = MigaFalsa(restantes = 0)
        val vm = MigaViewModel(RepositorioMiga(api))
        vm.cargar(); advanceUntilIdle()
        assertTrue(vm.estado.value.sinCupo)
        vm.enviar("hola"); advanceUntilIdle()
        assertTrue(api.recibidos.isEmpty())
    }

    /** Nombre amable de las fuentes. */
    @Test
    fun fuentes() {
        assertEquals("Cancelaciones (políticas de Emprendulce)", MigaViewModel.fuente(FuenteMiga("Cancelaciones", "politicas")))
        assertEquals("Algo", MigaViewModel.fuente(FuenteMiga("Algo", "otra")))
    }

    /** La carta agrupa por categoría y deja "Otros" al final. */
    @Test
    fun cartaPorCategoria() {
        val e = EstadoCarta(perfil = PerfilPublico("Doña Rosa", productos = listOf(
            TarjetaProducto("1", "Galleta", categoria = null),
            TarjetaProducto("2", "Tres leches", categoria = "Tortas"),
            TarjetaProducto("3", "Pie de limón", categoria = "Pasteles"),
            TarjetaProducto("4", "Selva negra", categoria = "Tortas"),
        )))
        assertEquals(listOf("Tortas", "Pasteles", "Otros"), e.porCategoria.map { it.first })
        assertEquals(2, e.porCategoria.first().second.size)
    }
}
