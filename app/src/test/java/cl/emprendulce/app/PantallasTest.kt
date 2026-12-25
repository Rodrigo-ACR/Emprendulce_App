package cl.emprendulce.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import cl.emprendulce.app.datos.modelos.Ahora
import cl.emprendulce.app.datos.modelos.Dia
import cl.emprendulce.app.datos.modelos.MasPedido
import cl.emprendulce.app.datos.modelos.Proxima
import cl.emprendulce.app.datos.modelos.Resumen
import cl.emprendulce.app.datos.modelos.UsuarioVista
import cl.emprendulce.app.ui.componentes.MenuInferior
import cl.emprendulce.app.ui.componentes.Seccion
import cl.emprendulce.app.ui.navegacion.Formulario
import cl.emprendulce.app.ui.pantallas.bienvenida.PantallaBienvenida
import cl.emprendulce.app.ui.pantallas.inicio.EstadoInicio
import cl.emprendulce.app.ui.pantallas.inicio.InicioSinEstado
import cl.emprendulce.app.ui.pantallas.ingresar.PantallaIngresar
import cl.emprendulce.app.ui.pantallas.mas.PantallaMas
import cl.emprendulce.app.ui.pantallas.splash.PantallaSplash
import cl.emprendulce.app.ui.pantallas.verificacion.PantallaVerificacion
import cl.emprendulce.app.ui.tema.TemaEmprendulce
import com.github.takahirom.roborazzi.captureRoboImage
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.Instant

/**
 * Dibuja cada pantalla con datos de ejemplo y guarda una imagen (sin emulador).
 * Las imágenes quedan en app/build/outputs/roborazzi. Comando: gradlew recordRoborazziDebug
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w390dp-h844dp-xhdpi")
class PantallasTest {

    @get:Rule
    val compose = createComposeRule()

    // Datos de ejemplo (no salen del servidor)
    private val rosa = UsuarioVista(
        id = "00000000-0000-0000-0000-000000000002", nombre = "Rosa Pérez", rol = "pasteleria",
        avatar = JsonObject(mapOf("avatar" to JsonPrimitive("chef-mujer"))), dosPasosActiva = true, verificado = true,
    )
    private val resumen = Resumen(
        ahora = Ahora(porAceptar = 2, aceptarAntes = Instant.parse("2026-12-25T17:30:00Z"), preparando = 3, listos = 1, paraHoy = 5),
        dias = listOf(3, 5, 2, 6, 4, 8, 5).mapIndexed { i, n -> Dia("2026-12-${19 + i}", n) },
        masPedidos = listOf(MasPedido("Torta tres leches", 12), MasPedido("Kuchen de frambuesa", 7), MasPedido("Pie de limón", 5)),
        proximas = listOf(
            Proxima("ED-20512", "pagado", "retiro", Instant.parse("2026-12-26T14:00:00Z"), "Camila"),
            Proxima("ED-20509", "preparando", "despacho", Instant.parse("2026-12-26T16:30:00Z"), "Javiera"),
        ),
    )

    /** Dibuja dentro del tema y guarda la imagen con ese nombre. */
    private fun capturar(nombre: String, contenido: @Composable () -> Unit) {
        compose.setContent { TemaEmprendulce(contenido) }
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/$nombre.png")
    }

    /** La raíz de la pantalla, para la captura. */
    private fun androidx.compose.ui.test.junit4.ComposeContentTestRule.onRoot() =
        onNode(androidx.compose.ui.test.isRoot())

    /** Pantalla de carga. */
    @Test
    fun splash() = capturar("01_splash") { PantallaSplash() }

    /** Ingresar, vacía. */
    @Test
    fun ingresar() = capturar("02_ingresar") {
        PantallaIngresar(Formulario(), faltaFirebase = false, alIngresar = { _, _ -> }, alEscribir = {})
    }

    /** Ingresar con la contraseña mala. */
    @Test
    fun ingresarConError() = capturar("02_ingresar_error") {
        PantallaIngresar(Formulario(error = "Correo o contraseña incorrectos."), faltaFirebase = false, alIngresar = { _, _ -> }, alEscribir = {})
    }

    /** Código de 6 números, esperando el reenvío. */
    @Test
    fun verificacion() = capturar("03_verificacion") {
        PantallaVerificacion("ro****@donarosa.cl", Formulario(segundosReenvio = 24), { _, _ -> }, {}, {}, {})
    }

    /** Código incorrecto. */
    @Test
    fun verificacionConError() = capturar("03_verificacion_error") {
        PantallaVerificacion("ro****@donarosa.cl", Formulario(error = "El código no es correcto. Te quedan 4 intentos."), { _, _ -> }, {}, {}, {})
    }

    /** Bienvenida con el sobre cerrado. */
    @Test
    fun bienvenidaSobre() = capturar("04_bienvenida_sobre") { PantallaBienvenida(rosa) {} }

    /** Toca el sobre y revisa que se abra la carta con el botón Empezar. */
    @Test
    fun bienvenidaCarta() {
        compose.setContent { TemaEmprendulce { PantallaBienvenida(rosa) {} } }
        compose.onNodeWithText("Toca el sobre para abrirlo").assertExists()
        compose.onNode(androidx.compose.ui.test.hasContentDescription("Sobre con una carta", substring = true)).performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Empezar").assertExists()
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/04_bienvenida_carta.png")
    }

    /** Inicio con pedidos. */
    @Test
    fun inicio() = capturar("05_inicio") { ConMenu(Seccion.Inicio) { InicioSinEstado(rosa, EstadoInicio(resumen, cargando = false), {}, {}) } }

    /** Inicio mientras carga la primera vez. */
    @Test
    fun inicioCargando() = capturar("05_inicio_cargando") { ConMenu(Seccion.Inicio) { InicioSinEstado(rosa, EstadoInicio(), {}, {}) } }

    /** Inicio sin conexión con el servidor. */
    @Test
    fun inicioSinConexion() = capturar("05_inicio_error") {
        ConMenu(Seccion.Inicio) { InicioSinEstado(rosa, EstadoInicio(cargando = false, error = "No pudimos conectarnos. Revisa tu internet e intenta de nuevo."), {}, {}) }
    }

    /** Inicio sin entregas pendientes. */
    @Test
    fun inicioSinPedidos() = capturar("05_inicio_vacio") {
        ConMenu(Seccion.Inicio) {
            InicioSinEstado(rosa, EstadoInicio(Resumen(Ahora(), dias = resumen.dias.map { it.copy(pedidos = 0) }), cargando = false), {}, {})
        }
    }

    /** Menú Más. */
    @Test
    fun mas() = capturar("06_mas") { ConMenu(Seccion.Mas) { PantallaMas(rosa) {} } }

    /** Pantalla con el menú de abajo encima, como en la app. */
    @Composable
    private fun ConMenu(seccion: Seccion, contenido: @Composable () -> Unit) {
        Box(Modifier.fillMaxSize().background(cl.emprendulce.app.ui.tema.Colores.Fondo)) {
            contenido()
            MenuInferior(seccion, {}, Modifier.align(Alignment.BottomCenter))
        }
    }
}
