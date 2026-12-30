package br.com.nilsonentrega

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.media.RingtoneManager
import android.os.Vibrator
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.messaging.RemoteMessage

object ChatNotificationHelper {
    // ID novo para que Android atualize o canal com som mesmo em aparelhos
    // que já tinham criado a versão anterior silenciosa.
    const val CHANNEL_ID = "chat_messages_v3"

    fun createChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(NotificationManager::class.java)
            val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            val audioAttributes = android.media.AudioAttributes.Builder()
                .setUsage(android.media.AudioAttributes.USAGE_NOTIFICATION)
                .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Novas mensagens do chat",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Som e vibração ao receber mensagens do administrador ou entregador"
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 350, 180, 350, 180, 500)
                setShowBadge(true)
                setSound(soundUri, audioAttributes)
            }
            manager.createNotificationChannel(channel)
        }
    }

    fun show(context: Context, title: String, body: String) {
        createChannel(context)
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
            .setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION))
            .setContentIntent(pendingIntent)
            .build()
        try {
            NotificationManagerCompat.from(context).notify((System.currentTimeMillis() % Int.MAX_VALUE).toInt(), notification)
        } catch (_: SecurityException) { }
    }
}

class ChatPushService : FirebaseMessagingService() {
    companion object {
        // O token pode ser gerado antes do login. Registra novamente assim que
        // o usuário autentica para garantir que o destinatário receba o push.
        fun registerCurrentDevice(context: Context) {
            val app = FirebaseApp.getApps(context.applicationContext).firstOrNull() ?: return
            val user = FirebaseAuth.getInstance(app).currentUser ?: return
            FirebaseMessaging.getInstance(app).token
                .addOnSuccessListener { token ->
                    FirebaseFirestore.getInstance(app).collection("device_tokens").document(user.uid).set(
                        mapOf("token" to token, "updatedAt" to FieldValue.serverTimestamp()),
                        com.google.firebase.firestore.SetOptions.merge()
                    )
                }
        }
    }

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
