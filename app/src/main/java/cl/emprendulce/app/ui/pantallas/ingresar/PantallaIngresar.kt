package cl.emprendulce.app.ui.pantallas.ingresar

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.drop
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cl.emprendulce.app.R
import cl.emprendulce.app.ui.componentes.BotonPrincipal
import cl.emprendulce.app.ui.componentes.BotonTexto
import cl.emprendulce.app.ui.componentes.CampoClave
import cl.emprendulce.app.ui.componentes.CampoTexto
import cl.emprendulce.app.ui.componentes.MensajeError
import cl.emprendulce.app.ui.componentes.Mono
import cl.emprendulce.app.ui.navegacion.Formulario
import cl.emprendulce.app.ui.tema.Colores
import cl.emprendulce.app.ui.tema.Fuentes

/**
 * Ingresar (boceto 02): correo y contraseña de la pastelería.
 * La contraseña no se guarda en ninguna parte: se le pasa directo a Firebase.
 */
@Composable
fun PantallaIngresar(
    formulario: Formulario,
    faltaFirebase: Boolean,
    alIngresar: (String, String) -> Unit,
    alEscribir: () -> Unit,
) {
    // El correo sobrevive a girar el teléfono; la contraseña no se guarda en el estado salvable
    val correo = rememberTextFieldState()
    val clave = remember { TextFieldState() }
    val enlaces = LocalUriHandler.current
    val enviar = { alIngresar(correo.text.toString().trim(), clave.text.toString()) }
    // El mono: se tapa los ojos si la contraseña se ve, y mira al formulario mientras se escribe
    var mostrarClave by rememberSaveable { mutableStateOf(false) }
    var correoEnfocado by remember { mutableStateOf(false) }
    var claveEnfocada by remember { mutableStateOf(false) }

    // Esta parte borra el mensaje de error apenas la persona vuelve a escribir
    LaunchedEffect(correo, clave) {
        snapshotFlow { correo.text.toString() + "\u0000" + clave.text.toString() }.drop(1).collect { alEscribir() }
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxSize()
            .background(Colores.Fondo)
            .safeDrawingPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 20.dp),
    ) {
        // 1. Marca y Miga
        Text("Emprendulce", style = TextStyle(fontFamily = Fuentes.Marca, fontSize = 30.sp), color = Colores.Primario)
        Spacer(Modifier.height(6.dp))
        Text(
            "App para pastelerías",
            style = MaterialTheme.typography.labelMedium,
            color = Colores.Texto,
            modifier = Modifier
                .background(Colores.SecundarioFondo, RoundedCornerShape(50))
                .padding(horizontal = 12.dp, vertical = 4.dp),
        )
        Spacer(Modifier.height(24.dp))
        Mono(tapado = mostrarClave, escribiendo = correoEnfocado || claveEnfocada, alTocar = { mostrarClave = !mostrarClave })
        Spacer(Modifier.height(20.dp))
        Text(
            "Hola de nuevo, chef",
            style = MaterialTheme.typography.headlineSmall,
            color = Colores.Texto,
            modifier = Modifier.semantics { heading() },
        )
        Spacer(Modifier.height(6.dp))
        Text("Entra para ver los pedidos de hoy", style = MaterialTheme.typography.bodyMedium, color = Colores.TextoSuave)
        Spacer(Modifier.height(24.dp))

        // 2. Aviso si falta configurar Firebase (solo pasa en el computador de desarrollo)
        if (faltaFirebase) {
            MensajeError("Falta el archivo google-services.json en la carpeta app. Revisa el LEEME.")
            Spacer(Modifier.height(16.dp))
        }

        // 3. Formulario
        CampoTexto(
            etiqueta = "Correo",
            estado = correo,
            tipo = KeyboardType.Email,
            activo = !formulario.cargando,
            modifier = Modifier.onFocusChanged { correoEnfocado = it.hasFocus },
        )
        Spacer(Modifier.height(16.dp))
        CampoClave(
            etiqueta = "Contraseña",
            estado = clave,
            mostrar = mostrarClave,
            alCambiarMostrar = { mostrarClave = it },
            modifier = Modifier.onFocusChanged { claveEnfocada = it.hasFocus },
            alTerminar = enviar,
            activo = !formulario.cargando,
            error = formulario.error != null,
        )
        formulario.error?.let {
            Spacer(Modifier.height(14.dp))
            MensajeError(it)
        }
        Spacer(Modifier.height(20.dp))
        BotonPrincipal("Ingresar", enviar, cargando = formulario.cargando, activo = !faltaFirebase)
        Spacer(Modifier.height(12.dp))

        // 4. Para quien todavía no tiene tienda: la postulación es en la web
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            Text("¿Aún no tienes tienda?", style = MaterialTheme.typography.bodySmall, color = Colores.TextoSuave, textAlign = TextAlign.Center)
            BotonTexto("Postula en la web", { enlaces.openUri("https://emprendulce.cl/postula") })
        }
    }
}
