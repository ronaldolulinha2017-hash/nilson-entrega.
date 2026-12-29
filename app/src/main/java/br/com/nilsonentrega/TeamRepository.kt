package br.com.nilsonentrega

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.firestore.FirebaseFirestore

data class TeamMember(
    val id: String,
    val name: String,
    val email: String,
    val role: String,
    val active: Boolean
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
            .addOnFailureListener { error ->
                onResult(Result.failure(error))
            }
    }
}
