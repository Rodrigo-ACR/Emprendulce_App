package cl.emprendulce.app.ui.componentes

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import cl.emprendulce.app.ui.tema.Colores

/**
 * Botón principal (frutilla, ancho completo), como "Ingresar" o "Verificar".
 * Mientras carga muestra un círculo girando y no se puede apretar dos veces.
 */
@Composable
fun BotonPrincipal(
    texto: String,
    alApretar: () -> Unit,
    modifier: Modifier = Modifier,
    cargando: Boolean = false,
    activo: Boolean = true,
) {
    Button(
        onClick = alApretar,
        enabled = activo && !cargando,
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp)
            .semantics { if (cargando) stateDescription = "Cargando" },
        shape = RoundedCornerShape(18.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Colores.Primario,
            contentColor = Colores.Blanco,
            disabledContainerColor = Colores.Primario.copy(alpha = 0.55f),
            disabledContentColor = Colores.Blanco,
        ),
    ) {
        // Esta parte cambia el texto por el círculo de carga, sin que el botón cambie de tamaño
        Box(contentAlignment = Alignment.Center) {
            if (cargando) {
                CircularProgressIndicator(color = Colores.Blanco, strokeWidth = 2.5.dp, modifier = Modifier.size(22.dp))
            } else {
                Text(texto, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

/** Botón de solo texto en frutilla, como "Reenviar código" o "Ver todos". */
@Composable
fun BotonTexto(texto: String, alApretar: () -> Unit, modifier: Modifier = Modifier, activo: Boolean = true) {
    TextButton(onClick = alApretar, enabled = activo, modifier = modifier) {
        Text(
            texto,
            style = MaterialTheme.typography.labelMedium,
            color = if (activo) Colores.Primario else Colores.TextoSuave,
        )
    }
}

/** Botón con borde y fondo blanco (acción secundaria, como "Rechazar"). */
@Composable
fun BotonSecundario(
    texto: String,
    alApretar: () -> Unit,
    modifier: Modifier = Modifier,
    activo: Boolean = true,
    color: androidx.compose.ui.graphics.Color = Colores.Texto,
) {
    androidx.compose.material3.OutlinedButton(
        onClick = alApretar,
        enabled = activo,
        modifier = modifier.height(48.dp),
        shape = RoundedCornerShape(16.dp),
        border = androidx.compose.foundation.BorderStroke(1.5.dp, Colores.Borde),
        colors = ButtonDefaults.outlinedButtonColors(containerColor = Colores.Blanco, contentColor = color),
    ) {
        Text(texto, style = MaterialTheme.typography.labelLarge)
    }
}
