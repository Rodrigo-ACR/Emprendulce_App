package cl.emprendulce.app.ui.pantallas.pedidos

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cl.emprendulce.app.R
import cl.emprendulce.app.datos.modelos.PedidoPanel
import cl.emprendulce.app.ui.componentes.Avatar
import cl.emprendulce.app.ui.componentes.BotonPrincipal
import cl.emprendulce.app.ui.componentes.BotonSecundario
import cl.emprendulce.app.ui.componentes.Insignia
import cl.emprendulce.app.ui.componentes.MensajeError
import cl.emprendulce.app.ui.tema.Colores
import cl.emprendulce.app.util.Fechas
import cl.emprendulce.app.util.Plata
import kotlinx.coroutines.delay

/**
 * Pedidos (bocetos 05 y 06): pestañas Nuevos, En preparación, Listos y Terminados,
 * y el detalle de cada pedido. Mientras la pantalla está abierta revisa cada 30 segundos si llegó algo nuevo.
 */
@Composable
fun PantallaPedidos(vm: PedidosViewModel) {
    val estado by vm.estado.collectAsStateWithLifecycle()

    // Esta parte recarga al entrar y después cada 30 segundos, solo mientras la app está en pantalla
    // (con la app en segundo plano no gasta internet ni batería)
    val dueno = LocalLifecycleOwner.current
    LaunchedEffect(dueno) {
        dueno.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                vm.cargar(silencioso = vm.estado.value.cargadoUnaVez)
                delay(30_000)
            }
        }
    }

    // El botón atrás cierra el detalle antes de salir de Pedidos
    BackHandler(enabled = estado.abierto != null) { vm.cerrar() }

    PedidosSinEstado(
        estado = estado,
        alRecargar = { vm.cargar() },
        alElegir = vm::elegir,
        alAbrir = vm::abrir,
        alCerrar = vm::cerrar,
        alAvanzar = vm::avanzar,
        alPedirRechazo = vm::pedirRechazo,
        alRechazar = vm::rechazar,
        alAvisoVisto = vm::avisoVisto,
    )
}

/** Lo que se dibuja a partir del estado (separado del ViewModel para poder probarlo con datos de ejemplo). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PedidosSinEstado(
    estado: EstadoPedidos,
    alRecargar: () -> Unit,
    alElegir: (Pestana) -> Unit,
    alAbrir: (String) -> Unit,
    alCerrar: () -> Unit,
    alAvanzar: (PedidoPanel) -> Unit,
    alPedirRechazo: (String?) -> Unit,
    alRechazar: (String, String) -> Unit,
    alAvisoVisto: () -> Unit,
) {
    val avisos = remember { SnackbarHostState() }
    // Esta parte muestra el aviso de abajo ("Pedido aceptado") y lo marca como visto
    LaunchedEffect(estado.aviso) {
        estado.aviso?.let {
            avisos.showSnackbar(it)
            alAvisoVisto()
        }
    }

    Box(Modifier.fillMaxSize()) {
        val abierto = estado.pedidoAbierto
        // Lista o detalle, con un deslizamiento lateral al abrir
        AnimatedContent(
            targetState = abierto?.codigo,
            transitionSpec = {
                if (targetState != null) slideInHorizontally { it } togetherWith slideOutHorizontally { -it / 3 }
                else slideInHorizontally { -it / 3 } togetherWith slideOutHorizontally { it }
            },
            label = "detalle",
        ) { codigo ->
            val pedido = codigo?.let { c -> estado.pedidos.firstOrNull { it.codigo == c } }
            if (pedido != null) {
                DetallePedido(pedido, moviendo = pedido.codigo in estado.moviendo, alVolver = alCerrar, alAvanzar = { alAvanzar(pedido) }, alRechazar = { alPedirRechazo(pedido.codigo) })
            } else {
                PullToRefreshBox(isRefreshing = estado.cargando && estado.cargadoUnaVez, onRefresh = alRecargar, modifier = Modifier.fillMaxSize().safeDrawingPadding()) {
                    Lista(estado, alRecargar, alElegir, alAbrir, alAvanzar, alPedirRechazo)
                }
            }
        }

        // Hoja para rechazar con motivo
        estado.rechazando?.let { codigo ->
            estado.pedidos.firstOrNull { it.codigo == codigo }?.let { p ->
                HojaRechazo(p, alCancelar = { alPedirRechazo(null) }, alConfirmar = { motivo -> alRechazar(codigo, motivo) })
            }
        }

        SnackbarHost(avisos, Modifier.align(Alignment.BottomCenter).padding(bottom = 96.dp).safeDrawingPadding())
    }
}

/** Título, pestañas y las tarjetas de la pestaña elegida. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Lista(
    estado: EstadoPedidos,
    alRecargar: () -> Unit,
    alElegir: (Pestana) -> Unit,
    alAbrir: (String) -> Unit,
    alAvanzar: (PedidoPanel) -> Unit,
    alPedirRechazo: (String?) -> Unit,
) {
    LazyColumn(
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        // 1. Título y pestañas
        item {
            Text("Pedidos", style = MaterialTheme.typography.displaySmall, color = Colores.Texto, modifier = Modifier.semantics { heading() })
            Spacer(Modifier.height(12.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Pestana.entries.forEach { p -> ChipPestana(p, estado.cuantos(p), p == estado.pestana) { alElegir(p) } }
            }
        }

        // 2. Estados de carga, error y vacío
        when {
            !estado.cargadoUnaVez && estado.cargando -> items(3) {
                Box(Modifier.fillMaxWidth().height(150.dp).background(Colores.Borde.copy(alpha = 0.45f), RoundedCornerShape(20.dp)))
            }
            !estado.cargadoUnaVez && estado.error != null -> item {
                MensajeError(estado.error)
                Spacer(Modifier.height(12.dp))
                BotonPrincipal("Reintentar", alRecargar)
            }
            estado.deLaPestana.isEmpty() -> item { Vacio(estado.pestana) }
            else -> {
                estado.error?.let { e -> item { MensajeError(e) } }
                items(estado.deLaPestana, key = { it.codigo }) { p ->
                    TarjetaPedido(
                        p,
                        moviendo = p.codigo in estado.moviendo,
                        alAbrir = { alAbrir(p.codigo) },
                        alAvanzar = { alAvanzar(p) },
                        alRechazar = { alPedirRechazo(p.codigo) },
                        modifier = Modifier.animateItem(),
                    )
                }
            }
        }
    }
}

/** Una pestaña con su número de pedidos. */
@Composable
private fun ChipPestana(p: Pestana, cuantos: Int, activa: Boolean, alApretar: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .background(if (activa) Colores.Primario else Colores.Blanco, CircleShape)
            .border(1.dp, if (activa) Colores.Primario else Colores.Borde, CircleShape)
            .selectable(selected = activa, onClick = alApretar, role = Role.Tab)
            .padding(horizontal = 14.dp, vertical = 8.dp),
    ) {
        Text(p.titulo, style = MaterialTheme.typography.titleMedium, color = if (activa) Colores.Blanco else Colores.Texto)
        if (cuantos > 0 && p != Pestana.Terminados) {
            Spacer(Modifier.width(6.dp))
            Text(
                "$cuantos",
                style = MaterialTheme.typography.labelMedium,
                color = if (activa) Colores.Primario else Colores.Texto,
                modifier = Modifier
                    .background(if (activa) Colores.Blanco else Colores.Fondo, CircleShape)
                    .padding(horizontal = 7.dp, vertical = 1.dp),
            )
        }
    }
}

/** Tarjeta de un pedido: clienta, código y hora, total, qué pidió, tipo de entrega y los botones del paso que sigue. */
@Composable
private fun TarjetaPedido(
    p: PedidoPanel,
    moviendo: Boolean,
    alAbrir: () -> Unit,
    alAvanzar: () -> Unit,
    alRechazar: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val visible = estadoVisible(p.estado)
    val paso = siguientePaso(p)
    Column(
        modifier
            .fillMaxWidth()
            .background(Colores.Blanco, RoundedCornerShape(20.dp))
            .border(if (p.estado == "pagado") 1.5.dp else 1.dp, if (p.estado == "pagado") Colores.Primario.copy(alpha = 0.5f) else Colores.Borde, RoundedCornerShape(20.dp))
            .clickable(role = Role.Button, onClickLabel = "Ver el detalle", onClick = alAbrir)
            .padding(14.dp),
    ) {
        // 1. Clienta, código, hora y total
        Row(verticalAlignment = Alignment.CenterVertically) {
            Avatar(p.clientaAvatar, p.clientaColores, tam = 46.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(p.clienta, style = MaterialTheme.typography.titleMedium, color = Colores.Texto, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    "#${p.codigo}" + (p.entregaProgramada?.let { ", ${Fechas.diaYHora(it)}" } ?: ""),
                    style = MaterialTheme.typography.bodySmall,
                    color = Colores.TextoSuave,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Insignia(visible.texto, visible.fondo, visible.color)
                Spacer(Modifier.height(4.dp))
                Text(Plata.formato(p.total), style = MaterialTheme.typography.titleMedium, color = Colores.Texto)
            }
        }
        HorizontalDivider(color = Colores.Borde, modifier = Modifier.padding(vertical = 10.dp))

        // 2. Qué pidió y tipo de entrega
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(p.resumenItems, style = MaterialTheme.typography.bodyMedium, color = Colores.Texto, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Icon(painterResource(if (p.esDespacho) R.drawable.linea_despacho else R.drawable.linea_retiro), contentDescription = null, tint = Colores.CafeClaro, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(if (p.esDespacho) "Despacho" else "Retiro", style = MaterialTheme.typography.bodySmall, color = Colores.Texto)
        }

        // 3. Avisos que no se pueden pasar por alto
        if (p.estado == "pagado" && p.aceptarAntes != null) {
            Spacer(Modifier.height(6.dp))
            Text("Acepta antes de las ${Fechas.hora(p.aceptarAntes)}", style = MaterialTheme.typography.labelMedium, color = Colores.Primario)
        }
        if (!p.alergiaAvisada.isNullOrBlank()) {
            Spacer(Modifier.height(6.dp))
            Text("Alergia: ${p.alergiaAvisada}", style = MaterialTheme.typography.labelMedium, color = Colores.CafeClaro)
        }
        if (p.estado == "cancelado" && !p.motivoRechazo.isNullOrBlank()) {
            Spacer(Modifier.height(6.dp))
            Text("Motivo: ${p.motivoRechazo}", style = MaterialTheme.typography.bodySmall, color = Colores.TextoSuave)
        }

        // 4. Botones del paso que sigue (en Nuevos: Rechazar y Aceptar)
        if (paso != null) {
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (p.estado == "pagado") BotonSecundario("Rechazar", alRechazar, Modifier.weight(1f), activo = !moviendo)
                BotonPrincipal(paso.boton, alAvanzar, Modifier.weight(1f).height(48.dp), cargando = moviendo)
            }
        }
    }
}

/** Mensaje cuando una pestaña no tiene pedidos. */
@Composable
private fun Vacio(p: Pestana) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth().padding(top = 40.dp)) {
        Image(painterResource(R.drawable.ic_sin_pedidos), contentDescription = null, modifier = Modifier.size(120.dp))
        Spacer(Modifier.height(12.dp))
        Text(
            when (p) {
                Pestana.Nuevos -> "No tienes pedidos nuevos"
                Pestana.EnPreparacion -> "Nada en preparación"
                Pestana.Listos -> "Ningún pedido listo"
                Pestana.Terminados -> "Todavía no terminas pedidos"
            },
            style = MaterialTheme.typography.titleMedium,
            color = Colores.Texto,
        )
        Text(
            if (p == Pestana.Nuevos) "Cuando una clienta pague, aparece aquí. Revisamos cada 30 segundos." else "Tira hacia abajo para actualizar.",
            style = MaterialTheme.typography.bodySmall,
            color = Colores.TextoSuave,
            textAlign = TextAlign.Center,
        )
    }
}
