package cl.emprendulce.app.datos.modelos

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import java.time.Instant

// Lo que viaja entre la app y el BFF. Los nombres calzan con lo que responde cada microservicio.

// ---------- Usuarios ----------

/** Una persona como la devuelve Usuarios (nunca trae RUT, teléfono ni secretos). */
@Serializable
data class UsuarioVista(
    val id: String,
    val nombre: String,
    val rol: String,
    val avatar: JsonObject? = null,
    val dosPasosActiva: Boolean = false,
    val verificado: Boolean = false,
) {
    /** Primer nombre, para saludar ("Hola, Rosa"). */
    val primerNombre: String get() = nombre.trim().substringBefore(' ')

    /** Nombre del avatar elegido (por ejemplo "chef-mujer"); si no viene, el de siempre. */
    val avatarNombre: String
        get() = (avatar?.get("avatar") as? JsonPrimitive)?.contentOrNull ?: "usuario-11"

    /** Colores cambiados del avatar { "#ORIGINAL": "#NUEVO" } (se revisan antes de usarlos). */
    val avatarColores: Map<String, String>
        get() = (avatar?.get("colores") as? JsonObject)?.mapNotNull { (k, v) ->
            (v as? JsonPrimitive)?.contentOrNull?.let { k to it }
        }?.toMap() ?: emptyMap()

    /** La app es solo para pastelerías. */
    val esPasteleria: Boolean get() = rol == "pasteleria"
}

/** Respuesta de POST /usuarios/sesion: si pide código, viene el correo oculto; si no, la persona. */
@Serializable
data class RespuestaSesion(
    val pideCodigo: Boolean,
    val correoOculto: String? = null,
    val usuario: UsuarioVista? = null,
)

/** Lo que se manda para revisar el código de 6 números. */
@Serializable
data class Verificar(val codigo: String, val confiarDispositivo: Boolean)

@Serializable
data class RespuestaVerificar(val usuario: UsuarioVista)

// ---------- Pedidos ----------

/** Resumen del panel de la pastelería (sin montos: el dinero va en Ganancias). */
@Serializable
data class Resumen(
    val ahora: Ahora,
    val dias: List<Dia> = emptyList(),
    val masPedidos: List<MasPedido> = emptyList(),
    val proximas: List<Proxima> = emptyList(),
)

/** Cómo está la pastelería en este momento. */
@Serializable
data class Ahora(
    @SerialName("por_aceptar") val porAceptar: Int = 0,
    @Serializable(with = FechaFlexible::class) @SerialName("aceptar_antes") val aceptarAntes: Instant? = null,
    val preparando: Int = 0,
    val listos: Int = 0,
    @SerialName("para_hoy") val paraHoy: Int = 0,
)

/** Pedidos de un día (últimos 7 días). */
@Serializable
data class Dia(val dia: String, val pedidos: Int)

/** Lo más pedido de los últimos 30 días. */
@Serializable
data class MasPedido(val nombre: String, val unidades: Int)

/** Una próxima entrega. */
@Serializable
data class Proxima(
    val codigo: String,
    val estado: String,
    @SerialName("tipo_entrega") val tipoEntrega: String,
    @Serializable(with = FechaFlexible::class) @SerialName("entrega_programada") val entregaProgramada: Instant? = null,
    val clienta: String,
)

/** Un pedido como lo ve la pastelería en su tablero (GET /pedidos/panel). */
@Serializable
data class PedidoPanel(
    val codigo: String,
    val estado: String,
    @SerialName("tipo_entrega") val tipoEntrega: String,
    @Serializable(with = FechaFlexible::class) @SerialName("entrega_programada") val entregaProgramada: Instant? = null,
    val total: Int = 0,
    val ganancia: Int = 0,
    val subtotal: Int = 0,
    val despacho: Int = 0,
    val comision: Int = 0,
    @SerialName("motivo_rechazo") val motivoRechazo: String? = null,
    @SerialName("alergia_avisada") val alergiaAvisada: String? = null,
    val nota: String? = null,
    @Serializable(with = FechaFlexible::class) @SerialName("aceptar_antes") val aceptarAntes: Instant? = null,
    val clienta: String = "",
    @SerialName("clienta_avatar") val clientaAvatar: String = "usuario-11",
    @SerialName("clienta_colores") val clientaColores: Map<String, String> = emptyMap(),
    @SerialName("pedidos_contigo") val pedidosContigo: Int = 1,
    val direccion: String? = null,
    val items: List<ItemPedido> = emptyList(),
) {
    /** true si es con despacho a domicilio. */
    val esDespacho: Boolean get() = tipoEntrega == "despacho"

    /** Resumen corto de lo que pidió ("1 Torta tres leches" o "2 productos"). */
    val resumenItems: String
        get() = when (items.size) {
            0 -> "Sin productos"
            1 -> "${items[0].cantidad} ${items[0].nombre}"
            else -> "${items.sumOf { it.cantidad }} productos"
        }
}

/** Una línea del pedido, con lo que la clienta pidió escribir o decorar. */
@Serializable
data class ItemPedido(
    val nombre: String,
    val cantidad: Int = 1,
    @SerialName("precio_unitario") val precioUnitario: Int = 0,
    val texto: String? = null,
)

/** Lo que se manda para mover un pedido de estado (el motivo es obligatorio al rechazar). */
@Serializable
data class CambioEstado(val estado: String, val motivo: String? = null)

// ---------- Producción (microservicio Producción, solo la app) ----------

/** Un producto de la producción de hoy (unidades: lo que se va a hornear; sugerido: según los mismos días anteriores). */
@Serializable
data class ItemProduccion(
    val productoId: String,
    val nombre: String,
    val categoria: String = "",
    val icono: String? = null,
    val foto: String? = null,
    val pedidas: Int = 0,
    val promedio: Double = 0.0,
    val sugerido: Int = 0,
    val unidades: Int = 0,
    val hecho: Boolean = false,
    val hasta: String? = null,
) {
    /** "3 pedidas + 1 extra, hasta 10:00", "Solo vitrina" o "Agregado a mano". */
    val detalle: String
        get() {
            val extra = unidades - pedidas
            val base = when {
                pedidas == 0 -> if (sugerido > 0) "Solo vitrina" else "Agregado a mano"
                extra > 0 -> "$pedidas ${if (pedidas == 1) "pedida" else "pedidas"} + $extra extra"
                else -> "$pedidas ${if (pedidas == 1) "pedida" else "pedidas"}"
            }
            return if (hasta != null) "$base, hasta $hasta" else base
        }
}

/** La sugerencia destacada de la predicción. historial: lo vendido los últimos 4 días iguales (del más antiguo al más nuevo). */
@Serializable
data class SugerenciaProduccion(
    val productoId: String,
    val nombre: String,
    val texto: String,
    val historial: List<Int> = emptyList(),
    val sugerido: Int = 0,
)

/** Un producto que se puede agregar a mano a la producción de hoy. */
@Serializable
data class OpcionProducto(val productoId: String, val nombre: String)

/** La producción de hoy completa (GET /produccion/hoy). */
@Serializable
data class ProduccionHoy(
    val dia: String,
    val fecha: String = "",
    val items: List<ItemProduccion> = emptyList(),
    val sugerencia: SugerenciaProduccion? = null,
    val otros: List<OpcionProducto> = emptyList(),
    val listos: Int = 0,
)

/** Lo que se guarda de un producto: unidades y si ya está listo. */
@Serializable
data class Tanda(val unidades: Int, val hecho: Boolean)

// ---------- Merma Cero ----------

/** Un producto para contar lo que sobró. */
@Serializable
data class ProductoMerma(
    val productoId: String,
    val nombre: String,
    val categoria: String = "",
    val icono: String? = null,
    val foto: String? = null,
    val precio: Int = 0,
    val horneadosHoy: Int = 0,
)

/** Un pack publicado. */
@Serializable
data class PackMerma(
    val id: String,
    val titulo: String,
    val descripcion: String? = null,
    val precioOriginal: Int = 0,
    val precio: Int = 0,
    val cantidad: Int = 0,
    val disponibles: Int = 0,
    val vendidos: Int = 0,
    @Serializable(with = FechaFlexible::class) val retiroHasta: Instant? = null,
    @Serializable(with = FechaFlexible::class) val creadoEn: Instant? = null,
    val vigente: Boolean = false,
)

/** Pantalla de Merma Cero (GET /merma/hoy). */
@Serializable
data class MermaHoy(
    val kgSalvados: Double = 0.0,
    val nivel: String? = null,
    val productos: List<ProductoMerma> = emptyList(),
    val packs: List<PackMerma> = emptyList(),
)

/** Lo que sobró de un producto. */
@Serializable
data class Sobra(val productoId: String, val cantidad: Int)

/** Lo que se manda para ver o publicar los packs. */
@Serializable
data class PedidoPacks(
    val sobras: List<Sobra>,
    val packs: Int,
    val precio: Int? = null,
    val retiroHasta: String? = null,
)

@Serializable
data class LineaPack(val nombre: String, val cantidad: Int)

/** Cómo quedan los packs antes de publicar. */
@Serializable
data class VistaPreviaPacks(
    val porPack: List<LineaPack> = emptyList(),
    val descripcion: String = "",
    val packs: Int = 1,
    val precioOriginal: Int = 0,
    val precioSugerido: Int = 0,
    val descuentoSugerido: Int = 0,
    val kgPorPack: Double = 0.0,
    val fueraDelReparto: List<String> = emptyList(),
)

// ---------- Ganancias (microservicio Producción, solo la app) ----------

/** Un mes para elegir ("2026-12", "Diciembre"). */
@Serializable
data class MesGanancias(val mes: String, val nombre: String)

/** Ventas de una semana del mes. */
@Serializable
data class SemanaGanancias(val etiqueta: String, val ventas: Long = 0)

/** El producto que más plata trajo en el mes. */
@Serializable
data class MasRentable(val nombre: String, val icono: String? = null, val foto: String? = null, val porcentaje: Int = 0, val ventas: Long = 0)

/** Merma Cero del mes. */
@Serializable
data class MermaMes(val kgSalvados: Double = 0.0, val packsVendidos: Int = 0, val ventasPacks: Long = 0)

@Serializable
data class ProximoPago(val fecha: String, val texto: String)

/**
 * Ganancias de un mes (GET /ganancias?mes=2026-12).
 * ganancia = ventas - comisión; recibes = ganancia + despacho (el despacho lo hace la pastelería).
 * variacion: % de ventas contra el mes anterior (null si el mes anterior no tuvo ventas).
 */
@Serializable
data class ResumenGanancias(
    val mes: String,
    val meses: List<MesGanancias> = emptyList(),
    val ventas: Long = 0,
    val comision: Long = 0,
    val porcentajeComision: Int = 0,
    val ganancia: Long = 0,
    val despacho: Long = 0,
    val recibes: Long = 0,
    val pedidos: Int = 0,
    val variacion: Int? = null,
    val semanas: List<SemanaGanancias> = emptyList(),
    val masRentable: MasRentable? = null,
    val merma: MermaMes = MermaMes(),
    val proximoPago: ProximoPago? = null,
)

// ---------- Catálogo (panel de la pastelería, el mismo que usa la web) ----------

/** Un producto en la lista del panel. promedio y resenas: sus reseñas publicadas. */
@Serializable
data class ProductoPanel(
    val id: String,
    val nombre: String,
    val foto: String? = null,
    val categoria: String = "",
    val icono: String? = null,
    val visible: Boolean = true,
    val vegano: Boolean = false,
    val precioDesde: Int = 0,
    val tamanos: Int = 0,
    val promedio: Double = 0.0,
    val resenas: Int = 0,
)

/** Un tamaño con su precio (id null = tamaño nuevo). */
@Serializable
data class TamanoProducto(val id: String? = null, val nombre: String, val porciones: Int? = null, val precio: Int)

/** Un producto para editar (GET /catalogo/panel/productos/{id}) y lo que se manda al guardar. */
@Serializable
data class EdicionProducto(
    val id: String? = null,
    val nombre: String = "",
    val descripcion: String? = null,
    val foto: String? = null,
    val categoriaId: Int = 1,
    val esVegano: Boolean = false,
    val sinGluten: Boolean = false,
    val personalizable: Boolean = false,
    val diasAnticipo: Int = 0,
    val visible: Boolean = true,
    val tamanos: List<TamanoProducto> = emptyList(),
    val alergenos: List<Int> = emptyList(),
)

/** Lo que se manda para crear o editar un producto (las reglas las revisa Catálogo). */
@Serializable
data class FormProducto(
    val nombre: String,
    val descripcion: String?,
    val categoriaId: Int,
    val esVegano: Boolean,
    val sinGluten: Boolean,
    val personalizable: Boolean,
    val diasAnticipo: Int,
    val tamanos: List<TamanoProducto>,
    val alergenos: List<Int>,
)

@Serializable
data class Categoria(val id: Int, val nombre: String, val slug: String = "", val icono: String? = null)

@Serializable
data class Alergeno(val id: Int, val nombre: String)

@Serializable
data class CambiarVisible(val visible: Boolean)

@Serializable
data class IdCreado(val id: String)

/** Un día con su horario. dia: 0 domingo ... 6 sábado. */
@Serializable
data class Horario(val dia: Int, val abre: String, val cierra: String)

/** Un período cerrado (vacaciones o feriado). Fechas "2026-12-31". */
@Serializable
data class DiaCerrado(val id: String, val desde: String, val hasta: String, val motivo: String? = null)

@Serializable
data class NuevoCerrado(val desde: String, val hasta: String, val motivo: String?)

/** Mi tienda (GET /catalogo/panel/tienda). */
@Serializable
data class Tienda(
    val nombre: String,
    val slug: String = "",
    val direccion: String? = null,
    val comuna: String? = null,
    val historia: String? = null,
    val fotoChef: String? = null,
    val fotoLocal: String? = null,
    val tema: String = "frutilla-crema",
    val radioDespachoKm: Double = 0.0,
    val costoDespacho: Int = 0,
    val verificada: Boolean = false,
    val horarios: List<Horario> = emptyList(),
    val instagram: String? = null,
    val whatsapp: String? = null,
    val pausada: Boolean = false,
    val mensajePausa: String? = null,
    val diasCerrados: List<DiaCerrado> = emptyList(),
)

/** Lo que se manda al guardar Mi tienda (las fotos no se tocan aquí). */
@Serializable
data class FormTienda(
    val historia: String?,
    val tema: String,
    val radioDespachoKm: Double,
    val costoDespacho: Int,
    val horarios: List<Horario>,
    val instagram: String?,
    val whatsapp: String?,
    val pausada: Boolean,
    val mensajePausa: String?,
)

// ---------- Inventario (microservicio Producción) ----------

/** Un insumo. faltaManana: lo que faltaría con los pedidos de mañana. nivel: barra de 0 a 1. */
@Serializable
data class Insumo(
    val id: String,
    val nombre: String,
    val unidad: String,
    val stock: Double,
    val minimo: Double,
    val costo: Int = 0,
    val venceEn: String? = null,
    val porAcabarse: Boolean = false,
    val nivel: Double = 0.0,
    val faltaManana: Double = 0.0,
    val enRecetas: Int = 0,
)

/** El inventario con el aviso de arriba (null si no hay nada que avisar). */
@Serializable
data class ResumenInventario(val insumos: List<Insumo> = emptyList(), val porAcabarse: Int = 0, val aviso: String? = null)

/** Lo que se manda al agregar o editar un insumo. */
@Serializable
data class FormInsumo(val nombre: String, val unidad: String, val stock: Double, val minimo: Double, val costo: Int, val venceEn: String? = null)

/** Cuánto sumar o restar al stock. */
@Serializable
data class AjusteStock(val cantidad: Double)

/** El stock después de un ajuste. */
@Serializable
data class StockNuevo(val stock: Double)

// ---------- Avisos al celular (microservicio Notificaciones) ----------

/** Un aviso del historial. enlace: a dónde lleva al tocarlo ("pedido:ED-20512", "inventario", "produccion"). */
@Serializable
data class Aviso(
    val id: String,
    val tipo: String,
    val titulo: String,
    val cuerpo: String? = null,
    val enlace: String? = null,
    val leida: Boolean = false,
    @Serializable(with = FechaFlexible::class) val creadoEn: Instant? = null,
)

/** Los últimos avisos y cuántos no se han leído. */
@Serializable
data class HistorialAvisos(val avisos: List<Aviso> = emptyList(), val sinLeer: Int = 0)

/** El token de este celular para recibir avisos. */
@Serializable
data class DispositivoPush(val token: String, val modelo: String? = null)

// ---------- Miga, la asistente (microservicio Miga) ----------

/** Lo que muestra el chat al abrir: saludo, preguntas sugeridas y mensajes que quedan hoy. */
@Serializable
data class InicioMiga(val saludo: String = "", val sugerencias: List<String> = emptyList(), val modo: String = "prueba", val restantes: Int = 0)

/** La pastelería de una tarjeta de producto (lo público). */
@Serializable
data class PasteleriaResumen(val nombre: String = "", val slug: String = "", val verificada: Boolean = false, val promedio: Double = 0.0, val totalResenas: Int = 0)

/** Un producto como lo ve la clienta (tarjetas de Miga y de la carta). */
@Serializable
data class TarjetaProducto(
    val id: String,
    val nombre: String,
    val slug: String = "",
    val foto: String? = null,
    val categoria: String? = null,
    val icono: String? = null,
    val vegano: Boolean = false,
    val sinGluten: Boolean = false,
    val precioDesde: Int = 0,
    val pasteleria: PasteleriaResumen? = null,
)

/** De dónde sacó Miga lo que dice (preguntas, políticas, datos de la pastelería o el recetario). */
@Serializable
data class FuenteMiga(val titulo: String, val fuente: String = "", val slug: String? = null)

/** Una receta del recetario de Miga (va en el "papelito"). */
@Serializable
data class RecetaMiga(
    val titulo: String,
    val porciones: String = "",
    val tiempo: String = "",
    val dificultad: String = "",
    val ingredientes: List<String> = emptyList(),
    val pasos: List<String> = emptyList(),
    val alergenos: String = "",
)

/** La respuesta de Miga. bloqueado: el mensaje se rechazó por seguridad. */
@Serializable
data class RespuestaMiga(
    val texto: String = "",
    val tarjetas: List<TarjetaProducto> = emptyList(),
    val fuentes: List<FuenteMiga> = emptyList(),
    val receta: RecetaMiga? = null,
    val bloqueado: Boolean = false,
    val restantes: Int? = null,
)

/** Lo que se le escribe a Miga. */
@Serializable
data class MensajeMiga(val texto: String)

// ---------- Mi carta (perfil público de la pastelería) ----------

/** Si la pastelería recibe pedidos (pausa y próximos días cerrados). */
@Serializable
data class Disponibilidad(val pausada: Boolean = false, val mensajePausa: String? = null, val cerrados: List<NuevoCerrado> = emptyList())

/** El perfil público: lo mismo que ve la clienta en emprendulce.cl/p/slug. */
@Serializable
data class PerfilPublico(
    val nombre: String,
    val slug: String = "",
    val historia: String? = null,
    val direccion: String? = null,
    val comuna: String? = null,
    val verificada: Boolean = false,
    val promedio: Double = 0.0,
    val totalResenas: Int = 0,
    val costoDespacho: Int = 0,
    val horarios: List<Horario> = emptyList(),
    val productos: List<TarjetaProducto> = emptyList(),
    val disponibilidad: Disponibilidad? = null,
)

/** Un tamaño con su precio, como lo ve la clienta. */
@Serializable
data class TamanoPublico(val id: String = "", val nombre: String, val porciones: Int? = null, val precio: Int)

/** Promedio y cantidad de reseñas de un producto. */
@Serializable
data class ResenasResumen(val promedio: Double = 0.0, val total: Int = 0)

/** El detalle público de un producto (GET /catalogo/productos/{id}). */
@Serializable
data class DetallePublico(
    val id: String,
    val nombre: String,
    val descripcion: String? = null,
    val foto: String? = null,
    val categoria: Categoria? = null,
    val vegano: Boolean = false,
    val sinGluten: Boolean = false,
    val personalizable: Boolean = false,
    val diasAnticipo: Int = 0,
    val tamanos: List<TamanoPublico> = emptyList(),
    val alergenos: List<Alergeno> = emptyList(),
    val resenas: ResenasResumen? = null,
    val fotos: List<String> = emptyList(),
)
