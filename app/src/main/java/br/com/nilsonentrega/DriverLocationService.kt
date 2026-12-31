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
    @Volatile private var accountActive: Boolean = false
    private var updatesRequested = false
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

        val fine = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (!fine && !coarse) {
            markInactive()
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }

        val app = FirebaseApp.getApps(this).firstOrNull()
        if (app == null) {
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }

        // Primeiro confirma no Firestore que o perfil é um entregador ativo.
        // Só depois inicia os pedidos de GPS, evitando perder a primeira leitura
        // enquanto o estado accountActive ainda está aguardando a resposta.
        userStatusRegistration?.remove()
        userStatusRegistration = FirebaseFirestore.getInstance(app)
            .collection("users").document(user.uid)
            .addSnapshotListener { profile, error ->
                if (error != null) {
                    accountActive = false
                    markInactive()
                    stopForeground(STOP_FOREGROUND_REMOVE)
                    stopSelf()
                    return@addSnapshotListener
                }
                val enabled = profile?.exists() == true &&
                    profile.getBoolean("active") == true &&
                    profile.getString("role")?.lowercase() in listOf("driver", "entregador")
                accountActive = enabled
                if (enabled) {
                    requestLocationUpdates()
                } else {
                    markInactive()
                    stopForeground(STOP_FOREGROUND_REMOVE)
                    stopSelf()
                }
            }

        return START_STICKY
    }

    private fun requestLocationUpdates() {
        if (updatesRequested || !accountActive) return
        val fine = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (!fine && !coarse) {
            markInactive()
            stopSelf()
            return
        }
        try {
            val gpsEnabled = fine && locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)
            val networkEnabled = locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
            if (gpsEnabled) {
                locationManager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 2000L, 0f, this)
            }
            if (networkEnabled) {
                locationManager.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 5000L, 0f, this)
            }
            updatesRequested = gpsEnabled || networkEnabled

            // Publica a última posição disponível enquanto aguarda uma nova fixação.
            val providers = listOfNotNull(
                if (gpsEnabled) LocationManager.GPS_PROVIDER else null,
                if (networkEnabled) LocationManager.NETWORK_PROVIDER else null
            )
            providers.forEach { provider ->
                locationManager.getLastKnownLocation(provider)?.let { last ->
                    if (System.currentTimeMillis() - last.time <= 60_000L) {
                        onLocationChanged(last)
                    }
                }
            }
        } catch (_: SecurityException) {
            markInactive()
            stopSelf()
        } catch (_: Exception) {
            // O Android pode demorar a disponibilizar um provider; o serviço
            // permanece pronto e tenta manter o status de compartilhamento.
        }
    }

    override fun onLocationChanged(location: Location) {
        if (!accountActive) return
        if (!location.hasAccuracy()) return
        val maximumAccuracy = if (location.provider == LocationManager.GPS_PROVIDER) 100f else 150f
        if (location.accuracy > maximumAccuracy) return

        val currentUid = uid ?: return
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
        accountActive = false
        userStatusRegistration?.remove()
        userStatusRegistration = null
        try { locationManager.removeUpdates(this) } catch (_: Exception) {}
        updatesRequested = false
        markInactive()
        super.onDestroy()
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        // Não encerra o serviço ao remover o app da tela de recentes:
        // o compartilhamento continua enquanto o entregador estiver online.
        super.onTaskRemoved(rootIntent)
    }

    private fun markInactive() {
        val currentUid = uid ?: FirebaseAuth.getInstance().currentUser?.uid ?: return
        val app = FirebaseApp.getApps(this).firstOrNull() ?: return
        FirebaseFirestore.getInstance(app).collection("driver_locations").document(currentUid).set(
            mapOf(
                "uid" to currentUid,
                "active" to false,
                "updatedAt" to FieldValue.serverTimestamp()
            ),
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

    override fun onProviderEnabled(provider: String) {}
    override fun onProviderDisabled(provider: String) {}
    @Deprecated("Deprecated in Android")
    override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val ACTION_START = "br.com.nilsonentrega.LOCATION_START"
        const val ACTION_STOP = "br.com.nilsonentrega.LOCATION_STOP"
        private const val CHANNEL_ID = "driver_location"
        private const val NOTIFICATION_ID = 2101
    }
}
