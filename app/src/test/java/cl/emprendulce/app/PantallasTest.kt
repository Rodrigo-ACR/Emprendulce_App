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

    // ---------- Parte 5: Productos, Mi tienda e Inventario ----------

    private val categorias = listOf(
        cl.emprendulce.app.datos.modelos.Categoria(1, "Tortas", icono = "torta"),
        cl.emprendulce.app.datos.modelos.Categoria(2, "Pasteles", icono = "pastel"),
        cl.emprendulce.app.datos.modelos.Categoria(3, "Galletas", icono = "galletas"),
        cl.emprendulce.app.datos.modelos.Categoria(4, "Cupcakes", icono = "cupcake"),
    )

    /** Productos: grilla con estrellas, precio y visibilidad. */
    @Test
    fun productos() = capturar("13_productos") {
        cl.emprendulce.app.ui.pantallas.productos.ProductosSinEstado(
            cl.emprendulce.app.ui.pantallas.productos.EstadoProductos(
                productos = listOf(
                    cl.emprendulce.app.datos.modelos.ProductoPanel("a", "Torta tres leches", categoria = "Tortas", icono = "torta", precioDesde = 18990, tamanos = 2, promedio = 4.8, resenas = 23),
                    cl.emprendulce.app.datos.modelos.ProductoPanel("b", "Cupcakes veganos", categoria = "Cupcakes", icono = "cupcake", vegano = true, precioDesde = 6990, tamanos = 1, promedio = 4.5, resenas = 9),
                    cl.emprendulce.app.datos.modelos.ProductoPanel("c", "Pie de limón", categoria = "Pasteles", icono = "pastel", visible = false, precioDesde = 12990, tamanos = 1),
                    cl.emprendulce.app.datos.modelos.ProductoPanel("d", "Galletas de avena", categoria = "Galletas", icono = "galletas", precioDesde = 2900, tamanos = 1, promedio = 4.0, resenas = 3),
                ),
                cargando = false, cargadoUnaVez = true, categorias = categorias,
            ),
            alRecargar = {}, alFiltrar = {}, alAlternar = {}, alEditar = {}, alNuevo = {}, alAvisoVisto = {},
        )
    }

    /** Formulario de producto (editar). */
    @Test
    fun editorProducto() = capturar("14_editor_producto") {
        cl.emprendulce.app.ui.pantallas.productos.EditorProducto(
            cl.emprendulce.app.ui.pantallas.productos.EstadoProductos(
                cargando = false, categorias = categorias,
                alergenos = listOf(cl.emprendulce.app.datos.modelos.Alergeno(1, "Gluten"), cl.emprendulce.app.datos.modelos.Alergeno(2, "Lactosa"), cl.emprendulce.app.datos.modelos.Alergeno(3, "Huevo"), cl.emprendulce.app.datos.modelos.Alergeno(4, "Frutos secos")),
                editor = cl.emprendulce.app.ui.pantallas.productos.Editor(
                    id = "a", nombre = "Torta tres leches", descripcion = "Bizcocho húmedo bañado en tres leches, con merengue.", categoriaId = 1,
                    personalizable = true, diasAnticipo = 1, alergenos = setOf(1, 2, 3),
                    tamanos = listOf(
                        cl.emprendulce.app.ui.pantallas.productos.TamanoEditable("t1", "15 porciones", "15", "18990"),
                        cl.emprendulce.app.ui.pantallas.productos.TamanoEditable("t2", "25 porciones", "25", "27990"),
                    ),
                ),
            ),
            alCambiar = {}, alCerrar = {}, alGuardar = {}, alPedirEliminar = {}, alEliminar = {},
        )
    }

    /** Mi tienda con la tienda pausada. */
    @Test
    fun miTienda() = capturar("15_mi_tienda") {
        val t = cl.emprendulce.app.datos.modelos.Tienda(
            nombre = "Pastelería Doña Rosa", historia = "Partimos en la cocina de la casa en 2019.", verificada = true,
            radioDespachoKm = 5.0, costoDespacho = 2500, instagram = "donarosa.pasteleria",
            horarios = (1..6).map { cl.emprendulce.app.datos.modelos.Horario(it, "09:00", "19:00") },
            diasCerrados = listOf(cl.emprendulce.app.datos.modelos.DiaCerrado("x", "2026-12-31", "2027-01-02", "Año nuevo")),
            pausada = true, mensajePausa = "Volvemos el lunes",
        )
        cl.emprendulce.app.ui.pantallas.tienda.TiendaSinEstado(
            cl.emprendulce.app.ui.pantallas.tienda.EstadoTienda(tienda = t, form = cl.emprendulce.app.ui.pantallas.tienda.TiendaViewModel.aFormulario(t), cargando = false, cambios = true),
            rosa, alVolver = {}, alRecargar = {}, alCambiar = {}, alGuardar = {}, alAgregarCerrado = { _, _, _ -> }, alBorrarCerrado = {}, alAvisoVisto = {},
        )
    }

    /** Inventario con el aviso de lo que se acaba (boceto 08). */
    @Test
    fun inventario() = capturar("16_inventario") {
        cl.emprendulce.app.ui.pantallas.inventario.InventarioSinEstado(
            cl.emprendulce.app.ui.pantallas.inventario.EstadoInventario(
                resumen = cl.emprendulce.app.datos.modelos.ResumenInventario(
                    insumos = listOf(
                        cl.emprendulce.app.datos.modelos.Insumo("1", "Huevos", "unidad", 12.0, 30.0, 180, porAcabarse = true, nivel = 0.2, faltaManana = 18.0, enRecetas = 3),
                        cl.emprendulce.app.datos.modelos.Insumo("2", "Manjar", "kg", 0.5, 3.0, 4200, porAcabarse = true, nivel = 0.08),
                        cl.emprendulce.app.datos.modelos.Insumo("3", "Harina sin gluten", "kg", 3.0, 4.0, 3900, porAcabarse = true, nivel = 0.38),
                        cl.emprendulce.app.datos.modelos.Insumo("4", "Leche condensada", "unidad", 14.0, 6.0, 1890, nivel = 1.0),
                        cl.emprendulce.app.datos.modelos.Insumo("5", "Azúcar", "kg", 9.0, 4.0, 990, nivel = 1.0),
                    ),
                    porAcabarse = 3,
                    aviso = "Huevos, Manjar y Harina sin gluten. Con los pedidos de mañana te faltarían 18 huevos.",
                ),
                cargando = false,
            ),
            alVolver = {}, alRecargar = {}, alBuscar = {}, alAbrirAjuste = {}, alAjustar = {}, alNuevo = {}, alEditar = {},
            alCambiar = {}, alCerrar = {}, alGuardar = {}, alPedirEliminar = {}, alEliminar = {}, alAvisoVisto = {}, alPedirProveedor = {},
        )
    }

    /** Notificaciones: aviso de permiso apagado y el historial agrupado. */
    @Test
    fun avisos() = capturar("17_avisos") {
        val hace = java.time.Instant.now()
        cl.emprendulce.app.ui.pantallas.avisos.AvisosSinEstado(
            cl.emprendulce.app.ui.pantallas.avisos.EstadoAvisos(
                avisos = listOf(
                    cl.emprendulce.app.datos.modelos.Aviso("1", "pedido_nuevo", "Pedido nuevo ED-20512", "Camila pidió 2 productos para el sábado 26 de diciembre, 14:00. Acéptalo antes de las 13:05.", "pedido:ED-20512", false, hace.minusSeconds(300)),
                    cl.emprendulce.app.datos.modelos.Aviso("2", "pedido_por_vencer", "Quedan 5 minutos para aceptar ED-20510", "Si no lo aceptas, se cancela solo y se le devuelve la plata a Javiera.", "pedido:ED-20510", false, hace.minusSeconds(1200)),
                    cl.emprendulce.app.datos.modelos.Aviso("3", "stock_bajo", "Se está acabando: Huevos", "Quedan 12 unidades. Súmalo al pedido del proveedor.", "inventario", true, hace.minusSeconds(3600)),
                    cl.emprendulce.app.datos.modelos.Aviso("4", "resumen_dia", "Buenos días, hoy tienes 5 pedidos", "Hornear: 3 productos. Por acabarse: Huevos y Manjar.", "produccion", true, hace.minusSeconds(86400)),
                ),
                cargando = false, cargadoUnaVez = true, permitidos = false,
            ),
            alVolver = {}, alRecargar = {}, alAbrirEnlace = {}, alActivar = {},
        )
    }

    // ---------- Parte 7: Miga en el celular y Mi carta ----------

    /** Chat con Miga: pregunta, respuesta con receta en papelito y productos. */
    @Test
    fun miga() = capturar("18_miga") {
        cl.emprendulce.app.ui.pantallas.miga.MigaSinEstado(
            cl.emprendulce.app.ui.pantallas.miga.EstadoMiga(
                saludo = "Hola, Rosa. Soy Miga, pero me puedes decir Migita.",
                mensajes = listOf(
                    cl.emprendulce.app.ui.pantallas.miga.MensajeChat(1, false, "¿Qué productos no tienen foto?"),
                    cl.emprendulce.app.ui.pantallas.miga.MensajeChat(2, true, "Tienes 2 productos sin foto: Pie de limón y Galletas de avena. Con foto se venden más.",
                        tarjetas = listOf(
                            cl.emprendulce.app.datos.modelos.TarjetaProducto("c2", "Pie de limón", icono = "pastel", precioDesde = 12990, pasteleria = cl.emprendulce.app.datos.modelos.PasteleriaResumen("Pastelería Doña Rosa")),
                            cl.emprendulce.app.datos.modelos.TarjetaProducto("c3", "Galletas de avena", icono = "galletas", precioDesde = 2900, pasteleria = cl.emprendulce.app.datos.modelos.PasteleriaResumen("Pastelería Doña Rosa")),
                        )),
                    cl.emprendulce.app.ui.pantallas.miga.MensajeChat(3, false, "Dame la receta del pie de limón"),
                    cl.emprendulce.app.ui.pantallas.miga.MensajeChat(4, true, "Aquí tienes la receta del recetario de Miga.",
                        receta = cl.emprendulce.app.datos.modelos.RecetaMiga("Pie de limón", "8 porciones", "1 hora", "Media",
                            listOf("200 g de galletas", "1 tarro de leche condensada", "4 limones"), listOf("Molar las galletas con mantequilla.", "Mezclar la leche con el jugo.", "Hornear 15 minutos."), "gluten, lactosa"),
                        fuentes = listOf(cl.emprendulce.app.datos.modelos.FuenteMiga("Pie de limón", "receta"))),
                ),
                restantes = 17, cargando = false, escribiendo = true,
            ),
            alVolver = {}, alRecargar = {}, alEnviar = {}, alNueva = {},
        )
    }

    /** Miga recién abierta: saludo y sugerencias. */
    @Test
    fun migaInicio() = capturar("19_miga_inicio") {
        cl.emprendulce.app.ui.pantallas.miga.MigaSinEstado(
            cl.emprendulce.app.ui.pantallas.miga.EstadoMiga(
                saludo = "Hola, Rosa. Soy Miga, pero me puedes decir Migita. ¿En qué te ayudo?",
                sugerencias = listOf("¿Cuántos pedidos tengo?", "¿Qué productos no tienen foto?", "Ayúdame con la descripción de una torta", "¿Cuánto cobra Emprendulce de comisión?"),
                restantes = 20, cargando = false,
            ),
            alVolver = {}, alRecargar = {}, alEnviar = {}, alNueva = {},
        )
    }

    /** Mi carta: la tienda como la ve la clienta, por categoría. */
    @Test
    fun carta() = capturar("20_mi_carta") {
        val rosa = cl.emprendulce.app.datos.modelos.PasteleriaResumen("Pastelería Doña Rosa", "dona-rosa", true)
        cl.emprendulce.app.ui.pantallas.carta.CartaSinEstado(
            cl.emprendulce.app.ui.pantallas.carta.EstadoCarta(
                perfil = cl.emprendulce.app.datos.modelos.PerfilPublico(
                    "Pastelería Doña Rosa", "dona-rosa", comuna = "Puente Alto", verificada = true, promedio = 4.9, totalResenas = 23, costoDespacho = 2990,
                    productos = listOf(
                        cl.emprendulce.app.datos.modelos.TarjetaProducto("c1", "Torta tres leches", categoria = "Tortas", icono = "torta", precioDesde = 19990, pasteleria = rosa),
                        cl.emprendulce.app.datos.modelos.TarjetaProducto("c4", "Selva negra", categoria = "Tortas", icono = "torta", precioDesde = 22990, pasteleria = rosa),
                        cl.emprendulce.app.datos.modelos.TarjetaProducto("c2", "Pie de limón", categoria = "Pasteles", icono = "pastel", precioDesde = 12990, pasteleria = rosa),
                        cl.emprendulce.app.datos.modelos.TarjetaProducto("c5", "Cupcakes veganos", categoria = "Pasteles", icono = "cupcake", vegano = true, precioDesde = 6990, pasteleria = rosa),
                    ),
                ),
                cargando = false,
            ),
            alVolver = {}, alRecargar = {}, alAbrir = {}, alCerrar = {},
        )
    }

    /** Detalle de un producto de la carta. */
    @Test
    fun detalleCarta() = capturar("21_detalle_carta") {
        androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.background(cl.emprendulce.app.ui.tema.Colores.Fondo)) {
            cl.emprendulce.app.ui.pantallas.carta.DetalleCarta(
                cl.emprendulce.app.datos.modelos.DetallePublico(
                    "c1", "Torta tres leches", "Bizcocho húmedo bañado en tres leches, con merengue italiano.",
                    categoria = cl.emprendulce.app.datos.modelos.Categoria(1, "Tortas", icono = "torta"), personalizable = true, diasAnticipo = 1,
                    tamanos = listOf(cl.emprendulce.app.datos.modelos.TamanoPublico("t1", "15 personas", 15, 19990), cl.emprendulce.app.datos.modelos.TamanoPublico("t2", "25 personas", 25, 29990)),
                    alergenos = listOf(cl.emprendulce.app.datos.modelos.Alergeno(1, "Gluten"), cl.emprendulce.app.datos.modelos.Alergeno(2, "Lactosa"), cl.emprendulce.app.datos.modelos.Alergeno(3, "Huevo")),
                    resenas = cl.emprendulce.app.datos.modelos.ResenasResumen(4.8, 12),
                ),
            )
        }
    }
}
