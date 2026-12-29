package br.com.nilsonentrega

import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth

/**
 * Autenticação individual por e-mail e senha.
 * Requer google-services.json e Firebase Authentication habilitado no projeto Firebase.
 */
class AuthRepository {
    fun signIn(email: String, password: String, onResult: (Result<Unit>) -> Unit) {
        val app = FirebaseApp.getApps(null).firstOrNull()
        if (app == null) {
            onResult(Result.failure(IllegalStateException(
                "Firebase ainda não configurado. Falta adicionar o google-services.json."
            )))
            return
        }

        FirebaseAuth.getInstance(app).signInWithEmailAndPassword(email.trim(), password)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    onResult(Result.success(Unit))
                } else {
                    onResult(Result.failure(task.exception ?: Exception("Não foi possível entrar.")))
                }
            }
    }

    fun signOut() {
        if (FirebaseApp.getApps(null).isNotEmpty()) {
            FirebaseAuth.getInstance().signOut()
        }
    }
}
