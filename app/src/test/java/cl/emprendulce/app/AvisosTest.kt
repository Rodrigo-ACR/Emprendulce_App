package cl.emprendulce.app

import cl.emprendulce.app.avisos.Canales
import cl.emprendulce.app.avisos.Destino
import cl.emprendulce.app.avisos.Enlaces
import cl.emprendulce.app.datos.avisos.RepositorioAvisos
import cl.emprendulce.app.datos.modelos.Aviso
import cl.emprendulce.app.datos.modelos.DispositivoPush
import cl.emprendulce.app.datos.modelos.HistorialAvisos
import cl.emprendulce.app.datos.red.ApiNotificaciones
import cl.emprendulce.app.ui.pantallas.avisos.AvisosViewModel
import cl.emprendulce.app.ui.pantallas.avisos.EstadoAvisos
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import retrofit2.Response
import java.time.Instant
import java.time.LocalDate

/** Avisos al celular: enlaces seguros, registro del celular sin repetir y el historial. */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class AvisosTest {

    private val despachador = StandardTestDispatcher()

    @Before fun antes() = Dispatchers.setMain(despachador)
    @After fun despues() = Dispatchers.resetMain()

    /** API de mentira que anota lo que se le pide. */
    class ApiFalsa : ApiNotificaciones {
        val registrados = mutableListOf<DispositivoPush>()
        val quitados = mutableListOf<DispositivoPush>()
        var leidas = 0
        var historial = HistorialAvisos(listOf(
            Aviso("1", "pedido_nuevo", "Pedido nuevo ED-20512", "Camila pidió 2 productos", "pedido:ED-20512", false, Instant.parse("2026-12-26T12:00:00Z")),
            Aviso("2", "stock_bajo", "Se está acabando: Harina", null, "inventario", true, Instant.parse("2026-12-25T12:00:00Z")),
            Aviso("3", "resumen_dia", "Buenos días", null, "produccion", true, Instant.parse("2026-12-20T11:00:00Z")),
        ), sinLeer = 1)
        override suspend fun registrar(d: DispositivoPush): Response<Unit> { registrados += d; return Response.success(Unit) }
        override suspend fun quitar(d: DispositivoPush): Response<Unit> { quitados += d; return Response.success(Unit) }
        override suspend fun historial() = historial
        override suspend fun marcarLeidas(): Response<Unit> { leidas++; return Response.success(Unit) }
    }

    /** Solo se aceptan enlaces con forma conocida: lo demás (que podría mandar otra app) se ignora. */
    @Test
    fun enlacesSeguros() {
        assertEquals(Destino.Pedido("ED-20512"), Enlaces.leer("pedido:ED-20512"))
        assertEquals(Destino.Inventario, Enlaces.leer("inventario"))
        assertEquals(Destino.Produccion, Enlaces.leer("produccion"))
        assertNull(Enlaces.leer("pedido:ED-1'; drop table"))
        assertNull(Enlaces.leer("https://otro-sitio.cl"))
        assertNull(Enlaces.leer("pedido:"))
        assertNull(Enlaces.leer(null))
        assertEquals("inventario", Canales.deTipo("stock_bajo"))
        assertEquals("resumen", Canales.deTipo("resumen_dia"))
        assertEquals("pedidos", Canales.deTipo("pedido_nuevo"))
    }

    /** El mismo token no se manda dos veces; al salir se quita y se borra el token de Firebase. */
    @Test
    fun registrarYQuitar() = runTest {
        val api = ApiFalsa()
        var borrado = false
        val repo = RepositorioAvisos(api, tokenCelular = { "token-uno-1234567890abc" }, borrarToken = { borrado = true })
        assertTrue(repo.registrarEsteCelular())
        assertTrue(repo.registrarEsteCelular())
        assertEquals(1, api.registrados.size)
        assertEquals("token-uno-1234567890abc", api.registrados[0].token)
        repo.quitarEsteCelular()
        assertEquals("token-uno-1234567890abc", api.quitados.single().token)
        assertTrue(borrado)
        // Token nuevo (onNewToken): se registra
        assertTrue(repo.registrarEsteCelular("token-dos-1234567890abc"))
        assertEquals(2, api.registrados.size)
    }

    /** Sin Firebase (token null) no se registra ni falla. */
    @Test
    fun sinFirebaseNoHaceNada() = runTest {
        val api = ApiFalsa()
        val repo = RepositorioAvisos(api, tokenCelular = { null })
        assertEquals(false, repo.registrarEsteCelular())
        repo.quitarEsteCelular()
        assertTrue(api.registrados.isEmpty() && api.quitados.isEmpty())
    }

    /** Al abrir, carga y marca como leídos (solo si hay algo sin leer). */
    @Test
    fun historialMarcaLeidas() = runTest(despachador) {
        val api = ApiFalsa()
        val vm = AvisosViewModel(RepositorioAvisos(api, tokenCelular = { null }))
        vm.cargar(); advanceUntilIdle()
        assertEquals(3, vm.estado.value.avisos.size)
        assertEquals(1, api.leidas)
        api.historial = api.historial.copy(sinLeer = 0)
        vm.cargar(); advanceUntilIdle()
        assertEquals(1, api.leidas)
    }

    /** Grupos Hoy, Ayer y Antes, y la hora corta. */
    @Test
    fun gruposYHora() {
        val e = EstadoAvisos(avisos = ApiFalsa().historial.avisos)
        val hoy = LocalDate.of(2026, 12, 26)
        assertEquals(listOf("Hoy", "Ayer", "Antes"), e.grupos(hoy).map { it.first })
        assertEquals("09:00", AvisosViewModel.hora(Instant.parse("2026-12-26T12:00:00Z"), hoy))
        assertEquals("ayer 09:00", AvisosViewModel.hora(Instant.parse("2026-12-25T12:00:00Z"), hoy))
        assertEquals("20 dic", AvisosViewModel.hora(Instant.parse("2026-12-20T11:00:00Z"), hoy))
    }
}
