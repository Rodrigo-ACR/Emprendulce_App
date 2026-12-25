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
import cl.emprendulce.app.ui.pantallas.inicio.PantallaInicio
import cl.emprendulce.app.ui.pantallas.mas.PantallaMas
import cl.emprendulce.app.ui.pantallas.proximamente.PantallaProximamente
import cl.emprendulce.app.ui.tema.Colores

/**
 * Lo que se ve con la sesión iniciada: la sección elegida y el menú de abajo.
 * El botón atrás del teléfono vuelve a Inicio antes de salir de la app.
 */
@Composable
fun PantallaPrincipal(usuario: UsuarioVista, contenedor: Contenedor, alSalir: () -> Unit) {
    var seccion by rememberSaveable { mutableStateOf(Seccion.Inicio) }

    // Esta parte hace que "atrás" vuelva a Inicio desde cualquier otra sección
    BackHandler(enabled = seccion != Seccion.Inicio) { seccion = Seccion.Inicio }

    Box(Modifier.fillMaxSize().background(Colores.Fondo)) {
        // 1. La sección actual (con un fundido al cambiar)
        AnimatedContent(seccion, transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "seccion") { actual ->
            when (actual) {
                Seccion.Inicio -> PantallaInicio(usuario, contenedor.pedidos, alVerPedidos = { seccion = Seccion.Pedidos })
                Seccion.Pedidos -> PantallaProximamente(
                    "Pedidos",
                    "Aquí vas a aceptar, preparar y entregar tus pedidos, con aviso al celular cuando llegue uno nuevo.",
                )
                Seccion.Produccion -> PantallaProximamente(
                    "Producción",
                    "Lo que hay que hornear hoy, con la sugerencia de Miga según tus pedidos y tus ventas.",
                )
                Seccion.Productos -> PantallaProximamente(
                    "Productos",
                    "Tu catálogo, precios, fotos y recetas.",
                )
                Seccion.Mas -> PantallaMas(usuario, alSalir)
            }
        }
        // 2. Menú de abajo, encima del contenido
        MenuInferior(
            actual = seccion,
            alElegir = { seccion = it },
            modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding(),
        )
    }
}
