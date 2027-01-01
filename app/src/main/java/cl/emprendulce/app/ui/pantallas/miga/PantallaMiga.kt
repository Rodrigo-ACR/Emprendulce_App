package cl.emprendulce.app.ui.pantallas.miga

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cl.emprendulce.app.R
import cl.emprendulce.app.datos.modelos.RecetaMiga
import cl.emprendulce.app.datos.modelos.TarjetaProducto
import cl.emprendulce.app.ui.componentes.BotonPrincipal
import cl.emprendulce.app.ui.componentes.ImagenProducto
import cl.emprendulce.app.ui.componentes.MensajeError
import cl.emprendulce.app.ui.tema.Colores
import cl.emprendulce.app.ui.tema.Fuentes
import cl.emprendulce.app.util.Plata

/** Chat con Miga: conecta el ViewModel y carga el saludo al entrar. */
@Composable
fun PantallaMiga(vm: MigaViewModel, alVolver: () -> Unit) {
    val estado by vm.estado.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { vm.cargar() }
    BackHandler(onBack = alVolver)
    MigaSinEstado(estado, alVolver, vm::cargar, vm::enviar, vm::nuevaConversacion)
}

/** Lo que se dibuja: cabecera, mensajes (o saludo y sugerencias) y la caja para escribir. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MigaSinEstado(
    estado: EstadoMiga,
    alVolver: () -> Unit,
    alRecargar: () -> Unit,
    alEnviar: (String) -> Unit,
    alNueva: () -> Unit,
) {
    var texto by rememberSaveable { mutableStateOf("") }
    val lista = rememberLazyListState()
    // Cada mensaje nuevo (o "escribiendo") baja la lista hasta el final
    LaunchedEffect(estado.mensajes.size, estado.escribiendo) {
        val total = estado.mensajes.size + (if (estado.escribiendo) 1 else 0)
        if (total > 0) lista.animateScrollToItem(total - 1)
    }
    val mandar = { if (texto.isNotBlank()) { alEnviar(texto); texto = "" } }

    Column(Modifier.fillMaxSize().background(Colores.Fondo).safeDrawingPadding().imePadding()) {
        // 1. Cabecera: volver, Miga y "Nueva"
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)) {
            IconButton(
                onClick = alVolver,
                modifier = Modifier.size(44.dp).background(Colores.Blanco, RoundedCornerShape(12.dp)).border(1.dp, Colores.Borde, RoundedCornerShape(12.dp)),
            ) { Icon(painterResource(R.drawable.linea_volver), contentDescription = "Volver", tint = Colores.Texto) }
            Spacer(Modifier.width(12.dp))
            Image(painterResource(R.drawable.ic_miga), contentDescription = null, modifier = Modifier.size(40.dp))
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Text("Miga", style = MaterialTheme.typography.headlineSmall, color = Colores.Texto, modifier = Modifier.semantics { heading() })
                Text(
                    estado.restantes?.let { if (it == 1) "Te queda 1 mensaje hoy" else "Te quedan $it mensajes hoy" } ?: "Tu asistente de Emprendulce",
                    style = MaterialTheme.typography.bodySmall, color = Colores.TextoSuave,
                )
            }
            if (estado.mensajes.isNotEmpty()) TextButton(onClick = alNueva) { Text("Nueva", color = Colores.Primario) }
        }

        // 2. Mensajes
        LazyColumn(
            state = lista,
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
            modifier = Modifier.weight(1f),
        ) {
            if (estado.mensajes.isEmpty()) item(key = "inicio") {
                when {
                    estado.cargando -> Text("Llamando a Miga...", color = Colores.TextoSuave, modifier = Modifier.padding(8.dp))
                    estado.error != null -> Column {
                        MensajeError(estado.error)
                        Spacer(Modifier.height(10.dp))
                        BotonPrincipal("Reintentar", alRecargar)
                    }
                    else -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        BurbujaMiga(estado.saludo)
                        Text("Puedes preguntarle:", style = MaterialTheme.typography.labelMedium, color = Colores.TextoSuave)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            estado.sugerencias.forEach { s ->
                                Text(
                                    s, style = MaterialTheme.typography.bodyMedium, color = Colores.Texto,
                                    modifier = Modifier.background(Colores.Blanco, RoundedCornerShape(18.dp))
                                        .border(1.dp, Colores.Borde, RoundedCornerShape(18.dp))
                                        .clickable(onClickLabel = "Preguntar") { alEnviar(s) }
                                        .padding(horizontal = 14.dp, vertical = 8.dp),
                                )
                            }
                        }
                    }
                }
            }
            items(estado.mensajes, key = { it.id }) { m ->
                if (m.deMiga) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        BurbujaMiga(m.texto, error = m.error)
                        m.receta?.let { Papelito(it) }
                        if (m.tarjetas.isNotEmpty()) LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(m.tarjetas, key = { it.id }) { TarjetaMiga(it) }
                        }
                        if (m.fuentes.isNotEmpty()) Text(
                            "Según: " + m.fuentes.joinToString(", ") { MigaViewModel.fuente(it) },
                            style = MaterialTheme.typography.bodySmall, color = Colores.TextoSuave, modifier = Modifier.padding(start = 4.dp),
                        )
                    }
                } else {
                    BurbujaMia(m.texto)
                }
            }
            if (estado.escribiendo) item(key = "escribiendo") {
                Text(
                    "Miga está escribiendo...", style = TextStyle(fontFamily = Fuentes.Miga, fontSize = 14.sp), color = Colores.TextoSuave,
                    modifier = Modifier.padding(start = 6.dp).semantics { liveRegion = LiveRegionMode.Polite },
                )
            }
        }

        // 3. Caja para escribir (o aviso de cupo agotado)
        if (estado.sinCupo) {
            Text(
                "Se acabaron los mensajes de hoy. Mañana Miga vuelve con todo.",
                style = MaterialTheme.typography.bodyMedium, color = Colores.TextoSuave, textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(18.dp),
            )
        } else {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)) {
                OutlinedTextField(
                    value = texto,
                    onValueChange = { texto = it.take(2000) },
                    placeholder = { Text("Escríbele a Miga", color = Colores.TextoSuave) },
                    maxLines = 4,
                    shape = RoundedCornerShape(24.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = { mandar() }),
                    colors = OutlinedTextFieldDefaults.colors(focusedContainerColor = Colores.Blanco, unfocusedContainerColor = Colores.Blanco, focusedBorderColor = Colores.Primario, unfocusedBorderColor = Colores.Borde, cursorColor = Colores.Primario),
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(8.dp))
                val activo = texto.isNotBlank() && !estado.escribiendo
                IconButton(
                    onClick = mandar,
                    enabled = activo,
                    modifier = Modifier.size(52.dp).background(if (activo) Colores.Primario else Colores.Borde, CircleShape),
                ) { Icon(painterResource(R.drawable.linea_enviar), contentDescription = "Enviar", tint = Colores.Blanco) }
            }
        }
    }
}

/** Burbuja de Miga (izquierda, con su letra). En rojo suave si fue un error. */
@Composable
private fun BurbujaMiga(texto: String, error: Boolean = false) {
    Text(
        texto,
        style = TextStyle(fontFamily = Fuentes.Miga, fontSize = 16.sp, lineHeight = 23.sp),
        color = Colores.Texto,
        modifier = Modifier.widthIn(max = 320.dp)
            .background(if (error) Colores.ErrorFondo else Colores.Blanco, RoundedCornerShape(topStart = 4.dp, topEnd = 18.dp, bottomEnd = 18.dp, bottomStart = 18.dp))
            .border(1.dp, Colores.Borde, RoundedCornerShape(topStart = 4.dp, topEnd = 18.dp, bottomEnd = 18.dp, bottomStart = 18.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .semantics { contentDescription = "Miga dice: $texto" },
    )
}

/** Burbuja de la pastelería (derecha, rosada). */
@Composable
private fun BurbujaMia(texto: String) {
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
        Text(
            texto, style = MaterialTheme.typography.bodyLarge, color = Colores.Blanco,
            modifier = Modifier.widthIn(max = 300.dp)
                .background(Colores.Primario, RoundedCornerShape(topStart = 18.dp, topEnd = 4.dp, bottomEnd = 18.dp, bottomStart = 18.dp))
                .padding(horizontal = 14.dp, vertical = 10.dp),
        )
    }
}

/** Producto que encontró Miga: foto, nombre, pastelería y precio desde. */
@Composable
private fun TarjetaMiga(p: TarjetaProducto) {
    Column(
        Modifier.width(150.dp).background(Colores.Blanco, RoundedCornerShape(16.dp)).border(1.dp, Colores.Borde, RoundedCornerShape(16.dp)).padding(8.dp),
    ) {
        ImagenProducto(p.foto, p.icono, tam = null, modifier = Modifier.fillMaxWidth().height(90.dp))
        Spacer(Modifier.height(6.dp))
        Text(p.nombre, style = MaterialTheme.typography.titleSmall, color = Colores.Texto, maxLines = 2)
        p.pasteleria?.let { Text(it.nombre, style = MaterialTheme.typography.bodySmall, color = Colores.TextoSuave, maxLines = 1) }
        Text("Desde ${Plata.formato(p.precioDesde)}", style = MaterialTheme.typography.labelMedium, color = Colores.Primario)
    }
}

/** La receta en un "papelito" (como en la web): título a mano, datos, ingredientes y pasos. */
@Composable
fun Papelito(r: RecetaMiga) {
    Column(
        Modifier.fillMaxWidth().background(Colores.Papel, RoundedCornerShape(6.dp)).border(1.dp, Colores.PapelBorde, RoundedCornerShape(6.dp)).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(r.titulo, style = TextStyle(fontFamily = Fuentes.Mano, fontSize = 26.sp), color = Colores.Texto)
        val datos = listOfNotNull(r.porciones.ifBlank { null }, r.tiempo.ifBlank { null }, r.dificultad.ifBlank { null })
        if (datos.isNotEmpty()) Text(datos.joinToString(" - "), style = MaterialTheme.typography.bodySmall, color = Colores.TextoSuave)
        if (r.ingredientes.isNotEmpty()) {
            Text("Ingredientes", style = MaterialTheme.typography.titleSmall, color = Colores.Texto)
            r.ingredientes.forEach { Text("- $it", style = MaterialTheme.typography.bodyMedium, color = Colores.Texto) }
        }
        if (r.pasos.isNotEmpty()) {
            Text("Pasos", style = MaterialTheme.typography.titleSmall, color = Colores.Texto)
            r.pasos.forEachIndexed { i, paso -> Text("${i + 1}. $paso", style = MaterialTheme.typography.bodyMedium, color = Colores.Texto) }
        }
        if (r.alergenos.isNotBlank()) Text("Contiene: ${r.alergenos}", style = MaterialTheme.typography.bodySmall, color = Colores.Error)
    }
}
