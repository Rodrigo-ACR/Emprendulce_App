package cl.emprendulce.app.avisos

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context

/**
 * Canales de avisos de Android: la pastelería puede apagar o silenciar cada uno por separado
 * en los ajustes del celular. Los nombres van en el mismo orden de importancia.
 */
object Canales {
    const val PEDIDOS = "pedidos"
    const val INVENTARIO = "inventario"
    const val RESUMEN = "resumen"

    /** Crea los canales (si ya existen, Android no hace nada). */
    fun crear(contexto: Context) {
        val gestor = contexto.getSystemService(NotificationManager::class.java) ?: return
        gestor.createNotificationChannels(listOf(
            NotificationChannel(PEDIDOS, "Pedidos", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Pedidos nuevos y los que están por vencer"
            },
            NotificationChannel(INVENTARIO, "Inventario", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "Insumos que se están acabando"
            },
            NotificationChannel(RESUMEN, "Resumen de la mañana", NotificationManager.IMPORTANCE_LOW).apply {
                description = "Pedidos de hoy y qué falta, a las 8:00"
            },
        ))
    }

    /** El canal según el tipo de aviso que manda el servidor. */
    fun deTipo(tipo: String?): String = when (tipo) {
        "stock_bajo" -> INVENTARIO
        "resumen_dia" -> RESUMEN
        else -> PEDIDOS
    }
}
