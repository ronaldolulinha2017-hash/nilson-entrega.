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
    val refusalReason: String,
    val paymentMethodFinal: String,
    val amountReceived: Double,
    val changeDue: Double,
    val addressLatitude: Double? = null,
    val addressLongitude: Double? = null,
    val driverHidden: Boolean = false,
    val assignedDriverId: String = ""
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
                        refusalReason = doc.getString("refusalReason") ?: "",
                        paymentMethodFinal = doc.getString("paymentMethodFinal") ?: "",
                        amountReceived = doc.getDouble("amountReceived") ?: 0.0,
                        changeDue = doc.getDouble("changeDue") ?: 0.0,
                        addressLatitude = doc.getDouble("addressLatitude"),
                        addressLongitude = doc.getDouble("addressLongitude"),
                        driverHidden = doc.getBoolean("driverHidden") == true,
                        assignedDriverId = doc.getString("assignedDriverId") ?: ""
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
                        refusalReason = doc.getString("refusalReason") ?: "",
                        paymentMethodFinal = doc.getString("paymentMethodFinal") ?: "",
                        amountReceived = doc.getDouble("amountReceived") ?: 0.0,
                        changeDue = doc.getDouble("changeDue") ?: 0.0,
                        addressLatitude = doc.getDouble("addressLatitude"),
                        addressLongitude = doc.getDouble("addressLongitude"),
                        driverHidden = doc.getBoolean("driverHidden") == true,
                        assignedDriverId = doc.getString("assignedDriverId") ?: ""
                    )
                }.filterNot { it.driverHidden }.sortedBy { it.status }
                onResult(Result.success(orders))
            }.addOnFailureListener { onResult(Result.failure(it)) }
    }


    fun listenAssignedOrders(onResult: (Result<List<DeliveryOrder>>) -> Unit): com.google.firebase.firestore.ListenerRegistration? {
        val database = db
        val uid = FirebaseAuth.getInstance(app ?: return null).currentUser?.uid ?: return null
        if (database == null) {
            onResult(Result.failure(IllegalStateException("Firebase não está configurado.")))
            return null
        }
        return database.collection("orders").whereEqualTo("assignedDriverId", uid)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    onResult(Result.failure(error))
                } else if (snapshot != null) {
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
                            refusalReason = doc.getString("refusalReason") ?: "",
                            paymentMethodFinal = doc.getString("paymentMethodFinal") ?: "",
                            amountReceived = doc.getDouble("amountReceived") ?: 0.0,
                            changeDue = doc.getDouble("changeDue") ?: 0.0,
                        addressLatitude = doc.getDouble("addressLatitude"),
                        addressLongitude = doc.getDouble("addressLongitude"),
                        driverHidden = doc.getBoolean("driverHidden") == true,
                        assignedDriverId = doc.getString("assignedDriverId") ?: ""
                        )
                    }.filterNot { it.driverHidden }.sortedBy { it.status }
                    onResult(Result.success(orders))
                }
            }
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

    fun updateDeliveryProgress(
        orderId: String,
        nextStatus: String,
        paymentMethodFinal: String = "",
        amountReceived: Double = 0.0,
        total: Double = 0.0,
        onResult: (Result<Unit>) -> Unit
    ) {
        val database = db
        if (database == null || FirebaseAuth.getInstance(app!!).currentUser == null) {
            onResult(Result.failure(IllegalStateException("Faça login novamente.")))
            return
        }
        val updates = when (nextStatus) {
            "a_caminho" -> mapOf("status" to nextStatus, "startedAt" to FieldValue.serverTimestamp())
            "chegada_local" -> mapOf("status" to nextStatus, "arrivedAt" to FieldValue.serverTimestamp())
            else -> {
            val change = if (paymentMethodFinal.equals("Dinheiro", ignoreCase = true)) {
                (amountReceived - total).coerceAtLeast(0.0)
            } else 0.0
            mapOf(
                "status" to "concluida",
                "paymentMethodFinal" to paymentMethodFinal.trim(),
                "amountReceived" to amountReceived,
                "changeDue" to change,
                "completedAt" to FieldValue.serverTimestamp()
            )
            }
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
                "assignedAt" to FieldValue.serverTimestamp(),
                "driverHidden" to false
            )
        ).addOnSuccessListener { onResult(Result.success(Unit)) }
            .addOnFailureListener { onResult(Result.failure(it)) }
    }

    fun cancelOrder(orderId: String, onResult: (Result<Unit>) -> Unit) {
        val database = db
        val user = FirebaseAuth.getInstance(app ?: return onResult(Result.failure(
            IllegalStateException("Firebase não está configurado.")
        ))).currentUser
        if (database == null || user == null) {
            onResult(Result.failure(IllegalStateException("Faça login novamente.")))
            return
        }
        database.collection("orders").document(orderId).update(
            mapOf(
                "status" to "cancelada",
                "assignedDriverId" to "",
                "assignedDriverName" to "",
                "driverHidden" to false,
                "cancelledAt" to FieldValue.serverTimestamp(),
                "cancelledBy" to user.uid
            )
        ).addOnSuccessListener { onResult(Result.success(Unit)) }
            .addOnFailureListener { onResult(Result.failure(it)) }
    }

    fun setDriverOrderVisibility(orderId: String, visible: Boolean, onResult: (Result<Unit>) -> Unit) {
        val database = db
        val user = FirebaseAuth.getInstance(app ?: return onResult(Result.failure(
            IllegalStateException("Firebase não está configurado.")
        ))).currentUser
        if (database == null || user == null) {
            onResult(Result.failure(IllegalStateException("Faça login novamente.")))
            return
        }
        database.collection("orders").document(orderId).update(
            mapOf(
                "driverHidden" to !visible,
                "driverVisibilityUpdatedAt" to FieldValue.serverTimestamp()
            )
        ).addOnSuccessListener { onResult(Result.success(Unit)) }
            .addOnFailureListener { onResult(Result.failure(it)) }
    }

    fun deleteOrder(orderId: String, onResult: (Result<Unit>) -> Unit) {
        val database = db
        val user = FirebaseAuth.getInstance(app ?: return onResult(Result.failure(
            IllegalStateException("Firebase não está configurado.")
        ))).currentUser
        if (database == null || user == null) {
            onResult(Result.failure(IllegalStateException("Faça login novamente.")))
            return
        }
        database.collection("orders").document(orderId).delete()
            .addOnSuccessListener { onResult(Result.success(Unit)) }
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
        addressLatitude: Double? = null,
        addressLongitude: Double? = null,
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
            "addressLatitude" to addressLatitude,
            "addressLongitude" to addressLongitude,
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
