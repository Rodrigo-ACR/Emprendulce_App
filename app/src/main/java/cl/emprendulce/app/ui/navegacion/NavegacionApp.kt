package cl.emprendulce.app.ui.navegacion

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.emprendulce.app.EmprendulceApp
import cl.emprendulce.app.ui.pantallas.bienvenida.PantallaBienvenida
import cl.emprendulce.app.ui.pantallas.ingresar.PantallaIngresar
import cl.emprendulce.app.ui.pantallas.principal.PantallaPrincipal
import cl.emprendulce.app.ui.pantallas.splash.PantallaSplash
import cl.emprendulce.app.ui.pantallas.verificacion.PantallaVerificacion

/**
 * Raíz de la app: muestra la pantalla que corresponde según la sesión,
 * con un cambio suave (fundido) entre una y otra.
 */
@Composable
fun NavegacionApp() {
    val contenedor = (LocalContext.current.applicationContext as EmprendulceApp).contenedor
    val vm: SesionViewModel = viewModel { SesionViewModel(contenedor.sesion, contenedor.preferencias) }
    val pantalla by vm.pantalla.collectAsStateWithLifecycle()
    val formulario by vm.formulario.collectAsStateWithLifecycle()

    // contentKey: solo se anima al cambiar de tipo de pantalla (no cuando cambian sus datos)
    AnimatedContent(
        targetState = pantalla,
        contentKey = { it::class },
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        label = "pantalla",
    ) { actual ->
        when (actual) {
            Pantalla.Cargando -> PantallaSplash()
            Pantalla.Ingresar -> PantallaIngresar(
                formulario = formulario,
                faltaFirebase = vm.faltaFirebase,
                alIngresar = vm::ingresar,
                alEscribir = vm::limpiarError,
            )
            is Pantalla.Verificar -> PantallaVerificacion(
                correoOculto = actual.correoOculto,
                formulario = formulario,
                alVerificar = vm::verificar,
                alReenviar = vm::reenviar,
                alVolver = vm::volverAIngresar,
                alEscribir = vm::limpiarError,
            )
            is Pantalla.Bienvenida -> PantallaBienvenida(actual.usuario) { vm.cartaLeida(actual.usuario) }
            is Pantalla.Principal -> PantallaPrincipal(actual.usuario, contenedor, alSalir = vm::salir)
        }
    }
}
