package br.com.nilsonentrega

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat

object DeliveryNotifications {
    private const val CHANNEL_ID = "new_deliveries"

    fun show(context: Context, orderId: String, customerName: String, address: String) {
        createChannel(context)
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_menu_send)
            .setContentTitle("Nova entrega designada!")
            .setContentText("$customerName · $address")
            .setStyle(NotificationCompat.BigTextStyle().bigText("Uma nova entrega foi designada para você. Cliente: $customerName. Endereço: $address"))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(context).notify(orderId.hashCode(), notification)
    }

    private fun createChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "Novas entregas", NotificationManager.IMPORTANCE_HIGH).apply {
                    description = "Avisos quando uma entrega é designada ao entregador"
                }
            )
        }
    }
}
