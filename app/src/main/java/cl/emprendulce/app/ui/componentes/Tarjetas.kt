package cl.emprendulce.app.ui.componentes

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import cl.emprendulce.app.ui.tema.Colores

/** Tarjeta blanca con borde suave, la base de casi todo en la app. */
@Composable
fun Tarjeta(
    modifier: Modifier = Modifier,
    fondo: Color = Colores.Blanco,
    borde: Color = Colores.Borde,
    contenido: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .background(fondo, RoundedCornerShape(20.dp))
            .border(1.dp, borde, RoundedCornerShape(20.dp))
            .padding(16.dp),
        content = contenido,
    )
}

/** Etiqueta pequeña con fondo de color (por ejemplo "Nuevo" o "Listo"). */
@Composable
fun Insignia(texto: String, fondo: Color, color: Color, modifier: Modifier = Modifier) {
    Text(
        texto,
        style = MaterialTheme.typography.labelMedium,
        color = color,
        modifier = modifier
            .background(fondo, RoundedCornerShape(50))
            .padding(horizontal = 12.dp, vertical = 4.dp),
    )
}
