package cl.emprendulce.app

import android.content.Context
import cl.emprendulce.app.datos.catalogo.RepositorioCatalogo
import cl.emprendulce.app.datos.pedidos.RepositorioPedidos
import cl.emprendulce.app.datos.preferencias.Preferencias
import cl.emprendulce.app.datos.produccion.RepositorioProduccion
import cl.emprendulce.app.datos.red.ClienteApi
import cl.emprendulce.app.datos.red.CookiesCifradas
import cl.emprendulce.app.datos.sesion.RepositorioSesion
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.messaging.FirebaseMessaging
import cl.emprendulce.app.datos.avisos.RepositorioAvisos
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.tasks.await

/**
 * Las piezas que comparte toda la app, creadas una sola vez (inyección de dependencias a mano,
 * sin librerías extra). Cada pantalla pide aquí lo que necesita.
 */
class Contenedor(contexto: Context) {

    /**
     * Firebase solo existe si se agregó el archivo google-services.json.
     * Si falta, auth queda en null y la pantalla de ingreso avisa qué hacer.
     */
    val auth: FirebaseAuth? =
        if (FirebaseApp.getApps(contexto).isNotEmpty() || FirebaseApp.initializeApp(contexto) != null) {
            FirebaseAuth.getInstance()
        } else null

    // Cookies del BFF guardadas cifradas (sirve para "confiar en este dispositivo")
    private val cookies = CookiesCifradas(contexto)

    // Conexión con el BFF: agrega el token de Firebase a cada petición
    private val api = ClienteApi(BuildConfig.API_URL, auth, cookies)

    val preferencias = Preferencias(contexto)

    // Avisos al celular: el token sale de Firebase Messaging (solo si Firebase está configurado)
    val avisos = RepositorioAvisos(
        api.notificaciones,
        tokenCelular = { if (auth == null) null else FirebaseMessaging.getInstance().token.await() },
        borrarToken = { if (auth != null) FirebaseMessaging.getInstance().deleteToken().await() },
    )

    // Al cerrar sesión, primero se quita este celular (si no, le seguirían llegando avisos de esa cuenta)
    val sesion = RepositorioSesion(auth, api.usuarios, cookies, antesDeSalir = { avisos.quitarEsteCelular() })
    val pedidos = RepositorioPedidos(api.pedidos)
    val produccion = RepositorioProduccion(api.produccion)
    val catalogo = RepositorioCatalogo(api.catalogo)
    val miga = cl.emprendulce.app.datos.miga.RepositorioMiga(api.miga)

    /** A dónde ir cuando se toca un aviso ("pedido:ED-20512"). La pantalla principal lo usa y lo borra. */
    val enlacePendiente = MutableStateFlow<String?>(null)

    /** Dirección base del servidor (sin /api/), para armar las fotos que vienen con ruta relativa. */
    val urlServidor: String = BuildConfig.API_URL.removeSuffix("/").removeSuffix("/api")
}
