package cl.emprendulce.app.ui.pantallas.inicio

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.emprendulce.app.R
import cl.emprendulce.app.datos.modelos.Proxima
import cl.emprendulce.app.datos.modelos.Resumen
import cl.emprendulce.app.datos.modelos.UsuarioVista
import cl.emprendulce.app.datos.pedidos.RepositorioPedidos
import cl.emprendulce.app.ui.componentes.Avatar
import cl.emprendulce.app.ui.componentes.BotonPrincipal
import cl.emprendulce.app.ui.componentes.BotonTexto
import cl.emprendulce.app.ui.componentes.Insignia
import cl.emprendulce.app.ui.componentes.MensajeError
import cl.emprendulce.app.ui.componentes.Tarjeta
import cl.emprendulce.app.ui.pantallas.pedidos.estadoVisible
import cl.emprendulce.app.ui.tema.Colores
import cl.emprendulce.app.util.Fechas

/**
 * Inicio del día (boceto 04): saludo, cómo van los pedidos ahora, lo más pedido y las próximas entregas.
 * Se recarga tirando la pantalla hacia abajo.
 * (Ventas, insumos bajos y las recomendaciones de Miga se agregan cuando existan Ganancias, Inventario y Producción.)
 */
@Composable
fun PantallaInicio(usuario: UsuarioVista, pedidos: RepositorioPedidos, alVerPedidos: () -> Unit, alAbrirPedido: (String) -> Unit) {
    val vm: InicioViewModel = viewModel { InicioViewModel(pedidos) }
    val estado by vm.estado.collectAsStateWithLifecycle()
    // Cada vez que se vuelve a Inicio se recarga (así se ven al tiro los pedidos que se movieron en Pedidos)
    LaunchedEffect(Unit) { vm.cargar() }
    InicioSinEstado(usuario, estado, alRecargar = vm::cargar, alVerPedidos = alVerPedidos, alAbrirPedido = alAbrirPedido)
}

/** Lo que se dibuja en Inicio a partir del estado (separado del ViewModel para poder probarlo con datos de ejemplo). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InicioSinEstado(
    usuario: UsuarioVista,
    estado: EstadoInicio,
    alRecargar: () -> Unit,
    alVerPedidos: () -> Unit,
    alAbrirPedido: (String) -> Unit = {},
) {
    PullToRefreshBox(
        isRefreshing = estado.cargando && estado.resumen != null,
        onRefresh = alRecargar,
        modifier = Modifier.fillMaxSize().safeDrawingPadding(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
                .padding(top = 12.dp, bottom = 110.dp),
        ) {
            Encabezado(usuario)
            Spacer(Modifier.height(18.dp))

            val resumen = estado.resumen
            when {
                // Primera carga: cajas grises mientras llegan los datos
                resumen == null && estado.cargando -> Esqueleto()
                // Falló la primera carga: mensaje y botón para reintentar
                resumen == null -> {
                    MensajeError(estado.error ?: "No pudimos cargar el resumen.")
                    Spacer(Modifier.height(14.dp))
                    BotonPrincipal("Reintentar", alRecargar)
                }
                else -> {
                    estado.error?.let { MensajeError(it); Spacer(Modifier.height(12.dp)) }
                    Contenido(resumen, alVerPedidos, alAbrirPedido)
                }
            }
        }
    }
}

/** Avatar, fecha de hoy y saludo. */
@Composable
private fun Encabezado(usuario: UsuarioVista) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Avatar(usuario.avatarNombre, usuario.avatarColores, tam = 52.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(Fechas.hoyLargo(), style = MaterialTheme.typography.bodySmall, color = Colores.TextoSuave)
            Text(
                "Hola, ${usuario.primerNombre}",
                style = MaterialTheme.typography.headlineSmall,
                color = Colores.Texto,
                modifier = Modifier.semantics { heading() },
            )
        }
    }
}

/** Las tarjetas con números, lo más pedido y las próximas entregas. */
@Composable
private fun Contenido(r: Resumen, alVerPedidos: () -> Unit, alAbrirPedido: (String) -> Unit) {
    val a = r.ahora

    // 1. Por aceptar: destacada en frutilla si hay pedidos esperando
    if (a.porAceptar > 0) {
        Tarjeta(Modifier.fillMaxWidth(), fondo = Colores.Portada, borde = Colores.Primario) {
            Text(
                if (a.porAceptar == 1) "1 pedido nuevo por aceptar" else "${a.porAceptar} pedidos nuevos por aceptar",
                style = MaterialTheme.typography.titleLarge,
                color = Colores.Primario,
            )
            a.aceptarAntes?.let {
                Text("El primero vence a las ${Fechas.hora(it)}", style = MaterialTheme.typography.bodyMedium, color = Colores.Texto)
            }
            Spacer(Modifier.height(8.dp))
            BotonTexto("Ir a pedidos", alVerPedidos)
        }
        Spacer(Modifier.height(12.dp))
    }

    // 2. Números de ahora, en dos columnas
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Numero("Para entregar hoy", a.paraHoy, if (a.porAceptar > 0) "${a.porAceptar} por aceptar" else "Todo aceptado", Modifier.weight(1f).fillMaxHeight())
        Numero("En preparación", a.preparando, when (a.listos) { 0 -> "Ninguno listo aún"; 1 -> "1 listo para entregar"; else -> "${a.listos} listos para entregar" }, Modifier.weight(1f).fillMaxHeight())
    }
    Spacer(Modifier.height(12.dp))

    // 3. Pedidos de la semana (barras simples, sin montos)
    if (r.dias.isNotEmpty()) {
        Semana(r)
        Spacer(Modifier.height(12.dp))
    }

    // 4. Lo más pedido del mes
    if (r.masPedidos.isNotEmpty()) {
        Tarjeta(Modifier.fillMaxWidth()) {
            Text("Lo más pedido del mes", style = MaterialTheme.typography.titleMedium, color = Colores.Texto)
            Spacer(Modifier.height(8.dp))
            r.masPedidos.forEachIndexed { i, p ->
                if (i > 0) HorizontalDivider(color = Colores.Borde, modifier = Modifier.padding(vertical = 6.dp))
                Row {
                    Text("${i + 1}. ${p.nombre}", style = MaterialTheme.typography.bodyMedium, color = Colores.Texto, modifier = Modifier.weight(1f))
                    Text("${p.unidades} u.", style = MaterialTheme.typography.labelMedium, color = Colores.TextoSuave)
                }
            }
        }
        Spacer(Modifier.height(18.dp))
    }

    // 5. Próximas entregas
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("Próximos pedidos", style = MaterialTheme.typography.titleLarge, color = Colores.Texto, modifier = Modifier.weight(1f).semantics { heading() })
        BotonTexto("Ver todos", alVerPedidos)
    }
    Spacer(Modifier.height(6.dp))
    if (r.proximas.isEmpty()) {
        SinPedidos()
    } else {
        r.proximas.forEach { p ->
            FilaProxima(p) { alAbrirPedido(p.codigo) }
            Spacer(Modifier.height(10.dp))
        }
    }
}

/** Una tarjeta con un número grande (por ejemplo "Para entregar hoy: 8"). */
@Composable
private fun Numero(titulo: String, valor: Int, detalle: String, modifier: Modifier) {
    Tarjeta(modifier) {
        Text(titulo, style = MaterialTheme.typography.bodySmall, color = Colores.TextoSuave)
        Text("$valor", style = MaterialTheme.typography.displaySmall, color = Colores.Texto)
        Text(detalle, style = MaterialTheme.typography.labelMedium, color = Colores.Exito)
    }
}

/** Pedidos de los últimos 7 días como barras (el día más alto llena la barra). */
@Composable
private fun Semana(r: Resumen) {
    val maximo = (r.dias.maxOfOrNull { it.pedidos } ?: 0).coerceAtLeast(1)
    val total = r.dias.sumOf { it.pedidos }
    Tarjeta(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text("Últimos 7 días", style = MaterialTheme.typography.titleMedium, color = Colores.Texto, modifier = Modifier.weight(1f))
            Text(if (total == 1) "1 pedido" else "$total pedidos", style = MaterialTheme.typography.labelMedium, color = Colores.TextoSuave)
        }
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth().height(96.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
            r.dias.forEachIndexed { i, d ->
                val hoy = i == r.dias.lastIndex
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                    Text("${d.pedidos}", style = MaterialTheme.typography.bodySmall, color = Colores.TextoSuave)
                    Box(
                        Modifier
                            .width(18.dp)
                            .height((60f * d.pedidos / maximo).coerceAtLeast(4f).dp)
                            .background(if (hoy) Colores.Primario else Colores.Portada, RoundedCornerShape(6.dp)),
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(Fechas.inicialDia(d.dia), style = MaterialTheme.typography.bodySmall, color = if (hoy) Colores.Primario else Colores.TextoSuave)
                }
            }
        }
    }
}

/** Una próxima entrega: clienta, código, cuándo y si es retiro o despacho. */
@Composable
private fun FilaProxima(p: Proxima, alAbrir: () -> Unit) {
    val (texto, fondo, color) = estadoVisible(p.estado)
    Tarjeta(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).clickable(role = Role.Button, onClickLabel = "Ver el pedido", onClick = alAbrir)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(p.clienta, style = MaterialTheme.typography.titleMedium, color = Colores.Texto)
                Text(
                    "#${p.codigo}" + (p.entregaProgramada?.let { ", ${Fechas.diaYHora(it)}" } ?: ""),
                    style = MaterialTheme.typography.bodySmall,
                    color = Colores.TextoSuave,
                )
            }
            Insignia(texto, fondo, color)
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            val despacho = p.tipoEntrega == "despacho"
            Icon(
                painterResource(if (despacho) R.drawable.linea_despacho else R.drawable.linea_retiro),
                contentDescription = null,
                tint = Colores.CafeClaro,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(if (despacho) "Despacho" else "Retiro en tienda", style = MaterialTheme.typography.bodySmall, color = Colores.Texto)
        }
    }
}

/** Cuando no hay entregas pendientes. */
@Composable
private fun SinPedidos() {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp)) {
        Image(painterResource(R.drawable.ic_sin_pedidos), contentDescription = null, modifier = Modifier.size(110.dp))
        Spacer(Modifier.height(10.dp))
        Text("No tienes entregas pendientes", style = MaterialTheme.typography.titleMedium, color = Colores.Texto)
        Text("Cuando llegue un pedido, aparece aquí.", style = MaterialTheme.typography.bodySmall, color = Colores.TextoSuave, textAlign = TextAlign.Center)
    }
}

/** Cajas grises con la forma de la pantalla mientras carga la primera vez. */
@Composable
private fun Esqueleto() {
    val caja = Modifier.background(Colores.Borde.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(caja.weight(1f).height(110.dp))
        Box(caja.weight(1f).height(110.dp))
    }
    Spacer(Modifier.height(12.dp))
    Box(caja.fillMaxWidth().height(150.dp))
    Spacer(Modifier.height(12.dp))
    repeat(2) {
        Box(caja.fillMaxWidth().height(88.dp).border(0.dp, Color.Transparent))
        Spacer(Modifier.height(10.dp))
    }
}
