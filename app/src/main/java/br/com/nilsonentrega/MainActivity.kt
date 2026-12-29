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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
private val Muted = Color(0xFF687589)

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

private enum class AppRole { LOGIN, ADMIN, DRIVER, TEAM }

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
            AppRole.ADMIN -> AdminHome(userName, onOpenTeam = { role = AppRole.TEAM }) {
                authRepository.signOut()
                role = AppRole.LOGIN
            }
            AppRole.TEAM -> TeamScreen(onBack = { role = AppRole.ADMIN })
            AppRole.DRIVER -> DriverHome(userName) {
                authRepository.signOut()
                role = AppRole.LOGIN
            }
        }
    }
}

@Composable
private fun LoginScreen(
    onLogin: (String, String, (Result<Unit>) -> Unit) -> Unit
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
                    onLogin(email.trim(), password) { result ->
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
        Text(message, color = Muted, fontSize = 12.sp)
    }
}

@Composable
private fun AdminHome(userName: String, onOpenTeam: () -> Unit, onBack: () -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("NILSON ENTREGA", color = Blue, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                Text("Olá, $userName", color = Navy, fontSize = 23.sp, fontWeight = FontWeight.Bold)
                Text("Painel administrativo", color = Muted, fontSize = 13.sp)
            }
            Button(onClick = onBack) { Text("Sair") }
        }

        Spacer(Modifier.height(18.dp))
        Text("Visão geral", color = Navy, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SummaryCard("Entregadores", "4", "equipe", Modifier.weight(1f))
            SummaryCard("Em entrega", "—", "aguardando dados", Modifier.weight(1f))
        }

        Spacer(Modifier.height(20.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Mapa dos entregadores", color = Navy, fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            Text("AO VIVO", color = Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(10.dp))
        Card(
            modifier = Modifier.fillMaxWidth().height(230.dp),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFFE7EEF7))
        ) {
            Box(Modifier.fillMaxSize().padding(16.dp)) {
                Column(Modifier.align(Alignment.TopStart)) {
                    Text("MAPA", color = Navy, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                    Text("Área de acompanhamento da equipe", color = Muted, fontSize = 11.sp)
                }
                Row(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalArrangement = Arrangement.spacedBy(22.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MapMarker("1")
                    MapMarker("2")
                    MapMarker("3")
                    MapMarker("4")
                }
                Text(
                    "Mapa real e posições GPS serão ativados após configurar a chave do Google Maps e os celulares dos entregadores.",
                    modifier = Modifier.align(Alignment.BottomStart),
                    color = Muted,
                    fontSize = 11.sp
                )
            }
        }

        Spacer(Modifier.height(18.dp))
        Text("Sua equipe", color = Navy, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Text("Os status aparecerão quando os entregadores tiverem suas contas e o GPS ativado.", color = Muted, fontSize = 12.sp)
        Spacer(Modifier.height(8.dp))
        (1..4).forEach { DriverStatus("Entregador $it", "Aguardando cadastro/conexão") }

        Spacer(Modifier.height(18.dp))
        Text("Módulos do sistema", color = Navy, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        ModuleRow("Entregas", "Pedidos, atribuição e acompanhamento")
        ModuleRow("Estoque", "Depósito, veículos e vasilhames")
        ModuleRow("Financeiro", "Recebimentos e fechamento de caixa")
        ModuleRow("Mensagens", "Conversa com os entregadores")
        Spacer(Modifier.height(12.dp))
        Button(onClick = onOpenTeam, modifier = Modifier.fillMaxWidth().height(50.dp)) {
            Text("Abrir equipe e consultar cadastros")
        }
        Spacer(Modifier.height(18.dp))
    }
}

@Composable
private fun SummaryCard(title: String, value: String, detail: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Column(Modifier.padding(14.dp)) {
            Text(title, color = Muted, fontSize = 12.sp)
            Text(value, color = Navy, fontSize = 26.sp, fontWeight = FontWeight.Bold)
            Text(detail, color = Muted, fontSize = 10.sp)
        }
    }
}

@Composable
private fun MapMarker(number: String) {
    Box(
        modifier = Modifier.size(38.dp).background(Blue, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(number, color = Color.White, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun DriverStatus(name: String, status: String) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        shape = RoundedCornerShape(13.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(13.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.size(10.dp).background(Color(0xFF9AA6B5), CircleShape))
            Spacer(Modifier.size(10.dp))
            Column {
                Text(name, color = Navy, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                Text(status, color = Muted, fontSize = 11.sp)
            }
        }
    }
}

@Composable
private fun ModuleRow(title: String, description: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(8.dp).background(Blue, CircleShape))
        Spacer(Modifier.size(10.dp))
        Column {
            Text(title, color = Navy, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            Text(description, color = Muted, fontSize = 11.sp)
        }
    }
}


@Composable
private fun TeamScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val repository = remember { TeamRepository(context) }
    var members by remember { mutableStateOf<List<TeamMember>>(emptyList()) }
    var message by remember { mutableStateOf("Carregando equipe...") }
    var loading by remember { mutableStateOf(true) }

    fun refresh() {
        loading = true
        message = "Atualizando cadastros..."
        repository.loadMembers { result ->
            loading = false
            result.onSuccess { list ->
                members = list
                message = if (list.isEmpty()) "Nenhum perfil cadastrado além do acesso atual." else "${list.size} perfil(is) encontrado(s)."
            }.onFailure { error ->
                message = error.localizedMessage ?: "Não foi possível carregar a equipe."
            }
        }
    }

    LaunchedEffect(Unit) { refresh() }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("NILSON ENTREGA", color = Blue, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                Text("Equipe", color = Navy, fontSize = 25.sp, fontWeight = FontWeight.Bold)
                Text("Perfis cadastrados no Firebase", color = Muted, fontSize = 12.sp)
            }
            Button(onClick = onBack) { Text("Voltar") }
        }
        Spacer(Modifier.height(14.dp))
        Button(onClick = { refresh() }, enabled = !loading, modifier = Modifier.fillMaxWidth()) {
            Text(if (loading) "Carregando..." else "Atualizar lista")
        }
        Spacer(Modifier.height(10.dp))
        Text(message, color = Muted, fontSize = 12.sp)
        Spacer(Modifier.height(8.dp))
        members.forEach { member ->
            Card(
                modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Column(Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(member.name, color = Navy, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Text(if (member.active) "ATIVO" else "INATIVO", color = if (member.active) Color(0xFF188653) else Color(0xFFB54747), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                    if (member.email.isNotBlank()) Text(member.email, color = Muted, fontSize = 12.sp)
                    Text("Função: ${member.role}", color = Muted, fontSize = 11.sp)
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        Text("Por segurança, esta tela é somente de consulta. A criação de contas e a definição de permissões serão feitas por um fluxo administrativo protegido.", color = Muted, fontSize = 11.sp)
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
