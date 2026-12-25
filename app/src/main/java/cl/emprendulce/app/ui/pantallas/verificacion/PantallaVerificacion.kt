package cl.emprendulce.app.ui.pantallas.verificacion

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.drop
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import cl.emprendulce.app.R
import cl.emprendulce.app.ui.componentes.BotonPrincipal
import cl.emprendulce.app.ui.componentes.BotonTexto
import cl.emprendulce.app.ui.componentes.CampoCodigo
import cl.emprendulce.app.ui.componentes.MensajeError
import cl.emprendulce.app.ui.navegacion.Formulario
import cl.emprendulce.app.ui.tema.Colores

/**
 * Verificación en dos pasos (bocetos 02b y 02c): los 6 números que llegaron al correo.
 * En las pastelerías es obligatoria. Se puede confiar en el teléfono por 30 días.
 */
@Composable
fun PantallaVerificacion(
    correoOculto: String,
    formulario: Formulario,
    alVerificar: (String, Boolean) -> Unit,
    alReenviar: () -> Unit,
    alVolver: () -> Unit,
    alEscribir: () -> Unit,
) {
    val codigoEstado = rememberTextFieldState()
    val codigo = codigoEstado.text.toString()
    var confiar by rememberSaveable { mutableStateOf(true) }
    val enfoque = remember { FocusRequester() }

    // El botón atrás del teléfono vuelve a la pantalla de ingreso
    BackHandler(onBack = alVolver)
    // Esta parte abre el teclado numérico apenas se muestra la pantalla
    LaunchedEffect(Unit) { enfoque.requestFocus() }
    // Si el código fue incorrecto, se borra para escribirlo de nuevo
    LaunchedEffect(formulario.error) { if (formulario.error != null) codigoEstado.clearText() }
    // Al escribir se borra el error, y con los 6 números se revisa solo
    LaunchedEffect(codigoEstado) {
        snapshotFlow { codigoEstado.text.toString() }.drop(1).collect { actual ->
            alEscribir()
            if (actual.length == 6) alVerificar(actual, confiar)
        }
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxSize()
            .background(Colores.Fondo)
            .safeDrawingPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 12.dp),
    ) {
        // 1. Volver
        Box(Modifier.fillMaxWidth()) {
            IconButton(
                onClick = alVolver,
                modifier = Modifier
                    .size(44.dp)
                    .background(Colores.Blanco, RoundedCornerShape(12.dp))
                    .border(1.dp, Colores.Borde, RoundedCornerShape(12.dp)),
            ) {
                Icon(painterResource(R.drawable.linea_volver), contentDescription = "Volver", tint = Colores.Texto)
            }
        }
        Spacer(Modifier.height(12.dp))

        // 2. Candado y explicación
        Box(Modifier.size(88.dp).background(Colores.SecundarioFondo, CircleShape), contentAlignment = Alignment.Center) {
            Image(painterResource(R.drawable.ic_candado), contentDescription = null, modifier = Modifier.size(48.dp))
        }
        Spacer(Modifier.height(18.dp))
        Text(
            if (formulario.error != null) "Código incorrecto" else "Revisa tu correo",
            style = MaterialTheme.typography.headlineSmall,
            color = Colores.Texto,
            modifier = Modifier.semantics { heading() },
        )
        Spacer(Modifier.height(10.dp))
        Text(
            buildAnnotatedString {
                append("Escribe el código de 6 números que mandamos a ")
                withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = Colores.Texto)) { append(correoOculto) }
            },
            style = MaterialTheme.typography.bodyMedium,
            color = Colores.TextoSuave,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(22.dp))

        // 3. Las 6 cajas (al completar los 6 números se revisa solo)
        CampoCodigo(
            estado = codigoEstado,
            error = formulario.error != null,
            alTerminar = { alVerificar(codigo, confiar) },
            enfoque = enfoque,
        )
        formulario.error?.let {
            Spacer(Modifier.height(14.dp))
            MensajeError(it)
        }
        formulario.aviso?.let {
            Spacer(Modifier.height(10.dp))
            Text(it, style = MaterialTheme.typography.bodySmall, color = Colores.Exito)
        }
        Spacer(Modifier.height(14.dp))

        // 4. Confiar en este teléfono (el BFF deja una cookie cifrada por 30 días)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .toggleable(value = confiar, onValueChange = { confiar = it }, role = Role.Checkbox),
        ) {
            Checkbox(
                checked = confiar,
                onCheckedChange = null,
                colors = CheckboxDefaults.colors(checkedColor = Colores.Primario, uncheckedColor = Colores.Borde),
            )
            Spacer(Modifier.width(6.dp))
            Text("No pedir el código en este teléfono por 30 días", style = MaterialTheme.typography.bodySmall, color = Colores.Texto)
        }
        Spacer(Modifier.height(14.dp))
        BotonPrincipal("Verificar", { alVerificar(codigo, confiar) }, cargando = formulario.cargando, activo = codigo.length == 6)
        Spacer(Modifier.height(6.dp))

        // 5. Reenviar el código (cada 30 segundos)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            if (formulario.segundosReenvio > 0) {
                Text("Reenviar en ${formulario.segundosReenvio} s", style = MaterialTheme.typography.labelMedium, color = Colores.TextoSuave)
            } else {
                BotonTexto("Reenviar código", alReenviar, activo = !formulario.cargando)
            }
        }
        Spacer(Modifier.height(18.dp))

        // 6. Por qué se pide
        Row(verticalAlignment = Alignment.CenterVertically) {
            Image(painterResource(R.drawable.ic_candado), contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                "En las pastelerías es obligatoria: protege tus ventas y tus pagos",
                style = MaterialTheme.typography.bodySmall,
                color = Colores.TextoSuave,
            )
        }
    }
}
