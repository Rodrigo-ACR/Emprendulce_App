package cl.emprendulce.app.ui.pantallas.pedidos

import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.maxLength
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import cl.emprendulce.app.datos.modelos.PedidoPanel
import cl.emprendulce.app.ui.componentes.BotonSecundario
import cl.emprendulce.app.ui.tema.Colores
import cl.emprendulce.app.util.Plata

/**
 * Hoja que sube desde abajo para rechazar un pedido.
 * El motivo es obligatorio (mínimo 5 letras, máximo 200): la clienta lo ve y le llega por correo.
 * Al confirmar, Pedidos devuelve la plata.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun HojaRechazo(p: PedidoPanel, alCancelar: () -> Unit, alConfirmar: (String) -> Unit) {
    val hoja = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val motivo = rememberTextFieldState()
    val texto = motivo.text.toString()

    ModalBottomSheet(onDismissRequest = alCancelar, sheetState = hoja, containerColor = Colores.Fondo) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).navigationBarsPadding().imePadding().padding(bottom = 16.dp)) {
            // 1. Qué va a pasar
            Text("¿Rechazar el pedido de ${p.clienta}?", style = MaterialTheme.typography.titleLarge, color = Colores.Texto, modifier = Modifier.semantics { heading() })
            Spacer(Modifier.height(6.dp))
            Text(
                "Le devolvemos ${Plata.formato(p.total)} y el pedido queda cancelado. Le llega un correo con el motivo.",
                style = MaterialTheme.typography.bodyMedium,
                color = Colores.TextoSuave,
            )
            Spacer(Modifier.height(14.dp))

            // 2. Motivos rápidos (al tocar uno se escribe en el campo)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                MOTIVOS_RECHAZO.forEach { m ->
                    val elegido = texto == m
                    Text(
                        m,
                        style = MaterialTheme.typography.labelMedium,
                        color = Colores.Texto,
                        modifier = Modifier
                            .background(if (elegido) Colores.Portada else Colores.Blanco, CircleShape)
                            .border(1.5.dp, if (elegido) Colores.Primario else Colores.Borde, CircleShape)
                            .selectable(selected = elegido, role = Role.RadioButton) { motivo.setTextAndPlaceCursorAtEnd(m) }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
            }
            Spacer(Modifier.height(14.dp))

            // 3. Motivo escrito
            Text("Motivo (lo ve la clienta)", style = MaterialTheme.typography.labelMedium, color = Colores.Texto)
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(
                state = motivo,
                inputTransformation = InputTransformation.maxLength(200),
                lineLimits = TextFieldLineLimits.MultiLine(minHeightInLines = 2, maxHeightInLines = 4),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
                supportingText = { Text("${texto.length}/200") },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = Colores.Blanco,
                    unfocusedContainerColor = Colores.Blanco,
                    focusedBorderColor = Colores.Primario,
                    unfocusedBorderColor = Colores.Borde,
                    cursorColor = Colores.Primario,
                ),
            )
            Spacer(Modifier.height(12.dp))

            // 4. Confirmar o volver
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                BotonSecundario("Volver", alCancelar, Modifier.weight(1f))
                androidx.compose.material3.Button(
                    onClick = { alConfirmar(texto) },
                    enabled = texto.trim().length >= 5,
                    modifier = Modifier.weight(1f).height(48.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Colores.Error, contentColor = Colores.Blanco),
                ) { Text("Sí, rechazar", style = MaterialTheme.typography.labelLarge) }
            }
        }
    }
}
