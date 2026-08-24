package com.sumaky.notifier

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val statusText = findViewById<TextView>(R.id.statusText)
        val btnPermiso = findViewById<Button>(R.id.btnPermiso)
        val etSede = findViewById<EditText>(R.id.etSede)
        val btnGuardar = findViewById<Button>(R.id.btnGuardar)

        val prefs = getSharedPreferences("config", MODE_PRIVATE)
        etSede.setText(prefs.getString("sede_id", ""))

        statusText.text = if (isNotificationServiceEnabled())
            "Permiso de notificaciones: ACTIVO"
        else
            "Permiso de notificaciones: PENDIENTE - toca el botón"

        btnPermiso.setOnClickListener {
            startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        }

        btnGuardar.setOnClickListener {
            val sede = etSede.text.toString().trim()
            if (sede.isEmpty()) {
                Toast.makeText(this, "Ingresa un ID de sede (ej: juliaca, puno)", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            prefs.edit().putString("sede_id", sede).apply()
            Toast.makeText(this, "Sede guardada: $sede", Toast.LENGTH_SHORT).show()
        }
    }

    private fun isNotificationServiceEnabled(): Boolean {
        val flat = Settings.Secure.getString(contentResolver, "enabled_notification_listeners")
        return flat != null && flat.contains(packageName)
    }
}
