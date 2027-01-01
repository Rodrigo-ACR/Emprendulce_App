package cl.emprendulce.app.ui.pantallas.mas

import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import cl.emprendulce.app.BuildConfig
import cl.emprendulce.app.R
import cl.emprendulce.app.datos.modelos.UsuarioVista
import cl.emprendulce.app.ui.componentes.Avatar
import cl.emprendulce.app.ui.componentes.Tarjeta
import cl.emprendulce.app.ui.tema.Colores

/**
 * Más (menú de la quinta pestaña): las secciones que no caben abajo y cerrar sesión.
 * Las que dicen "Pronto" se agregan en las próximas partes.
 */
@Composable
fun PantallaMas(usuario: UsuarioVista, alSalir: () -> Unit, alAbrirMerma: () -> Unit = {}, alAbrirGanancias: () -> Unit = {}, alAbrirTienda: () -> Unit = {}, alAbrirInventario: () -> Unit = {}, alAbrirAvisos: () -> Unit = {}, alAbrirMiga: () -> Unit = {}, alAbrirCarta: () -> Unit = {}) {
    var confirmarSalida by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(top = 16.dp, bottom = 110.dp),
    ) {
        // 1. Quién está con sesión
        Row(verticalAlignment = Alignment.CenterVertically) {
            Avatar(usuario.avatarNombre, usuario.avatarColores, tam = 56.dp)
            Spacer(Modifier.width(14.dp))
            Column {
                Text(usuario.nombre, style = MaterialTheme.typography.titleLarge, color = Colores.Texto, modifier = Modifier.semantics { heading() })
                Text("Cuenta de pastelería", style = MaterialTheme.typography.bodySmall, color = Colores.TextoSuave)
            }
        }
        Spacer(Modifier.height(20.dp))

        // 2. Secciones
        Tarjeta(Modifier.fillMaxWidth()) {
            // Las que ya están listas abren su pantalla; las demás dicen "Pronto"
            listOf("Ganancias" to alAbrirGanancias, "Merma Cero" to alAbrirMerma, "Mi tienda" to alAbrirTienda, "Mi carta" to alAbrirCarta, "Inventario" to alAbrirInventario, "Chat con Miga" to alAbrirMiga, "Notificaciones" to alAbrirAvisos)
                .forEachIndexed { i, (nombre, accion) ->
                    if (i > 0) HorizontalDivider(color = Colores.Borde)
                    FilaMenu(nombre, pronto = accion == null, alApretar = { accion?.invoke() })
                }
        }
        Spacer(Modifier.height(16.dp))

        // 3. Cerrar sesión (pide confirmar)
        Tarjeta(Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(role = Role.Button) { confirmarSalida = true }
                    .padding(vertical = 6.dp),
            ) {
                Icon(painterResource(R.drawable.linea_salir), contentDescription = null, tint = Colores.Error, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(12.dp))
                Text("Cerrar sesión", style = MaterialTheme.typography.titleMedium, color = Colores.Error)
            }
        }
        Spacer(Modifier.height(16.dp))
        Text("Versión ${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.bodySmall, color = Colores.TextoSuave)
    }

    // Esta parte pregunta antes de cerrar la sesión
    if (confirmarSalida) {
        AlertDialog(
            onDismissRequest = { confirmarSalida = false },
            title = { Text("¿Cerrar sesión?", style = MaterialTheme.typography.titleLarge) },
            text = { Text("Vas a tener que ingresar de nuevo con tu correo, tu contraseña y el código.") },
            confirmButton = {
                TextButton(onClick = { confirmarSalida = false; alSalir() }) { Text("Cerrar sesión", color = Colores.Error) }
            },
            dismissButton = {
                TextButton(onClick = { confirmarSalida = false }) { Text("Cancelar", color = Colores.Texto) }
            },
            containerColor = Colores.Fondo,
        )
    }
}

/** Una fila del menú con su nombre y, si todavía no está lista, la etiqueta "Pronto". */
@Composable
private fun FilaMenu(nombre: String, pronto: Boolean, alApretar: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = !pronto, role = Role.Button, onClick = alApretar)
            .padding(vertical = 14.dp),
    ) {
        Text(nombre, style = MaterialTheme.typography.bodyLarge, color = if (pronto) Colores.TextoSuave else Colores.Texto, modifier = Modifier.weight(1f))
        if (pronto) {
            Text("Pronto", style = MaterialTheme.typography.labelMedium, color = Colores.Primario)
        } else {
            Icon(painterResource(R.drawable.linea_derecha), contentDescription = null, tint = Colores.TextoSuave, modifier = Modifier.size(18.dp))
        }
    }
}
