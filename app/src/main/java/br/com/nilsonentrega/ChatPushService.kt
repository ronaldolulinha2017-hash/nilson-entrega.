package br.com.nilsonentrega

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Vibrator
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

object ChatNotificationHelper {
    const val CHANNEL_ID = "urgent_alerts_v2"

    fun createChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(NotificationManager::class.java)
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Alertas de entregas e mensagens",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Alertas de novas mensagens do chat de suporte"
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 350, 180, 350, 180, 600)
                setShowBadge(true)
                setSound(null, null)
            }
            manager.createNotificationChannel(channel)
        }
    }

    private fun playTripleHorn(context: Context) {
        try {
            val tone = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 100)
            val handler = Handler(Looper.getMainLooper())
            val pattern = ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD
            tone.startTone(pattern, 420)
            handler.postDelayed({ tone.startTone(pattern, 420) }, 700L)
            handler.postDelayed({ tone.startTone(pattern, 420) }, 1400L)
            handler.postDelayed({ tone.release() }, 2100L)
        } catch (_: Exception) { }
        try {
            val vibrator = context.getSystemService(Vibrator::class.java)
            if (vibrator != null && vibrator.hasVibrator()) {
                vibrator.vibrate(android.os.VibrationEffect.createWaveform(longArrayOf(0, 450, 180, 450, 180, 450), -1))
            }
        } catch (_: Exception) { }
    }

    fun show(context: Context, title: String, body: String) {
        createChannel(context)
        playTripleHorn(context)
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context, 4200, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setAutoCancel(true)
            .setVibrate(longArrayOf(0, 450, 180, 450, 180, 450))
            .setSound(null)
            .setContentIntent(pendingIntent)
            .build()
        try {
            NotificationManagerCompat.from(context).notify((System.currentTimeMillis() % Int.MAX_VALUE).toInt(), notification)
        } catch (_: SecurityException) { }
    }
}

class ChatPushService : FirebaseMessagingService() {
    override fun onNewToken(token: String) {
        super.onNewToken(token)
        saveToken(token)
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        val title = message.notification?.title ?: message.data["title"] ?: "Nova mensagem"
        val body = message.notification?.body ?: message.data["body"] ?: "Você recebeu uma mensagem no chat."
        ChatNotificationHelper.show(this, title, body)
    }

    private fun saveToken(token: String) {
        val app = FirebaseApp.getApps(this).firstOrNull() ?: return
        val user = FirebaseAuth.getInstance(app).currentUser ?: return
        FirebaseFirestore.getInstance(app).collection("device_tokens").document(user.uid).set(
            mapOf("token" to token, "updatedAt" to FieldValue.serverTimestamp()),
            com.google.firebase.firestore.SetOptions.merge()
        )
    }
}
