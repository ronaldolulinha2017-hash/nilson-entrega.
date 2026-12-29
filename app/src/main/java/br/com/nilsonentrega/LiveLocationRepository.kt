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
                        LiveDriverLocation(
                            uid = doc.id,
                            name = profile?.getString("name") ?: "Entregador",
                            // A conta desativada no cadastro nunca pode aparecer como GPS ativo,
                            // mesmo que exista um documento antigo em driver_locations.
                            active = accountActive && doc.getBoolean("active") == true,
                            latitude = doc.getDouble("latitude"),
                            longitude = doc.getDouble("longitude"),
                            accuracy = doc.getDouble("accuracy"),
                            updatedAtMillis = doc.getTimestamp("updatedAt")?.toDate()?.time
                        ) to role
                    }.filter { it.second == "driver" || it.second == "entregador" }
                        .map { it.first }
                        .sortedBy { it.name.lowercase() }
                    onResult(Result.success(drivers))
                }
                .addOnFailureListener { error -> onResult(Result.failure(error)) }
        }
    }
}
