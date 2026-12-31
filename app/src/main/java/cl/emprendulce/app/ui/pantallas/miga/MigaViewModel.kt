package cl.emprendulce.app.ui.pantallas.miga

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.emprendulce.app.datos.miga.RepositorioMiga
import cl.emprendulce.app.datos.modelos.FuenteMiga
import cl.emprendulce.app.datos.modelos.RecetaMiga
import cl.emprendulce.app.datos.modelos.TarjetaProducto
import cl.emprendulce.app.datos.red.comoErrorApi
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Un mensaje del chat. deMiga = false si lo escribió la pastelería. error: no se pudo mandar. */
data class MensajeChat(
    val id: Long,
    val deMiga: Boolean,
    val texto: String,
    val tarjetas: List<TarjetaProducto> = emptyList(),
    val fuentes: List<FuenteMiga> = emptyList(),
    val receta: RecetaMiga? = null,
    val error: Boolean = false,
)

/** Todo lo que muestra el chat. */
data class EstadoMiga(
    val saludo: String = "",
    val sugerencias: List<String> = emptyList(),
    val mensajes: List<MensajeChat> = emptyList(),
    val escribiendo: Boolean = false,
    val restantes: Int? = null,
    val cargando: Boolean = true,
    val error: String? = null,
) {
    /** true si se acabaron los mensajes de hoy (Miga tiene un cupo diario por persona). */
    val sinCupo: Boolean get() = restantes == 0
}

/**
 * Chat con Miga. Guarda la conversación mientras la app está abierta;
 * "Nueva conversación" la borra aquí y en el servidor.
 */
class MigaViewModel(private val repo: RepositorioMiga) : ViewModel() {

    private val _estado = MutableStateFlow(EstadoMiga())
    val estado: StateFlow<EstadoMiga> = _estado.asStateFlow()
    private var siguienteId = 1L

    /** Trae el saludo y las sugerencias (solo la primera vez, o si falló). */
    fun cargar() {
        if (_estado.value.saludo.isNotEmpty()) return
        viewModelScope.launch {
            _estado.update { it.copy(cargando = true, error = null) }
            try {
                val i = repo.inicio()
                _estado.update { it.copy(saludo = i.saludo, sugerencias = i.sugerencias, restantes = i.restantes, cargando = false) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _estado.update { it.copy(cargando = false, error = e.comoErrorApi().message) }
            }
        }
    }

    /** Manda un mensaje: aparece al tiro, Miga "escribe" y llega su respuesta. Vacío o sin cupo no se manda. */
    fun enviar(texto: String) {
        val t = texto.trim().take(RepositorioMiga.MAX_LETRAS)
        val e = _estado.value
        if (t.isEmpty() || e.escribiendo || e.sinCupo) return
        _estado.update { it.copy(mensajes = it.mensajes + MensajeChat(siguienteId++, false, t), escribiendo = true) }
        viewModelScope.launch {
            try {
                val r = repo.escribir(t)
                val respuesta = MensajeChat(siguienteId++, true, r.texto.ifBlank { "No tengo esa información." }, r.tarjetas, r.fuentes, r.receta)
                _estado.update { it.copy(mensajes = it.mensajes + respuesta, escribiendo = false, restantes = r.restantes ?: it.restantes) }
            } catch (ex: CancellationException) {
                throw ex
            } catch (ex: Exception) {
                val falla = MensajeChat(siguienteId++, true, ex.comoErrorApi().message ?: "No pude responder. Intenta de nuevo.", error = true)
                _estado.update { it.copy(mensajes = it.mensajes + falla, escribiendo = false) }
            }
        }
    }

    /** Borra la conversación aquí y le pide a Miga que la olvide. */
    fun nuevaConversacion() {
        _estado.update { it.copy(mensajes = emptyList(), escribiendo = false) }
        viewModelScope.launch { repo.nuevaConversacion() }
    }

    companion object {
        /** Nombre amable de cada fuente de Miga (igual que en la web). */
        fun fuente(f: FuenteMiga): String = f.titulo + when (f.fuente) {
            "preguntas" -> " (preguntas frecuentes)"
            "politicas" -> " (políticas de Emprendulce)"
            "pasteleria" -> " (datos de la pastelería)"
            "receta" -> " (recetario de Miga)"
            else -> ""
        }
    }
}
