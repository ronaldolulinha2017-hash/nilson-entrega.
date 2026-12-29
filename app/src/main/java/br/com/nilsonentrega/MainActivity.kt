package br.com.nilsonentrega

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Navy = Color(0xFF142B4A)
private val Blue = Color(0xFF246BCE)
private val Background = Color(0xFFF4F6FA)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = lightColorScheme(
                primary = Blue,
                secondary = Navy,
                background = Background,
                surface = Color.White
            )) {
                NilsonEntregaApp()
            }
        }
    }
}

private enum class AppRole { LOGIN, ADMIN, DRIVER }

@Composable
fun NilsonEntregaApp() {
    val context = LocalContext.current
    val authRepository = remember { AuthRepository(context) }
    var role by remember { mutableStateOf(AppRole.LOGIN) }
    var userName by remember { mutableStateOf("") }

    Surface(modifier = Modifier.fillMaxSize(), color = Background) {
        when (role) {
            AppRole.LOGIN -> LoginScreen(
                onLogin = { email, password, onResult ->
                    authRepository.signIn(email, password) { result ->
                        result.onSuccess { profile ->
                            userName = profile.name
                            role = if (profile.role == "admin") AppRole.ADMIN else AppRole.DRIVER
                        }
                        onResult(result.map { Unit })
                    }
                }
            )
            AppRole.ADMIN -> AdminHome(userName) {
                authRepository.signOut()
                role = AppRole.LOGIN
            }
            AppRole.DRIVER -> DriverHome(userName) {
                authRepository.signOut()
                role = AppRole.LOGIN
            }
        }
    }
}

@Composable
private fun LoginScreen(
    onLogin: (String, String, ((Result<Unit>) -> Unit) -> Unit)
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("Entre com seu e-mail e senha cadastrados.") }
    var isLoading by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("NILSON", color = Navy, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        Text("ENTREGA", color = Blue, fontSize = 34.sp, fontWeight = FontWeight.ExtraBold)
        Spacer(Modifier.height(28.dp))
        Text("Acesse sua conta", fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(16.dp))
        OutlinedTextField(
            value = email, onValueChange = { email = it },
            modifier = Modifier.fillMaxWidth(), label = { Text("E-mail") },
            singleLine = true, enabled = !isLoading
        )
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = password, onValueChange = { password = it },
            modifier = Modifier.fillMaxWidth(), label = { Text("Senha") },
            singleLine = true, enabled = !isLoading,
            visualTransformation = PasswordVisualTransformation()
        )
        Spacer(Modifier.height(14.dp))
        Button(
            onClick = {
                if (email.isBlank() || password.isBlank()) {
                    message = "Informe seu e-mail e sua senha."
                } else {
                    isLoading = true
                    message = "Verificando conta e perfil..."
                    onLogin(email, password) { result ->
                        isLoading = false
                        message = result.fold(
                            onSuccess = { "Acesso autorizado." },
                            onFailure = { it.localizedMessage ?: "Não foi possível entrar." }
                        )
                    }
                }
            },
            enabled = !isLoading,
            modifier = Modifier.fillMaxWidth().height(52.dp)
        ) { Text(if (isLoading) "Entrando..." else "Entrar") }
        Spacer(Modifier.height(12.dp))
        Text(message, color = Color.DarkGray, fontSize = 12.sp)
    }
}

@Composable
private fun AdminHome(userName: String, onBack: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(18.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Nilson Entrega", color = Navy, fontSize = 25.sp, fontWeight = FontWeight.Bold)
                Text("Olá, $userName · Painel administrativo", color = Color.Gray)
            }
            Button(onClick = onBack) { Text("Sair") }
        }
        Spacer(Modifier.height(18.dp))
        Text("Mapa dos entregadores", fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(10.dp))
        Card(
            modifier = Modifier.fillMaxWidth().weight(1f),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFFE5ECF5))
        ) {
            Box(Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("MAPA", color = Navy, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
                    Text("O mapa e o GPS serão conectados na próxima etapa.", color = Color.DarkGray)
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        Text("Entregadores", fontSize = 18.sp, fontWeight = FontWeight.Bold)
        DriverStatus("Entregador 1", "Aguardando conexão")
        DriverStatus("Entregador 2", "Aguardando conexão")
        DriverStatus("Entregador 3", "Aguardando conexão")
        DriverStatus("Entregador 4", "Aguardando conexão")
    }
}

@Composable
private fun DriverStatus(name: String, status: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.padding(end = 10.dp).background(Color.LightGray, RoundedCornerShape(50)).padding(7.dp))
        Column {
            Text(name, fontWeight = FontWeight.SemiBold)
            Text(status, color = Color.Gray, fontSize = 12.sp)
        }
    }
}

@Composable
private fun DriverHome(userName: String, onBack: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Área do entregador", color = Navy, fontSize = 26.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(12.dp))
        Text("Olá, $userName")
        Text("Aqui ficarão suas entregas, estoque do veículo e fechamento do turno.")
        Spacer(Modifier.height(24.dp))
        Button(onClick = onBack) { Text("Sair") }
    }
}
