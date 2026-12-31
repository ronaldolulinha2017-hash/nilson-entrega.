package br.com.nilsonentrega

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.functions.FirebaseFunctions

data class TeamMember(
    val id: String,
    val name: String,
    val email: String,
    val role: String,
    val active: Boolean
)

data class DriverAccountCreation(
    val name: String,
    val email: String,
    val temporaryPassword: String
)

class TeamRepository(context: Context) {
    private val app = FirebaseApp.getApps(context.applicationContext).firstOrNull()

    fun loadMembers(onResult: (Result<List<TeamMember>>) -> Unit) {
        if (app == null) {
            onResult(Result.failure(IllegalStateException("Firebase não está configurado.")))
            return
        }
        FirebaseFirestore.getInstance(app).collection("users").get()
            .addOnSuccessListener { snapshot ->
                val members = snapshot.documents.map { doc ->
                    TeamMember(
                        id = doc.id,
                        name = doc.getString("name") ?: "Sem nome",
                        email = doc.getString("email") ?: "",
                        role = doc.getString("role") ?: "sem função",
                        active = doc.getBoolean("active") == true
                    )
                }.sortedWith(compareBy<TeamMember> { it.role }.thenBy { it.name })
                onResult(Result.success(members))
            }
            .addOnFailureListener { error -> onResult(Result.failure(error)) }
    }

    fun createDriver(
        name: String,
        email: String,
        onResult: (Result<DriverAccountCreation>) -> Unit
    ) {
        if (app == null) {
            onResult(Result.failure(IllegalStateException("Firebase não está configurado.")))
            return
        }
        val payload = mapOf("name" to name.trim(), "email" to email.trim())
        FirebaseFunctions.getInstance(app, "southamerica-east1")
            .getHttpsCallable("createDriverAccount")
            .call(payload)
            .addOnSuccessListener { result ->
                @Suppress("UNCHECKED_CAST")
                val data = result.data as? Map<String, Any?>
                val createdName = data?.get("name") as? String
                val createdEmail = data?.get("email") as? String
                val password = data?.get("temporaryPassword") as? String
                if (createdName.isNullOrBlank() || createdEmail.isNullOrBlank() || password.isNullOrBlank()) {
                    onResult(Result.failure(IllegalStateException("O Firebase retornou uma resposta incompleta.")))
                } else {
                    onResult(Result.success(DriverAccountCreation(createdName, createdEmail, password)))
                }
            }
            .addOnFailureListener { error -> onResult(Result.failure(error)) }
    }
}
