package cl.emprendulce.app.ui.pantallas.ganancias

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cl.emprendulce.app.R
import cl.emprendulce.app.datos.modelos.ResumenGanancias
import cl.emprendulce.app.ui.componentes.BotonPrincipal
import cl.emprendulce.app.ui.componentes.ImagenProducto
import cl.emprendulce.app.ui.componentes.MensajeError
import cl.emprendulce.app.ui.componentes.Tarjeta
import cl.emprendulce.app.ui.tema.Colores
import cl.emprendulce.app.util.Plata

/** Ganancias (boceto 12): conecta el ViewModel con la pantalla y carga al entrar. */
@Composable
fun PantallaGanancias(vm: GananciasViewModel, alVolver: () -> Unit) {
    val estado by vm.estado.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { vm.cargar() }
    BackHandler(onBack = alVolver)
    GananciasSinEstado(estado, alVolver, alElegirMes = { vm.cargar(it) }, alRecargar = { vm.cargar() })
}

/**
 * Lo que se dibuja: pestañas de meses, ventas y comisión, lo que recibe la pastelería y el próximo pago,
 * ventas por semana, el producto más rentable y Merma Cero del mes.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GananciasSinEstado(estado: EstadoGanancias, alVolver: () -> Unit, alElegirMes: (String) -> Unit, alRecargar: () -> Unit) {
    val r = estado.resumen
    Column(Modifier.fillMaxSize().background(Colores.Fondo).safeDrawingPadding()) {
        // 1. Volver y título
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)) {
            IconButton(
                onClick = alVolver,
                modifier = Modifier.size(44.dp).background(Colores.Blanco, RoundedCornerShape(12.dp)).border(1.dp, Colores.Borde, RoundedCornerShape(12.dp)),
            ) { Icon(painterResource(R.drawable.linea_volver), contentDescription = "Volver", tint = Colores.Texto) }
            Spacer(Modifier.width(12.dp))
            Text("Ganancias", style = MaterialTheme.typography.headlineSmall, color = Colores.Texto, modifier = Modifier.semantics { heading() })
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 18.dp).padding(bottom = 24.dp),
        ) {
            // 2. Pestañas de meses
            if (r != null) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    r.meses.forEach { m ->
                        val activo = m.mes == estado.mes
                        Text(
                            m.nombre,
                            style = MaterialTheme.typography.titleMedium,
                            color = if (activo) Colores.Blanco else Colores.Texto,
                            modifier = Modifier
                                .background(if (activo) Colores.Primario else Colores.Blanco, CircleShape)
                                .border(1.dp, if (activo) Colores.Primario else Colores.Borde, CircleShape)
                                .selectable(selected = activo, role = Role.Tab) { if (!activo) alElegirMes(m.mes) }
                                .padding(horizontal = 14.dp, vertical = 7.dp),
                        )
                    }
                }
            }
            when {
                r == null && estado.cargando -> repeat(3) { Box(Modifier.fillMaxWidth().height(110.dp).background(Colores.Borde.copy(alpha = 0.45f), RoundedCornerShape(20.dp))) }
                r == null -> {
                    MensajeError(estado.error ?: "No pudimos cargar tus ganancias.")
                    BotonPrincipal("Reintentar", alRecargar)
                }
                else -> {
                    estado.error?.let { MensajeError(it) }
                    Contenido(r)
                }
            }
        }
    }
}

/** Las tarjetas del mes. */
@Composable
private fun Contenido(r: ResumenGanancias) {
    // Ventas y comisión
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Tarjeta(Modifier.weight(1f).fillMaxHeight()) {
            Text("Ventas del mes", style = MaterialTheme.typography.bodySmall, color = Colores.TextoSuave)
            Text(Plata.formato(r.ventas), style = MaterialTheme.typography.titleLarge, color = Colores.Texto)
            val v = r.variacion
            Text(
                when {
                    v == null -> if (r.pedidos == 1) "1 pedido" else "${r.pedidos} pedidos"
                    v >= 0 -> "+$v % vs mes anterior"
                    else -> "$v % vs mes anterior"
                },
                style = MaterialTheme.typography.labelMedium,
                color = if ((v ?: 0) >= 0) Colores.Exito else Colores.Error,
            )
        }
        Tarjeta(Modifier.weight(1f).fillMaxHeight()) {
            Text(if (r.porcentajeComision > 0) "Comisión ${r.porcentajeComision} %" else "Comisión", style = MaterialTheme.typography.bodySmall, color = Colores.TextoSuave)
            Text(Plata.formato(r.comision), style = MaterialTheme.typography.titleLarge, color = Colores.Texto)
            Text("Ya descontada", style = MaterialTheme.typography.labelMedium, color = Colores.Exito)
        }
    }

    // Lo que recibe la pastelería
    Column(
        Modifier.fillMaxWidth()
            .background(Colores.SecundarioFondo, RoundedCornerShape(20.dp))
            .border(1.dp, Colores.Secundario, RoundedCornerShape(20.dp))
            .padding(18.dp),
    ) {
        Text("Tu ganancia del mes", style = MaterialTheme.typography.titleMedium, color = Color(0xFF2F6B58))
        Text(Plata.formato(r.recibes), style = MaterialTheme.typography.displaySmall, color = Colores.Texto)
        if (r.despacho > 0) {
            Text("${Plata.formato(r.ganancia)} de productos + ${Plata.formato(r.despacho)} de despachos", style = MaterialTheme.typography.bodySmall, color = Colores.Texto)
        }
        r.proximoPago?.let {
            Spacer(Modifier.height(4.dp))
            Text("Próximo pago: ${it.texto}", style = MaterialTheme.typography.labelMedium, color = Color(0xFF2F6B58))
        }
    }

    // Ventas por semana
    Tarjeta(Modifier.fillMaxWidth()) {
        Text("Ventas por semana", style = MaterialTheme.typography.titleMedium, color = Colores.Texto)
        Spacer(Modifier.height(12.dp))
        val maximo = (r.semanas.maxOfOrNull { it.ventas } ?: 0L).coerceAtLeast(1L)
        val masAlta = r.semanas.indexOfFirst { it.ventas == maximo && it.ventas > 0 }
        Row(
            Modifier.fillMaxWidth().height(150.dp).semantics { contentDescription = r.semanas.joinToString { "${it.etiqueta}: ${Plata.formato(it.ventas)}" } },
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            r.semanas.forEachIndexed { i, s ->
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(if (s.ventas > 0) Plata.corto(s.ventas) else "", style = MaterialTheme.typography.labelMedium, color = Colores.Texto)
                    Spacer(Modifier.height(4.dp))
                    // La semana más alta va en chocolate; las demás en frutilla
                    val pincel = if (i == masAlta) Brush.verticalGradient(listOf(Color(0xFF5A3A2E), Color(0xFF9C6750)))
                    else Brush.verticalGradient(listOf(Colores.Primario, Colores.Primario.copy(alpha = 0.55f)))
                    Box(
                        Modifier.fillMaxWidth()
                            .height((110f * s.ventas / maximo).coerceAtLeast(4f).dp)
                            .background(pincel, RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp)),
                    )
                }
            }
        }
        HorizontalDivider(color = Colores.Borde, modifier = Modifier.padding(top = 2.dp))
        Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            r.semanas.forEach { Text(it.etiqueta, style = MaterialTheme.typography.bodySmall, color = Colores.TextoSuave, textAlign = TextAlign.Center, modifier = Modifier.weight(1f)) }
        }
    }

    // Producto más rentable
    r.masRentable?.let { m ->
        Tarjeta(Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ImagenProducto(m.foto, m.icono, tam = 60.dp)
                Spacer(Modifier.width(14.dp))
                Column {
                    Text("Tu producto más rentable", style = MaterialTheme.typography.bodySmall, color = Colores.TextoSuave)
                    Text(m.nombre, style = MaterialTheme.typography.titleLarge, color = Colores.Texto)
                    Text("${m.porcentaje} % de tus ventas", style = MaterialTheme.typography.bodySmall, color = Colores.Texto)
                }
            }
        }
    }

    // Merma Cero del mes
    if (r.merma.packsVendidos > 0 || r.merma.kgSalvados > 0) {
        Tarjeta(Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                // La hojita de la web (svg-categorias/hoja.svg) sobre menta
                ImagenProducto(null, "hoja", tam = 52.dp, fondo = Colores.SecundarioFondo, modifier = Modifier.clip(CircleShape))
                Spacer(Modifier.width(14.dp))
                Column {
                    Text("${kg(r.merma.kgSalvados)} kg de comida salvada", style = MaterialTheme.typography.titleMedium, color = Colores.Texto)
                    Text(
                        "${r.merma.packsVendidos} ${if (r.merma.packsVendidos == 1) "pack vendido" else "packs vendidos"} por ${Plata.formato(r.merma.ventasPacks)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Colores.TextoSuave,
                    )
                }
            }
        }
    }

    // Mes sin ventas
    if (r.pedidos == 0) {
        Text("Este mes todavía no tienes ventas.", style = MaterialTheme.typography.bodyMedium, color = Colores.TextoSuave, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
    }
}

/** "38" o "2,5" kilos. */
private fun kg(v: Double): String = if (v == Math.rint(v)) v.toLong().toString() else String.format(java.util.Locale.forLanguageTag("es-CL"), "%.1f", v)
