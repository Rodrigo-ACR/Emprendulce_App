package cl.emprendulce.app.ui.pantallas.principal

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import cl.emprendulce.app.avisos.Destino
import cl.emprendulce.app.avisos.Enlaces
import cl.emprendulce.app.ui.pantallas.avisos.AvisosViewModel
import cl.emprendulce.app.ui.pantallas.avisos.PantallaAvisos
import cl.emprendulce.app.ui.pantallas.avisos.permitidos
import cl.emprendulce.app.ui.pantallas.carta.CartaViewModel
import cl.emprendulce.app.ui.pantallas.carta.PantallaCarta
import cl.emprendulce.app.ui.pantallas.miga.MigaViewModel
import cl.emprendulce.app.ui.pantallas.miga.PantallaMiga
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import cl.emprendulce.app.Contenedor
import cl.emprendulce.app.datos.modelos.UsuarioVista
import cl.emprendulce.app.ui.componentes.MenuInferior
import cl.emprendulce.app.ui.componentes.Seccion
import cl.emprendulce.app.ui.pantallas.ganancias.GananciasViewModel
import cl.emprendulce.app.ui.pantallas.ganancias.PantallaGanancias
import cl.emprendulce.app.ui.pantallas.inicio.PantallaInicio
import cl.emprendulce.app.ui.pantallas.mas.PantallaMas
import cl.emprendulce.app.ui.pantallas.merma.MermaViewModel
import cl.emprendulce.app.ui.pantallas.merma.PantallaMerma
import cl.emprendulce.app.ui.pantallas.produccion.PantallaProduccion
import cl.emprendulce.app.ui.pantallas.produccion.ProduccionViewModel
import cl.emprendulce.app.ui.pantallas.pedidos.PantallaPedidos
import cl.emprendulce.app.ui.pantallas.pedidos.PedidosViewModel
import cl.emprendulce.app.ui.pantallas.pedidos.Pestana
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.emprendulce.app.ui.pantallas.productos.PantallaProductos
import cl.emprendulce.app.ui.pantallas.productos.ProductosViewModel
import cl.emprendulce.app.ui.pantallas.tienda.PantallaTienda
import cl.emprendulce.app.ui.pantallas.inventario.InventarioViewModel
import cl.emprendulce.app.ui.pantallas.inventario.PantallaInventario
import cl.emprendulce.app.ui.pantallas.tienda.TiendaViewModel
import cl.emprendulce.app.ui.tema.Colores

/**
 * Lo que se ve con la sesión iniciada: la sección elegida y el menú de abajo.
 * El botón atrás del teléfono vuelve a Inicio antes de salir de la app.
 */
@Composable
fun PantallaPrincipal(usuario: UsuarioVista, contenedor: Contenedor, alSalir: () -> Unit) {
    var seccion by rememberSaveable { mutableStateOf(Seccion.Inicio) }
    // Pedidos se comparte con Inicio (desde Inicio se puede abrir el detalle de un pedido)
    val pedidosVm: PedidosViewModel = viewModel { PedidosViewModel(contenedor.pedidos) }
    val produccionVm: ProduccionViewModel = viewModel { ProduccionViewModel(contenedor.produccion) }
    val mermaVm: MermaViewModel = viewModel { MermaViewModel(contenedor.produccion) }
    // Merma Cero se abre desde Más (y desde el aviso de "todo listo"), encima de la sección
    var enMerma by rememberSaveable { mutableStateOf(false) }
    val gananciasVm: GananciasViewModel = viewModel { GananciasViewModel(contenedor.produccion) }
    var enGanancias by rememberSaveable { mutableStateOf(false) }
    val productosVm: ProductosViewModel = viewModel { ProductosViewModel(contenedor.catalogo) }
    val tiendaVm: TiendaViewModel = viewModel { TiendaViewModel(contenedor.catalogo) }
    var enTienda by rememberSaveable { mutableStateOf(false) }
    val inventarioVm: InventarioViewModel = viewModel { InventarioViewModel(contenedor.produccion) }
    var enInventario by rememberSaveable { mutableStateOf(false) }
    val productos by productosVm.estado.collectAsStateWithLifecycle()
    val avisosVm: AvisosViewModel = viewModel { AvisosViewModel(contenedor.avisos) }
    var enAvisos by rememberSaveable { mutableStateOf(false) }
    val migaVm: MigaViewModel = viewModel { MigaViewModel(contenedor.miga) }
    var enMiga by rememberSaveable { mutableStateOf(false) }
    val cartaVm: CartaViewModel = viewModel { CartaViewModel(contenedor.catalogo) }
    var enCarta by rememberSaveable { mutableStateOf(false) }
    val contexto = LocalContext.current

    /** Cierra lo que esté abierto encima de Más (Merma, Ganancias, Mi tienda, Inventario, Avisos). */
    fun cerrarEncima() { enMerma = false; enGanancias = false; enTienda = false; enInventario = false; enAvisos = false; enMiga = false; enCarta = false }

    /** Lleva a donde apunta un aviso: el pedido, el inventario o la producción del día. */
    fun irA(enlace: String) {
        when (val d = Enlaces.leer(enlace)) {
            is Destino.Pedido -> { cerrarEncima(); pedidosVm.abrir(d.codigo); seccion = Seccion.Pedidos }
            Destino.Inventario -> { cerrarEncima(); enInventario = true; seccion = Seccion.Mas }
            Destino.Produccion -> { cerrarEncima(); seccion = Seccion.Produccion }
            null -> {}
        }
    }

    // 1. Avisos al celular: pide el permiso una sola vez (Android 13+) y registra este celular
    val pedirPermiso = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(usuario.id) {
        if (Build.VERSION.SDK_INT >= 33 && !permitidos(contexto) && !contenedor.preferencias.pidioPermisoAvisos()) {
            contenedor.preferencias.marcarPermisoAvisosPedido()
            pedirPermiso.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        contenedor.avisos.registrarEsteCelular()
    }
    // 2. Si se tocó un aviso (con la app cerrada o abierta), va a su destino y lo borra
    val enlace by contenedor.enlacePendiente.collectAsStateWithLifecycle()
    LaunchedEffect(enlace) {
        enlace?.let { irA(it); contenedor.enlacePendiente.value = null }
    }

    // Esta parte hace que "atrás" vuelva a Inicio desde cualquier otra sección
    BackHandler(enabled = seccion != Seccion.Inicio && !enMerma && !enGanancias && !enTienda && !enInventario && !enAvisos && !enMiga && !enCarta && productos.editor == null) { seccion = Seccion.Inicio }
    val pedidos by pedidosVm.estado.collectAsStateWithLifecycle()

    Box(Modifier.fillMaxSize().background(Colores.Fondo)) {
        // 1. La sección actual (con un fundido al cambiar)
        AnimatedContent(seccion, transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "seccion") { actual ->
            when (actual) {
                Seccion.Inicio -> PantallaInicio(
                    usuario,
                    contenedor.pedidos,
                    alVerPedidos = { pedidosVm.cerrar(); pedidosVm.elegir(Pestana.Nuevos); seccion = Seccion.Pedidos },
                    alAbrirPedido = { codigo -> pedidosVm.abrir(codigo); seccion = Seccion.Pedidos },
                )
                Seccion.Pedidos -> PantallaPedidos(pedidosVm)
                Seccion.Produccion -> PantallaProduccion(produccionVm)
                Seccion.Productos -> PantallaProductos(productosVm)
                Seccion.Mas -> when {
                    enMerma -> PantallaMerma(mermaVm, alVolver = { enMerma = false })
                    enGanancias -> PantallaGanancias(gananciasVm, alVolver = { enGanancias = false })
                    enTienda -> PantallaTienda(tiendaVm, usuario, alVolver = { enTienda = false })
                    enInventario -> PantallaInventario(inventarioVm, usuario.primerNombre, alVolver = { enInventario = false })
                    enAvisos -> PantallaAvisos(avisosVm, alVolver = { enAvisos = false }, alAbrirEnlace = { irA(it) })
                    enMiga -> PantallaMiga(migaVm, alVolver = { enMiga = false })
                    enCarta -> PantallaCarta(cartaVm, alVolver = { enCarta = false })
                    else -> PantallaMas(usuario, alSalir, alAbrirMerma = { enMerma = true }, alAbrirGanancias = { enGanancias = true }, alAbrirTienda = { enTienda = true }, alAbrirInventario = { enInventario = true }, alAbrirAvisos = { enAvisos = true }, alAbrirMiga = { enMiga = true }, alAbrirCarta = { enCarta = true })
                }
            }
        }
        // 2. Menú de abajo, encima del contenido
        // El menú se esconde en el detalle de un pedido (ahí van los botones de aceptar y rechazar)
        val tapado = (seccion == Seccion.Pedidos && pedidos.abierto != null) || (seccion == Seccion.Mas && (enMerma || enGanancias || enTienda || enInventario || enAvisos || enMiga || enCarta)) ||
            (seccion == Seccion.Productos && productos.editor != null)
        if (!tapado) MenuInferior(
            actual = seccion,
            alElegir = { seccion = it },
            modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding(),
        )
    }
}
