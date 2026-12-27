package cl.emprendulce.app.datos.sesion

import cl.emprendulce.app.datos.modelos.UsuarioVista
import cl.emprendulce.app.datos.modelos.Verificar
import cl.emprendulce.app.datos.red.ApiUsuarios
import cl.emprendulce.app.datos.red.CookiesCifradas
import cl.emprendulce.app.datos.red.ErrorApi
import cl.emprendulce.app.datos.red.comoErrorApi
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import kotlinx.coroutines.tasks.await

/** En qué parte del ingreso está la persona. */
sealed interface EstadoSesion {
    /** Nadie ingresó (o la sesión se cerró). */
    data object SinSesion : EstadoSesion

    /** Pasó la contraseña y falta el código de 6 números que llegó al correo. */
    data class PideCodigo(val correoOculto: String) : EstadoSesion

    /** Ingresó y pasó los dos pasos. */
    data class ConSesion(val usuario: UsuarioVista) : EstadoSesion
}

/**
 * Todo el ingreso de la pastelería, con el mismo flujo que la web:
 *  1. Firebase revisa correo y contraseña.
 *  2. Usuarios dice si hace falta el código (POST /usuarios/sesion).
 *  3. Si hace falta, se revisa con POST /usuarios/dos-pasos/verificar.
 * La contraseña nunca se guarda en el teléfono: la maneja Firebase.
 */
class RepositorioSesion(
    private val auth: FirebaseAuth?,
    private val api: ApiUsuarios,
    private val cookies: CookiesCifradas,
    /** Lo que se hace antes de salir mientras el token todavía sirve (quitar este celular de los avisos). */
    private val antesDeSalir: suspend () -> Unit = {},
) {

    /** true si falta el archivo google-services.json (Firebase sin configurar). */
    val faltaFirebase: Boolean get() = auth == null

    /**
     * Al abrir la app: si Firebase recuerda un ingreso, pregunta a Usuarios si ya pasó los dos pasos.
     * Si el servidor no responde, se manda a ingresar (nunca se deja entrar sin confirmar).
     */
    suspend fun revisarAlAbrir(): EstadoSesion {
        if (auth?.currentUser == null) return EstadoSesion.SinSesion
        return runCatching {
            val yo = api.yo()
            when {
                !yo.esPasteleria -> { cerrarLocal(); EstadoSesion.SinSesion }
                yo.verificado -> EstadoSesion.ConSesion(yo)
                // Tiene sesión de Firebase pero no terminó los dos pasos: se pide el código de nuevo
                else -> pedirSesion()
            }
        }.getOrElse { EstadoSesion.SinSesion }
    }

    /**
     * Ingresar con correo y contraseña.
     * Devuelve el siguiente paso (pedir código o entrar). Lanza ErrorApi con un mensaje para mostrar.
     */
    suspend fun ingresar(correo: String, clave: String): EstadoSesion {
        val firebase = auth ?: throw ErrorApi("Falta configurar Firebase en la app (google-services.json).")
        // 1. Firebase revisa la contraseña
        try {
            firebase.signInWithEmailAndPassword(correo.trim(), clave).await()
        } catch (e: Exception) {
            throw ErrorApi(mensajeFirebase(e))
        }
        // 2. Usuarios decide si pide el código
        return try {
            pedirSesion()
        } catch (e: Exception) {
            cerrarLocal()
            throw e.comoErrorApi()
        }
    }

    /** Revisa los 6 números. Si calzan, la persona queda con sesión. */
    suspend fun verificar(codigo: String, confiarDispositivo: Boolean): EstadoSesion {
        val r = runCatching { api.verificar(Verificar(codigo, confiarDispositivo)) }
            .getOrElse { throw it.comoErrorApi() }
        return EstadoSesion.ConSesion(r.usuario)
    }

    /** Pide un código nuevo. Lanza ErrorApi si el servidor no deja (por ejemplo, antes de 30 segundos). */
    suspend fun reenviarCodigo() {
        val r = runCatching { api.reenviar() }.getOrElse { throw it.comoErrorApi() }
        if (!r.isSuccessful) throw retrofit2.HttpException(r).comoErrorApi()
    }

    /**
     * Salir: primero cierra este ingreso en el servidor (el token deja de servir al tiro)
     * y después en el teléfono. Si no hay internet, igual se sale en el teléfono.
     */
    suspend fun salir() {
        runCatching { antesDeSalir() }
        runCatching { api.salir() }.onFailure { /* sin internet: igual se sale en el teléfono */ }
        cerrarLocal()
    }

    // ---------- Partes internas ----------

    /** Pregunta a Usuarios si hace falta el código. Solo deja pasar a cuentas de pastelería. */
    private suspend fun pedirSesion(): EstadoSesion {
        val r = api.sesion()
        if (r.pideCodigo) return EstadoSesion.PideCodigo(r.correoOculto ?: "tu correo")
        val usuario = r.usuario ?: throw ErrorApi("No pudimos iniciar tu sesión. Intenta de nuevo.")
        if (!usuario.esPasteleria) {
            cerrarLocal()
            throw ErrorApi("Esta app es para pastelerías. Para comprar, entra a emprendulce.cl.")
        }
        return EstadoSesion.ConSesion(usuario)
    }

    /** Cierra la sesión solo en el teléfono (Firebase olvida el ingreso). */
    private fun cerrarLocal() {
        auth?.signOut()
    }

    /** Borra la cookie de confianza (por ejemplo, si la pastelería cierra sesión en todos lados). */
    fun olvidarDispositivo() = cookies.borrarTodas()

    /**
     * Traduce los errores de Firebase. Correo inexistente y contraseña mala dan el mismo mensaje,
     * para no revelar qué correos tienen cuenta.
     */
    private fun mensajeFirebase(e: Exception): String = when (e) {
        is FirebaseAuthInvalidCredentialsException, is FirebaseAuthInvalidUserException -> "Correo o contraseña incorrectos."
        is FirebaseTooManyRequestsException -> "Demasiados intentos. Espera unos minutos e intenta de nuevo."
        is FirebaseNetworkException -> "No pudimos conectarnos. Revisa tu internet."
        else -> "No pudimos ingresar. Intenta de nuevo."
    }
}
