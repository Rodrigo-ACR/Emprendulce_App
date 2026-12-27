package cl.emprendulce.app.ui.pantallas.avisos

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.emprendulce.app.datos.avisos.RepositorioAvisos
import cl.emprendulce.app.datos.modelos.Aviso
import cl.emprendulce.app.datos.red.comoErrorApi
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** Lo que muestra la pantalla de avisos. permitidos: si Android deja mostrar avisos en este celular. */
data class EstadoAvisos(
    val avisos: List<Aviso> = emptyList(),
    val cargando: Boolean = true,
    val error: String? = null,
    val cargadoUnaVez: Boolean = false,
    val permitidos: Boolean = true,
) {
    /** Los avisos separados en "Hoy", "Ayer" y "Antes", sin grupos vacíos. */
    fun grupos(hoy: LocalDate = LocalDate.now(CHILE)): List<Pair<String, List<Aviso>>> {
        val porDia = avisos.groupBy { a ->
            val dia = a.creadoEn?.atZone(CHILE)?.toLocalDate()
            when (dia) {
                hoy -> "Hoy"
                hoy.minusDays(1) -> "Ayer"
                else -> "Antes"
            }
        }
        return listOf("Hoy", "Ayer", "Antes").mapNotNull { g -> porDia[g]?.let { g to it } }
    }

    companion object { val CHILE: ZoneId = ZoneId.of("America/Santiago") }
}

/**
 * Historial de avisos (Más > Notificaciones). Al abrir carga los últimos 50 y los marca como leídos
 * en el servidor; en pantalla se siguen viendo como nuevos hasta la próxima vez, para que se noten.
 */
class AvisosViewModel(private val repo: RepositorioAvisos) : ViewModel() {

    private val _estado = MutableStateFlow(EstadoAvisos())
    val estado: StateFlow<EstadoAvisos> = _estado.asStateFlow()

    /** Carga el historial y marca todo como leído. */
    fun cargar() {
        viewModelScope.launch {
            _estado.update { it.copy(cargando = true, error = null) }
            try {
                val h = repo.historial()
                _estado.update { it.copy(avisos = h.avisos, cargando = false, cargadoUnaVez = true) }
                if (h.sinLeer > 0) runCatching { repo.marcarLeidas() }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _estado.update { it.copy(cargando = false, error = e.comoErrorApi().message) }
            }
        }
    }

    /** La pantalla avisa si Android tiene los avisos permitidos (cambia si la persona los activa en ajustes). */
    fun permisos(permitidos: Boolean) = _estado.update { it.copy(permitidos = permitidos) }

    /** Vuelve a registrar el celular (por ejemplo, después de dar el permiso). */
    fun registrar() {
        viewModelScope.launch { repo.registrarEsteCelular() }
    }

    companion object {
        /** "14:05" si es de hoy, "ayer 14:05", o "24 dic". */
        fun hora(i: Instant?, hoy: LocalDate = LocalDate.now(EstadoAvisos.CHILE)): String {
            if (i == null) return ""
            val z = i.atZone(EstadoAvisos.CHILE)
            val hm = "%02d:%02d".format(z.hour, z.minute)
            return when (z.toLocalDate()) {
                hoy -> hm
                hoy.minusDays(1) -> "ayer $hm"
                else -> z.toLocalDate().format(java.time.format.DateTimeFormatter.ofPattern("d MMM", java.util.Locale.forLanguageTag("es-CL"))).trimEnd('.')
            }
        }
    }
}
