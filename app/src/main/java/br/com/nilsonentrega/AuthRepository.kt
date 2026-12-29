package br.com.nilsonentrega

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FieldValue
import com.google.firebase.messaging.FirebaseMessaging

data class UserProfile(
    val name: String,
    val role: String
)

class AuthRepository(context: Context) {
    private val appContext = context.applicationContext

    private fun firebaseApp(): FirebaseApp? =
        FirebaseApp.getApps(appContext).firstOrNull()

    fun restoreSession(onResult: (Result<UserProfile>?) -> Unit) {
        val app = firebaseApp() ?: return onResult(null)
        val auth = FirebaseAuth.getInstance(app)
        val uid = auth.currentUser?.uid ?: return onResult(null)
        FirebaseFirestore.getInstance(app).collection("users").document(uid).get()
            .addOnSuccessListener { document ->
                val role = document.getString("role")?.lowercase()
                val active = document.getBoolean("active") == true
                val name = document.getString("name") ?: "Usuário"
                if (document.exists() && active && role in listOf("admin", "driver", "entregador")) {
                    FirebaseMessaging.getInstance().token.addOnSuccessListener { token ->
                        FirebaseFirestore.getInstance(app).collection("device_tokens").document(uid).set(
                            mapOf("token" to token, "updatedAt" to FieldValue.serverTimestamp()),
                            com.google.firebase.firestore.SetOptions.merge()
                        )
                    }
                    onResult(Result.success(UserProfile(name, role!!)))
                } else {
                    auth.signOut()
                    onResult(null)
                }
            }
            .addOnFailureListener { onResult(Result.failure(it)) }
    }

    fun signIn(email: String, password: String, onResult: (Result<UserProfile>) -> Unit) {
        val app = firebaseApp()
        if (app == null) {
            onResult(Result.failure(IllegalStateException(
                "Firebase ainda não configurado. Verifique o google-services.json."
            )))
            return
        }

        val auth = FirebaseAuth.getInstance(app)
        auth.signInWithEmailAndPassword(email.trim(), password)
            .addOnCompleteListener { task ->
                if (!task.isSuccessful) {
                    onResult(Result.failure(task.exception ?: Exception("Não foi possível entrar.")))
                    return@addOnCompleteListener
                }

                val uid = auth.currentUser?.uid
                if (uid.isNullOrBlank()) {
                    auth.signOut()
                    onResult(Result.failure(Exception("Não foi possível identificar sua conta.")))
                    return@addOnCompleteListener
                }

                FirebaseFirestore.getInstance(app).collection("users").document(uid).get()
                    .addOnSuccessListener { document ->
                        val active = document.getBoolean("active") == true
                        val role = document.getString("role")?.lowercase()
                        val name = document.getString("name") ?: "Usuário"

                        if (!document.exists() || !active || role !in listOf("admin", "driver", "entregador")) {
                            auth.signOut()
                            onResult(Result.failure(Exception(
                                "Perfil não encontrado, inativo ou sem função válida. Fale com o administrador."
                            )))
                        } else {
                            FirebaseMessaging.getInstance().token
                                .addOnSuccessListener { token ->
                                    FirebaseFirestore.getInstance(app).collection("device_tokens").document(uid).set(
                                        mapOf("token" to token, "updatedAt" to FieldValue.serverTimestamp()),
                                        com.google.firebase.firestore.SetOptions.merge()
                                    )
                                }
                            onResult(Result.success(UserProfile(name, role!!)))
                        }
                    }
                    .addOnFailureListener { error ->
                        auth.signOut()
                        onResult(Result.failure(Exception(
                            "Não foi possível carregar seu perfil. Verifique a conexão e as regras do Firestore.",
                            error
                        )))
                    }
            }
    }

    fun signOut() {
        firebaseApp()?.let { app -> FirebaseAuth.getInstance(app).signOut() }
    }
}
