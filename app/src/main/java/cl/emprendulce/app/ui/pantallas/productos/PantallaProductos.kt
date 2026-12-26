package cl.emprendulce.app.ui.pantallas.productos

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cl.emprendulce.app.datos.modelos.ProductoPanel
import cl.emprendulce.app.ui.componentes.BotonPrincipal
import cl.emprendulce.app.ui.componentes.ImagenProducto
import cl.emprendulce.app.ui.componentes.MensajeError
import cl.emprendulce.app.ui.tema.Colores
import cl.emprendulce.app.util.Plata

/** Productos (bocetos 09, 10, 17 y 18): conecta el ViewModel y carga al entrar. */
@Composable
fun PantallaProductos(vm: ProductosViewModel) {
    val estado by vm.estado.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { vm.cargar() }
    // El botón atrás cierra el formulario antes de salir de Productos
    BackHandler(enabled = estado.editor != null) { vm.cerrar() }
    if (estado.editor != null) {
        EditorProducto(estado, vm::cambiar, vm::cerrar, vm::guardar, vm::pedirEliminar, vm::eliminar)
    } else {
        ProductosSinEstado(estado, vm::cargar, vm::filtrar, vm::alternarVisible, vm::editar, vm::nuevo, vm::avisoVisto)
    }
}

/** La lista en dos columnas con filtros y el botón "Agregar producto". */
@Composable
fun ProductosSinEstado(
    estado: EstadoProductos,
    alRecargar: () -> Unit,
    alFiltrar: (FiltroProductos) -> Unit,
    alAlternar: (ProductoPanel) -> Unit,
    alEditar: (String) -> Unit,
    alNuevo: () -> Unit,
    alAvisoVisto: () -> Unit,
) {
    val avisos = remember { SnackbarHostState() }
    LaunchedEffect(estado.aviso) { estado.aviso?.let { avisos.showSnackbar(it); alAvisoVisto() } }

    Box(Modifier.fillMaxSize().safeDrawingPadding()) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 180.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            // 1. Título y filtros (ocupan las dos columnas)
            item(span = { GridItemSpan(2) }) {
                Column {
                    Text("Productos", style = MaterialTheme.typography.displaySmall, color = Colores.Texto, modifier = Modifier.semantics { heading() })
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FiltroProductos.entries.forEach { f ->
                            val activo = f == estado.filtro
                            Text(
                                f.titulo,
                                style = MaterialTheme.typography.titleMedium,
                                color = if (activo) Colores.Blanco else Colores.Texto,
                                modifier = Modifier
                                    .background(if (activo) Colores.Primario else Colores.Blanco, CircleShape)
                                    .border(1.dp, if (activo) Colores.Primario else Colores.Borde, CircleShape)
                                    .selectable(activo, role = Role.Tab) { alFiltrar(f) }
                                    .padding(horizontal = 14.dp, vertical = 7.dp),
                            )
                        }
                    }
                }
            }
            when {
                !estado.cargadoUnaVez && estado.cargando -> items(4) { Box(Modifier.fillMaxWidth().aspectRatio(0.8f).background(Colores.Borde.copy(alpha = 0.45f), RoundedCornerShape(18.dp))) }
                !estado.cargadoUnaVez && estado.error != null -> item(span = { GridItemSpan(2) }) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        MensajeError(estado.error)
                        BotonPrincipal("Reintentar", alRecargar)
                    }
                }
                estado.filtrados.isEmpty() -> item(span = { GridItemSpan(2) }) {
                    Text(
                        if (estado.productos.isEmpty()) "Todavía no tienes productos. Agrega el primero." else "No hay productos con ese filtro.",
                        style = MaterialTheme.typography.bodyMedium, color = Colores.TextoSuave, textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(top = 30.dp),
                    )
                }
                else -> items(estado.filtrados, key = { it.id }) { p ->
                    TarjetaProducto(p, cambiando = p.id in estado.cambiando, alAlternar = { alAlternar(p) }, alEditar = { alEditar(p.id) })
                }
            }
        }

        // Botón chocolate de abajo
        ExtendedFloatingActionButton(
            onClick = alNuevo,
            containerColor = Color(0xFF5A3A2E),
            contentColor = Colores.Blanco,
            shape = CircleShape,
            modifier = Modifier.align(Alignment.BottomEnd).padding(end = 18.dp, bottom = 100.dp),
        ) { Text("+  Agregar producto", style = MaterialTheme.typography.titleMedium) }
        SnackbarHost(avisos, Modifier.align(Alignment.BottomCenter).padding(bottom = 170.dp))
    }
}

/** Tarjeta de un producto: foto o ícono, nombre, estrellas, precio y el interruptor de visible. */
@Composable
private fun TarjetaProducto(p: ProductoPanel, cambiando: Boolean, alAlternar: () -> Unit, alEditar: () -> Unit) {
    // Los veganos van en menta, los pausados en gris (como en el boceto)
    val fondoImagen = when { !p.visible -> Color(0xFFEDE8E4); p.vegano -> Colores.SecundarioFondo; else -> Colores.Portada.copy(alpha = 0.6f) }
    val borde = if (p.vegano && p.visible) Colores.Exito else Colores.Borde
    Column(
        Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Colores.Blanco)
            .border(if (p.vegano && p.visible) 1.5.dp else 1.dp, borde, RoundedCornerShape(18.dp))
            .clickable(role = Role.Button, onClickLabel = "Editar ${p.nombre}", onClick = alEditar),
    ) {
        Box {
            ImagenProducto(p.foto, p.icono, tam = null, fondo = fondoImagen, modifier = Modifier.fillMaxWidth().aspectRatio(1.4f))
            val etiqueta = when { !p.visible -> "Pausado"; p.vegano -> "Vegano"; else -> null }
            etiqueta?.let {
                Text(
                    it, style = MaterialTheme.typography.labelMedium, color = if (p.visible) Colores.Exito else Colores.TextoSuave,
                    modifier = Modifier.padding(8.dp).background(Colores.Blanco, CircleShape).padding(horizontal = 9.dp, vertical = 2.dp),
                )
            }
        }
        Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(p.nombre, style = MaterialTheme.typography.titleMedium, color = Colores.Texto, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (p.resenas > 0) {
                val color = if (p.vegano) Colores.Exito else Colores.Primario
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.semantics(mergeDescendants = true) { contentDescription = "${p.promedio} estrellas, ${p.resenas} reseñas" }) {
                    Estrellas(p.promedio, color)
                    Spacer(Modifier.width(6.dp))
                    Text(String.format(java.util.Locale.forLanguageTag("es-CL"), "%.1f", p.promedio), style = MaterialTheme.typography.bodySmall, color = Colores.TextoSuave)
                }
            } else {
                Text("Sin reseñas aún", style = MaterialTheme.typography.bodySmall, color = Colores.TextoSuave)
            }
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    (if (p.tamanos > 1) "Desde " else "") + Plata.formato(p.precioDesde),
                    style = MaterialTheme.typography.titleMedium, color = Colores.Texto, modifier = Modifier.weight(1f),
                )
                Switch(
                    checked = p.visible,
                    onCheckedChange = { alAlternar() },
                    enabled = !cambiando,
                    colors = SwitchDefaults.colors(checkedTrackColor = Colores.Secundario, checkedThumbColor = Colores.Blanco),
                    modifier = Modifier.semantics { contentDescription = if (p.visible) "Visible en la tienda" else "Pausado" },
                )
            }
        }
    }
}

/** Cinco estrellas dibujadas: las llenas según el promedio redondeado, las demás en gris claro. */
@Composable
private fun Estrellas(promedio: Double, color: Color) {
    val llenas = Math.round(promedio).toInt().coerceIn(0, 5)
    androidx.compose.foundation.Canvas(Modifier.width(70.dp).height(13.dp)) {
        val lado = size.height
        repeat(5) { i ->
            // Esta parte arma una estrella de 5 puntas en el cuadrado i
            val cx = i * (lado + 1.5.dp.toPx()) + lado / 2
            val cy = lado / 2
            val estrella = androidx.compose.ui.graphics.Path().apply {
                for (k in 0 until 10) {
                    val r = if (k % 2 == 0) lado / 2 else lado / 4.4f
                    val a = Math.toRadians(-90.0 + k * 36.0)
                    val x = cx + (r * Math.cos(a)).toFloat()
                    val y = cy + (r * Math.sin(a)).toFloat()
                    if (k == 0) moveTo(x, y) else lineTo(x, y)
                }
                close()
            }
            drawPath(estrella, if (i < llenas) color else Colores.Borde)
        }
    }
}

/** Separador de ancho para filas (lo usa el editor). */
@Composable
internal fun Espacio(ancho: Int) = Spacer(Modifier.width(ancho.dp))
