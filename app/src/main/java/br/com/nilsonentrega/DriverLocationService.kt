package br.com.nilsonentrega

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration

class DriverLocationService : Service(), LocationListener {
    private lateinit var locationManager: LocationManager
    private var uid: String? = null
    private var fineLocationAvailable: Boolean = false
    private var accountActive: Boolean = false
    private var userStatusRegistration: ListenerRegistration? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        locationManager = getSystemService(Context.LOCATION_SERVICE) as LocationManager
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            markInactive()
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }

        val user = FirebaseAuth.getInstance().currentUser
        if (user == null) {
            stopSelf()
            return START_NOT_STICKY
        }
        uid = user.uid
        accountActive = false
        startForeground(NOTIFICATION_ID, buildNotification())
        // A sessão pode continuar aberta mesmo depois de o administrador desativar
        // o cadastro. Observa o perfil no Firestore e encerra o GPS imediatamente.
        val appForStatus = FirebaseApp.getApps(this).firstOrNull()
        if (appForStatus != null) {
            userStatusRegistration?.remove()
            userStatusRegistration = FirebaseFirestore.getInstance(appForStatus)
                .collection("users").document(user.uid)
                .addSnapshotListener { profile, error ->
                    if (error != null) return@addSnapshotListener
                    val enabled = profile?.exists() == true &&
                        profile.getBoolean("active") == true &&
                        profile.getString("role")?.lowercase() in listOf("driver", "entregador")
                    accountActive = enabled
                    if (!enabled) {
                        markInactive()
                        stopForeground(STOP_FOREGROUND_REMOVE)
                        stopSelf()
                    }
                }
        }

        val fine = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (!fine && !coarse) {
            stopSelf()
            return START_NOT_STICKY
        }

        fineLocationAvailable = fine
        try {
            val gpsEnabled = fine && locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)
            val networkEnabled = locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
            if (gpsEnabled) {
                // Mantém o GPS de alta precisão ativo.
                locationManager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 1000L, 0.5f, this)
            }
            if (networkEnabled) {
                // Rede também fica ativa como apoio quando o GPS demora a obter sinal (ex.: dentro de prédios).
                locationManager.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 5000L, 5f, this)
            }
            val providers = listOfNotNull(
                if (gpsEnabled) LocationManager.GPS_PROVIDER else null,
                if (networkEnabled) LocationManager.NETWORK_PROVIDER else null
            )
            providers.forEach { provider ->
                locationManager.getLastKnownLocation(provider)?.let { last ->
                    if (System.currentTimeMillis() - last.time <= 30_000L) onLocationChanged(last)
                }
            }
        } catch (_: SecurityException) {
            stopSelf()
        }
        return START_STICKY
    }

    override fun onLocationChanged(location: Location) {
        // Não publica posições GPS muito imprecisas; preserva a última posição útil.
        if (location.hasAccuracy()) {
            val maximumAccuracy = if (location.provider == LocationManager.GPS_PROVIDER) 50f else 120f
            if (location.accuracy > maximumAccuracy) return
        }
        val currentUid = uid ?: return
        if (!accountActive) return
        val app = FirebaseApp.getApps(this).firstOrNull() ?: return
        FirebaseFirestore.getInstance(app).collection("driver_locations").document(currentUid).set(
            mapOf(
                "uid" to currentUid,
                "latitude" to location.latitude,
                "longitude" to location.longitude,
                "accuracy" to location.accuracy.toDouble(),
                "active" to true,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
    }

    override fun onDestroy() {
        userStatusRegistration?.remove()
        userStatusRegistration = null
        try { locationManager.removeUpdates(this) } catch (_: Exception) {}
        markInactive()
        super.onDestroy()
    }

    private fun markInactive() {
        val currentUid = uid ?: FirebaseAuth.getInstance().currentUser?.uid ?: return
        val app = FirebaseApp.getApps(this).firstOrNull() ?: return
        FirebaseFirestore.getInstance(app).collection("driver_locations").document(currentUid).set(
            mapOf("uid" to currentUid, "active" to false, "updatedAt" to FieldValue.serverTimestamp()),
            com.google.firebase.firestore.SetOptions.merge()
        )
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(CHANNEL_ID, "Localização do entregador", NotificationManager.IMPORTANCE_LOW)
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification =
        NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Nilson Entrega")
            .setContentText("Compartilhando localização durante o turno")
            .setSmallIcon(android.R.drawable.ic_menu_mylocation)
            .setOngoing(true)
            .build()

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val ACTION_START = "br.com.nilsonentrega.LOCATION_START"
        const val ACTION_STOP = "br.com.nilsonentrega.LOCATION_STOP"
        private const val CHANNEL_ID = "driver_location"
        private const val NOTIFICATION_ID = 2101
    }
}
