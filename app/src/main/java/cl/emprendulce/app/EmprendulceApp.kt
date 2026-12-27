package cl.emprendulce.app

import android.app.Application

/**
 * Punto de partida de la app: se crea una sola vez al abrirla.
 * Arma el contenedor con las piezas compartidas (conexión al BFF, sesión, preferencias).
 */
class EmprendulceApp : Application() {

    lateinit var contenedor: Contenedor
        private set

    /** Esta parte crea el contenedor antes de que se abra cualquier pantalla. */
    override fun onCreate() {
        super.onCreate()
        contenedor = Contenedor(this)
        // Canales de avisos (pedidos, inventario y resumen): se crean una vez y la persona los ajusta en Android
        cl.emprendulce.app.avisos.Canales.crear(this)
    }
}
