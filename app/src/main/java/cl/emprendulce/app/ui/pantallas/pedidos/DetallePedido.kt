package cl.emprendulce.app.ui.pantallas.pedidos

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cl.emprendulce.app.R
import cl.emprendulce.app.datos.modelos.PedidoPanel
import cl.emprendulce.app.ui.componentes.Avatar
import cl.emprendulce.app.ui.componentes.BotonPrincipal
import cl.emprendulce.app.ui.componentes.BotonSecundario
import cl.emprendulce.app.ui.componentes.Insignia
import cl.emprendulce.app.ui.componentes.Tarjeta
import cl.emprendulce.app.ui.tema.Colores
import cl.emprendulce.app.ui.tema.Fuentes
import cl.emprendulce.app.util.Fechas
import cl.emprendulce.app.util.Plata

/**
 * Detalle del pedido (boceto 06): clienta, entrega, productos con lo que pidió escribir,
 * aviso de alergia, nota y las cuentas claras (total, comisión y lo que recibe la pastelería).
 * Abajo quedan fijos los botones del paso que sigue.
 */
@Composable
fun DetallePedido(p: PedidoPanel, moviendo: Boolean, alVolver: () -> Unit, alAvanzar: () -> Unit, alRechazar: () -> Unit) {
    val visible = estadoVisible(p.estado)
    val paso = siguientePaso(p)

    Column(Modifier.fillMaxSize().background(Colores.Fondo).safeDrawingPadding()) {
        // 1. Volver, código y estado
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)) {
            IconButton(
                onClick = alVolver,
                modifier = Modifier.size(44.dp).background(Colores.Blanco, RoundedCornerShape(12.dp)).border(1.dp, Colores.Borde, RoundedCornerShape(12.dp)),
            ) { Icon(painterResource(R.drawable.linea_volver), contentDescription = "Volver a pedidos", tint = Colores.Texto) }
            Spacer(Modifier.width(12.dp))
            Text("#${p.codigo}", style = MaterialTheme.typography.headlineSmall, color = Colores.Texto, modifier = Modifier.weight(1f).semantics { heading() })
            Insignia(visible.texto, visible.fondo, visible.color)
        }

        // 2. Contenido que se desplaza
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 18.dp).padding(bottom = 16.dp),
        ) {
            // Clienta
            Tarjeta(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Avatar(p.clientaAvatar, p.clientaColores, tam = 52.dp)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(p.clienta, style = MaterialTheme.typography.titleLarge, color = Colores.Texto)
                        Text(
                            if (p.pedidosContigo <= 1) "Primer pedido contigo" else "${p.pedidosContigo} pedidos contigo",
                            style = MaterialTheme.typography.bodySmall,
                            color = Colores.TextoSuave,
                        )
                    }
                }
            }

            // Entrega y pago
            Tarjeta(Modifier.fillMaxWidth()) {
                FilaDato(
                    icono = if (p.esDespacho) R.drawable.linea_despacho else R.drawable.linea_retiro,
                    texto = if (p.esDespacho) "Despacho a domicilio" else "Retiro en tienda",
                    valor = p.entregaProgramada?.let { Fechas.diaYHora(it) } ?: "",
                )
                p.direccion?.let {
                    Spacer(Modifier.height(4.dp))
                    Text(it, style = MaterialTheme.typography.bodyMedium, color = Colores.Texto, modifier = Modifier.padding(start = 30.dp))
                }
                HorizontalDivider(color = Colores.Borde, modifier = Modifier.padding(vertical = 10.dp))
                val pagado = p.estado != "cancelado"
                FilaDato(R.drawable.linea_reloj, "Pago", if (pagado) "Pagado" else "Devuelto a la clienta", if (pagado) Colores.Exito else Colores.Error)
                if (p.estado == "pagado" && p.aceptarAntes != null) {
                    Spacer(Modifier.height(6.dp))
                    Text("Acepta antes de las ${Fechas.hora(p.aceptarAntes)}; si no, se cancela solo y se devuelve la plata.", style = MaterialTheme.typography.bodySmall, color = Colores.Primario)
                }
            }

            // Productos, lo que pidió escribir, alergia y nota
            Tarjeta(Modifier.fillMaxWidth()) {
                Text("Productos", style = MaterialTheme.typography.titleMedium, color = Colores.Texto)
                Spacer(Modifier.height(8.dp))
                p.items.forEachIndexed { i, item ->
                    if (i > 0) Spacer(Modifier.height(10.dp))
                    Row {
                        Text("${item.cantidad} ${item.nombre}", style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold), color = Colores.Texto, modifier = Modifier.weight(1f))
                        Text(Plata.formato(item.precioUnitario * item.cantidad), style = MaterialTheme.typography.bodyMedium, color = Colores.TextoSuave)
                    }
                    if (!item.texto.isNullOrBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Personalizacion(item.texto)
                    }
                }
                if (!p.alergiaAvisada.isNullOrBlank()) {
                    Spacer(Modifier.height(12.dp))
                    Aviso(buildAnnotatedString {
                        append("La clienta avisó: ")
                        withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) { append("alergia a ${p.alergiaAvisada}") }
                        append(". Usa utensilios limpios.")
                    })
                }
                if (!p.nota.isNullOrBlank()) {
                    Spacer(Modifier.height(10.dp))
                    Text("Nota de la clienta", style = MaterialTheme.typography.labelMedium, color = Colores.TextoSuave)
                    Text(p.nota, style = MaterialTheme.typography.bodyMedium, color = Colores.Texto)
                }
            }

            // Motivo del rechazo
            if (p.estado == "cancelado" && !p.motivoRechazo.isNullOrBlank()) {
                Tarjeta(Modifier.fillMaxWidth(), fondo = Colores.ErrorFondo, borde = Colores.ErrorFondo) {
                    Text("Lo rechazaste", style = MaterialTheme.typography.titleMedium, color = Colores.Error)
                    Text(p.motivoRechazo, style = MaterialTheme.typography.bodyMedium, color = Colores.Texto)
                }
            }

            // Cuentas claras
            Tarjeta(Modifier.fillMaxWidth()) {
                Text("Cuentas claras", style = MaterialTheme.typography.titleMedium, color = Colores.Texto)
                Spacer(Modifier.height(6.dp))
                FilaMonto("Productos", Plata.formato(p.subtotal))
                if (p.despacho > 0) FilaMonto("Despacho", Plata.formato(p.despacho))
                FilaMonto("Total pagado por la clienta", Plata.formato(p.total), negrita = true)
                HorizontalDivider(color = Colores.Borde, modifier = Modifier.padding(vertical = 6.dp))
                FilaMonto(porcentajeComision(p), Plata.formato(-p.comision))
                FilaMonto("Tu ganancia", Plata.formato(p.ganancia), negrita = true, color = Colores.Exito)
            }
        }

        // 3. Botones fijos abajo (Rechazar solo en pedidos nuevos)
        if (paso != null) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth().background(Colores.Fondo).padding(horizontal = 18.dp, vertical = 12.dp),
            ) {
                if (p.estado == "pagado") BotonSecundario("Rechazar", alRechazar, Modifier.weight(1f).height(54.dp), activo = !moviendo)
                BotonPrincipal(if (p.estado == "pagado") "Aceptar pedido" else paso.boton, alAvanzar, Modifier.weight(1f), cargando = moviendo)
            }
        }
    }
}

/** Una fila con ícono, texto a la izquierda y valor a la derecha (por ejemplo "Retiro en tienda ... Sáb 11:00"). */
@Composable
private fun FilaDato(icono: Int, texto: String, valor: String, colorValor: Color = Colores.Texto) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(painterResource(icono), contentDescription = null, tint = Colores.CafeClaro, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(10.dp))
        Text(texto, style = MaterialTheme.typography.bodyMedium, color = Colores.Texto, modifier = Modifier.weight(1f))
        Text(valor, style = MaterialTheme.typography.labelMedium, color = colorValor)
    }
}

/** Una fila de las cuentas claras. */
@Composable
private fun FilaMonto(texto: String, monto: String, negrita: Boolean = false, color: Color = Colores.Texto) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Text(texto, style = MaterialTheme.typography.bodyMedium, color = Colores.Texto, modifier = Modifier.weight(1f))
        Text(monto, style = if (negrita) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium, color = color)
    }
}

/** Lo que la clienta pidió escribir o decorar, en letra a mano con una línea frutilla al lado. */
@Composable
private fun Personalizacion(texto: String) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(Colores.Papel, RoundedCornerShape(12.dp))
            .border(1.dp, Colores.PapelBorde, RoundedCornerShape(12.dp)),
    ) {
        Box(Modifier.width(3.dp).height(48.dp).background(Colores.Primario.copy(alpha = 0.6f)))
        Text(
            texto,
            style = TextStyle(fontFamily = Fuentes.Mano, fontSize = 21.sp, lineHeight = 26.sp),
            color = Colores.Texto,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
        )
    }
}

/** Caja amarilla de aviso con la campana (alergias). */
@Composable
private fun Aviso(texto: androidx.compose.ui.text.AnnotatedString) {
    Row(
        verticalAlignment = Alignment.Top,
        modifier = Modifier.fillMaxWidth().background(Colores.AvisoFondo, RoundedCornerShape(12.dp)).padding(12.dp),
    ) {
        androidx.compose.foundation.Image(painterResource(R.drawable.ic_campana), contentDescription = null, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(10.dp))
        Text(texto, style = MaterialTheme.typography.bodyMedium, color = Colores.Texto)
    }
}

/** "Comisión Emprendulce, 10 %" calculada con los montos del pedido (sin inventar el porcentaje). */
private fun porcentajeComision(p: PedidoPanel): String {
    if (p.subtotal <= 0 || p.comision <= 0) return "Comisión Emprendulce"
    val pct = Math.round(p.comision * 100.0 / p.subtotal)
    return "Comisión Emprendulce, $pct %"
}
