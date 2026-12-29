package br.com.nilsonentrega

import android.content.Context

object DeliveryNotifications {
    fun show(context: Context, orderId: String, customerName: String, address: String) {
        ChatNotificationHelper.show(
            context,
            "NOVA ENTREGA DESIGNADA!",
            "$customerName · $address"
        )
    }
}
