package cl.emprendulce.app.datos.red

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl
import java.io.File
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Guarda las cookies del BFF (como "ed_disp", la de confiar en este dispositivo) en un archivo cifrado.
 * - La llave AES-256 vive en el Android Keystore: no se puede sacar del teléfono, ni siquiera con root fácil.
 * - El archivo se cifra con AES-GCM (si alguien lo cambia, no se puede leer y se descarta).
 * - Las cookies de sesión (sin fecha de vencimiento) solo quedan en memoria.
 */
class CookiesCifradas(contexto: Context) : CookieJar {

    private val archivo = File(contexto.filesDir, "cookies.bin")
    private val json = Json { ignoreUnknownKeys = true }
    private val enMemoria = mutableListOf<Cookie>()

    init {
        // Al abrir la app se leen las cookies guardadas (las vencidas se botan)
        enMemoria.addAll(leer().filter { it.expiresAt > System.currentTimeMillis() })
    }

    /** OkHttp llama esto cuando el servidor manda cookies: reemplaza las de igual nombre y guarda. */
    @Synchronized
    override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
        for (nueva in cookies) {
            enMemoria.removeAll { it.name == nueva.name && it.domain == nueva.domain && it.path == nueva.path }
            // Una cookie con fecha pasada es la forma en que el servidor pide borrarla
            if (nueva.expiresAt > System.currentTimeMillis()) enMemoria.add(nueva)
        }
        guardar()
    }

    /** OkHttp llama esto antes de cada petición: entrega solo las cookies que corresponden a esa dirección. */
    @Synchronized
    override fun loadForRequest(url: HttpUrl): List<Cookie> {
        enMemoria.removeAll { it.expiresAt <= System.currentTimeMillis() }
        return enMemoria.filter { it.matches(url) }
    }

    /** Borra todas las cookies (al cerrar sesión en todos los dispositivos). */
    @Synchronized
    fun borrarTodas() {
        enMemoria.clear()
        archivo.delete()
    }

    // ---------- Guardar y leer el archivo cifrado ----------

    /** Forma simple de una cookie para guardarla como JSON. */
    @Serializable
    private data class CookieGuardada(
        val nombre: String, val valor: String, val dominio: String, val ruta: String,
        val vence: Long, val segura: Boolean, val soloHttp: Boolean, val soloHost: Boolean,
    )

    /** Esta parte guarda solo las cookies persistentes, cifradas con la llave del Keystore. */
    private fun guardar() {
        // Si el Keystore falla (raro), la cookie solo queda en memoria hasta cerrar la app
        val resultado = runCatching {
            val lista = enMemoria.filter { it.persistent }.map {
                CookieGuardada(it.name, it.value, it.domain, it.path, it.expiresAt, it.secure, it.httpOnly, it.hostOnly)
            }
            val texto = json.encodeToString(ListSerializer(CookieGuardada.serializer()), lista)
            val cifrador = Cipher.getInstance(TRANSFORMACION).apply { init(Cipher.ENCRYPT_MODE, llave()) }
            val cifrado = cifrador.doFinal(texto.toByteArray())
            // Se guarda el IV (12 bytes) junto al texto cifrado, en base64
            archivo.writeText(Base64.encodeToString(cifrador.iv + cifrado, Base64.NO_WRAP))
        }
        if (resultado.isFailure) archivo.delete()
    }

    /** Esta parte lee y descifra el archivo. Si no existe o fue alterado, devuelve una lista vacía. */
    private fun leer(): List<Cookie> = runCatching {
        if (!archivo.exists()) return emptyList()
        val bytes = Base64.decode(archivo.readText(), Base64.NO_WRAP)
        val cifrador = Cipher.getInstance(TRANSFORMACION).apply {
            init(Cipher.DECRYPT_MODE, llave(), GCMParameterSpec(128, bytes, 0, 12))
        }
        val texto = String(cifrador.doFinal(bytes, 12, bytes.size - 12))
        json.decodeFromString(ListSerializer(CookieGuardada.serializer()), texto).map { c ->
            Cookie.Builder().name(c.nombre).value(c.valor).path(c.ruta).expiresAt(c.vence)
                .apply {
                    if (c.soloHost) hostOnlyDomain(c.dominio) else domain(c.dominio)
                    if (c.segura) secure()
                    if (c.soloHttp) httpOnly()
                }.build()
        }
    }.getOrElse {
        archivo.delete()
        emptyList()
    }

    /** Busca la llave en el Android Keystore, o la crea la primera vez. */
    private fun llave(): SecretKey {
        val almacen = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (almacen.getKey(ALIAS, null) as? SecretKey)?.let { return it }
        val generador = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generador.init(
            KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
        )
        return generador.generateKey()
    }

    private companion object {
        const val ALIAS = "emprendulce_cookies"
        const val TRANSFORMACION = "AES/GCM/NoPadding"
    }
}
