package cl.emprendulce.app.ui.pantallas.pedidos

import androidx.compose.ui.graphics.Color
import cl.emprendulce.app.datos.modelos.PedidoPanel
import cl.emprendulce.app.ui.tema.Colores

/** Cómo se muestra un estado: texto de la etiqueta, fondo y color de letra (los mismos del panel web). */
data class EstadoVisible(val texto: String, val fondo: Color, val color: Color)

/** El nombre y los colores de cada estado del pedido. */
fun estadoVisible(estado: String): EstadoVisible = when (estado) {
    "pagado" -> EstadoVisible("Nuevo", Colores.Portada, Colores.Primario)
    "aceptado" -> EstadoVisible("Aceptado", Colores.AvisoFondo, Colores.CafeClaro)
    "preparando" -> EstadoVisible("Preparando", Colores.AvisoFondo, Colores.CafeClaro)
    "listo" -> EstadoVisible("Listo", Colores.ExitoFondo, Colores.Exito)
    "en_camino" -> EstadoVisible("En camino", Colores.SecundarioFondo, Colores.Texto)
    "entregado" -> EstadoVisible("Entregado", Colores.ExitoFondo, Colores.Exito)
    "cancelado" -> EstadoVisible("Rechazado", Colores.ErrorFondo, Colores.Error)
    else -> EstadoVisible(estado.replace('_', ' '), Colores.Borde, Colores.Texto)
}

/** El siguiente paso del pedido: a qué estado pasa y qué dice el botón. Null si ya terminó. */
data class Paso(val estado: String, val boton: String)

/** Igual que en la web: aceptar, empezar a preparar, marcar listo y entregar (o salir a despacho). */
fun siguientePaso(p: PedidoPanel): Paso? = when (p.estado) {
    "pagado" -> Paso("aceptado", "Aceptar")
    "aceptado" -> Paso("preparando", "Empezar a preparar")
    "preparando" -> Paso("listo", "Marcar como listo")
    "listo" -> if (p.esDespacho) Paso("en_camino", "Salió a despacho") else Paso("entregado", "Entregado")
    "en_camino" -> Paso("entregado", "Entregado")
    else -> null
}

/** Las pestañas de Pedidos y qué estados junta cada una. */
enum class Pestana(val titulo: String, val estados: Set<String>) {
    Nuevos("Nuevos", setOf("pagado")),
    EnPreparacion("En prep.", setOf("aceptado", "preparando")),
    Listos("Listos", setOf("listo", "en_camino")),
    Terminados("Terminados", setOf("entregado", "cancelado")),
}

/** Motivos rápidos para rechazar (los mismos de la web). La clienta los ve y le llegan por correo. */
val MOTIVOS_RECHAZO = listOf(
    "No alcanzo a prepararlo para esa fecha",
    "Me faltan ingredientes",
    "No despacho a esa dirección",
    "Ese día no atiendo",
)
