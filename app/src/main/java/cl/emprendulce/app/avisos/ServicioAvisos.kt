package cl.emprendulce.app.avisos

import android.Manifest
import android.app.PendingIntent
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import cl.emprendulce.app.EmprendulceApp
import cl.emprendulce.app.MainActivity
import cl.emprendulce.app.R
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Lo llama Firebase:
 * - onNewToken: el celular cambió de token (reinstalación, limpieza de datos). Si hay sesión, se registra de nuevo.
 * - onMessageReceived: llegó un aviso con la app abierta. Con la app cerrada, Android lo muestra solo.
 */
class ServicioAvisos : FirebaseMessagingService() {

    private val alcance = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /** Token nuevo: se registra solo si hay alguien con la sesión iniciada en este celular. */
    override fun onNewToken(token: String) {
        val c = (application as EmprendulceApp).contenedor
        if (c.auth?.currentUser == null) return
        alcance.launch { c.avisos.registrarEsteCelular(token) }
    }

    /** Con la app abierta, Android no muestra el aviso: lo arma esta parte. */
    override fun onMessageReceived(mensaje: RemoteMessage) {
        val n = mensaje.notification ?: return
        val enlace = mensaje.data["enlace"]?.takeIf { Enlaces.leer(it) != null }
        mostrar(n.title ?: "Emprendulce", n.body.orEmpty(), enlace, Canales.deTipo(mensaje.data["tipo"]))
    }

    /** Arma el aviso: al tocarlo abre la app en el pedido o en el inventario. */
    private fun mostrar(titulo: String, cuerpo: String, enlace: String?, canal: String) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
        val abrir = Intent(this, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            .apply { if (enlace != null) putExtra(MainActivity.EXTRA_ENLACE, enlace) }
        val pendiente = PendingIntent.getActivity(this, (enlace ?: titulo).hashCode(), abrir,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val aviso = NotificationCompat.Builder(this, canal)
            .setSmallIcon(R.drawable.ic_aviso)
            .setColor(ContextCompat.getColor(this, R.color.frutilla))
            .setContentTitle(titulo)
            .setContentText(cuerpo)
            .setStyle(NotificationCompat.BigTextStyle().bigText(cuerpo))
            .setPriority(if (canal == Canales.PEDIDOS) NotificationCompat.PRIORITY_HIGH else NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pendiente)
            .build()
        NotificationManagerCompat.from(this).notify((enlace ?: titulo).hashCode(), aviso)
    }

    override fun onDestroy() {
        alcance.cancel()
        super.onDestroy()
    }
}
