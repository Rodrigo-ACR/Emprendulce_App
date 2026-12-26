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

    /** Al tocar al mono se muestra la contraseña y se tapa los ojos. */
    @Test
    fun ingresarMonoTapado() {
        compose.setContent { TemaEmprendulce { PantallaIngresar(Formulario(), faltaFirebase = false, alIngresar = { _, _ -> }, alEscribir = {}) } }
        compose.onNode(androidx.compose.ui.test.hasContentDescription("Mostrar la contraseña")).performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Ocultar").assertExists()
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/02_ingresar_mono_tapado.png")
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
    fun mas() = capturar("06_mas") { ConMenu(Seccion.Mas) { PantallaMas(rosa, alSalir = {}) } }

    // Pedidos de ejemplo para la sección Pedidos
    private val pedidos = listOf(
        cl.emprendulce.app.datos.modelos.PedidoPanel(
            codigo = "ED-20512", estado = "pagado", tipoEntrega = "retiro", entregaProgramada = Instant.parse("2026-12-26T14:00:00Z"),
            total = 19990, subtotal = 19990, comision = 1999, ganancia = 17991, clienta = "Camila", clientaAvatar = "usuario-3",
            pedidosContigo = 3, aceptarAntes = Instant.parse("2026-12-25T17:30:00Z"), alergiaAvisada = "los frutos secos",
            items = listOf(cl.emprendulce.app.datos.modelos.ItemPedido("Torta tres leches 15 p.", 1, 19990, "Escribir \"Feliz cumple Tomi\"\nCobertura rosada, con frutillas")),
        ),
        cl.emprendulce.app.datos.modelos.PedidoPanel(
            codigo = "ED-20514", estado = "pagado", tipoEntrega = "despacho", entregaProgramada = Instant.parse("2026-12-26T19:00:00Z"),
            total = 32490, subtotal = 29990, despacho = 2500, comision = 2999, ganancia = 26991, clienta = "Ignacia",
            direccion = "Av. Concha y Toro 1234, depto 51, Puente Alto",
            items = listOf(cl.emprendulce.app.datos.modelos.ItemPedido("Torta personalizada", 1, 29990)),
        ),
        cl.emprendulce.app.datos.modelos.PedidoPanel(codigo = "ED-20509", estado = "preparando", tipoEntrega = "retiro", total = 4990, clienta = "Benjamín"),
    )
    private val estadoPedidos = cl.emprendulce.app.ui.pantallas.pedidos.EstadoPedidos(pedidos = pedidos, cargando = false, cargadoUnaVez = true)

    /** Dibuja Pedidos sin ViewModel. */
    @Composable
    private fun Pedidos(e: cl.emprendulce.app.ui.pantallas.pedidos.EstadoPedidos) =
        cl.emprendulce.app.ui.pantallas.pedidos.PedidosSinEstado(e, {}, {}, {}, {}, {}, {}, { _, _ -> }, {})

    /** Pedidos nuevos. */
    @Test
    fun pedidosNuevos() = capturar("07_pedidos") { ConMenu(Seccion.Pedidos) { Pedidos(estadoPedidos) } }

    /** Detalle de un pedido con personalización y alergia. */
    @Test
    fun pedidoDetalle() = capturar("08_pedido_detalle") { Pedidos(estadoPedidos.copy(abierto = "ED-20512")) }

    /** Detalle de un pedido con despacho (muestra la dirección y el desglose). */
    @Test
    fun pedidoDetalleDespacho() = capturar("08_pedido_despacho") { Pedidos(estadoPedidos.copy(abierto = "ED-20514")) }

    /** Hoja para rechazar con motivo. */
    @Test
    fun pedidoRechazo() = capturar("09_pedido_rechazo") { ConMenu(Seccion.Pedidos) { Pedidos(estadoPedidos.copy(rechazando = "ED-20512")) } }

    /** Pestaña sin pedidos. */
    @Test
    fun pedidosVacio() = capturar("07_pedidos_vacio") { ConMenu(Seccion.Pedidos) { Pedidos(estadoPedidos.copy(pestana = cl.emprendulce.app.ui.pantallas.pedidos.Pestana.Listos)) } }

    // Producción y Merma Cero de ejemplo
    private val produccion = cl.emprendulce.app.ui.pantallas.produccion.EstadoProduccion(
        hoy = cl.emprendulce.app.datos.modelos.ProduccionHoy(
            dia = "Sábado",
            items = listOf(
                cl.emprendulce.app.datos.modelos.ItemProduccion("a", "Torta tres leches", icono = "torta", pedidas = 3, promedio = 3.5, sugerido = 4, unidades = 4, hasta = "10:00"),
                cl.emprendulce.app.datos.modelos.ItemProduccion("c", "Kuchen de nuez", icono = "kuchen", pedidas = 0, promedio = 2.8, sugerido = 3, unidades = 3),
                cl.emprendulce.app.datos.modelos.ItemProduccion("b", "Pie de limón", icono = "pastel", pedidas = 2, sugerido = 2, unidades = 2, hecho = true, hasta = "12:00"),
                cl.emprendulce.app.datos.modelos.ItemProduccion("d", "Cupcakes veganos", icono = "cupcake", pedidas = 6, sugerido = 6, unidades = 6, hecho = true, hasta = "12:30"),
            ),
            sugerencia = cl.emprendulce.app.datos.modelos.SugerenciaProduccion("a", "Torta tres leches",
                "Para hoy sábado te sugiero hornear 4 de Torta tres leches en vez de 3. Los últimos 4 sábados se vendieron 3,5 en promedio.", listOf(3, 4, 3, 4), 4),
            otros = listOf(cl.emprendulce.app.datos.modelos.OpcionProducto("e", "Galletas")),
            listos = 2,
        ),
        cargando = false,
    )

    /** Producción de hoy. */
    @Test
    fun produccionHoy() = capturar("10_produccion") {
        ConMenu(Seccion.Produccion) {
            cl.emprendulce.app.ui.pantallas.produccion.ProduccionSinEstado(produccion, {}, {}, {}, { _, _ -> }, {}, {}, { _, _ -> }, {}, {})
        }
    }

    /** Merma Cero con lo que sobró y el pack armado. */
    @Test
    fun mermaCero() = capturar("11_merma") {
        cl.emprendulce.app.ui.pantallas.merma.MermaSinEstado(
            cl.emprendulce.app.ui.pantallas.merma.EstadoMerma(
                hoy = cl.emprendulce.app.datos.modelos.MermaHoy(38.0, "oro", listOf(
                    cl.emprendulce.app.datos.modelos.ProductoMerma("a", "Torta tres leches", icono = "torta", precio = 2490, horneadosHoy = 4),
                    cl.emprendulce.app.datos.modelos.ProductoMerma("b", "Cupcakes veganos", icono = "cupcake", precio = 990, horneadosHoy = 6),
                    cl.emprendulce.app.datos.modelos.ProductoMerma("c", "Galletas de mantequilla", icono = "galletas", precio = 450),
                    cl.emprendulce.app.datos.modelos.ProductoMerma("d", "Kuchen de nuez", icono = "kuchen", precio = 13990),
                ), listOf(cl.emprendulce.app.datos.modelos.PackMerma("k", "Pack sorpresa dulce", "3 Pie de limón por pack", 7470, 2990, 3, 1, 2, Instant.parse("2026-12-26T00:00:00Z"), null, true))),
                cargando = false,
                sobras = mapOf("a" to 4, "b" to 6, "c" to 10),
                packs = 2,
                vista = cl.emprendulce.app.datos.modelos.VistaPreviaPacks(emptyList(), "2 Torta tres leches, 3 Cupcakes veganos, 5 Galletas de mantequilla por pack", 2, 8205, 3190, 61),
            ),
            {}, {}, { _, _ -> }, {}, {}, {}, {}, {}, {},
        )
    }

    /** Ganancias del mes con datos de ejemplo. */
    @Test
    fun ganancias() = capturar("12_ganancias") {
        cl.emprendulce.app.ui.pantallas.ganancias.GananciasSinEstado(
            cl.emprendulce.app.ui.pantallas.ganancias.EstadoGanancias(
                resumen = cl.emprendulce.app.datos.modelos.ResumenGanancias(
                    mes = "2026-12",
                    meses = listOf(cl.emprendulce.app.datos.modelos.MesGanancias("2026-10", "Octubre"), cl.emprendulce.app.datos.modelos.MesGanancias("2026-11", "Noviembre"), cl.emprendulce.app.datos.modelos.MesGanancias("2026-12", "Diciembre")),
                    ventas = 3_420_000, comision = 342_000, porcentajeComision = 10, ganancia = 3_078_000, despacho = 45_000, recibes = 3_123_000,
                    pedidos = 142, variacion = 21,
                    semanas = listOf(620_000L, 840_000L, 910_000L, 1_050_000L).mapIndexed { i, v -> cl.emprendulce.app.datos.modelos.SemanaGanancias("Sem ${i + 1}", v) },
                    masRentable = cl.emprendulce.app.datos.modelos.MasRentable("Torta tres leches", "torta", null, 48, 1_640_000),
                    merma = cl.emprendulce.app.datos.modelos.MermaMes(38.0, 41, 127_000),
                    proximoPago = cl.emprendulce.app.datos.modelos.ProximoPago("2027-01-01", "viernes 1 de enero"),
                ),
                mes = "2026-12",
                cargando = false,
            ),
            {}, {}, {},
        )
    }

    /** Pantalla con el menú de abajo encima, como en la app. */
    @Composable
    private fun ConMenu(seccion: Seccion, contenido: @Composable () -> Unit) {
        Box(Modifier.fillMaxSize().background(cl.emprendulce.app.ui.tema.Colores.Fondo)) {
            contenido()
            MenuInferior(seccion, {}, Modifier.align(Alignment.BottomCenter))
        }
    }
}
