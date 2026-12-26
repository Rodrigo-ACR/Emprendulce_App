package cl.emprendulce.app.ui.pantallas.merma

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cl.emprendulce.app.R
import cl.emprendulce.app.datos.modelos.PackMerma
import cl.emprendulce.app.datos.modelos.ProductoMerma
import cl.emprendulce.app.ui.componentes.BotonPrincipal
import cl.emprendulce.app.ui.componentes.BotonSecundario
import cl.emprendulce.app.ui.componentes.Contador
import cl.emprendulce.app.ui.componentes.ImagenProducto
import cl.emprendulce.app.ui.componentes.Insignia
import cl.emprendulce.app.ui.componentes.MensajeError
import cl.emprendulce.app.ui.componentes.Tarjeta
import cl.emprendulce.app.ui.tema.Colores
import cl.emprendulce.app.ui.tema.Fuentes
import cl.emprendulce.app.util.Fechas
import cl.emprendulce.app.util.Plata

/** Merma Cero (boceto 11): conecta el ViewModel con la pantalla y carga al entrar. */
@Composable
fun PantallaMerma(vm: MermaViewModel, alVolver: () -> Unit) {
    val estado by vm.estado.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { vm.cargar() }
    BackHandler(onBack = alVolver)
    MermaSinEstado(estado, alVolver, vm::cargar, vm::cambiarSobra, vm::cambiarPacks, vm::cambiarPrecio, vm::cambiarRetiro, vm::publicar, vm::retirar, vm::avisoVisto)
}

/**
 * Lo que se dibuja: qué sobró hoy, cómo queda el pack (precio sugerido por el servidor),
 * cuántos packs, hasta qué hora se retiran y los packs de los últimos días.
 */
@Composable
fun MermaSinEstado(
    estado: EstadoMerma,
    alVolver: () -> Unit,
    alRecargar: () -> Unit,
    alCambiarSobra: (String, Int) -> Unit,
    alCambiarPacks: (Int) -> Unit,
    alCambiarPrecio: (Int?) -> Unit,
    alCambiarRetiro: (String) -> Unit,
    alPublicar: () -> Unit,
    alRetirar: (String) -> Unit,
    alAvisoVisto: () -> Unit,
) {
    val avisos = remember { SnackbarHostState() }
    LaunchedEffect(estado.aviso) { estado.aviso?.let { avisos.showSnackbar(it); alAvisoVisto() } }
    val hoy = estado.hoy

    Box(Modifier.fillMaxSize().background(Colores.Fondo).safeDrawingPadding()) {
        Column(Modifier.fillMaxSize()) {
            // 1. Volver, título y kilos salvados
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)) {
                IconButton(
                    onClick = alVolver,
                    modifier = Modifier.size(44.dp).background(Colores.Blanco, RoundedCornerShape(12.dp)).border(1.dp, Colores.Borde, RoundedCornerShape(12.dp)),
                ) { Icon(painterResource(R.drawable.linea_volver), contentDescription = "Volver", tint = Colores.Texto) }
                Spacer(Modifier.width(12.dp))
                Text("Merma Cero", style = MaterialTheme.typography.headlineSmall, color = Colores.Texto, modifier = Modifier.weight(1f).semantics { heading() })
                if (hoy != null) Insignia("${formatoKg(hoy.kgSalvados)} kg salvados", Colores.SecundarioFondo, Colores.Texto)
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 18.dp).padding(bottom = 16.dp),
            ) {
                when {
                    hoy == null && estado.cargando -> repeat(3) { Box(Modifier.fillMaxWidth().height(120.dp).background(Colores.Borde.copy(alpha = 0.45f), RoundedCornerShape(20.dp))) }
                    hoy == null -> {
                        MensajeError(estado.error ?: "No pudimos cargar Merma Cero.")
                        BotonPrincipal("Reintentar", alRecargar)
                    }
                    else -> {
                        // 2. ¿Qué te sobró hoy?
                        Tarjeta(Modifier.fillMaxWidth()) {
                            Text("¿Qué te sobró hoy?", style = MaterialTheme.typography.titleMedium, color = Colores.Texto)
                            Spacer(Modifier.height(6.dp))
                            if (hoy.productos.isEmpty()) {
                                Text("Todavía no tienes productos con precio en tu tienda.", style = MaterialTheme.typography.bodySmall, color = Colores.TextoSuave)
                            }
                            hoy.productos.forEachIndexed { i, p ->
                                if (i > 0) HorizontalDivider(color = Colores.Borde)
                                FilaSobra(p, estado.sobras[p.productoId] ?: 0) { alCambiarSobra(p.productoId, it) }
                            }
                        }

                        // 3. Así queda tu pack
                        if (estado.totalSobras > 0) {
                            Text("Así queda tu pack", style = MaterialTheme.typography.titleLarge, color = Colores.Texto)
                            ArmadoPack(estado, hoy.nivel, alCambiarPacks, alCambiarPrecio, alCambiarRetiro)
                        }

                        // 4. Packs de los últimos días
                        if (hoy.packs.isNotEmpty()) {
                            Text("Tus packs", style = MaterialTheme.typography.titleLarge, color = Colores.Texto)
                            hoy.packs.forEach { FilaPack(it) { alRetirar(it.id) } }
                        }
                    }
                }
            }

            // 5. Publicar (fijo abajo)
            if (estado.vista != null && estado.totalSobras > 0) {
                val n = estado.packs
                BotonPrincipal(
                    "Publicar $n ${if (n == 1) "pack" else "packs"}",
                    alPublicar,
                    cargando = estado.publicando,
                    activo = !estado.calculando,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                )
            }
        }
        SnackbarHost(avisos, Modifier.align(Alignment.BottomCenter).padding(bottom = 80.dp))
    }
}

/** Una fila de "¿Qué te sobró hoy?": foto o ícono, nombre, cuánto se horneó y el contador. */
@Composable
private fun FilaSobra(p: ProductoMerma, cantidad: Int, alCambiar: (Int) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 8.dp)) {
        ImagenProducto(p.foto, p.icono, tam = 46.dp)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(p.nombre, style = MaterialTheme.typography.titleMedium, color = Colores.Texto)
            Text(
                if (p.horneadosHoy > 0) "Horneaste ${p.horneadosHoy} hoy" else Plata.formato(p.precio),
                style = MaterialTheme.typography.bodySmall,
                color = Colores.TextoSuave,
            )
        }
        Contador(cantidad, alCambiar, p.nombre)
    }
}

/** La tarjeta chocolate con el pack, el precio, cuántos packs y la hora de retiro. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ArmadoPack(
    estado: EstadoMerma,
    nivel: String?,
    alCambiarPacks: (Int) -> Unit,
    alCambiarPrecio: (Int?) -> Unit,
    alCambiarRetiro: (String) -> Unit,
) {
    val v = estado.vista
    val colorNivel = when (nivel) { "oro" -> Colores.Oro; "plata" -> Colores.Plata; "bronce" -> Colores.Bronce; else -> Colores.DoradoClaro }

    // Tarjeta del pack (como la ve la clienta en la web)
    Column(
        Modifier.fillMaxWidth()
            .background(Color(0xFF5A3A2E), RoundedCornerShape(20.dp))
            .border(2.dp, colorNivel, RoundedCornerShape(20.dp))
            .padding(18.dp),
    ) {
        if (nivel != null) {
            Text("MERMA ${nivel.uppercase()}", style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 1.5.sp), color = colorNivel)
            Spacer(Modifier.height(6.dp))
        }
        Text("Pack sorpresa dulce", style = TextStyle(fontFamily = Fuentes.Titulos, fontWeight = FontWeight.Bold, fontSize = 24.sp), color = Colores.Fondo)
        Spacer(Modifier.height(4.dp))
        when {
            estado.errorVista != null -> Text(estado.errorVista, style = MaterialTheme.typography.bodyMedium, color = Colores.DoradoClaro)
            v == null -> Text("Calculando...", style = MaterialTheme.typography.bodyMedium, color = Colores.Borde)
            else -> {
                Text(v.descripcion, style = MaterialTheme.typography.bodyMedium, color = Colores.Borde)
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(Plata.formato(v.precioOriginal), style = MaterialTheme.typography.bodyLarge.copy(textDecoration = TextDecoration.LineThrough), color = Colores.Borde)
                    Spacer(Modifier.width(12.dp))
                    val precio = estado.precioFinal ?: v.precioSugerido
                    Text(Plata.formato(precio), style = TextStyle(fontFamily = Fuentes.Botones, fontWeight = FontWeight.Bold, fontSize = 30.sp), color = Colores.Acento)
                    Spacer(Modifier.width(12.dp))
                    val descuento = Math.round(100.0 - precio * 100.0 / v.precioOriginal.coerceAtLeast(1)).toInt()
                    Insignia("-$descuento %", Colores.Acento, Colores.Texto)
                }
                if (v.fueraDelReparto.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Text("No alcanza para repartir: ${v.fueraDelReparto.joinToString()}", style = MaterialTheme.typography.bodySmall, color = Colores.Borde)
                }
            }
        }
    }

    // Ajustes: cuántos packs, precio y retiro
    Tarjeta(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("¿Cuántos packs?", style = MaterialTheme.typography.titleMedium, color = Colores.Texto)
                Text("Lo que sobró se reparte en partes iguales", style = MaterialTheme.typography.bodySmall, color = Colores.TextoSuave)
            }
            Contador(estado.packs, alCambiarPacks, "packs", minimo = 1, maximo = 20)
        }
        if (v != null) {
            HorizontalDivider(color = Colores.Borde, modifier = Modifier.padding(vertical = 10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Precio por pack", style = MaterialTheme.typography.titleMedium, color = Colores.Texto)
                    Text("Sugerido: ${Plata.formato(v.precioSugerido)} (${v.descuentoSugerido} % menos)", style = MaterialTheme.typography.bodySmall, color = Colores.TextoSuave)
                }
                // Sube o baja de a $500, entre $490 y el máximo con 20 % de descuento (lo mismo que revisa el servidor)
                val actual = estado.precioFinal ?: v.precioSugerido
                val maximo = (v.precioOriginal * 0.8).toInt()
                Contador(actual, { alCambiarPrecio(it) }, "precio", minimo = minOf(490, actual), maximo = maxOf(maximo, actual), paso = 500, formato = Plata::formato)
            }
        }
        HorizontalDivider(color = Colores.Borde, modifier = Modifier.padding(vertical = 10.dp))
        Text("Retiro hoy hasta", style = MaterialTheme.typography.titleMedium, color = Colores.Texto)
        Spacer(Modifier.height(8.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HORAS_RETIRO.forEach { h ->
                val activa = h == estado.retiroHasta
                Text(
                    h,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (activa) Colores.Blanco else Colores.Texto,
                    modifier = Modifier
                        .background(if (activa) Colores.Primario else Colores.Blanco, CircleShape)
                        .border(1.dp, if (activa) Colores.Primario else Colores.Borde, CircleShape)
                        .selectable(selected = activa, role = Role.RadioButton) { alCambiarRetiro(h) }
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                )
            }
        }
    }
}

/** Un pack publicado: qué lleva, precio, vendidos y, si sigue a la venta, el botón para sacarlo. */
@Composable
private fun FilaPack(p: PackMerma, alRetirar: () -> Unit) {
    Tarjeta(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(p.descripcion ?: p.titulo, style = MaterialTheme.typography.titleMedium, color = Colores.Texto)
                Text(
                    "${Plata.formato(p.precio)} cada uno" + (p.retiroHasta?.let { ", retiro hasta ${Fechas.hora(it)}" } ?: ""),
                    style = MaterialTheme.typography.bodySmall,
                    color = Colores.TextoSuave,
                )
            }
            if (p.vigente) Insignia("A la venta", Colores.ExitoFondo, Colores.Exito) else Insignia("Cerrado", Colores.Borde, Colores.TextoSuave)
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Vendidos ${p.vendidos} de ${p.cantidad}" + if (p.vigente) ", quedan ${p.disponibles}" else "",
                style = MaterialTheme.typography.bodyMedium,
                color = Colores.Texto,
                modifier = Modifier.weight(1f),
            )
            if (p.vigente) BotonSecundario("Sacar de la venta", alRetirar, color = Colores.Error)
        }
    }
}

/** "38" o "2,5" (kilos con una decimal solo si hace falta). */
private fun formatoKg(kg: Double): String =
    if (kg == Math.rint(kg)) kg.toLong().toString() else String.format(java.util.Locale.forLanguageTag("es-CL"), "%.1f", kg)
