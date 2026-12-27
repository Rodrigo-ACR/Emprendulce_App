package cl.emprendulce.app.datos.preferencias

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

// Archivo de preferencias de la app (solo cosas no sensibles, como si ya vio la carta de bienvenida)
private val Context.almacen by preferencesDataStore(name = "preferencias")

/** Preferencias pequeñas de la app, guardadas en el teléfono. */
class Preferencias(private val contexto: Context) {

    private val cartasVistas = stringSetPreferencesKey("cartas_vistas")
    private val pidioAvisos = booleanPreferencesKey("pidio_permiso_avisos")

    /** true si esta cuenta ya abrió la carta de bienvenida (se guarda por id de usuario, no por nombre). */
    suspend fun cartaVista(idUsuario: String): Boolean =
        contexto.almacen.data.map { it[cartasVistas].orEmpty() }.first().contains(idUsuario)

    /** Marca la carta de bienvenida como vista para esta cuenta. */
    suspend fun marcarCartaVista(idUsuario: String) {
        contexto.almacen.edit { it[cartasVistas] = it[cartasVistas].orEmpty() + idUsuario }
    }

    /** true si ya se pidió el permiso de avisos una vez (no se insiste: después se activa en Más > Notificaciones). */
    suspend fun pidioPermisoAvisos(): Boolean = contexto.almacen.data.map { it[pidioAvisos] ?: false }.first()

    /** Marca que ya se pidió el permiso de avisos. */
    suspend fun marcarPermisoAvisosPedido() {
        contexto.almacen.edit { it[pidioAvisos] = true }
    }
}
