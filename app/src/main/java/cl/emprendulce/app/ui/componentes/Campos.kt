package cl.emprendulce.app.ui.componentes

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.TextObfuscationMode
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedSecureTextField
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cl.emprendulce.app.R
import cl.emprendulce.app.ui.tema.Colores
import cl.emprendulce.app.ui.tema.Fuentes

/**
 * Campo de texto con su etiqueta arriba (como "Correo" en Ingresar).
 * Usa el campo nuevo de Compose (TextFieldState): el texto vive en "estado".
 * - error: pinta el borde en rojo.
 */
@Composable
fun CampoTexto(
    etiqueta: String,
    estado: TextFieldState,
    modifier: Modifier = Modifier,
    tipo: KeyboardType = KeyboardType.Text,
    accion: ImeAction = ImeAction.Next,
    alTerminar: () -> Unit = {},
    error: Boolean = false,
    activo: Boolean = true,
) {
    Column(modifier.fillMaxWidth()) {
        Text(etiqueta, style = MaterialTheme.typography.labelMedium, color = Colores.Texto)
        Spacer(Modifier.height(6.dp))
        OutlinedTextField(
            state = estado,
            enabled = activo,
            lineLimits = TextFieldLineLimits.SingleLine,
            isError = error,
            textStyle = MaterialTheme.typography.bodyLarge,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth(),
            keyboardOptions = KeyboardOptions(keyboardType = tipo, imeAction = accion, autoCorrectEnabled = false),
            onKeyboardAction = { if (accion == ImeAction.Next) it() else alTerminar() },
            colors = coloresCampo(),
        )
    }
}

/**
 * Campo de contraseña: oculta lo escrito y tiene el botón "Mostrar" / "Ocultar".
 * Es el campo seguro de Compose: no deja copiar la contraseña ni la guarda en el estado salvable.
 */
@Composable
fun CampoClave(
    etiqueta: String,
    estado: TextFieldState,
    mostrar: Boolean,
    alCambiarMostrar: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    alTerminar: () -> Unit = {},
    error: Boolean = false,
    activo: Boolean = true,
) {
    Column(modifier.fillMaxWidth()) {
        Text(etiqueta, style = MaterialTheme.typography.labelMedium, color = Colores.Texto)
        Spacer(Modifier.height(6.dp))
        OutlinedSecureTextField(
            state = estado,
            enabled = activo,
            isError = error,
            textStyle = MaterialTheme.typography.bodyLarge,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth(),
            // Esta parte muestra u oculta la contraseña según el botón
            textObfuscationMode = if (mostrar) TextObfuscationMode.Visible else TextObfuscationMode.RevealLastTyped,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
            onKeyboardAction = { alTerminar() },
            trailingIcon = { BotonTexto(if (mostrar) "Ocultar" else "Mostrar", { alCambiarMostrar(!mostrar) }) },
            colors = coloresCampo(),
        )
    }
}

/** Colores de los campos: fondo blanco, borde suave y frutilla al escribir. */
@Composable
private fun coloresCampo() = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = Colores.Blanco,
    unfocusedContainerColor = Colores.Blanco,
    disabledContainerColor = Colores.Blanco,
    focusedBorderColor = Colores.Primario,
    unfocusedBorderColor = Colores.Borde,
    errorBorderColor = Colores.Error,
    cursorColor = Colores.Primario,
)

/** Deja escribir solo números, y como máximo 6 (también al pegar). */
private val SoloSeisNumeros = InputTransformation {
    val limpio = asCharSequence().filter(Char::isDigit).take(6).toString()
    if (limpio != asCharSequence().toString()) replace(0, length, limpio)
}

/**
 * Las 6 cajas del código de verificación.
 * Por debajo es un solo campo (así funciona pegar el código y el autocompletar de Android),
 * dibujado como 6 cajas. Solo acepta números.
 */
@Composable
fun CampoCodigo(
    estado: TextFieldState,
    modifier: Modifier = Modifier,
    error: Boolean = false,
    alTerminar: () -> Unit = {},
    enfoque: FocusRequester = remember { FocusRequester() },
) {
    var enfocado by remember { mutableStateOf(false) }
    val codigo = estado.text.toString()
    BasicTextField(
        state = estado,
        inputTransformation = SoloSeisNumeros,
        lineLimits = TextFieldLineLimits.SingleLine,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword, imeAction = ImeAction.Done),
        onKeyboardAction = { alTerminar() },
        modifier = modifier
            .focusRequester(enfoque)
            .onFocusChanged { enfocado = it.isFocused }
            .semantics { contentDescription = "Código de 6 números" },
        decorator = {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                repeat(6) { i ->
                    val actual = enfocado && i == codigo.length.coerceAtMost(5)
                    val borde = when {
                        error -> Colores.Error
                        actual -> Colores.Primario
                        else -> Colores.Borde
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp)
                            .background(if (error) Colores.ErrorFondo else Colores.Blanco, RoundedCornerShape(14.dp))
                            .border(if (actual) 2.dp else 1.dp, borde, RoundedCornerShape(14.dp)),
                    ) {
                        Text(
                            codigo.getOrNull(i)?.toString() ?: "",
                            style = TextStyle(fontFamily = Fuentes.Botones, fontWeight = FontWeight.Bold, fontSize = 24.sp),
                            color = Colores.Texto,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        },
    )
}

/** Caja de error en rojo suave con un ícono de alerta (por ejemplo, "Código incorrecto"). */
@Composable
fun MensajeError(texto: String, modifier: Modifier = Modifier) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .background(Colores.ErrorFondo, RoundedCornerShape(14.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Icon(painterResource(R.drawable.linea_alerta), contentDescription = null, tint = Colores.Error, modifier = Modifier.size(20.dp))
        Spacer(Modifier.size(10.dp))
        Text(texto, style = MaterialTheme.typography.bodyMedium, color = Colores.Error)
    }
}
