package br.com.nilsonentrega

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore

data class DeliveryOrder(
    val id: String,
    val customerName: String,
    val phone: String,
    val address: String,
    val neighborhood: String,
    val products: String,
    val total: Double,
    val paymentMethod: String,
    val status: String,
    val assignedDriverName: String,
    val refusalReason: String
)

class OrderRepository(context: Context) {
    private val app = FirebaseApp.getApps(context.applicationContext).firstOrNull()
    private val db get() = app?.let { FirebaseFirestore.getInstance(it) }

    fun loadOrders(onResult: (Result<List<DeliveryOrder>>) -> Unit) {
        val database = db
        if (database == null) {
            onResult(Result.failure(IllegalStateException("Firebase não está configurado.")))
            return
        }
        database.collection("orders").orderBy("createdAt", com.google.firebase.firestore.Query.Direction.DESCENDING)
            .get()
            .addOnSuccessListener { snapshot ->
                val orders = snapshot.documents.map { doc ->
                    DeliveryOrder(
                        id = doc.id,
                        customerName = doc.getString("customerName") ?: "Cliente",
                        phone = doc.getString("phone") ?: "",
                        address = doc.getString("address") ?: "",
                        neighborhood = doc.getString("neighborhood") ?: "",
                        products = doc.getString("products") ?: "",
                        total = doc.getDouble("total") ?: 0.0,
                        paymentMethod = doc.getString("paymentMethod") ?: "Não informado",
                        status = doc.getString("status") ?: "novo",
                        assignedDriverName = doc.getString("assignedDriverName") ?: "",
                        refusalReason = doc.getString("refusalReason") ?: ""
                    )
                }
                onResult(Result.success(orders))
            }
            .addOnFailureListener { onResult(Result.failure(it)) }
    }


    fun loadAssignedOrders(onResult: (Result<List<DeliveryOrder>>) -> Unit) {
        val database = db
        val uid = FirebaseAuth.getInstance(app ?: return onResult(Result.failure(
            IllegalStateException("Firebase não está configurado.")
        ))).currentUser?.uid
        if (database == null || uid == null) {
            onResult(Result.failure(IllegalStateException("Faça login novamente.")))
            return
        }
        database.collection("orders").whereEqualTo("assignedDriverId", uid).get()
            .addOnSuccessListener { snapshot ->
                val orders = snapshot.documents.map { doc ->
                    DeliveryOrder(
                        id = doc.id,
                        customerName = doc.getString("customerName") ?: "Cliente",
                        phone = doc.getString("phone") ?: "",
                        address = doc.getString("address") ?: "",
                        neighborhood = doc.getString("neighborhood") ?: "",
                        products = doc.getString("products") ?: "",
                        total = doc.getDouble("total") ?: 0.0,
                        paymentMethod = doc.getString("paymentMethod") ?: "Não informado",
                        status = doc.getString("status") ?: "novo",
                        assignedDriverName = doc.getString("assignedDriverName") ?: "",
                        refusalReason = doc.getString("refusalReason") ?: ""
                    )
                }.sortedBy { it.status }
                onResult(Result.success(orders))
            }.addOnFailureListener { onResult(Result.failure(it)) }
    }

    fun respondToOrder(orderId: String, accepted: Boolean, reason: String, onResult: (Result<Unit>) -> Unit) {
        val database = db
        if (database == null || FirebaseAuth.getInstance(app!!).currentUser == null) {
            onResult(Result.failure(IllegalStateException("Faça login novamente.")))
            return
        }
        val updates = if (accepted) {
            mapOf("status" to "aceita", "acceptedAt" to FieldValue.serverTimestamp())
        } else {
            mapOf(
                "status" to "recusada",
                "refusalReason" to reason.trim(),
                "refusedAt" to FieldValue.serverTimestamp()
            )
        }
        database.collection("orders").document(orderId).update(updates)
            .addOnSuccessListener { onResult(Result.success(Unit)) }
            .addOnFailureListener { onResult(Result.failure(it)) }
    }

    fun assignOrder(orderId: String, driverId: String, driverName: String, onResult: (Result<Unit>) -> Unit) {
        val database = db
        if (database == null) {
            onResult(Result.failure(IllegalStateException("Firebase não está configurado.")))
            return
        }
        database.collection("orders").document(orderId).update(
            mapOf(
                "assignedDriverId" to driverId,
                "assignedDriverName" to driverName,
                "status" to "aguardando_aceite",
                "assignedAt" to FieldValue.serverTimestamp()
            )
        ).addOnSuccessListener { onResult(Result.success(Unit)) }
            .addOnFailureListener { onResult(Result.failure(it)) }
    }

    fun createOrder(
        customerName: String,
        phone: String,
        address: String,
        neighborhood: String,
        products: String,
        total: Double,
        paymentMethod: String,
        notes: String,
        onResult: (Result<Unit>) -> Unit
    ) {
        val database = db
        val uid = FirebaseAuth.getInstance(app ?: return onResult(Result.failure(
            IllegalStateException("Firebase não está configurado.")
        ))).currentUser?.uid
        if (database == null || uid == null) {
            onResult(Result.failure(IllegalStateException("Faça login novamente para cadastrar o pedido.")))
            return
        }
        val data = hashMapOf(
            "customerName" to customerName.trim(),
            "phone" to phone.trim(),
            "address" to address.trim(),
            "neighborhood" to neighborhood.trim(),
            "products" to products.trim(),
            "total" to total,
            "paymentMethod" to paymentMethod.trim(),
            "notes" to notes.trim(),
            "status" to "aguardando_atribuicao",
            "assignedDriverId" to "",
            "createdBy" to uid,
            "createdAt" to FieldValue.serverTimestamp()
        )
        database.collection("orders").add(data)
            .addOnSuccessListener { onResult(Result.success(Unit)) }
            .addOnFailureListener { onResult(Result.failure(it)) }
    }
}
