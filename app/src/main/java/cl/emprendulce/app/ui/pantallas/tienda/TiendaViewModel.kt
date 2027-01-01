package cl.emprendulce.app.ui.pantallas.tienda

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.emprendulce.app.datos.catalogo.RepositorioCatalogo
import cl.emprendulce.app.datos.modelos.FormTienda
import cl.emprendulce.app.datos.modelos.Horario
import cl.emprendulce.app.datos.modelos.Tienda
import cl.emprendulce.app.datos.red.comoErrorApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Un día del horario mientras se edita (abierto o cerrado, con sus horas como texto "09:00"). */
data class DiaEditable(val dia: Int, val abierto: Boolean, val abre: String, val cierra: String)

/** Mi tienda mientras se edita. */
data class FormularioTienda(
    val historia: String = "",
    val tema: String = "frutilla-crema",
    val radioDespachoKm: Double = 0.0,
    val costoDespacho: Int = 0,
    val dias: List<DiaEditable> = (0..6).map { DiaEditable(it, false, "09:00", "19:00") },
    val instagram: String = "",
    val whatsapp: String = "",
    val pausada: Boolean = false,
    val mensajePausa: String = "",
)

/** Todo lo que muestra Mi tienda. */
data class EstadoTienda(
    val tienda: Tienda? = null,
    val form: FormularioTienda = FormularioTienda(),
    val cargando: Boolean = true,
    val error: String? = null,
    val guardando: Boolean = false,
    val cambios: Boolean = false,
    val errorForm: String? = null,
    val aviso: String? = null,
)

private val HORA = Regex("^([01]\\d|2[0-3]):[0-5]\\d$")

/**
 * Mi tienda: pausar la tienda, tema, historia, contacto, despacho, horarios y días cerrados.
 * Se guarda todo junto con "Guardar cambios" (los días cerrados se agregan y borran al tiro).
 */
class TiendaViewModel(private val repo: RepositorioCatalogo) : ViewModel() {

    private val _estado = MutableStateFlow(EstadoTienda())
    val estado: StateFlow<EstadoTienda> = _estado.asStateFlow()

    /** Carga Mi tienda y llena el formulario. */
    fun cargar() {
        viewModelScope.launch {
            _estado.update { it.copy(cargando = true, error = null) }
            try {
                val t = repo.tienda()
                _estado.update { it.copy(tienda = t, form = aFormulario(t), cargando = false, cambios = false) }
            } catch (e: Exception) {
                _estado.update { it.copy(cargando = false, error = e.comoErrorApi().message) }
            }
        }
    }

    /** Cambia el formulario (queda marcado que hay cambios sin guardar). */
    fun cambiar(f: (FormularioTienda) -> FormularioTienda) = _estado.update { it.copy(form = f(it.form), cambios = true, errorForm = null) }

    /** Revisa y guarda. */
    fun guardar() {
        val e = _estado.value
        if (e.guardando) return
        revisar(e.form)?.let { msg -> _estado.update { it.copy(errorForm = msg) }; return }
        viewModelScope.launch {
            _estado.update { it.copy(guardando = true) }
            try {
                val t = repo.guardarTienda(aEnvio(e.form))
                _estado.update { it.copy(tienda = t, form = aFormulario(t), guardando = false, cambios = false, aviso = "Tu tienda quedó guardada.") }
            } catch (ex: Exception) {
                _estado.update { it.copy(guardando = false, errorForm = ex.comoErrorApi().message) }
            }
        }
    }

    /** Agrega un período cerrado (fechas "2026-12-31"). */
    fun agregarCerrado(desde: String, hasta: String, motivo: String?) {
        viewModelScope.launch {
            try {
                val t = repo.agregarCerrado(desde, hasta, motivo?.trim()?.ifEmpty { null })
                _estado.update { it.copy(tienda = t, aviso = "Días cerrados agregados.") }
            } catch (ex: Exception) {
                _estado.update { it.copy(aviso = ex.comoErrorApi().message) }
            }
        }
    }

    /** Borra un período cerrado. */
    fun borrarCerrado(id: String) {
        viewModelScope.launch {
            try {
                val t = repo.borrarCerrado(id)
                _estado.update { it.copy(tienda = t, aviso = "Período borrado.") }
            } catch (ex: Exception) {
                _estado.update { it.copy(aviso = ex.comoErrorApi().message) }
            }
        }
    }

    /** Borra el aviso cuando ya se mostró. */
    fun avisoVisto() = _estado.update { it.copy(aviso = null) }

    companion object {
        /** De lo que guarda Catálogo al formulario (los días sin horario quedan cerrados). */
        fun aFormulario(t: Tienda) = FormularioTienda(
            historia = t.historia.orEmpty(), tema = t.tema, radioDespachoKm = t.radioDespachoKm, costoDespacho = t.costoDespacho,
            dias = (0..6).map { d -> t.horarios.firstOrNull { it.dia == d }?.let { DiaEditable(d, true, it.abre.take(5), it.cierra.take(5)) } ?: DiaEditable(d, false, "09:00", "19:00") },
            instagram = t.instagram.orEmpty(), whatsapp = t.whatsapp.orEmpty(), pausada = t.pausada, mensajePausa = t.mensajePausa.orEmpty(),
        )

        /** Del formulario a lo que se manda (solo los días abiertos). */
        fun aEnvio(f: FormularioTienda) = FormTienda(
            historia = f.historia.trim().ifEmpty { null }, tema = f.tema, radioDespachoKm = f.radioDespachoKm, costoDespacho = f.costoDespacho,
            horarios = f.dias.filter { it.abierto }.map { Horario(it.dia, it.abre, it.cierra) },
            instagram = f.instagram.trim().ifEmpty { null }, whatsapp = f.whatsapp.trim().ifEmpty { null },
            pausada = f.pausada, mensajePausa = f.mensajePausa.trim().ifEmpty { null },
        )

        /** Las mismas reglas de Catálogo, para avisar al tiro. Devuelve el primer problema o null. */
        fun revisar(f: FormularioTienda): String? {
            if (f.historia.length > 1500) return "La historia puede tener hasta 1500 letras."
            if (f.mensajePausa.length > 120) return "El mensaje de pausa puede tener hasta 120 letras."
            for (d in f.dias.filter { it.abierto }) {
                if (!HORA.matches(d.abre) || !HORA.matches(d.cierra)) return "Revisa las horas del ${NOMBRES_DIAS[d.dia].lowercase()}: van como 09:00."
                if (d.cierra <= d.abre) return "El ${NOMBRES_DIAS[d.dia].lowercase()} la hora de cierre debe ser después de la de apertura."
            }
            return null
        }
    }
}

/** Nombres de los días, en el orden del servidor (0 domingo ... 6 sábado). */
val NOMBRES_DIAS = listOf("Domingo", "Lunes", "Martes", "Miércoles", "Jueves", "Viernes", "Sábado")
