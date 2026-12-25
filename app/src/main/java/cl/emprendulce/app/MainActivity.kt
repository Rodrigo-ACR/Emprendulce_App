package cl.emprendulce.app

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import cl.emprendulce.app.ui.navegacion.NavegacionApp
import cl.emprendulce.app.ui.tema.TemaEmprendulce

/** La única actividad de la app: todo lo demás son pantallas de Compose. */
class MainActivity : ComponentActivity() {

    /** Esta parte muestra el logo de inicio de Android, ajusta la pantalla completa y dibuja la app. */
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        // En la versión final no se dejan capturas de pantalla (pedidos y datos de clientas)
        if (!BuildConfig.DEBUG) window.setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE)
        enableEdgeToEdge()
        setContent {
            TemaEmprendulce { NavegacionApp() }
        }
    }
}
