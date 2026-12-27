package cl.emprendulce.app

import android.content.Intent
import android.os.Bundle
import cl.emprendulce.app.avisos.Enlaces
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import cl.emprendulce.app.ui.navegacion.NavegacionApp
import cl.emprendulce.app.ui.tema.TemaEmprendulce

/** La única actividad de la app: todo lo demás son pantallas de Compose. */
class MainActivity : ComponentActivity() {

    companion object {
        /** El extra del Intent con a dónde lleva el aviso tocado ("pedido:ED-20512"). */
        const val EXTRA_ENLACE = "enlace"
    }

    /** Esta parte muestra el logo de inicio de Android, ajusta la pantalla completa y dibuja la app. */
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        // En la versión final no se dejan capturas de pantalla (pedidos y datos de clientas)
        if (!BuildConfig.DEBUG) window.setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE)
        enableEdgeToEdge()
        recibirEnlace(intent)
        setContent {
            TemaEmprendulce { NavegacionApp() }
        }
    }

    /** Se toca un aviso con la app ya abierta: llega aquí en vez de abrir otra pantalla encima. */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        recibirEnlace(intent)
    }

    /**
     * Guarda a dónde ir (solo si tiene una forma conocida: ver Enlaces). Con la app cerrada,
     * Firebase pone los datos del aviso como extras del Intent, con la misma llave "enlace".
     */
    private fun recibirEnlace(intent: Intent?) {
        val enlace = intent?.getStringExtra(EXTRA_ENLACE) ?: return
        if (Enlaces.leer(enlace) != null) (application as EmprendulceApp).contenedor.enlacePendiente.value = enlace
        intent.removeExtra(EXTRA_ENLACE)   // que no se repita al girar la pantalla
    }
}
