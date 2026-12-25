package cl.emprendulce.app.ui.componentes

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import cl.emprendulce.app.ui.tema.Colores
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.svg.SvgDecoder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// Un nombre de avatar válido: solo minúsculas, números y guiones (igual que en la web)
private val NOMBRE_VALIDO = Regex("^[a-z0-9-]{1,30}$")
// Un color válido para guardar: siempre #RRGGBB
private val HEX = Regex("^#[0-9A-Fa-f]{6}$")

/**
 * Círculo con el avatar de la persona (los mismos SVG de la web, guardados en assets/avatares).
 * Si tiene colores cambiados, se reemplazan en el SVG antes de dibujarlo.
 */
@Composable
fun Avatar(nombre: String, colores: Map<String, String>, tam: Dp = 44.dp, modifier: Modifier = Modifier) {
    val contexto = LocalContext.current
    val valido = if (NOMBRE_VALIDO.matches(nombre)) nombre else "usuario-11"
    var svg by remember(valido, colores) { mutableStateOf<ByteArray?>(null) }

    // Esta parte lee el SVG y cambia los colores (solo pares #RRGGBB válidos, así no entra nada raro)
    LaunchedEffect(valido, colores) {
        svg = withContext(Dispatchers.IO) {
            val texto = runCatching { contexto.assets.open("avatares/$valido.svg").bufferedReader().readText() }
                .getOrElse { contexto.assets.open("avatares/usuario-11.svg").bufferedReader().readText() }
            colores.entries.take(40)
                .filter { HEX.matches(it.key) && HEX.matches(it.value) }
                .fold(texto) { acc, (de, a) -> acc.replace(de, a, ignoreCase = true) }
                .toByteArray()
        }
    }

    Box(modifier.size(tam).clip(CircleShape).background(Colores.Portada)) {
        svg?.let {
            AsyncImage(
                model = ImageRequest.Builder(contexto).data(it).decoderFactory(SvgDecoder.Factory()).build(),
                contentDescription = null,
                modifier = Modifier.size(tam),
            )
        }
    }
}
