package cl.emprendulce.app.ui.pantallas.inventario

import android.content.Intent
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cl.emprendulce.app.R
import cl.emprendulce.app.datos.modelos.Insumo
import cl.emprendulce.app.ui.componentes.BotonPrincipal
import cl.emprendulce.app.ui.componentes.BotonSecundario
import cl.emprendulce.app.ui.componentes.BotonTexto
import cl.emprendulce.app.ui.componentes.MensajeError
import cl.emprendulce.app.ui.componentes.Tarjeta
import cl.emprendulce.app.ui.tema.Colores
import cl.emprendulce.app.ui.tema.Fuentes
import cl.emprendulce.app.ui.pantallas.inventario.InventarioViewModel.Companion.numero
import cl.emprendulce.app.ui.pantallas.inventario.InventarioViewModel.Companion.unidadCorta

/** Inventario: conecta el ViewModel, carga al entrar y comparte la lista del proveedor. */
@Composable
fun PantallaInventario(vm: InventarioViewModel, quien: String, alVolver: () -> Unit) {
    val estado by vm.estado.collectAsStateWithLifecycle()
    val contexto = LocalContext.current
    LaunchedEffect(Unit) { vm.cargar() }
    BackHandler(onBack = { if (estado.editor != null) vm.cerrar() else alVolver() })
    InventarioSinEstado(
        estado = estado,
        alVolver = alVolver,
        alRecargar = vm::cargar,
        alBuscar = vm::buscar,
        alAbrirAjuste = vm::abrirAjuste,
        alAjustar = vm::ajustar,
        alNuevo = vm::nuevo,
        alEditar = vm::editar,
        alCambiar = vm::cambiar,
        alCerrar = vm::cerrar,
        alGuardar = vm::guardar,
        alPedirEliminar = vm::pedirEliminar,
        alEliminar = vm::eliminar,
        alAvisoVisto = vm::avisoVisto,
        alPedirProveedor = {
            // Abre "Compartir" de Android (WhatsApp, correo, lo que tenga) con la lista ya escrita
            InventarioViewModel.listaProveedor(estado.resumen?.insumos.orEmpty(), quien)?.let { texto ->
                val intent = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, texto)
                contexto.startActivity(Intent.createChooser(intent, "Enviar pedido al proveedor"))
            }
        },
    )
}

/** Lo que se dibuja: buscador, aviso, lista con barras y el botón del proveedor. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InventarioSinEstado(
    estado: EstadoInventario,
    alVolver: () -> Unit,
    alRecargar: () -> Unit,
    alBuscar: (String) -> Unit,
    alAbrirAjuste: (Insumo?) -> Unit,
    alAjustar: (Double) -> Unit,
    alNuevo: () -> Unit,
    alEditar: (Insumo) -> Unit,
    alCambiar: ((EditorInsumo) -> EditorInsumo) -> Unit,
    alCerrar: () -> Unit,
    alGuardar: () -> Unit,
    alPedirEliminar: (Boolean) -> Unit,
    alEliminar: () -> Unit,
    alAvisoVisto: () -> Unit,
    alPedirProveedor: () -> Unit,
) {
    val avisos = remember { SnackbarHostState() }
    LaunchedEffect(estado.aviso) { estado.aviso?.let { avisos.showSnackbar(it); alAvisoVisto() } }
    val r = estado.resumen
    val hayQuePedir = r?.insumos.orEmpty().any { it.porAcabarse || it.faltaManana > 0 }

    Box(Modifier.fillMaxSize().background(Colores.Fondo).safeDrawingPadding()) {
        Column(Modifier.fillMaxSize()) {
            // 1. Volver, título y agregar
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)) {
                IconButton(
                    onClick = alVolver,
                    modifier = Modifier.size(44.dp).background(Colores.Blanco, RoundedCornerShape(12.dp)).border(1.dp, Colores.Borde, RoundedCornerShape(12.dp)),
                ) { Icon(painterResource(R.drawable.linea_volver), contentDescription = "Volver", tint = Colores.Texto) }
                Spacer(Modifier.width(12.dp))
                Text("Inventario", style = MaterialTheme.typography.headlineSmall, color = Colores.Texto, modifier = Modifier.weight(1f).semantics { heading() })
                BotonTexto("+ Agregar", alNuevo)
            }

            // 2. Buscador
            OutlinedTextField(
                value = estado.buscar,
                onValueChange = alBuscar,
                placeholder = { Text("Busca un insumo", color = Colores.TextoSuave) },
                singleLine = true,
                shape = RoundedCornerShape(26.dp),
                colors = OutlinedTextFieldDefaults.colors(focusedContainerColor = Colores.Blanco, unfocusedContainerColor = Colores.Blanco, focusedBorderColor = Colores.Primario, unfocusedBorderColor = Colores.Borde),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp),
            )
            Spacer(Modifier.height(12.dp))

            when {
                r == null && estado.cargando -> Column(Modifier.padding(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    repeat(4) { Box(Modifier.fillMaxWidth().height(84.dp).background(Colores.Borde.copy(alpha = 0.45f), RoundedCornerShape(20.dp))) }
                }
                r == null -> Column(Modifier.padding(18.dp)) {
                    MensajeError(estado.error ?: "No pudimos cargar tu inventario.")
                    Spacer(Modifier.height(10.dp))
                    BotonPrincipal("Reintentar", alRecargar)
                }
                r.insumos.isEmpty() -> Column(Modifier.fillMaxWidth().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Todavía no tienes insumos", style = MaterialTheme.typography.titleMedium, color = Colores.Texto)
                    Text("Agrega harina, huevos y lo que uses: te avisamos cuando se estén acabando.", style = MaterialTheme.typography.bodyMedium, color = Colores.TextoSuave, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(14.dp))
                    BotonPrincipal("Agregar el primero", alNuevo)
                }
                else -> LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(start = 18.dp, end = 18.dp, bottom = if (hayQuePedir) 96.dp else 24.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    // 3. Aviso café de lo que se está acabando
                    r.aviso?.takeIf { estado.buscar.isBlank() }?.let { aviso ->
                        item(key = "aviso") { TarjetaAviso(r.porAcabarse, aviso) }
                    }
                    items(estado.filtrados, key = { it.id }) { i -> FilaInsumo(i, alApretar = { alAbrirAjuste(i) }) }
                    if (estado.filtrados.isEmpty()) item { Text("No hay insumos con ese nombre.", color = Colores.TextoSuave, modifier = Modifier.padding(8.dp)) }
                }
            }
        }

        // 4. Hacer pedido al proveedor (solo si hay algo que pedir)
        if (hayQuePedir) {
            BotonPrincipal("Hacer pedido al proveedor", alPedirProveedor, modifier = Modifier.align(Alignment.BottomCenter).padding(horizontal = 18.dp, vertical = 14.dp))
        }
        SnackbarHost(avisos, Modifier.align(Alignment.BottomCenter).padding(bottom = 80.dp))
    }

    // Hoja para sumar o restar
    estado.ajustando?.let { i ->
        ModalBottomSheet(onDismissRequest = { alAbrirAjuste(null) }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = Colores.Fondo) {
            HojaAjuste(i, alAjustar, alEditar = { alEditar(i) })
        }
    }
    // Formulario de agregar o editar
    estado.editor?.let { ed -> DialogoInsumo(ed, alCambiar, alCerrar, alGuardar, alPedirEliminar, alEliminar) }
}

/** El aviso café con la campana (boceto 08). */
@Composable
private fun TarjetaAviso(cuantos: Int, texto: String) {
    Column(
        Modifier.fillMaxWidth()
            .background(Colores.Texto, RoundedCornerShape(18.dp))
            .border(2.dp, Colores.Acento.copy(alpha = 0.7f), RoundedCornerShape(18.dp))
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(painterResource(R.drawable.ic_campana), contentDescription = null, tint = Colores.Acento, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                when (cuantos) { 0 -> "Revisa para mañana"; 1 -> "1 insumo por acabarse"; else -> "$cuantos insumos por acabarse" },
                style = TextStyle(fontFamily = Fuentes.Titulos, fontWeight = FontWeight.Bold, fontSize = 17.sp), color = Colores.Blanco,
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(texto, style = MaterialTheme.typography.bodyMedium, color = Colores.Fondo)
    }
}

/** Un insumo: inicial, nombre, barra roja o verde, estado y el stock a la derecha. */
@Composable
private fun FilaInsumo(i: Insumo, alApretar: () -> Unit) {
    val color = if (i.porAcabarse) Colores.Error else Colores.Exito
    Tarjeta(Modifier.fillMaxWidth().clickable(onClickLabel = "Sumar o restar", onClick = alApretar)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(44.dp).background(Colores.Portada, RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
                Text(i.nombre.take(1).uppercase(), style = TextStyle(fontFamily = Fuentes.Titulos, fontWeight = FontWeight.Bold, fontSize = 18.sp), color = Colores.Primario)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(i.nombre, style = MaterialTheme.typography.titleSmall, color = Colores.Texto, maxLines = 1)
                Spacer(Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { i.nivel.toFloat().coerceIn(0.03f, 1f) },
                    color = color, trackColor = Colores.Borde.copy(alpha = 0.6f), drawStopIndicator = {},
                    modifier = Modifier.fillMaxWidth().height(7.dp),
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    when {
                        i.faltaManana > 0 -> "Faltan ${numero(i.faltaManana)} para mañana"
                        i.porAcabarse -> "Por acabarse"
                        else -> "Bien de stock"
                    },
                    style = MaterialTheme.typography.bodySmall, color = if (i.faltaManana > 0) Colores.Error else Colores.TextoSuave,
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(numero(i.stock), style = TextStyle(fontFamily = Fuentes.Titulos, fontWeight = FontWeight.Bold, fontSize = 18.sp), color = Colores.Texto)
                Text(unidadCorta(i.unidad, i.stock), style = MaterialTheme.typography.bodySmall, color = Colores.TextoSuave)
            }
        }
    }
}

/** Hoja para sumar o restar al stock: botones rápidos o un número a mano. */
@Composable
private fun HojaAjuste(i: Insumo, alAjustar: (Double) -> Unit, alEditar: () -> Unit) {
    var texto by rememberSaveable { mutableStateOf("") }
    // Pasos rápidos según la unidad (huevos de a 6 y 30; kilos de a 1 y 5; gramos de a 100 y 500)
    val pasos = when (i.unidad) { "unidad" -> listOf(1.0, 6.0, 30.0); "g", "ml" -> listOf(100.0, 500.0, 1000.0); else -> listOf(0.5, 1.0, 5.0) }
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 24.dp).navigationBarsPadding().imePadding()) {
        Text(i.nombre, style = MaterialTheme.typography.headlineSmall, color = Colores.Texto)
        Text("Hay ${numero(i.stock)} ${unidadCorta(i.unidad, i.stock)}, el mínimo es ${numero(i.minimo)}.", style = MaterialTheme.typography.bodyMedium, color = Colores.TextoSuave)
        if (i.enRecetas > 0) Text("Se usa en ${i.enRecetas} ${if (i.enRecetas == 1) "receta" else "recetas"}.", style = MaterialTheme.typography.bodySmall, color = Colores.TextoSuave)
        Spacer(Modifier.height(14.dp))
        Text("Llegó del proveedor", style = MaterialTheme.typography.labelMedium, color = Colores.Texto)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 6.dp)) {
            pasos.forEach { p -> Paso("+${numero(p)}", Colores.SecundarioFondo, Modifier.weight(1f)) { alAjustar(p) } }
        }
        Text("Se usó o se botó", style = MaterialTheme.typography.labelMedium, color = Colores.Texto)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 6.dp)) {
            pasos.forEach { p -> Paso("-${numero(p)}", Colores.ErrorFondo, Modifier.weight(1f)) { alAjustar(-p) } }
        }
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CampoNumero(texto, { texto = it }, "Otra cantidad", Modifier.weight(1f))
            val v = InventarioViewModel.decimal(texto)
            TextButton(enabled = v != null && v > 0, onClick = { alAjustar(v!!) }) { Text("Sumar", color = Colores.Exito) }
            TextButton(enabled = v != null && v > 0, onClick = { alAjustar(-v!!) }) { Text("Restar", color = Colores.Error) }
        }
        Spacer(Modifier.height(8.dp))
        BotonSecundario("Editar insumo", alEditar, Modifier.fillMaxWidth())
    }
}

/** Botón redondo de paso rápido (+6, -1). */
@Composable
private fun Paso(texto: String, fondo: androidx.compose.ui.graphics.Color, modifier: Modifier, alApretar: () -> Unit) {
    Box(
        modifier.height(48.dp).background(fondo, RoundedCornerShape(14.dp)).clickable(onClickLabel = texto, onClick = alApretar),
        contentAlignment = Alignment.Center,
    ) { Text(texto, style = MaterialTheme.typography.titleMedium, color = Colores.Texto) }
}

/** Agregar o editar un insumo. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DialogoInsumo(
    ed: EditorInsumo,
    alCambiar: ((EditorInsumo) -> EditorInsumo) -> Unit,
    alCerrar: () -> Unit,
    alGuardar: () -> Unit,
    alPedirEliminar: (Boolean) -> Unit,
    alEliminar: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = { if (!ed.guardando) alCerrar() },
        containerColor = Colores.Fondo,
        title = { Text(if (ed.id == null) "Nuevo insumo" else "Editar insumo", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                CampoTexto(ed.nombre, { v -> alCambiar { it.copy(nombre = v.take(60)) } }, "Nombre (ej: Harina)")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    InventarioViewModel.UNIDADES.forEach { (valor, nombre) ->
                        val activo = ed.unidad == valor
                        Text(
                            nombre, style = MaterialTheme.typography.labelMedium, color = if (activo) Colores.Blanco else Colores.Texto,
                            modifier = Modifier.background(if (activo) Colores.Primario else Colores.Blanco, CircleShape)
                                .border(1.dp, if (activo) Colores.Primario else Colores.Borde, CircleShape)
                                .selectable(activo, role = Role.RadioButton) { alCambiar { it.copy(unidad = valor) } }
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CampoNumero(ed.stock, { v -> alCambiar { it.copy(stock = v.take(10)) } }, "Tienes", Modifier.weight(1f))
                    CampoNumero(ed.minimo, { v -> alCambiar { it.copy(minimo = v.take(10)) } }, "Mínimo", Modifier.weight(1f))
                }
                CampoNumero(ed.costo, { v -> alCambiar { it.copy(costo = v.filter(Char::isDigit).take(8)) } }, "Costo por ${unidadCorta(ed.unidad, 1.0)} (\$, opcional)", Modifier.fillMaxWidth())
                Text("Con el mínimo te avisamos cuando se esté acabando.", style = MaterialTheme.typography.bodySmall, color = Colores.TextoSuave)
                ed.error?.let { MensajeError(it) }
                if (ed.id != null) BotonTexto("Borrar insumo", { alPedirEliminar(true) }, activo = !ed.guardando)
            }
        },
        confirmButton = { TextButton(enabled = !ed.guardando, onClick = alGuardar) { Text(if (ed.guardando) "Guardando..." else "Guardar", color = Colores.Primario) } },
        dismissButton = { TextButton(enabled = !ed.guardando, onClick = alCerrar) { Text("Cancelar", color = Colores.Texto) } },
    )
    if (ed.confirmarEliminar) {
        AlertDialog(
            onDismissRequest = { alPedirEliminar(false) },
            containerColor = Colores.Fondo,
            title = { Text("¿Borrar ${ed.nombre}?") },
            text = { Text("También se saca de las recetas donde se usa.") },
            confirmButton = { TextButton(onClick = alEliminar) { Text("Sí, borrar", color = Colores.Error) } },
            dismissButton = { TextButton(onClick = { alPedirEliminar(false) }) { Text("Cancelar", color = Colores.Texto) } },
        )
    }
}

/** Campo de texto blanco. */
@Composable
private fun CampoTexto(valor: String, alCambiar: (String) -> Unit, etiqueta: String) {
    OutlinedTextField(
        value = valor, onValueChange = alCambiar, label = { Text(etiqueta) }, singleLine = true, shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(focusedContainerColor = Colores.Blanco, unfocusedContainerColor = Colores.Blanco, focusedBorderColor = Colores.Primario, unfocusedBorderColor = Colores.Borde, focusedLabelColor = Colores.Primario),
        modifier = Modifier.fillMaxWidth(),
    )
}

/** Campo para números con decimales (acepta coma). */
@Composable
private fun CampoNumero(valor: String, alCambiar: (String) -> Unit, etiqueta: String, modifier: Modifier) {
    OutlinedTextField(
        value = valor, onValueChange = { v -> alCambiar(v.filter { it.isDigit() || it == ',' || it == '.' }) },
        label = { Text(etiqueta, maxLines = 1) }, singleLine = true, shape = RoundedCornerShape(14.dp),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        colors = OutlinedTextFieldDefaults.colors(focusedContainerColor = Colores.Blanco, unfocusedContainerColor = Colores.Blanco, focusedBorderColor = Colores.Primario, unfocusedBorderColor = Colores.Borde, focusedLabelColor = Colores.Primario),
        modifier = modifier,
    )
}
