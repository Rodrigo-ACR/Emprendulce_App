package cl.emprendulce.app.ui.componentes

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import cl.emprendulce.app.ui.tema.Colores

/**
 * El mono del inicio de sesión (el mismo de la web, components/Mono/Mono.jsx).
 * - Sin escribir, mira de un lado a otro despacito (en el celular no hay mouse que seguir).
 * - Mientras se escribe, mira hacia abajo, al formulario.
 * - Cuando la contraseña se ve en letras (tapado = true), se tapa los ojos con las manos.
 * - Al tocarlo, muestra u oculta la contraseña.
 */
@Composable
fun Mono(tapado: Boolean, escribiendo: Boolean, alTocar: () -> Unit, modifier: Modifier = Modifier) {
    // Esta parte mueve los ojos: de lado a lado si no escribe, hacia abajo si escribe
    val vaiven = rememberInfiniteTransition(label = "mirada")
    val lado by vaiven.animateFloat(-2.2f, 2.2f, infiniteRepeatable(tween(2600, easing = LinearEasing), RepeatMode.Reverse), label = "lado")
    val ojoX by animateFloatAsState(if (escribiendo || tapado) 0f else lado, label = "ojoX")
    val ojoY by animateFloatAsState(if (escribiendo) 3f else 0f, label = "ojoY")
    // Las manos suben a tapar los ojos (en la web bajan 130 px de 138: unas 60 unidades del dibujo)
    val manos by animateFloatAsState(if (tapado) 0f else 60.3f, tween(250), label = "manos")

    val dibujo = remember { DibujoMono() }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(150.dp)
            .clip(CircleShape)
            .background(Colores.Fondo)
            .border(1.dp, Colores.Borde, CircleShape)
            .clickable(role = Role.Button, onClick = alTocar)
            .semantics { contentDescription = if (tapado) "Ocultar la contraseña" else "Mostrar la contraseña" },
    ) {
        Canvas(Modifier.size(138.dp)) {
            // El dibujo está hecho en un cuadro de 64 x 64: se agranda al tamaño del círculo
            scale(size.width / 64f, size.height / 64f, pivot = Offset.Zero) {
                dibujo.cara(this, ojoX, ojoY)
                translate(top = manos) { dibujo.manos(this) }
            }
        }
    }
}

/** Las formas del mono, leídas una sola vez de los mismos trazos SVG de la web. */
private class DibujoMono {
    private val cafe = Color(0xFF89664C)
    private val rosado = Color(0xFFFFC5D3)
    private val piel = Color(0xFFE0AC7E)
    private val oscuro = Color(0xFF3B302A)
    private val palma = Color(0xFFFFD6BB)

    // Esta parte convierte un trazo SVG ("d") en una forma de Compose
    private fun trazo(d: String): Path = PathParser().parsePathString(d).toPath()

    private val pelo1 = trazo("m43.4 10.8c1.1-.6 1.9-.9 1.9-.9-3.2-1.1-6-1.8-8.5-2.1 1.3-1 2.1-1.3 2.1-1.3-20.4-2.9-30.1 9-30.1 19.5h46.4c-.7-7.4-4.8-12.4-11.8-15.2")
    private val cabeza = trazo("m55.3 27.6c0-9.7-10.4-17.6-23.3-17.6s-23.3 7.9-23.3 17.6c0 2.3.6 4.4 1.6 6.4-1 2-1.6 4.2-1.6 6.4 0 9.7 10.4 17.6 23.3 17.6s23.3-7.9 23.3-17.6c0-2.3-.6-4.4-1.6-6.4 1-2 1.6-4.2 1.6-6.4")
    private val cara = trazo("m52 28.2c0-16.9-20-6.1-20-6.1s-20-10.8-20 6.1c0 4.7 2.9 9 7.5 11.7-1.3 1.7-2.1 3.6-2.1 5.7 0 6.1 6.6 11 14.7 11s14.7-4.9 14.7-11c0-2.1-.8-4-2.1-5.7 4.4-2.7 7.3-7 7.3-11.7")
    private val narizD = trazo("m35.1 38.7c0 1.1-.4 2.1-1 2.1-.6 0-1-.9-1-2.1 0-1.1.4-2.1 1-2.1.6.1 1 1 1 2.1")
    private val narizI = trazo("m30.9 38.7c0 1.1-.4 2.1-1 2.1-.6 0-1-.9-1-2.1 0-1.1.4-2.1 1-2.1.5.1 1 1 1 2.1")
    private val boca = trazo("M26 47 q6 4 12 0")
    private val brazoI = trazo("M9.4,32.5L2.1,61.9H14c-1.6-7.7,4-21,4-21L9.4,32.5z")
    private val manoI = trazo("M15.8,24.8c0,0,4.9-4.5,9.5-3.9c2.3,0.3-7.1,7.6-7.1,7.6s9.7-8.2,11.7-5.6c1.8,2.3-8.9,9.8-8.9,9.8s10-8.1,9.6-4.6c-0.3,3.8-7.9,12.8-12.5,13.8C11.5,43.2,6.3,39,9.8,24.4C11.6,17,13.3,25.2,15.8,24.8")
    private val brazoD = trazo("M54.8,32.5l7.3,29.4H50.2c1.6-7.7-4-21-4-21L54.8,32.5z")
    private val manoD = trazo("M48.4,24.8c0,0-4.9-4.5-9.5-3.9c-2.3,0.3,7.1,7.6,7.1,7.6s-9.7-8.2-11.7-5.6c-1.8,2.3,8.9,9.8,8.9,9.8s-10-8.1-9.7-4.6c0.4,3.8,8,12.8,12.6,13.8c6.6,1.3,11.8-2.9,8.3-17.5C52.6,17,50.9,25.2,48.4,24.8")

    /** Dibuja una elipse centrada en (cx, cy). */
    private fun DrawScope.elipse(color: Color, cx: Float, cy: Float, rx: Float, ry: Float) =
        drawOval(color, topLeft = Offset(cx - rx, cy - ry), size = Size(rx * 2, ry * 2))

    /** Orejas, cabeza, cara, nariz, ojos (corridos según hacia dónde mira) y boca. */
    fun cara(d: DrawScope, ojoX: Float, ojoY: Float) = with(d) {
        elipse(cafe, 53.7f, 33f, 8.3f, 8.2f); elipse(rosado, 53.7f, 33f, 5.4f, 5.4f)
        elipse(cafe, 10.2f, 33f, 8.2f, 8.2f); elipse(rosado, 10.2f, 33f, 5.4f, 5.4f)
        drawPath(pelo1, cafe)
        drawPath(cabeza, cafe)
        drawPath(cara, piel)
        drawPath(narizD, oscuro)
        drawPath(narizI, oscuro)
        elipse(oscuro, 40.7f + ojoX, 31.7f + ojoY, 3.5f, 4.5f)
        elipse(oscuro, 23.3f + ojoX, 31.7f + ojoY, 3.5f, 4.5f)
        drawPath(boca, Color(0xFF3C302A), style = Stroke(width = 2f, cap = StrokeCap.Round))
    }

    /** Los brazos y las manos que tapan los ojos. */
    fun manos(d: DrawScope) = with(d) {
        drawPath(brazoI, cafe); drawPath(manoI, palma)
        drawPath(brazoD, cafe); drawPath(manoD, palma)
    }
}
