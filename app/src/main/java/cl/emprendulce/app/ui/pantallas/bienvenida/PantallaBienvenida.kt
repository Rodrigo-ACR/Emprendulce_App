package cl.emprendulce.app.ui.pantallas.bienvenida

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.Image
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cl.emprendulce.app.R
import cl.emprendulce.app.datos.modelos.UsuarioVista
import cl.emprendulce.app.ui.componentes.BotonPrincipal
import cl.emprendulce.app.ui.tema.Colores
import cl.emprendulce.app.ui.tema.Fuentes

/**
 * Bienvenida (bocetos 03): la primera vez que una pastelería aprobada entra a la app
 * le llega un sobre cerrado; al tocarlo se abre la carta. Se muestra una sola vez por cuenta.
 */
@Composable
fun PantallaBienvenida(usuario: UsuarioVista, alEmpezar: () -> Unit) {
    var abierta by rememberSaveable { mutableStateOf(false) }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxSize()
            .background(Colores.Fondo)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp, vertical = 28.dp),
    ) {
        // 1. Título
        Text(
            "¡Te damos la bienvenida, ${usuario.primerNombre}!",
            style = MaterialTheme.typography.displaySmall,
            color = Colores.Texto,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { heading() },
        )
        Spacer(Modifier.height(8.dp))
        Text(
            if (abierta) "Tu pastelería fue aprobada." else "Tu pastelería fue aprobada. Tienes una carta.",
            style = MaterialTheme.typography.bodyMedium,
            color = Colores.TextoSuave,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(28.dp))

        // 2. Sobre cerrado o carta abierta, con animación al abrir
        AnimatedContent(
            targetState = abierta,
            transitionSpec = {
                (fadeIn(tween(400)) + slideInVertically(tween(500)) { it / 4 } + scaleIn(tween(500), initialScale = 0.9f))
                    .togetherWith(fadeOut(tween(200)))
            },
            label = "carta",
        ) { estaAbierta ->
            if (estaAbierta) Carta(usuario.primerNombre) else SobreCerrado { abierta = true }
        }
        Spacer(Modifier.height(if (abierta) 44.dp else 24.dp))

        // 3. Al abrir la carta aparece el botón para empezar
        if (abierta) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(painterResource(R.drawable.ic_candado), contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("La carta se queda guardada solo en este teléfono", style = MaterialTheme.typography.labelMedium, color = Colores.TextoSuave)
            }
            Spacer(Modifier.height(16.dp))
            BotonPrincipal("Empezar", alEmpezar)
        } else {
            Text("Toca el sobre para abrirlo", style = MaterialTheme.typography.labelMedium, color = Colores.TextoSuave)
        }
    }
}

/** El sobre cerrado, dibujado a mano con su sello de corazón. */
@Composable
private fun SobreCerrado(alAbrir: () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1.5f)
            .shadow(8.dp, RoundedCornerShape(20.dp))
            .background(Colores.SobreFondo, RoundedCornerShape(20.dp))
            .clickable(role = Role.Button, onClickLabel = "Abrir la carta", onClick = alAbrir)
            .semantics { contentDescription = "Sobre con una carta. Toca para abrirlo." },
    ) {
        // Esta parte dibuja la solapa del sobre (dos líneas que bajan al centro)
        Canvas(Modifier.fillMaxSize()) {
            val solapa = Path().apply {
                moveTo(0f, 0f)
                lineTo(size.width / 2f, size.height * 0.55f)
                lineTo(size.width, 0f)
            }
            drawPath(solapa, Colores.SobreSolapa)
            drawLine(Colores.SobreLinea, Offset(0f, size.height), Offset(size.width * 0.42f, size.height * 0.48f), 3f)
            drawLine(Colores.SobreLinea, Offset(size.width, size.height), Offset(size.width * 0.58f, size.height * 0.48f), 3f)
        }
        Sello()
    }
}

/** La carta abierta: papel con líneas, letra a mano y la firma. */
@Composable
private fun Carta(nombre: String) {
    Box(contentAlignment = Alignment.BottomCenter) {
        Column(
            modifier = Modifier
                .rotate(-1.5f)
                .fillMaxWidth()
                .shadow(6.dp, RoundedCornerShape(14.dp))
                .background(Colores.Papel, RoundedCornerShape(14.dp))
                .border(1.dp, Colores.PapelBorde, RoundedCornerShape(14.dp))
                .padding(start = 22.dp, end = 22.dp, top = 22.dp, bottom = 44.dp),
        ) {
            val mano = TextStyle(fontFamily = Fuentes.Mano, fontSize = 25.sp, lineHeight = 34.sp, color = Colores.Texto)
            Text("Hola, $nombre:", style = mano)
            Text(
                "Gracias por confiar en Emprendulce. Estamos felices de tenerte. " +
                    "Desde hoy, tus dulces llegan a todo tu barrio y lo que sobra no se bota.",
                style = mano,
            )
            Spacer(Modifier.height(10.dp))
            Text("Con cariño,", style = mano, textAlign = TextAlign.End, modifier = Modifier.fillMaxWidth())
            Text("Rodrigo", style = mano.copy(fontSize = 34.sp, color = Colores.Primario), textAlign = TextAlign.End, modifier = Modifier.fillMaxWidth())
            Text("Equipo Emprendulce", style = mano.copy(fontSize = 20.sp), textAlign = TextAlign.End, modifier = Modifier.fillMaxWidth())
        }
        Box(Modifier.offset(y = 28.dp)) { Sello() }
    }
}

/** Sello rosado con un corazón vainilla. */
@Composable
private fun Sello() {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.size(64.dp).shadow(6.dp, CircleShape).background(Colores.Primario, CircleShape),
    ) {
        Canvas(Modifier.size(30.dp)) {
            val w = size.width
            val h = size.height
            val corazon = Path().apply {
                moveTo(w / 2f, h * 0.92f)
                cubicTo(w * -0.1f, h * 0.5f, w * 0.15f, h * -0.05f, w / 2f, h * 0.28f)
                cubicTo(w * 0.85f, h * -0.05f, w * 1.1f, h * 0.5f, w / 2f, h * 0.92f)
                close()
            }
            drawPath(corazon, Colores.DoradoClaro)
        }
    }
}
