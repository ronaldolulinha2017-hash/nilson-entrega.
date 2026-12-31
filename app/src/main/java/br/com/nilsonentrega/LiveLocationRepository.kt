package br.com.nilsonentrega

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration

data class LiveDriverLocation(
    val uid: String,
    val name: String,
    val active: Boolean,
    val latitude: Double?,
    val longitude: Double?,
    val accuracy: Double?,
    val updatedAtMillis: Long?
)

class LiveLocationRepository(context: Context) {
    private val app = FirebaseApp.getApps(context.applicationContext).firstOrNull()

    fun listen(onResult: (Result<List<LiveDriverLocation>>) -> Unit): ListenerRegistration? {
        if (app == null) {
            onResult(Result.failure(IllegalStateException("Firebase não está configurado.")))
            return null
        }

        val db = FirebaseFirestore.getInstance(app)
        return db.collection("driver_locations").addSnapshotListener { locations, locationError ->
            if (locationError != null) {
                onResult(Result.failure(locationError))
                return@addSnapshotListener
            }
            if (locations == null) {
                onResult(Result.success(emptyList()))
                return@addSnapshotListener
            }

            db.collection("users").get()
                .addOnSuccessListener { users ->
                    val profiles = users.documents.associateBy { it.id }
                    val drivers = locations.documents.map { doc ->
                        val profile = profiles[doc.id]
                        val role = profile?.getString("role").orEmpty()
                        val accountActive = profile?.getBoolean("active") == true
                        val updatedAt = doc.getTimestamp("updatedAt")?.toDate()?.time
                        val positionFresh = updatedAt != null &&
                            System.currentTimeMillis() - updatedAt <= 60_000L
                        LiveDriverLocation(
                            uid = doc.id,
                            name = profile?.getString("name") ?: "Entregador",
                            // Status só fica ONLINE se a conta estiver ativa e o aparelho
                            // tiver enviado posição recente. GPS parado/sem sinal vira inativo.
                            active = accountActive && doc.getBoolean("active") == true && positionFresh,
                            latitude = doc.getDouble("latitude"),
                            longitude = doc.getDouble("longitude"),
                            accuracy = doc.getDouble("accuracy"),
                            updatedAtMillis = updatedAt
                        ) to role
                    }.filter { it.second == "driver" || it.second == "entregador" }
                        .map { it.first }
                        .sortedBy { it.name.lowercase() }
                    onResult(Result.success(drivers))
                }
                .addOnFailureListener { error -> onResult(Result.failure(error)) }
        }
    }

    // O entregador lê somente o próprio documento de localização. Isso respeita
    // as regras do Firestore (que não permitem listar a coleção users para motoristas).
    fun listenForDriver(uid: String, onResult: (Result<LiveDriverLocation?>) -> Unit): ListenerRegistration? {
        if (app == null) {
            onResult(Result.failure(IllegalStateException("Firebase não está configurado.")))
            return null
        }
        return FirebaseFirestore.getInstance(app)
            .collection("driver_locations").document(uid)
            .addSnapshotListener { doc, error ->
                if (error != null) {
                    onResult(Result.failure(error))
                    return@addSnapshotListener
                }
                if (doc == null || !doc.exists()) {
                    onResult(Result.success(null))
                    return@addSnapshotListener
                }
                val updatedAt = doc.getTimestamp("updatedAt")?.toDate()?.time
                val fresh = updatedAt != null && System.currentTimeMillis() - updatedAt <= 60_000L
                onResult(Result.success(
                    LiveDriverLocation(
                        uid = uid,
                        name = "Minha localização",
                        active = doc.getBoolean("active") == true && fresh,
                        latitude = doc.getDouble("latitude"),
                        longitude = doc.getDouble("longitude"),
                        accuracy = doc.getDouble("accuracy"),
                        updatedAtMillis = updatedAt
                    )
                ))
            }
    }

}
