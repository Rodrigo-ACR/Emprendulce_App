package cl.emprendulce.app.ui.navegacion

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.emprendulce.app.datos.modelos.UsuarioVista
import cl.emprendulce.app.datos.preferencias.Preferencias
import cl.emprendulce.app.datos.red.comoErrorApi
import cl.emprendulce.app.datos.sesion.EstadoSesion
import cl.emprendulce.app.datos.sesion.RepositorioSesion
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** La pantalla grande que se ve según cómo va el ingreso. */
sealed interface Pantalla {
    data object Cargando : Pantalla
    data object Ingresar : Pantalla
    data class Verificar(val correoOculto: String) : Pantalla
    data class Bienvenida(val usuario: UsuarioVista) : Pantalla
    data class Principal(val usuario: UsuarioVista) : Pantalla
}

/** Estado de los formularios de ingreso y verificación (cargando, error y reenvío del código). */
data class Formulario(
    val cargando: Boolean = false,
    val error: String? = null,
    val aviso: String? = null,
    val segundosReenvio: Int = 0,
)

/**
 * Maneja el ingreso de la pastelería y decide qué pantalla se ve:
 * Cargando (splash) -> Ingresar -> Verificar (si pide código) -> Bienvenida (primera vez) -> Principal.
 */
class SesionViewModel(
    private val sesion: RepositorioSesion,
    private val preferencias: Preferencias,
) : ViewModel() {

    private val _pantalla = MutableStateFlow<Pantalla>(Pantalla.Cargando)
    val pantalla: StateFlow<Pantalla> = _pantalla.asStateFlow()

    private val _formulario = MutableStateFlow(Formulario())
    val formulario: StateFlow<Formulario> = _formulario.asStateFlow()

    /** true si falta google-services.json: la pantalla de ingreso lo avisa. */
    val faltaFirebase: Boolean get() = sesion.faltaFirebase

    private var cuentaRegresiva: Job? = null

    init {
        // Al abrir: revisa si hay sesión guardada. El splash se ve al menos 1,2 segundos para que no parpadee.
        viewModelScope.launch {
            val inicio = System.currentTimeMillis()
            val estado = sesion.revisarAlAbrir()
            delay((1200 - (System.currentTimeMillis() - inicio)).coerceAtLeast(0))
            ir(estado)
        }
    }

    /** Ingresar con correo y contraseña (revisa que no vengan vacíos antes de llamar al servidor). */
    fun ingresar(correo: String, clave: String) {
        if (_formulario.value.cargando) return
        if (correo.isBlank() || clave.isBlank()) {
            _formulario.update { it.copy(error = "Escribe tu correo y tu contraseña.") }
            return
        }
        trabajar { ir(sesion.ingresar(correo, clave)) }
    }

    /** Revisa el código de 6 números. */
    fun verificar(codigo: String, confiar: Boolean) {
        if (_formulario.value.cargando) return
        if (codigo.length != 6) {
            _formulario.update { it.copy(error = "El código son 6 números.") }
            return
        }
        trabajar { ir(sesion.verificar(codigo, confiar)) }
    }

    /** Pide un código nuevo y vuelve a contar 30 segundos. */
    fun reenviar() {
        if (_formulario.value.cargando || _formulario.value.segundosReenvio > 0) return
        trabajar {
            sesion.reenviarCodigo()
            _formulario.update { it.copy(aviso = "Te mandamos un código nuevo.") }
            contarReenvio()
        }
    }

    /** Desde la verificación, volver a la pantalla de ingreso (cierra el ingreso a medias). */
    fun volverAIngresar() {
        viewModelScope.launch {
            sesion.salir()
            _formulario.value = Formulario()
            _pantalla.value = Pantalla.Ingresar
        }
    }

    /** La pastelería leyó la carta de bienvenida: no se vuelve a mostrar en este teléfono. */
    fun cartaLeida(usuario: UsuarioVista) {
        viewModelScope.launch {
            preferencias.marcarCartaVista(usuario.id)
            _pantalla.value = Pantalla.Principal(usuario)
        }
    }

    /** Cerrar sesión. */
    fun salir() {
        viewModelScope.launch {
            sesion.salir()
            _formulario.value = Formulario()
            _pantalla.value = Pantalla.Ingresar
        }
    }

    /** Limpia el mensaje de error cuando la persona vuelve a escribir. */
    fun limpiarError() {
        if (_formulario.value.error != null) _formulario.update { it.copy(error = null) }
    }

    // ---------- Partes internas ----------

    /** Cambia la pantalla según el estado de la sesión. */
    private suspend fun ir(estado: EstadoSesion) {
        _pantalla.value = when (estado) {
            EstadoSesion.SinSesion -> Pantalla.Ingresar
            is EstadoSesion.PideCodigo -> {
                contarReenvio()
                Pantalla.Verificar(estado.correoOculto)
            }
            is EstadoSesion.ConSesion ->
                if (preferencias.cartaVista(estado.usuario.id)) Pantalla.Principal(estado.usuario)
                else Pantalla.Bienvenida(estado.usuario)
        }
    }

    /** Corre una tarea mostrando "cargando" y, si falla, deja el mensaje de error para la pantalla. */
    private fun trabajar(tarea: suspend () -> Unit) {
        viewModelScope.launch {
            _formulario.update { it.copy(cargando = true, error = null, aviso = null) }
            try {
                tarea()
            } catch (e: Exception) {
                _formulario.update { it.copy(error = e.comoErrorApi().message) }
            } finally {
                _formulario.update { it.copy(cargando = false) }
            }
        }
    }

    /** Cuenta 30 segundos antes de dejar pedir otro código (el servidor tampoco deja antes). */
    private fun contarReenvio() {
        cuentaRegresiva?.cancel()
        cuentaRegresiva = viewModelScope.launch {
            for (s in 30 downTo 0) {
                _formulario.update { it.copy(segundosReenvio = s) }
                if (s > 0) delay(1000)
            }
        }
    }
}
