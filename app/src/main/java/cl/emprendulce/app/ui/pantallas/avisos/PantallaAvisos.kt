package cl.emprendulce.app.ui.pantallas.avisos

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import cl.emprendulce.app.R
import cl.emprendulce.app.datos.modelos.Aviso
import cl.emprendulce.app.ui.componentes.BotonPrincipal
import cl.emprendulce.app.ui.componentes.BotonSecundario
import cl.emprendulce.app.ui.componentes.MensajeError
import cl.emprendulce.app.ui.componentes.Tarjeta
import cl.emprendulce.app.ui.tema.Colores

/** Avisos: conecta el ViewModel, carga al entrar y revisa el permiso de Android cada vez que se vuelve. */
@Composable
fun PantallaAvisos(vm: AvisosViewModel, alVolver: () -> Unit, alAbrirEnlace: (String) -> Unit) {
    val estado by vm.estado.collectAsStateWithLifecycle()
    val contexto = LocalContext.current
    val ciclo = LocalLifecycleOwner.current
    BackHandler(onBack = alVolver)
    LaunchedEffect(Unit) { vm.cargar() }
    // Al volver de los ajustes de Android, revisa si ahora sí están permitidos
    LaunchedEffect(ciclo) {
        ciclo.repeatOnLifecycle(Lifecycle.State.RESUMED) { vm.permisos(permitidos(contexto)) }
    }
    val pedirPermiso = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { si ->
        vm.permisos(si)
        if (si) vm.registrar()
    }
    AvisosSinEstado(
        estado = estado,
        alVolver = alVolver,
        alRecargar = vm::cargar,
        alAbrirEnlace = alAbrirEnlace,
        alActivar = {
            // Android 13+: primero el cuadro del sistema; si ya se negó, a los ajustes de la app
            if (Build.VERSION.SDK_INT >= 33) pedirPermiso.launch(Manifest.permission.POST_NOTIFICATIONS)
            else contexto.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, contexto.packageName))
        },
    )
}

/** true si Android deja mostrar avisos de la app. */
fun permitidos(contexto: android.content.Context): Boolean =
    (Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(contexto, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) &&
        androidx.core.app.NotificationManagerCompat.from(contexto).areNotificationsEnabled()

/** Lo que se dibuja: aviso de permiso, grupos Hoy, Ayer y Antes, y cada aviso con su ícono. */
@Composable
fun AvisosSinEstado(
    estado: EstadoAvisos,
    alVolver: () -> Unit,
    alRecargar: () -> Unit,
    alAbrirEnlace: (String) -> Unit,
    alActivar: () -> Unit,
) {
    Column(Modifier.fillMaxSize().background(Colores.Fondo).safeDrawingPadding()) {
        // 1. Volver y título
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)) {
            IconButton(
                onClick = alVolver,
                modifier = Modifier.size(44.dp).background(Colores.Blanco, RoundedCornerShape(12.dp)).border(1.dp, Colores.Borde, RoundedCornerShape(12.dp)),
            ) { Icon(painterResource(R.drawable.linea_volver), contentDescription = "Volver", tint = Colores.Texto) }
            Spacer(Modifier.width(12.dp))
            Text("Notificaciones", style = MaterialTheme.typography.headlineSmall, color = Colores.Texto, modifier = Modifier.semantics { heading() })
        }

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, bottom = 24.dp),
            modifier = Modifier.weight(1f),
        ) {
            // 2. Si Android tiene los avisos apagados, se explica y se ofrece activarlos
            if (!estado.permitidos) item(key = "permiso") {
                Tarjeta(Modifier.fillMaxWidth(), fondo = Colores.AvisoFondo) {
                    Text("Los avisos están apagados", style = MaterialTheme.typography.titleMedium, color = Colores.Texto)
                    Text("Actívalos para saber al tiro cuando llega un pedido: si no lo aceptas a tiempo, se cancela solo.",
                        style = MaterialTheme.typography.bodySmall, color = Colores.TextoSuave)
                    Spacer(Modifier.height(10.dp))
                    BotonSecundario("Activar avisos", alActivar, Modifier.fillMaxWidth())
                }
            }
            when {
                !estado.cargadoUnaVez && estado.cargando -> items(4) {
                    Box(Modifier.fillMaxWidth().height(76.dp).background(Colores.Borde.copy(alpha = 0.45f), RoundedCornerShape(18.dp)))
                }
                !estado.cargadoUnaVez && estado.error != null -> item {
                    MensajeError(estado.error)
                    Spacer(Modifier.height(10.dp))
                    BotonPrincipal("Reintentar", alRecargar)
                }
                estado.avisos.isEmpty() -> item {
                    Column(Modifier.fillMaxWidth().padding(top = 40.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(painterResource(R.drawable.ic_aviso), contentDescription = null, tint = Colores.Borde, modifier = Modifier.size(56.dp))
                        Spacer(Modifier.height(10.dp))
                        Text("Todavía no tienes avisos", style = MaterialTheme.typography.titleMedium, color = Colores.Texto)
                        Text("Aquí verás los pedidos nuevos, los insumos que se acaban y el resumen de la mañana.",
                            style = MaterialTheme.typography.bodyMedium, color = Colores.TextoSuave, textAlign = TextAlign.Center)
                    }
                }
                else -> estado.grupos().forEach { (titulo, lista) ->
                    item(key = "g-$titulo") {
                        Text(titulo, style = MaterialTheme.typography.labelLarge, color = Colores.TextoSuave, modifier = Modifier.padding(top = 6.dp))
                    }
                    items(lista, key = { it.id }) { a -> FilaAviso(a, alAbrirEnlace) }
                }
            }
        }
    }
}

/** Un aviso: ícono de color según el tipo, título, texto, hora y un punto si es nuevo. */
@Composable
private fun FilaAviso(a: Aviso, alAbrirEnlace: (String) -> Unit) {
    val (fondo, letra) = estilo(a.tipo)
    val enlace = a.enlace
    Tarjeta(
        Modifier.fillMaxWidth().then(if (enlace != null) Modifier.clickable(onClickLabel = "Abrir") { alAbrirEnlace(enlace) } else Modifier),
        fondo = if (a.leida) Colores.Blanco else Colores.Papel,
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Box(Modifier.size(40.dp).background(fondo, RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
                Text(letra, style = MaterialTheme.typography.titleMedium, color = Colores.Texto)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(a.titulo, style = MaterialTheme.typography.titleSmall, color = Colores.Texto)
                a.cuerpo?.takeIf { it.isNotBlank() }?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = Colores.TextoSuave) }
            }
            Spacer(Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(AvisosViewModel.hora(a.creadoEn), style = MaterialTheme.typography.labelSmall, color = Colores.TextoSuave)
                if (!a.leida) Box(Modifier.padding(top = 6.dp).size(9.dp).background(Colores.Primario, CircleShape).semantics { })
            }
        }
    }
}

/** Color de fondo y letra del ícono según el tipo de aviso. */
private fun estilo(tipo: String): Pair<Color, String> = when (tipo) {
    "pedido_nuevo" -> Colores.Portada to "P"
    "pedido_por_vencer" -> Colores.AvisoFondo to "!"
    "pedido_vencido" -> Colores.ErrorFondo to "X"
    "stock_bajo" -> Colores.SecundarioFondo to "I"
    "resumen_dia" -> Colores.DoradoClaro to "R"
    else -> Colores.Borde to "A"
}
