package cl.emprendulce.app.ui.pantallas.splash

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cl.emprendulce.app.R
import cl.emprendulce.app.ui.tema.Colores
import cl.emprendulce.app.ui.tema.Fuentes

/**
 * Pantalla de carga (boceto 01): logo, nombre y una barra que avanza con "Calentando el horno...".
 * Se ve mientras la app revisa si hay una sesión guardada.
 */
@Composable
fun PantallaSplash() {
    // Esta parte mueve la barra de carga de un lado a otro sin parar
    val transicion = rememberInfiniteTransition(label = "carga")
    val avance by transicion.animateFloat(
        initialValue = 0.15f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(tween(1100, easing = LinearEasing), RepeatMode.Reverse),
        label = "avance",
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Colores.Fondo, Colores.Portada.copy(alpha = 0.5f), Colores.Fondo)))
            .semantics { contentDescription = "Cargando Emprendulce" },
    ) {
        Image(painterResource(R.drawable.ic_logo), contentDescription = null, modifier = Modifier.size(150.dp))
        Spacer(Modifier.height(24.dp))
        Text("Emprendulce", style = TextStyle(fontFamily = Fuentes.Marca, fontSize = 40.sp), color = Colores.Primario)
        Text("Para pastelerías", style = MaterialTheme.typography.labelMedium, color = Colores.TextoSuave)
        Spacer(Modifier.height(72.dp))
        // Barra de carga
        Box(Modifier.width(150.dp).height(6.dp).background(Colores.Borde, CircleShape)) {
            Box(Modifier.fillMaxHeight().fillMaxWidth(avance).background(Colores.Primario, CircleShape))
        }
        Spacer(Modifier.height(12.dp))
        Text("Calentando el horno...", style = MaterialTheme.typography.labelMedium, color = Colores.TextoSuave)
    }
}
