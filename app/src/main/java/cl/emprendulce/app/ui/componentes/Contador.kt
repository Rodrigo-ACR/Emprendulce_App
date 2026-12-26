package cl.emprendulce.app.ui.componentes

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import cl.emprendulce.app.ui.tema.Colores

/**
 * Contador con botones "-" y "+" (como en "¿Qué te sobró hoy?").
 * No baja de mínimo ni sube de máximo. "nombre" es lo que lee el lector de pantalla ("Kuchen de nuez").
 * paso: de cuánto en cuánto cambia (por ejemplo 500 para el precio); formato: cómo se muestra ("$3.190").
 */
@Composable
fun Contador(
    valor: Int,
    alCambiar: (Int) -> Unit,
    nombre: String,
    modifier: Modifier = Modifier,
    minimo: Int = 0,
    maximo: Int = 500,
    paso: Int = 1,
    formato: (Int) -> String = { "$it" },
) {
    val texto = formato(valor)
    Row(verticalAlignment = Alignment.CenterVertically, modifier = modifier.semantics { stateDescription = texto }) {
        BotonContador("-", "Menos $nombre", valor > minimo) { alCambiar((valor - paso).coerceAtLeast(minimo)) }
        Text(
            texto,
            style = MaterialTheme.typography.titleMedium,
            color = Colores.Texto,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(min = 40.dp).padding(horizontal = 4.dp),
        )
        BotonContador("+", "Más $nombre", valor < maximo) { alCambiar((valor + paso).coerceAtMost(maximo)) }
    }
}

/** Un botón cuadrado del contador. */
@Composable
private fun BotonContador(texto: String, descripcion: String, activo: Boolean, alApretar: () -> Unit) {
    Box(
        Modifier.size(38.dp).background(Colores.Blanco, RoundedCornerShape(10.dp)).border(1.dp, Colores.Borde, RoundedCornerShape(10.dp)),
        contentAlignment = Alignment.Center,
    ) {
        TextButton(onClick = alApretar, enabled = activo, modifier = Modifier.size(38.dp).semantics { contentDescription = descripcion }) {
            Text(texto, style = MaterialTheme.typography.titleLarge, color = if (activo) Colores.Texto else Colores.Borde)
        }
    }
}
