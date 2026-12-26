package cl.emprendulce.app.ui.pantallas.principal

import androidx.activity.compose.BackHandler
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

    // Esta parte hace que "atrás" vuelva a Inicio desde cualquier otra sección
    BackHandler(enabled = seccion != Seccion.Inicio && !enMerma && !enGanancias && !enTienda && !enInventario && productos.editor == null) { seccion = Seccion.Inicio }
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
                    else -> PantallaMas(usuario, alSalir, alAbrirMerma = { enMerma = true }, alAbrirGanancias = { enGanancias = true }, alAbrirTienda = { enTienda = true }, alAbrirInventario = { enInventario = true })
                }
            }
        }
        // 2. Menú de abajo, encima del contenido
        // El menú se esconde en el detalle de un pedido (ahí van los botones de aceptar y rechazar)
        val tapado = (seccion == Seccion.Pedidos && pedidos.abierto != null) || (seccion == Seccion.Mas && (enMerma || enGanancias || enTienda || enInventario)) ||
            (seccion == Seccion.Productos && productos.editor != null)
        if (!tapado) MenuInferior(
            actual = seccion,
            alElegir = { seccion = it },
            modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding(),
        )
    }
}
