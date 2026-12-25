package cl.emprendulce.app.ui.componentes

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import cl.emprendulce.app.R
import cl.emprendulce.app.ui.tema.Colores

/** Las 5 secciones del menú de abajo (las mismas del boceto "Menú inferior de la app"). */
enum class Seccion(val titulo: String, @DrawableRes val icono: Int) {
    Inicio("Inicio", R.drawable.linea_inicio),
    Pedidos("Pedidos", R.drawable.linea_pedidos),
    Produccion("Producción", R.drawable.linea_produccion),
    Productos("Productos", R.drawable.linea_productos),
    Mas("Más", R.drawable.linea_mas),
}

/**
 * Menú de abajo con forma de píldora frutilla.
 * La sección activa se vuelve crema y muestra su nombre; las demás solo el ícono.
 */
@Composable
fun MenuInferior(actual: Seccion, alElegir: (Seccion) -> Unit, modifier: Modifier = Modifier) {
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .shadow(10.dp, CircleShape, ambientColor = Colores.Primario, spotColor = Colores.Primario)
            .background(Colores.Primario, CircleShape)
            .height(68.dp)
            .padding(horizontal = 8.dp)
            .selectableGroup(),
    ) {
        Seccion.entries.forEach { s -> ItemMenu(s, s == actual) { alElegir(s) } }
    }
}

/** Un botón del menú: cambia de color con animación y despliega el nombre si está activo. */
@Composable
private fun ItemMenu(seccion: Seccion, activo: Boolean, alApretar: () -> Unit) {
    val fondo by animateColorAsState(if (activo) Colores.Fondo else Colores.Primario, label = "fondo")
    val color by animateColorAsState(if (activo) Colores.Primario else Colores.Fondo, label = "color")
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .height(52.dp)
            .background(fondo, CircleShape)
            .selectable(selected = activo, onClick = alApretar, role = Role.Tab)
            .padding(horizontal = 14.dp),
    ) {
        Icon(painterResource(seccion.icono), contentDescription = seccion.titulo, tint = color, modifier = Modifier.size(24.dp))
        // Esta parte muestra el nombre solo en la sección activa
        AnimatedVisibility(activo, enter = expandHorizontally() + fadeIn(), exit = shrinkHorizontally() + fadeOut()) {
            Row {
                Spacer(Modifier.width(8.dp))
                Text(seccion.titulo, style = MaterialTheme.typography.titleMedium, color = color, maxLines = 1)
            }
        }
    }
}
