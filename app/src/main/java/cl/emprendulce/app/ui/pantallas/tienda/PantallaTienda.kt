package cl.emprendulce.app.ui.pantallas.tienda

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cl.emprendulce.app.R
import cl.emprendulce.app.datos.modelos.DiaCerrado
import cl.emprendulce.app.datos.modelos.UsuarioVista
import cl.emprendulce.app.ui.componentes.Avatar
import cl.emprendulce.app.ui.componentes.BotonPrincipal
import cl.emprendulce.app.ui.componentes.BotonSecundario
import cl.emprendulce.app.ui.componentes.BotonTexto
import cl.emprendulce.app.ui.componentes.Contador
import cl.emprendulce.app.ui.componentes.Insignia
import cl.emprendulce.app.ui.componentes.MensajeError
import cl.emprendulce.app.ui.componentes.Tarjeta
import cl.emprendulce.app.ui.tema.Colores
import cl.emprendulce.app.ui.tema.Fuentes
import cl.emprendulce.app.util.Plata
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Mi tienda (boceto 14): conecta el ViewModel y carga al entrar. */
@Composable
fun PantallaTienda(vm: TiendaViewModel, usuario: UsuarioVista, alVolver: () -> Unit) {
    val estado by vm.estado.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { vm.cargar() }
    BackHandler(onBack = alVolver)
    TiendaSinEstado(estado, usuario, alVolver, vm::cargar, vm::cambiar, vm::guardar, vm::agregarCerrado, vm::borrarCerrado, vm::avisoVisto)
}

/** Temas de la tienda: valor, nombre y sus tres colores (los mismos de la web). */
private val TEMAS = listOf(
    Triple("frutilla-crema", "Frutilla con crema", listOf(Color(0xFFE8708A), Color(0xFFFFF6EC), Color(0xFF5A3A2E))),
    Triple("chocolate-caramelo", "Chocolate y caramelo", listOf(Color(0xFF5A3A2E), Color(0xFFC98B55), Color(0xFFF6E3C6))),
    Triple("macaron", "Macaron", listOf(Color(0xFFF7B8CF), Color(0xFFB5E0DA), Color(0xFFB9A3E3))),
)

/** Lo que se dibuja: cabecera, pausar, tema, historia, contacto, despacho, horarios y días cerrados. */
@Composable
fun TiendaSinEstado(
    estado: EstadoTienda,
    usuario: UsuarioVista,
    alVolver: () -> Unit,
    alRecargar: () -> Unit,
    alCambiar: ((FormularioTienda) -> FormularioTienda) -> Unit,
    alGuardar: () -> Unit,
    alAgregarCerrado: (String, String, String?) -> Unit,
    alBorrarCerrado: (String) -> Unit,
    alAvisoVisto: () -> Unit,
) {
    val avisos = remember { SnackbarHostState() }
    LaunchedEffect(estado.aviso) { estado.aviso?.let { avisos.showSnackbar(it); alAvisoVisto() } }
    var elegirFechas by rememberSaveable { mutableStateOf(false) }
    val t = estado.tienda
    val f = estado.form

    Box(Modifier.fillMaxSize().background(Colores.Fondo).safeDrawingPadding().imePadding()) {
        Column(Modifier.fillMaxSize()) {
            // 1. Volver y título
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)) {
                IconButton(
                    onClick = alVolver,
                    modifier = Modifier.size(44.dp).background(Colores.Blanco, RoundedCornerShape(12.dp)).border(1.dp, Colores.Borde, RoundedCornerShape(12.dp)),
                ) { Icon(painterResource(R.drawable.linea_volver), contentDescription = "Volver", tint = Colores.Texto) }
                Spacer(Modifier.width(12.dp))
                Text("Mi tienda", style = MaterialTheme.typography.headlineSmall, color = Colores.Texto, modifier = Modifier.semantics { heading() })
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 18.dp).padding(bottom = 16.dp),
            ) {
                when {
                    t == null && estado.cargando -> repeat(3) { Box(Modifier.fillMaxWidth().height(120.dp).background(Colores.Borde.copy(alpha = 0.45f), RoundedCornerShape(20.dp))) }
                    t == null -> {
                        MensajeError(estado.error ?: "No pudimos cargar tu tienda.")
                        BotonPrincipal("Reintentar", alRecargar)
                    }
                    else -> {
                        // 2. Cabecera: avatar, nombre y verificada
                        Tarjeta(Modifier.fillMaxWidth()) {
                            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                                Avatar(usuario.avatarNombre, usuario.avatarColores, tam = 96.dp, modifier = Modifier.border(3.dp, Colores.Primario, CircleShape))
                                Spacer(Modifier.height(10.dp))
                                Text(t.nombre, style = TextStyle(fontFamily = Fuentes.Titulos, fontWeight = FontWeight.Bold, fontSize = 24.sp), color = Colores.Texto)
                                if (t.verificada) Insignia("Verificada", Colores.ExitoFondo, Colores.Exito)
                                Text("El avatar se cambia desde la web, en Mi cuenta.", style = MaterialTheme.typography.bodySmall, color = Colores.TextoSuave, modifier = Modifier.padding(top = 6.dp))
                            }
                        }

                        // 3. Pausar la tienda
                        Tarjeta(Modifier.fillMaxWidth(), fondo = if (f.pausada) Colores.AvisoFondo else Colores.Blanco) {
                            FilaInterruptor("Pausar la tienda", if (f.pausada) "No recibes pedidos nuevos hasta que la reactives." else "Tu tienda recibe pedidos.", f.pausada) { v -> alCambiar { it.copy(pausada = v) } }
                            if (f.pausada) {
                                Spacer(Modifier.height(8.dp))
                                Campo(f.mensajePausa, { v -> alCambiar { it.copy(mensajePausa = v.take(120)) } }, "Mensaje para tus clientas (ej: Vuelvo el lunes)")
                            }
                        }

                        // 4. Tema de la tienda
                        Tarjeta(Modifier.fillMaxWidth()) {
                            Titulo("Tema de la tienda")
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TEMAS.forEach { (valor, nombre, colores) ->
                                    val activo = valor == f.tema
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.weight(1f)
                                            .background(Colores.Blanco, RoundedCornerShape(14.dp))
                                            .border(if (activo) 2.dp else 1.dp, if (activo) Colores.Primario else Colores.Borde, RoundedCornerShape(14.dp))
                                            .selectable(activo, role = Role.RadioButton) { alCambiar { it.copy(tema = valor) } }
                                            .padding(8.dp),
                                    ) {
                                        Row(Modifier.fillMaxWidth().height(26.dp)) { colores.forEach { c -> Box(Modifier.weight(1f).height(26.dp).background(c)) } }
                                        Spacer(Modifier.height(6.dp))
                                        Text(nombre, style = MaterialTheme.typography.labelMedium, color = Colores.Texto, maxLines = 2)
                                    }
                                }
                            }
                        }

                        // 5. Historia
                        Tarjeta(Modifier.fillMaxWidth()) {
                            Titulo("Nuestra historia")
                            Campo(f.historia, { v -> alCambiar { it.copy(historia = v.take(1500)) } }, "Cuenta cómo partió tu pastelería", lineas = 5)
                            Text("${f.historia.length}/1500", style = MaterialTheme.typography.bodySmall, color = Colores.TextoSuave, modifier = Modifier.padding(top = 4.dp))
                        }

                        // 6. Contacto
                        Tarjeta(Modifier.fillMaxWidth()) {
                            Titulo("Contacto en tu página")
                            Etiqueta("Instagram")
                            Campo(f.instagram, { v -> alCambiar { it.copy(instagram = v.take(100)) } }, "tu.pasteleria")
                            Spacer(Modifier.height(10.dp))
                            Etiqueta("WhatsApp")
                            Campo(f.whatsapp, { v -> alCambiar { it.copy(whatsapp = v.take(20)) } }, "+56 9 1234 5678", teclado = KeyboardType.Phone)
                        }

                        // 7. Despacho
                        Tarjeta(Modifier.fillMaxWidth()) {
                            Titulo("Despacho")
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text("Hasta dónde despachas", style = MaterialTheme.typography.bodyLarge, color = Colores.Texto)
                                    Text(if (f.radioDespachoKm == 0.0) "Solo retiro en tienda" else "${km(f.radioDespachoKm)} km a la redonda", style = MaterialTheme.typography.bodySmall, color = Colores.TextoSuave)
                                }
                                // De a medio kilómetro, de 0 a 10 (se guarda en décimas para usar el contador)
                                Contador((f.radioDespachoKm * 2).toInt(), { v -> alCambiar { it.copy(radioDespachoKm = v / 2.0) } }, "kilómetros", maximo = 20, formato = { km(it / 2.0) })
                            }
                            HorizontalDivider(color = Colores.Borde, modifier = Modifier.padding(vertical = 10.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Costo del despacho", style = MaterialTheme.typography.bodyLarge, color = Colores.Texto, modifier = Modifier.weight(1f))
                                Contador(f.costoDespacho, { v -> alCambiar { it.copy(costoDespacho = v) } }, "costo de despacho", maximo = 20_000, paso = 500, formato = Plata::formato)
                            }
                        }

                        // 8. Horarios
                        Tarjeta(Modifier.fillMaxWidth()) {
                            Titulo("Horarios")
                            Text("Los días cerrados no reciben pedidos para esa fecha.", style = MaterialTheme.typography.bodySmall, color = Colores.TextoSuave)
                            // Lunes primero, domingo al final (como se lee en Chile)
                            listOf(1, 2, 3, 4, 5, 6, 0).forEach { d ->
                                val dia = f.dias.first { it.dia == d }
                                HorizontalDivider(color = Colores.Borde, modifier = Modifier.padding(vertical = 6.dp))
                                FilaDia(dia) { nuevo -> alCambiar { it.copy(dias = it.dias.map { x -> if (x.dia == d) nuevo else x }) } }
                            }
                        }

                        // 9. Días cerrados (vacaciones o feriados)
                        Tarjeta(Modifier.fillMaxWidth()) {
                            Titulo("Días cerrados")
                            if (t.diasCerrados.isEmpty()) Text("No tienes días cerrados marcados.", style = MaterialTheme.typography.bodySmall, color = Colores.TextoSuave)
                            t.diasCerrados.forEach { c -> FilaCerrado(c) { alBorrarCerrado(c.id) } }
                            BotonTexto("+ Marcar días cerrados", { elegirFechas = true })
                        }

                        estado.errorForm?.let { MensajeError(it) }
                    }
                }
            }

            // 10. Guardar (solo si hay cambios)
            if (t != null && estado.cambios) {
                BotonPrincipal("Guardar cambios", alGuardar, cargando = estado.guardando, modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp))
            }
        }
        SnackbarHost(avisos, Modifier.align(Alignment.BottomCenter).padding(bottom = 80.dp))
    }

    if (elegirFechas) DialogoCerrado(alCerrar = { elegirFechas = false }) { desde, hasta, motivo -> elegirFechas = false; alAgregarCerrado(desde, hasta, motivo) }
}

/** Un día del horario: nombre, interruptor de abierto y, si abre, sus horas. */
@Composable
private fun FilaDia(d: DiaEditable, alCambiar: (DiaEditable) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(NOMBRES_DIAS[d.dia], style = MaterialTheme.typography.bodyLarge, color = Colores.Texto, modifier = Modifier.width(96.dp))
        if (d.abierto) {
            CampoHora(d.abre, "Abre") { alCambiar(d.copy(abre = it)) }
            Text("a", style = MaterialTheme.typography.bodySmall, color = Colores.TextoSuave, modifier = Modifier.padding(horizontal = 6.dp))
            CampoHora(d.cierra, "Cierra") { alCambiar(d.copy(cierra = it)) }
        } else {
            Text("Cerrado", style = MaterialTheme.typography.bodyMedium, color = Colores.TextoSuave)
        }
        Spacer(Modifier.weight(1f))
        Switch(checked = d.abierto, onCheckedChange = { alCambiar(d.copy(abierto = it)) }, colors = SwitchDefaults.colors(checkedTrackColor = Colores.Secundario, checkedThumbColor = Colores.Blanco))
    }
}

/** Campo corto para una hora "09:00" (pone los dos puntos solo). */
@Composable
private fun CampoHora(valor: String, nombre: String, alCambiar: (String) -> Unit) {
    OutlinedTextField(
        value = valor,
        onValueChange = { v ->
            val numeros = v.filter(Char::isDigit).take(4)
            alCambiar(if (numeros.length > 2) numeros.substring(0, 2) + ":" + numeros.substring(2) else numeros)
        },
        singleLine = true,
        textStyle = MaterialTheme.typography.bodyMedium,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        shape = RoundedCornerShape(10.dp),
        colors = OutlinedTextFieldDefaults.colors(focusedContainerColor = Colores.Blanco, unfocusedContainerColor = Colores.Blanco, focusedBorderColor = Colores.Primario, unfocusedBorderColor = Colores.Borde),
        modifier = Modifier.width(74.dp).semantics { this.contentDescription = nombre },
    )
}

/** Un período cerrado con su botón para borrarlo. */
@Composable
private fun FilaCerrado(c: DiaCerrado, alBorrar: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 4.dp)) {
        Column(Modifier.weight(1f)) {
            Text(if (c.desde == c.hasta) fecha(c.desde) else "${fecha(c.desde)} al ${fecha(c.hasta)}", style = MaterialTheme.typography.bodyLarge, color = Colores.Texto)
            c.motivo?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = Colores.TextoSuave) }
        }
        BotonTexto("Borrar", alBorrar)
    }
}

/** Diálogo con calendario para elegir desde y hasta, y un motivo opcional. Solo deja fechas de hoy en adelante. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DialogoCerrado(alCerrar: () -> Unit, alAgregar: (String, String, String?) -> Unit) {
    val hoyUtc = LocalDate.now(java.time.ZoneId.of("America/Santiago")).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    val calendario = rememberDateRangePickerState(selectableDates = object : SelectableDates {
        override fun isSelectableDate(utcTimeMillis: Long) = utcTimeMillis >= hoyUtc
    })
    var motivo by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = alCerrar,
        containerColor = Colores.Fondo,
        title = { Text("Días cerrados", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column {
                DateRangePicker(state = calendario, title = null, headline = null, showModeToggle = false, modifier = Modifier.height(380.dp))
                Campo(motivo, { motivo = it.take(80) }, "Motivo (opcional, ej: Vacaciones)")
            }
        },
        confirmButton = {
            TextButton(
                enabled = calendario.selectedStartDateMillis != null,
                onClick = {
                    val desde = iso(calendario.selectedStartDateMillis!!)
                    val hasta = iso(calendario.selectedEndDateMillis ?: calendario.selectedStartDateMillis!!)
                    alAgregar(desde, hasta, motivo)
                },
            ) { Text("Agregar", color = Colores.Primario) }
        },
        dismissButton = { TextButton(onClick = alCerrar) { Text("Cancelar", color = Colores.Texto) } },
    )
}

/** Fila con título, explicación e interruptor. */
@Composable
private fun FilaInterruptor(titulo: String, detalle: String, valor: Boolean, alCambiar: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().toggleable(valor, role = Role.Switch, onValueChange = alCambiar)) {
        Column(Modifier.weight(1f)) {
            Text(titulo, style = MaterialTheme.typography.titleMedium, color = Colores.Texto)
            Text(detalle, style = MaterialTheme.typography.bodySmall, color = Colores.TextoSuave)
        }
        Switch(checked = valor, onCheckedChange = null, colors = SwitchDefaults.colors(checkedTrackColor = Colores.Primario, checkedThumbColor = Colores.Blanco))
    }
}

/** Título de una tarjeta. */
@Composable
private fun Titulo(texto: String) = Text(texto, style = MaterialTheme.typography.titleMedium, color = Colores.Texto, modifier = Modifier.padding(bottom = 8.dp))

/** Etiqueta pequeña arriba de un campo. */
@Composable
private fun Etiqueta(texto: String) = Text(texto, style = MaterialTheme.typography.labelMedium, color = Colores.Texto, modifier = Modifier.padding(bottom = 4.dp))

/** Campo de texto blanco con borde suave. */
@Composable
private fun Campo(valor: String, alCambiar: (String) -> Unit, ejemplo: String, lineas: Int = 1, teclado: KeyboardType = KeyboardType.Text) {
    OutlinedTextField(
        value = valor, onValueChange = alCambiar,
        placeholder = { Text(ejemplo, color = Colores.TextoSuave.copy(alpha = 0.7f)) },
        singleLine = lineas == 1, minLines = lineas,
        textStyle = MaterialTheme.typography.bodyLarge, shape = RoundedCornerShape(14.dp),
        keyboardOptions = KeyboardOptions(keyboardType = teclado),
        colors = OutlinedTextFieldDefaults.colors(focusedContainerColor = Colores.Blanco, unfocusedContainerColor = Colores.Blanco, focusedBorderColor = Colores.Primario, unfocusedBorderColor = Colores.Borde, cursorColor = Colores.Primario),
        modifier = Modifier.fillMaxWidth(),
    )
}

/** "2,5" o "3" kilómetros. */
private fun km(v: Double) = if (v == Math.rint(v)) v.toInt().toString() else String.format(Locale.forLanguageTag("es-CL"), "%.1f", v)

/** "2026-12-31" a "31 dic". */
private fun fecha(iso: String) = runCatching { LocalDate.parse(iso).format(DateTimeFormatter.ofPattern("d MMM", Locale.forLanguageTag("es-CL"))).trimEnd('.') }.getOrDefault(iso)

/** Milisegundos del calendario (UTC) a "2026-12-31". */
private fun iso(ms: Long) = Instant.ofEpochMilli(ms).atZone(ZoneOffset.UTC).toLocalDate().toString()
