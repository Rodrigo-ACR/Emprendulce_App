package cl.emprendulce.app.ui.tema

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

// Colores de Material 3 tomados de la paleta de Emprendulce (la app siempre usa el tema claro de la marca)
private val esquema = lightColorScheme(
    primary = Colores.Primario,
    onPrimary = Colores.Blanco,
    secondary = Colores.Secundario,
    onSecondary = Colores.Texto,
    tertiary = Colores.Acento,
    background = Colores.Fondo,
    onBackground = Colores.Texto,
    surface = Colores.Blanco,
    onSurface = Colores.Texto,
    onSurfaceVariant = Colores.TextoSuave,
    outline = Colores.Borde,
    error = Colores.Error,
    onError = Colores.Blanco,
)

// Bordes redondeados de tarjetas y botones
private val formas = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
)

/** Tema de Emprendulce: envuelve toda la app con sus colores, fuentes y bordes. */
@Composable
fun TemaEmprendulce(contenido: @Composable () -> Unit) {
    MaterialTheme(colorScheme = esquema, typography = Tipografia, shapes = formas, content = contenido)
}
