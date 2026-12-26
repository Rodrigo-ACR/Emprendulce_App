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
    val sesion = RepositorioSesion(auth, api.usuarios, cookies)
    val pedidos = RepositorioPedidos(api.pedidos)
    val produccion = RepositorioProduccion(api.produccion)
    val catalogo = RepositorioCatalogo(api.catalogo)

    /** Dirección base del servidor (sin /api/), para armar las fotos que vienen con ruta relativa. */
    val urlServidor: String = BuildConfig.API_URL.removeSuffix("/").removeSuffix("/api")
}
