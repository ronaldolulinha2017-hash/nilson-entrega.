package br.com.nilsonentrega

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth

/**
 * Autenticação individual por e-mail e senha.
 * Requer google-services.json e Firebase Authentication habilitado no projeto Firebase.
 */
class AuthRepository(context: Context) {
    private val appContext = context.applicationContext

    private fun firebaseApp(): FirebaseApp? =
        FirebaseApp.getApps(appContext).firstOrNull()

    fun signIn(email: String, password: String, onResult: (Result<Unit>) -> Unit) {
        val app = firebaseApp()
        if (app == null) {
            onResult(Result.failure(IllegalStateException(
                "Firebase ainda não configurado. Verifique o google-services.json."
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
        firebaseApp()?.let { app ->
            FirebaseAuth.getInstance(app).signOut()
        }
    }
}
