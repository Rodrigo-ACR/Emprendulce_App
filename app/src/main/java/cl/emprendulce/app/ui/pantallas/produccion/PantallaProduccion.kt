package cl.emprendulce.app.ui.pantallas.produccion

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cl.emprendulce.app.R
import cl.emprendulce.app.datos.modelos.ItemProduccion
import cl.emprendulce.app.datos.modelos.SugerenciaProduccion
import cl.emprendulce.app.ui.componentes.BotonPrincipal
import cl.emprendulce.app.ui.componentes.BotonSecundario
import cl.emprendulce.app.ui.componentes.BotonTexto
import cl.emprendulce.app.ui.componentes.Contador
import cl.emprendulce.app.ui.componentes.ImagenProducto
import cl.emprendulce.app.ui.componentes.Insignia
import cl.emprendulce.app.ui.componentes.MensajeError
import cl.emprendulce.app.ui.tema.Colores

/** Producción de hoy (boceto 07): conecta el ViewModel con la pantalla y carga al entrar. */
@Composable
fun PantallaProduccion(vm: ProduccionViewModel) {
    val estado by vm.estado.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { vm.cargar() }
    ProduccionSinEstado(
        estado = estado,
        alRecargar = vm::cargar,
        alAlternar = vm::alternar,
        alEditar = vm::editar,
        alCambiarUnidades = vm::cambiarUnidades,
        alQuitar = vm::quitar,
        alPedirAgregar = vm::pedirAgregar,
        alAgregar = vm::agregar,
        alTodoListo = vm::todoListo,
        alAvisoVisto = vm::avisoVisto,
    )
}

/**
 * Lo que se dibuja: sugerencia de la predicción con su gráfico, barra de avance, lista con casillas
 * y "Marcar todo como listo". Separado del ViewModel para poder probarlo con datos de ejemplo.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProduccionSinEstado(
    estado: EstadoProduccion,
    alRecargar: () -> Unit,
    alAlternar: (ItemProduccion) -> Unit,
    alEditar: (String?) -> Unit,
    alCambiarUnidades: (ItemProduccion, Int) -> Unit,
    alQuitar: (ItemProduccion) -> Unit,
    alPedirAgregar: (Boolean) -> Unit,
    alAgregar: (String, Int) -> Unit,
    alTodoListo: () -> Unit,
    alAvisoVisto: () -> Unit,
) {
    val avisos = remember { SnackbarHostState() }
    // Esta parte muestra los avisos de abajo ("Unidades guardadas") una vez
    LaunchedEffect(estado.aviso) {
        estado.aviso?.let { avisos.showSnackbar(it); alAvisoVisto() }
    }
    val hoy = estado.hoy

    Box(Modifier.fillMaxSize().safeDrawingPadding()) {
        PullToRefreshBox(isRefreshing = estado.cargando && hoy != null, onRefresh = alRecargar, modifier = Modifier.fillMaxSize()) {
            LazyColumn(
                contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 190.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                // 1. Título y cuántos van listos
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Producción de hoy", style = MaterialTheme.typography.displaySmall, color = Colores.Texto, modifier = Modifier.weight(1f).semantics { heading() })
                        if (hoy != null && hoy.items.isNotEmpty()) Insignia("${hoy.listos} de ${hoy.items.size}", Colores.SecundarioFondo, Colores.Texto)
                    }
                }
                when {
                    hoy == null && estado.cargando -> items(4) { Box(Modifier.fillMaxWidth().height(80.dp).background(Colores.Borde.copy(alpha = 0.45f), RoundedCornerShape(18.dp))) }
                    hoy == null -> item {
                        MensajeError(estado.error ?: "No pudimos cargar la producción.")
                        Spacer(Modifier.height(12.dp))
                        BotonPrincipal("Reintentar", alRecargar)
                    }
                    else -> {
                        // 2. Sugerencia de la predicción
                        hoy.sugerencia?.let { s -> item { TarjetaSugerencia(s) } }
                        // 3. Barra de avance
                        if (hoy.items.isNotEmpty()) item { Avance(hoy.listos, hoy.items.size) }
                        // 4. La lista
                        if (hoy.items.isEmpty()) item { Vacio() }
                        items(hoy.items, key = { it.productoId }) { i ->
                            FilaProduccion(i, guardando = i.productoId in estado.guardando, alAlternar = { alAlternar(i) }, alEditar = { alEditar(i.productoId) }, modifier = Modifier.animateItem())
                        }
                        // 5. Agregar a mano
                        if (hoy.otros.isNotEmpty()) item {
                            BotonTexto("+ Agregar un producto a la producción", { alPedirAgregar(true) })
                        }
                    }
                }
            }
        }

        // Botón fijo de abajo (sobre el menú)
        if (hoy != null && hoy.items.any { !it.hecho }) {
            BotonPrincipal(
                "Marcar todo como listo",
                alTodoListo,
                modifier = Modifier.align(Alignment.BottomCenter).padding(horizontal = 18.dp).padding(bottom = 100.dp).navigationBarsPadding(),
            )
        }
        SnackbarHost(avisos, Modifier.align(Alignment.BottomCenter).padding(bottom = 160.dp))
    }

    // Hojas de abajo: cambiar unidades o agregar un producto
    estado.itemEditando?.let { i -> HojaUnidades(i, alCerrar = { alEditar(null) }, alGuardar = { alCambiarUnidades(i, it) }, alQuitar = { alQuitar(i) }) }
    if (estado.agregando && hoy != null) HojaAgregar(hoy.otros, alCerrar = { alPedirAgregar(false) }, alAgregar = alAgregar)
}

/** Tarjeta de la sugerencia: Miga, el texto y un gráfico con los últimos 4 días iguales y lo sugerido para hoy. */
@Composable
private fun TarjetaSugerencia(s: SugerenciaProduccion) {
    Column(
        Modifier.fillMaxWidth()
            .background(Colores.Portada.copy(alpha = 0.35f), RoundedCornerShape(20.dp))
            .border(2.dp, Colores.Primario, RoundedCornerShape(20.dp))
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Image(painterResource(R.drawable.ic_miga), contentDescription = null, modifier = Modifier.size(34.dp).background(Colores.Blanco, CircleShape).padding(3.dp))
            Spacer(Modifier.width(10.dp))
            Text("Sugerencia de la predicción", style = MaterialTheme.typography.titleMedium, color = Colores.Primario)
        }
        Spacer(Modifier.height(10.dp))
        Text(s.texto, style = MaterialTheme.typography.bodyMedium, color = Colores.Texto)
        // Gráfico: barras de los 4 días anteriores (suaves) y la de hoy (fuerte)
        val valores = s.historial + s.sugerido
        val maximo = (valores.maxOrNull() ?: 0).coerceAtLeast(1)
        if (s.historial.isNotEmpty()) {
            Spacer(Modifier.height(14.dp))
            Row(
                Modifier.fillMaxWidth().height(70.dp).semantics { contentDescription = "Vendidos los días anteriores: ${s.historial.joinToString()}. Sugerido hoy: ${s.sugerido}" },
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                valores.forEachIndexed { i, v ->
                    val hoy = i == valores.lastIndex
                    Box(
                        Modifier.weight(1f)
                            .fillMaxHeight((v.toFloat() / maximo).coerceAtLeast(0.06f))
                            .background(if (hoy) Colores.Primario else Colores.Primario.copy(alpha = 0.45f), RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp)),
                    )
                }
            }
            Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                valores.forEachIndexed { i, v ->
                    Text(if (i == valores.lastIndex) "Hoy $v" else "$v", style = MaterialTheme.typography.bodySmall, color = Colores.TextoSuave, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

/** Barra verde que avanza según lo que ya está listo. */
@Composable
private fun Avance(listos: Int, total: Int) {
    Box(Modifier.fillMaxWidth().height(10.dp).background(Colores.Borde.copy(alpha = 0.6f), CircleShape).semantics { contentDescription = "$listos de $total listos" }) {
        Box(Modifier.fillMaxHeight().fillMaxWidth(if (total == 0) 0f else listos.toFloat() / total).background(Colores.Secundario, CircleShape))
    }
}

/** Una fila: casilla de listo, foto o ícono, nombre, detalle y unidades (al tocar las unidades se cambian). */
@Composable
private fun FilaProduccion(i: ItemProduccion, guardando: Boolean, alAlternar: () -> Unit, alEditar: () -> Unit, modifier: Modifier = Modifier) {
    val fondo = if (i.hecho) Colores.SecundarioFondo.copy(alpha = 0.5f) else Colores.Blanco
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.fillMaxWidth()
            .background(fondo, RoundedCornerShape(18.dp))
            .border(1.dp, Colores.Borde, RoundedCornerShape(18.dp))
            .toggleable(value = i.hecho, enabled = !guardando, role = Role.Checkbox, onValueChange = { alAlternar() })
            .padding(horizontal = 6.dp, vertical = 8.dp),
    ) {
        Checkbox(
            checked = i.hecho,
            onCheckedChange = null,
            colors = CheckboxDefaults.colors(checkedColor = Colores.Secundario, uncheckedColor = Colores.Texto, checkmarkColor = Colores.Blanco),
        )
        ImagenProducto(i.foto, i.icono, tam = 52.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                i.nombre,
                style = MaterialTheme.typography.titleMedium.copy(textDecoration = if (i.hecho) TextDecoration.LineThrough else null),
                color = if (i.hecho) Colores.TextoSuave else Colores.Texto,
            )
            Text(i.detalle, style = MaterialTheme.typography.bodySmall, color = Colores.TextoSuave)
        }
        // Unidades: se tocan para cambiarlas
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable(role = Role.Button, onClickLabel = "Cambiar unidades", onClick = alEditar).padding(horizontal = 10.dp, vertical = 4.dp),
        ) {
            Text("${i.unidades}", style = MaterialTheme.typography.headlineSmall, color = if (i.hecho) Colores.TextoSuave else Colores.Texto)
            Text("unid.", style = MaterialTheme.typography.bodySmall, color = Colores.TextoSuave)
        }
    }
}

/** Cuando no hay nada que hornear hoy. */
@Composable
private fun Vacio() {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth().padding(vertical = 30.dp)) {
        Image(painterResource(R.drawable.ic_miga), contentDescription = null, modifier = Modifier.size(96.dp))
        Spacer(Modifier.height(10.dp))
        Text("Hoy no hay nada pedido", style = MaterialTheme.typography.titleMedium, color = Colores.Texto)
        Text("Puedes agregar lo que quieras tener en vitrina.", style = MaterialTheme.typography.bodySmall, color = Colores.TextoSuave, textAlign = TextAlign.Center)
    }
}

/** Hoja para cambiar las unidades de un producto (o quitarlo si se agregó a mano). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HojaUnidades(i: ItemProduccion, alCerrar: () -> Unit, alGuardar: (Int) -> Unit, alQuitar: () -> Unit) {
    var unidades by remember(i.productoId) { mutableIntStateOf(i.unidades) }
    ModalBottomSheet(onDismissRequest = alCerrar, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = Colores.Fondo) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 24.dp).navigationBarsPadding()) {
            Text(i.nombre, style = MaterialTheme.typography.titleLarge, color = Colores.Texto)
            Text(
                if (i.pedidas > 0) "${i.pedidas} pedidas. Sugerido: ${i.sugerido}." else "Sugerido: ${i.sugerido}.",
                style = MaterialTheme.typography.bodyMedium,
                color = Colores.TextoSuave,
            )
            if (unidades < i.pedidas) {
                Spacer(Modifier.height(8.dp))
                Text("Ojo: son menos que las pedidas.", style = MaterialTheme.typography.labelMedium, color = Colores.Error)
            }
            Spacer(Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Unidades a hornear", style = MaterialTheme.typography.bodyLarge, color = Colores.Texto, modifier = Modifier.weight(1f))
                Contador(unidades, { unidades = it }, i.nombre, maximo = 999)
            }
            Spacer(Modifier.height(18.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                // Solo se puede quitar lo agregado a mano (lo pedido siempre vuelve)
                if (i.pedidas == 0) BotonSecundario("Quitar", alQuitar, Modifier.weight(1f), color = Colores.Error)
                BotonPrincipal("Guardar", { alGuardar(unidades) }, Modifier.weight(1f))
            }
        }
    }
}

/** Hoja para agregar a mano un producto de la tienda (por ejemplo, para tener en vitrina). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HojaAgregar(otros: List<cl.emprendulce.app.datos.modelos.OpcionProducto>, alCerrar: () -> Unit, alAgregar: (String, Int) -> Unit) {
    var elegido by remember { mutableStateOf<String?>(null) }
    var unidades by remember { mutableIntStateOf(1) }
    ModalBottomSheet(onDismissRequest = alCerrar, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = Colores.Fondo) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 24.dp).navigationBarsPadding()) {
            Text("Agregar a la producción", style = MaterialTheme.typography.titleLarge, color = Colores.Texto)
            Spacer(Modifier.height(10.dp))
            LazyColumn(Modifier.fillMaxWidth().height(260.dp)) {
                items(otros, key = { it.productoId }) { o ->
                    val activo = o.productoId == elegido
                    Text(
                        o.nombre,
                        style = MaterialTheme.typography.bodyLarge,
                        color = if (activo) Colores.Primario else Colores.Texto,
                        modifier = Modifier.fillMaxWidth()
                            .background(if (activo) Colores.Portada else androidx.compose.ui.graphics.Color.Transparent, RoundedCornerShape(12.dp))
                            .clickable(role = Role.RadioButton) { elegido = o.productoId }
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                    )
                    HorizontalDivider(color = Colores.Borde)
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Unidades", style = MaterialTheme.typography.bodyLarge, color = Colores.Texto, modifier = Modifier.weight(1f))
                Contador(unidades, { unidades = it }, "unidades", minimo = 1, maximo = 999)
            }
            Spacer(Modifier.height(14.dp))
            BotonPrincipal("Agregar", { elegido?.let { alAgregar(it, unidades) } }, activo = elegido != null)
        }
    }
}
