package cl.emprendulce.app.ui.pantallas.proximamente

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import cl.emprendulce.app.R
import cl.emprendulce.app.ui.tema.Colores

/** Sección que todavía se está construyendo: dice qué va a tener. Se reemplaza en las próximas partes. */
@Composable
fun PantallaProximamente(titulo: String, descripcion: String) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 32.dp).padding(bottom = 90.dp),
    ) {
        Image(painterResource(R.drawable.ic_miga), contentDescription = null, modifier = Modifier.size(96.dp))
        Spacer(Modifier.height(18.dp))
        Text(titulo, style = MaterialTheme.typography.headlineSmall, color = Colores.Texto, modifier = Modifier.semantics { heading() })
        Spacer(Modifier.height(8.dp))
        Text(descripcion, style = MaterialTheme.typography.bodyMedium, color = Colores.TextoSuave, textAlign = TextAlign.Center)
        Spacer(Modifier.height(14.dp))
        Text("Muy pronto", style = MaterialTheme.typography.labelMedium, color = Colores.Primario)
    }
}
