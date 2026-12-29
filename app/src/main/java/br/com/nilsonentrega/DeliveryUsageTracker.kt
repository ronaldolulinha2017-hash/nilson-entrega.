package br.com.nilsonentrega

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import java.time.LocalDate

class DeliveryUsageTracker(context: Context) {
    private val app = FirebaseApp.getApps(context.applicationContext).firstOrNull()
    private val db get() = app?.let { FirebaseFirestore.getInstance(it) }

    fun markActiveDeliveryDay() {
        val userId = FirebaseAuth.getInstance(app ?: return).currentUser?.uid ?: return
        val database = db ?: return
        val day = LocalDate.now().toString()
        database.collection("delivery_usage_days").document(userId)
            .collection("days").document(day)
            .set(
                mapOf(
                    "day" to day,
                    "lastActiveAt" to FieldValue.serverTimestamp()
                ),
                com.google.firebase.firestore.SetOptions.merge()
            )
    }
}
