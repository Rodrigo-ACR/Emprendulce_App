package cl.emprendulce.app.datos.red

import cl.emprendulce.app.BuildConfig
import com.google.android.gms.tasks.Tasks
import com.google.firebase.auth.FirebaseAuth
import kotlinx.serialization.json.Json
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit

/**
 * Conexión con el BFF (el mismo que usa la web).
 * - Cada petición lleva el token de Firebase (se renueva solo cuando vence).
 * - Corta si el servidor demora más de 15 segundos.
 * - Guarda las cookies del BFF cifradas (la de "confiar en este dispositivo").
 * - Nunca escribe tokens ni datos personales en el registro (log).
 */
class ClienteApi(urlBase: String, private val auth: FirebaseAuth?, cookies: CookiesCifradas) {

    /** Lector de JSON: ignora campos nuevos del servidor para que una versión vieja de la app no se caiga. */
    val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
        coerceInputValues = true
    }

    /**
     * Esta parte agrega a cada petición el token de Firebase y el nombre de la app.
     * El User-Agent sirve para que Usuarios muestre "App Emprendulce en Android" en los dispositivos de confianza.
     */
    private val agregarToken = Interceptor { cadena ->
        val pedido = cadena.request().newBuilder()
            .header("Accept", "application/json")
            .header("User-Agent", "EmprendulceApp/${BuildConfig.VERSION_NAME} (Android)")
        val usuario = auth?.currentUser
        if (usuario != null) {
            // getIdToken(false) devuelve el mismo token si todavía sirve, o pide uno nuevo si venció
            val token = runCatching { Tasks.await(usuario.getIdToken(false), 10, TimeUnit.SECONDS).token }.getOrNull()
            if (token != null) pedido.header("Authorization", "Bearer $token")
        }
        cadena.proceed(pedido.build())
    }

    /** Esta parte arma el cliente HTTP con los tiempos máximos y las cookies cifradas. */
    private val http = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .callTimeout(30, TimeUnit.SECONDS)
        .cookieJar(cookies)
        .addInterceptor(agregarToken)
        .build()

    private val retrofit = Retrofit.Builder()
        .baseUrl(urlBase)
        .client(http)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()

    // Las partes de la API que usa la app (cada una apunta a un microservicio a través del BFF)
    val usuarios: ApiUsuarios = retrofit.create(ApiUsuarios::class.java)
    val pedidos: ApiPedidos = retrofit.create(ApiPedidos::class.java)
    val produccion: ApiProduccion = retrofit.create(ApiProduccion::class.java)
    val catalogo: ApiCatalogo = retrofit.create(ApiCatalogo::class.java)
    val notificaciones: ApiNotificaciones = retrofit.create(ApiNotificaciones::class.java)
    val miga: ApiMiga = retrofit.create(ApiMiga::class.java)
}
