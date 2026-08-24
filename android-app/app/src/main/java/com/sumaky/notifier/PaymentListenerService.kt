package com.sumaky.notifier

import android.app.Notification
import android.content.SharedPreferences
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase
import java.util.regex.Pattern

/**
 * Escucha notificaciones del sistema, filtra las de Yape y Plin,
 * extrae monto y remitente, y las sube a Firestore.
 * El backend (Cloud Function) se encarga de reenviarlas por WhatsApp.
 */
class PaymentListenerService : NotificationListenerService() {

    private val db: FirebaseFirestore by lazy { Firebase.firestore }

    companion object {
        const val PKG_YAPE = "com.bcp.innovacxion.yapeapp"
        const val PKG_PLIN = "com.plin.appplin"

        // Ajustar estos patrones según el texto real de cada notificación.
        // Yape: "Recibiste un pago de S/ 25.00 de Juan Perez"
        val YAPE_PATTERN: Pattern = Pattern.compile(
            "recibiste.*?(?:S/\\.?\\s?)([0-9]+(?:[.,][0-9]{1,2})?).*?de\\s+(.+)",
            Pattern.CASE_INSENSITIVE
        )
        // Plin: "Te llegó un Plin de S/ 25.00 - Juan Perez"
        val PLIN_PATTERN: Pattern = Pattern.compile(
            "plin.*?(?:S/\\.?\\s?)([0-9]+(?:[.,][0-9]{1,2})?).*?(?:de|-)\\s*(.+)",
            Pattern.CASE_INSENSITIVE
        )
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        val pkg = sbn.packageName
        if (pkg != PKG_YAPE && pkg != PKG_PLIN) return

        val extras = sbn.notification.extras
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString() ?: ""
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString() ?: ""
        val fullText = "$title $text"

        val pattern = if (pkg == PKG_YAPE) YAPE_PATTERN else PLIN_PATTERN
        val matcher = pattern.matcher(fullText)

        val app = if (pkg == PKG_YAPE) "Yape" else "Plin"
        val prefs: SharedPreferences = getSharedPreferences("config", MODE_PRIVATE)
        val sedeId = prefs.getString("sede_id", "default") ?: "default"
        val deviceId = prefs.getString("device_id", android.provider.Settings.Secure.getString(
            contentResolver, android.provider.Settings.Secure.ANDROID_ID
        )) ?: "unknown"

        val monto: String
        val remitente: String
        if (matcher.find()) {
            monto = matcher.group(1)?.replace(",", ".") ?: "0"
            remitente = matcher.group(2)?.trim() ?: "Desconocido"
        } else {
            // No se pudo parsear con el patrón; se sube el texto crudo
            // para revisión y ajuste posterior del patrón.
            monto = "0"
            remitente = "SIN_PARSEAR"
        }

        val payload = hashMapOf(
            "app" to app,
            "monto" to monto,
            "remitente" to remitente,
            "textoCrudo" to fullText,
            "sedeId" to sedeId,
            "deviceId" to deviceId,
            "timestamp" to com.google.firebase.firestore.FieldValue.serverTimestamp(),
            "enviado" to false
        )

        db.collection("pagos").add(payload)
    }
}
