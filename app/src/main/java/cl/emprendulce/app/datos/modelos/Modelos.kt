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
