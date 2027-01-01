package cl.emprendulce.app.avisos

/**
 * A dónde lleva un aviso al tocarlo. El texto viene del servidor o de un Intent
 * (otra app podría mandar cualquier cosa), así que solo se aceptan estas formas exactas.
 */
sealed interface Destino {
    data class Pedido(val codigo: String) : Destino
    data object Inventario : Destino
    data object Produccion : Destino
}

object Enlaces {
    /** Código de pedido como los que arma la base: ED- y números. */
    private val PEDIDO = Regex("^pedido:(ED-[0-9]{1,10})$")

    /** "pedido:ED-20512" -> Pedido("ED-20512"); "inventario" -> Inventario; cualquier otra cosa -> null. */
    fun leer(enlace: String?): Destino? = when {
        enlace == null -> null
        enlace == "inventario" -> Destino.Inventario
        enlace == "produccion" -> Destino.Produccion
        else -> PEDIDO.matchEntire(enlace)?.let { Destino.Pedido(it.groupValues[1]) }
    }
}
