package cl.emprendulce.app.ui.pantallas.carta

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cl.emprendulce.app.R
import cl.emprendulce.app.datos.modelos.DetallePublico
import cl.emprendulce.app.datos.modelos.PerfilPublico
import cl.emprendulce.app.datos.modelos.TarjetaProducto
import cl.emprendulce.app.ui.componentes.BotonPrincipal
import cl.emprendulce.app.ui.componentes.ImagenProducto
import cl.emprendulce.app.ui.componentes.Insignia
import cl.emprendulce.app.ui.componentes.MensajeError
import cl.emprendulce.app.ui.tema.Colores
import cl.emprendulce.app.ui.tema.Fuentes
import cl.emprendulce.app.util.Plata

/** Mi carta: conecta el ViewModel y carga al entrar. */
@Composable
fun PantallaCarta(vm: CartaViewModel, alVolver: () -> Unit) {
    val estado by vm.estado.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { vm.cargar() }
    BackHandler(onBack = alVolver)
    CartaSinEstado(estado, alVolver, vm::cargar, vm::abrir, vm::cerrar)
}

/** Lo que se dibuja: cabecera de la tienda, aviso si está pausada y los productos por categoría. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CartaSinEstado(
    estado: EstadoCarta,
    alVolver: () -> Unit,
    alRecargar: () -> Unit,
    alAbrir: (String) -> Unit,
    alCerrar: () -> Unit,
) {
    val p = estado.perfil
    Column(Modifier.fillMaxSize().background(Colores.Fondo).safeDrawingPadding()) {
        // 1. Volver y título
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)) {
            IconButton(
                onClick = alVolver,
                modifier = Modifier.size(44.dp).background(Colores.Blanco, RoundedCornerShape(12.dp)).border(1.dp, Colores.Borde, RoundedCornerShape(12.dp)),
            ) { Icon(painterResource(R.drawable.linea_volver), contentDescription = "Volver", tint = Colores.Texto) }
            Spacer(Modifier.width(12.dp))
            Column {
                Text("Mi carta", style = MaterialTheme.typography.headlineSmall, color = Colores.Texto, modifier = Modifier.semantics { heading() })
                Text("Así te ven las clientas", style = MaterialTheme.typography.bodySmall, color = Colores.TextoSuave)
            }
        }

        when {
            p == null && estado.cargando -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = Colores.Primario) }
            p == null -> Column(Modifier.padding(18.dp)) {
                MensajeError(estado.error ?: "No pudimos cargar tu carta.")
                Spacer(Modifier.height(10.dp))
                BotonPrincipal("Reintentar", alRecargar)
            }
            else -> LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(start = 18.dp, end = 18.dp, bottom = 24.dp),
            ) {
                item(span = { GridItemSpan(2) }) { CabeceraTienda(p) }
                if (p.productos.isEmpty()) item(span = { GridItemSpan(2) }) {
                    Text("Todavía no tienes productos visibles. Agrégalos o actívalos en Productos.",
                        style = MaterialTheme.typography.bodyMedium, color = Colores.TextoSuave, textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(24.dp))
                }
                estado.porCategoria.forEach { (categoria, lista) ->
                    item(span = { GridItemSpan(2) }, key = "c-$categoria") {
                        Text(categoria, style = TextStyle(fontFamily = Fuentes.Mano, fontSize = 28.sp), color = Colores.Texto, modifier = Modifier.padding(top = 8.dp))
                    }
                    items(lista, key = { it.id }) { TarjetaCarta(it) { alAbrir(it.id) } }
                }
            }
        }
    }

    // Detalle del producto en una hoja que sube desde abajo
    if (estado.abierto != null || estado.cargandoDetalle || estado.errorDetalle != null) {
        ModalBottomSheet(onDismissRequest = alCerrar, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = Colores.Fondo) {
            when {
                estado.abierto != null -> DetalleCarta(estado.abierto)
                estado.errorDetalle != null -> Box(Modifier.padding(20.dp)) { MensajeError(estado.errorDetalle) }
                else -> Box(Modifier.fillMaxWidth().height(200.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = Colores.Primario) }
            }
        }
    }
}

/** Nombre, verificada, estrellas, comuna y aviso de pausa. */
@Composable
private fun CabeceraTienda(p: PerfilPublico) {
    Column(
        Modifier.fillMaxWidth().background(Colores.Blanco, RoundedCornerShape(20.dp)).border(1.dp, Colores.Borde, RoundedCornerShape(20.dp)).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(p.nombre, style = TextStyle(fontFamily = Fuentes.Titulos, fontWeight = FontWeight.Bold, fontSize = 22.sp), color = Colores.Texto, modifier = Modifier.weight(1f))
            if (p.verificada) Insignia("Verificada", Colores.ExitoFondo, Colores.Exito)
        }
        val estrellas = if (p.totalResenas > 0) "%.1f estrellas (%d reseñas)".format(java.util.Locale.forLanguageTag("es-CL"), p.promedio, p.totalResenas) else "Sin reseñas todavía"
        Text(listOfNotNull(estrellas, p.comuna).joinToString(" - "), style = MaterialTheme.typography.bodySmall, color = Colores.TextoSuave)
        Text(if (p.costoDespacho > 0) "Despacho ${Plata.formato(p.costoDespacho)}" else "Solo retiro o despacho gratis",
            style = MaterialTheme.typography.bodySmall, color = Colores.TextoSuave)
        p.disponibilidad?.takeIf { it.pausada }?.let { d ->
            Text("Tu tienda está pausada: las clientas ven la carta pero no pueden pedir." + (d.mensajePausa?.let { " Mensaje: \"$it\"" } ?: ""),
                style = MaterialTheme.typography.bodySmall, color = Colores.Texto,
                modifier = Modifier.fillMaxWidth().background(Colores.AvisoFondo, RoundedCornerShape(12.dp)).padding(10.dp))
        }
    }
}

/** Un producto de la carta: foto, nombre, etiquetas y precio desde. */
@Composable
private fun TarjetaCarta(t: TarjetaProducto, alApretar: () -> Unit) {
    Column(
        Modifier.background(Colores.Blanco, RoundedCornerShape(18.dp)).border(1.dp, Colores.Borde, RoundedCornerShape(18.dp))
            .clickable(onClickLabel = "Ver detalle", onClick = alApretar).padding(8.dp),
    ) {
        ImagenProducto(t.foto, t.icono, tam = null, modifier = Modifier.fillMaxWidth().aspectRatio(1.25f))
        Spacer(Modifier.height(6.dp))
        Text(t.nombre, style = MaterialTheme.typography.titleSmall, color = Colores.Texto, maxLines = 2)
        val etiquetas = listOfNotNull(if (t.vegano) "Vegano" else null, if (t.sinGluten) "Sin gluten" else null)
        if (etiquetas.isNotEmpty()) Text(etiquetas.joinToString(" - "), style = MaterialTheme.typography.bodySmall, color = Colores.Exito)
        Text("Desde ${Plata.formato(t.precioDesde)}", style = MaterialTheme.typography.labelMedium, color = Colores.Primario)
    }
}

/** Detalle: foto, descripción, tamaños con precio, alérgenos y anticipación. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DetalleCarta(d: DetallePublico) {
    Column(
        Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 24.dp).navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        ImagenProducto(d.foto, d.categoria?.icono, tam = null, modifier = Modifier.fillMaxWidth().aspectRatio(1.6f))
        Text(d.nombre, style = MaterialTheme.typography.headlineSmall, color = Colores.Texto)
        val etiquetas = listOfNotNull(d.categoria?.nombre, if (d.vegano) "Vegano" else null, if (d.sinGluten) "Sin gluten" else null,
            if (d.personalizable) "Personalizable" else null)
        if (etiquetas.isNotEmpty()) FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            etiquetas.forEach { Insignia(it, Colores.Portada, Colores.Texto) }
        }
        d.descripcion?.takeIf { it.isNotBlank() }?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = Colores.Texto) }
            ?: Text("Sin descripción: agrégale una en Productos para vender más.", style = MaterialTheme.typography.bodySmall, color = Colores.Error)
        Text(if (d.diasAnticipo == 0) "Se puede pedir para hoy" else "Se pide con ${d.diasAnticipo} ${if (d.diasAnticipo == 1) "día" else "días"} de anticipación",
            style = MaterialTheme.typography.bodySmall, color = Colores.TextoSuave)

        // Tamaños y precios
        Text("Tamaños", style = MaterialTheme.typography.titleMedium, color = Colores.Texto)
        Column(Modifier.fillMaxWidth().background(Colores.Blanco, RoundedCornerShape(16.dp)).border(1.dp, Colores.Borde, RoundedCornerShape(16.dp)).padding(horizontal = 14.dp, vertical = 6.dp)) {
            d.tamanos.forEachIndexed { i, t ->
                if (i > 0) HorizontalDivider(color = Colores.Borde)
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 10.dp)) {
                    Column(Modifier.weight(1f)) {
                        Text(t.nombre, style = MaterialTheme.typography.bodyLarge, color = Colores.Texto)
                        // Las porciones solo si el nombre no las dice ya ("15 personas")
                        t.porciones?.takeIf { !t.nombre.contains(it.toString()) }?.let { Text("$it porciones", style = MaterialTheme.typography.bodySmall, color = Colores.TextoSuave) }
                    }
                    Text(Plata.formato(t.precio), style = MaterialTheme.typography.titleMedium, color = Colores.Primario)
                }
            }
        }
        if (d.alergenos.isNotEmpty()) Text("Contiene: " + d.alergenos.joinToString(", ") { it.nombre.lowercase() },
            style = MaterialTheme.typography.bodyMedium, color = Colores.Error)
        d.resenas?.takeIf { it.total > 0 }?.let {
            Text("%.1f estrellas con %d %s".format(java.util.Locale.forLanguageTag("es-CL"), it.promedio, it.total, if (it.total == 1) "reseña" else "reseñas"),
                style = MaterialTheme.typography.bodySmall, color = Colores.TextoSuave)
        }
    }
}
