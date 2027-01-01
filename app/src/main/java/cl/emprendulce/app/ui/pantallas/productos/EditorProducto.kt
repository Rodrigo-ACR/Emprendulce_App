package cl.emprendulce.app.ui.pantallas.productos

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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import cl.emprendulce.app.R
import cl.emprendulce.app.ui.componentes.BotonPrincipal
import cl.emprendulce.app.ui.componentes.BotonSecundario
import cl.emprendulce.app.ui.componentes.BotonTexto
import cl.emprendulce.app.ui.componentes.Contador
import cl.emprendulce.app.ui.componentes.ImagenProducto
import cl.emprendulce.app.ui.componentes.MensajeError
import cl.emprendulce.app.ui.componentes.Tarjeta
import cl.emprendulce.app.ui.tema.Colores

/**
 * Formulario de producto (bocetos 10, 17 y 18): lo básico, detalles, tamaños con precio y alérgenos.
 * Abajo quedan fijos "Descartar" y "Publicar" (o "Guardar" al editar). Al editar aparece "Eliminar producto".
 * Las fotos se siguen subiendo desde el panel web (se muestran aquí si ya tiene).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditorProducto(
    estado: EstadoProductos,
    alCambiar: ((Editor) -> Editor) -> Unit,
    alCerrar: () -> Unit,
    alGuardar: () -> Unit,
    alPedirEliminar: (Boolean) -> Unit,
    alEliminar: () -> Unit,
) {
    val ed = estado.editor ?: return
    val nuevo = ed.id == null

    Column(Modifier.fillMaxSize().background(Colores.Fondo).safeDrawingPadding().imePadding()) {
        // 1. Cerrar y título
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)) {
            IconButton(
                onClick = alCerrar,
                modifier = Modifier.size(44.dp).background(Colores.Blanco, RoundedCornerShape(12.dp)).border(1.dp, Colores.Borde, RoundedCornerShape(12.dp)),
            ) { Icon(painterResource(R.drawable.linea_volver), contentDescription = "Cerrar sin guardar", tint = Colores.Texto) }
            Spacer(Modifier.width(12.dp))
            Text(if (nuevo) "Nuevo producto" else "Editar producto", style = MaterialTheme.typography.headlineSmall, color = Colores.Texto, modifier = Modifier.semantics { heading() })
        }

        if (ed.cargando) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = Colores.Primario) }
            return@Column
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 18.dp).padding(bottom = 16.dp),
        ) {
            // 2. Fotos (solo para ver; se suben desde la web)
            Tarjeta(Modifier.fillMaxWidth()) {
                Text("Foto", style = MaterialTheme.typography.titleMedium, color = Colores.Texto)
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ImagenProducto(ed.foto, estado.categorias.firstOrNull { it.id == ed.categoriaId }?.icono, tam = 72.dp)
                    Spacer(Modifier.width(12.dp))
                    Text(
                        if (ed.foto != null) "Para cambiar las fotos entra al panel web." else "Sin foto se muestra el dibujo de la categoría. Las fotos se suben desde el panel web.",
                        style = MaterialTheme.typography.bodySmall, color = Colores.TextoSuave,
                    )
                }
            }

            // 3. Lo básico
            Tarjeta(Modifier.fillMaxWidth()) {
                Text("Lo básico", style = MaterialTheme.typography.titleMedium, color = Colores.Texto)
                Spacer(Modifier.height(10.dp))
                Etiqueta("Nombre del producto")
                Campo(ed.nombre, { v -> alCambiar { it.copy(nombre = v.take(80)) } }, "Ej: Torta de mil hojas")
                Spacer(Modifier.height(12.dp))
                Etiqueta("Categoría")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    estado.categorias.forEach { c ->
                        Chip(c.nombre, c.id == ed.categoriaId, Role.RadioButton) { alCambiar { it.copy(categoriaId = c.id) } }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Etiqueta("Descripción")
                Campo(ed.descripcion, { v -> alCambiar { it.copy(descripcion = v.take(1000)) } }, "Cuenta qué la hace especial", lineas = 4)
            }

            // 4. Detalles
            Tarjeta(Modifier.fillMaxWidth()) {
                Text("Detalles", style = MaterialTheme.typography.titleMedium, color = Colores.Texto)
                Interruptor("Vegano", ed.esVegano) { v -> alCambiar { it.copy(esVegano = v) } }
                Interruptor("Sin gluten", ed.sinGluten) { v -> alCambiar { it.copy(sinGluten = v) } }
                Interruptor("Se puede personalizar (texto, colores)", ed.personalizable) { v -> alCambiar { it.copy(personalizable = v) } }
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 6.dp)) {
                    Column(Modifier.weight(1f)) {
                        Text("Días de anticipación", style = MaterialTheme.typography.bodyLarge, color = Colores.Texto)
                        Text(if (ed.diasAnticipo == 0) "Se puede pedir para hoy" else "Se pide con ${ed.diasAnticipo} ${if (ed.diasAnticipo == 1) "día" else "días"} de anticipo", style = MaterialTheme.typography.bodySmall, color = Colores.TextoSuave)
                    }
                    Contador(ed.diasAnticipo, { v -> alCambiar { it.copy(diasAnticipo = v) } }, "días de anticipación", maximo = 30)
                }
            }

            // 5. Tamaños y precios
            Tarjeta(Modifier.fillMaxWidth()) {
                Text("Tamaños y precios", style = MaterialTheme.typography.titleMedium, color = Colores.Texto)
                Text("Precio desde \$500. Hasta 6 tamaños.", style = MaterialTheme.typography.bodySmall, color = Colores.TextoSuave)
                ed.tamanos.forEachIndexed { i, t ->
                    if (i > 0) HorizontalDivider(color = Colores.Borde, modifier = Modifier.padding(vertical = 8.dp)) else Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Bottom) {
                        Column(Modifier.weight(1.4f)) {
                            Etiqueta("Tamaño")
                            Campo(t.nombre, { v -> alCambiar { e -> e.copy(tamanos = e.tamanos.cambiar(i) { it.copy(nombre = v.take(40)) }) } }, "Ej: 15 porciones")
                        }
                        Column(Modifier.weight(0.8f)) {
                            Etiqueta("Porciones")
                            Campo(t.porciones, { v -> alCambiar { e -> e.copy(tamanos = e.tamanos.cambiar(i) { it.copy(porciones = v.filter(Char::isDigit).take(3)) }) } }, "-", numero = true)
                        }
                        Column(Modifier.weight(1.1f)) {
                            Etiqueta("Precio \$")
                            Campo(t.precio, { v -> alCambiar { e -> e.copy(tamanos = e.tamanos.cambiar(i) { it.copy(precio = v.filter(Char::isDigit).take(7)) }) } }, "14990", numero = true)
                        }
                    }
                    if (ed.tamanos.size > 1) {
                        BotonTexto("Quitar este tamaño", { alCambiar { e -> e.copy(tamanos = e.tamanos.filterIndexed { k, _ -> k != i }) } })
                    }
                }
                if (ed.tamanos.size < 6) {
                    BotonTexto("+ Agregar tamaño", { alCambiar { e -> e.copy(tamanos = e.tamanos + TamanoEditable()) } })
                }
            }

            // 6. Alérgenos
            if (estado.alergenos.isNotEmpty()) {
                Tarjeta(Modifier.fillMaxWidth()) {
                    Text("Contiene", style = MaterialTheme.typography.titleMedium, color = Colores.Texto)
                    Text("Marca los alérgenos: las clientas con alergias lo ven antes de comprar.", style = MaterialTheme.typography.bodySmall, color = Colores.TextoSuave)
                    Spacer(Modifier.height(8.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        estado.alergenos.forEach { a ->
                            val marcado = a.id in ed.alergenos
                            Chip(a.nombre, marcado, Role.Checkbox) {
                                alCambiar { e -> e.copy(alergenos = if (marcado) e.alergenos - a.id else if (e.alergenos.size < 6) e.alergenos + a.id else e.alergenos) }
                            }
                        }
                    }
                }
            }

            ed.error?.let { MensajeError(it) }

            // 7. Eliminar (solo al editar)
            if (!nuevo) {
                BotonSecundario("Eliminar producto", { alPedirEliminar(true) }, Modifier.fillMaxWidth(), color = Colores.Error, activo = !ed.guardando)
            }
        }

        // 8. Botones fijos abajo
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp)) {
            BotonSecundario("Descartar", alCerrar, Modifier.weight(1f).height(54.dp), activo = !ed.guardando)
            BotonPrincipal(if (nuevo) "Publicar producto" else "Guardar", alGuardar, Modifier.weight(1f), cargando = ed.guardando)
        }
    }

    // Confirmar antes de eliminar (boceto 18)
    if (ed.confirmarEliminar) {
        AlertDialog(
            onDismissRequest = { alPedirEliminar(false) },
            title = { Text("¿Eliminar ${ed.nombre}?", style = MaterialTheme.typography.titleLarge) },
            text = { Text("Deja de verse en tu tienda. Los pedidos que ya lo tienen lo siguen mostrando.") },
            confirmButton = { TextButton(onClick = alEliminar) { Text("Sí, eliminar", color = Colores.Error) } },
            dismissButton = { TextButton(onClick = { alPedirEliminar(false) }) { Text("Cancelar", color = Colores.Texto) } },
            containerColor = Colores.Fondo,
        )
    }
}

/** Cambia el elemento i de una lista. */
private fun <T> List<T>.cambiar(i: Int, f: (T) -> T): List<T> = mapIndexed { k, v -> if (k == i) f(v) else v }

/** Etiqueta pequeña arriba de un campo. */
@Composable
private fun Etiqueta(texto: String) {
    Text(texto, style = MaterialTheme.typography.labelMedium, color = Colores.Texto, modifier = Modifier.padding(bottom = 4.dp))
}

/** Campo de texto blanco con borde suave. numero: teclado de números. lineas > 1: varias líneas. */
@Composable
private fun Campo(valor: String, alCambiar: (String) -> Unit, ejemplo: String, numero: Boolean = false, lineas: Int = 1) {
    OutlinedTextField(
        value = valor,
        onValueChange = alCambiar,
        placeholder = { Text(ejemplo, color = Colores.TextoSuave.copy(alpha = 0.7f)) },
        singleLine = lineas == 1,
        minLines = lineas,
        textStyle = MaterialTheme.typography.bodyLarge,
        shape = RoundedCornerShape(14.dp),
        keyboardOptions = KeyboardOptions(keyboardType = if (numero) KeyboardType.Number else KeyboardType.Text),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = Colores.Blanco, unfocusedContainerColor = Colores.Blanco,
            focusedBorderColor = Colores.Primario, unfocusedBorderColor = Colores.Borde, cursorColor = Colores.Primario,
        ),
        modifier = Modifier.fillMaxWidth(),
    )
}

/** Fila con texto y un interruptor. */
@Composable
private fun Interruptor(texto: String, valor: Boolean, alCambiar: (Boolean) -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().toggleable(valor, role = Role.Switch, onValueChange = alCambiar).padding(vertical = 4.dp),
    ) {
        Text(texto, style = MaterialTheme.typography.bodyLarge, color = Colores.Texto, modifier = Modifier.weight(1f))
        Switch(checked = valor, onCheckedChange = null, colors = SwitchDefaults.colors(checkedTrackColor = Colores.Primario, checkedThumbColor = Colores.Blanco))
    }
}

/** Opción redonda que se marca (categoría o alérgeno). */
@Composable
private fun Chip(texto: String, activo: Boolean, rol: Role, alApretar: () -> Unit) {
    Text(
        texto,
        style = MaterialTheme.typography.labelMedium,
        color = if (activo) Colores.Blanco else Colores.Texto,
        modifier = Modifier
            .background(if (activo) Colores.Primario else Colores.Blanco, CircleShape)
            .border(1.dp, if (activo) Colores.Primario else Colores.Borde, CircleShape)
            .selectable(activo, role = rol, onClick = alApretar)
            .padding(horizontal = 14.dp, vertical = 7.dp),
    )
}
