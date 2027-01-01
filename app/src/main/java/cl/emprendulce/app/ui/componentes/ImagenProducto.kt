package cl.emprendulce.app.ui.componentes

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import cl.emprendulce.app.EmprendulceApp
import cl.emprendulce.app.ui.tema.Colores
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.svg.SvgDecoder

// Un nombre de ícono válido: minúsculas, números y guiones (los de svg-categorias de la web)
private val ICONO_VALIDO = Regex("^[a-z0-9-]{1,30}$")

/**
 * Foto de un producto en un cuadrado redondeado.
 * - Si tiene foto: la muestra (si la ruta es relativa, le pone delante la dirección del servidor).
 * - Si no tiene: dibuja el ícono de su categoría (los mismos SVG de la web, guardados en assets/categorias).
 * tam: lado del cuadrado; null = el tamaño lo da el modifier (por ejemplo, ancho completo).
 */
@Composable
fun ImagenProducto(foto: String?, icono: String?, tam: Dp? = 56.dp, fondo: Color = Colores.Portada, modifier: Modifier = Modifier) {
    val contexto = LocalContext.current
    val base = (contexto.applicationContext as? EmprendulceApp)?.contenedor?.urlServidor.orEmpty()

    // Esta parte decide qué mostrar: la foto (https o ruta del servidor) o el ícono de la categoría
    val modelo: Any? = when {
        foto.isNullOrBlank() -> null
        foto.startsWith("https://") || foto.startsWith("http://") -> foto
        foto.startsWith("/") -> base + foto
        else -> null
    }
    val nombreIcono = icono?.takeIf { ICONO_VALIDO.matches(it) } ?: "torta"

    val tamano = if (tam != null) modifier.size(tam) else modifier
    Box(contentAlignment = Alignment.Center, modifier = tamano.clip(RoundedCornerShape(14.dp)).background(fondo)) {
        // Si la foto no carga (sin internet, servidor caído), se muestra el dibujo de la categoría
        var fallo by remember(modelo) { mutableStateOf(false) }
        if (modelo != null && !fallo) {
            AsyncImage(
                model = modelo, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize(),
                onError = { fallo = true },
            )
        } else {
            AsyncImage(
                model = ImageRequest.Builder(contexto).data("file:///android_asset/categorias/$nombreIcono.svg").decoderFactory(SvgDecoder.Factory()).build(),
                contentDescription = null,
                modifier = Modifier.fillMaxSize().padding(if (tam != null) tam / 6 else 22.dp),
            )
        }
    }
}
