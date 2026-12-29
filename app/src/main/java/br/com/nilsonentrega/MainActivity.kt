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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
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

private enum class AppRole { SELECTION, ADMIN, DRIVER }

@Composable
fun NilsonEntregaApp() {
    var role by remember { mutableStateOf(AppRole.SELECTION) }
    Surface(modifier = Modifier.fillMaxSize(), color = Background) {
        when (role) {
            AppRole.SELECTION -> RoleSelection(
                onAdmin = { role = AppRole.ADMIN },
                onDriver = { role = AppRole.DRIVER }
            )
            AppRole.ADMIN -> AdminHome(onBack = { role = AppRole.SELECTION })
            AppRole.DRIVER -> DriverHome(onBack = { role = AppRole.SELECTION })
        }
    }
}

@Composable
private fun RoleSelection(onAdmin: () -> Unit, onDriver: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("NILSON", color = Navy, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        Text("ENTREGA", color = Blue, fontSize = 34.sp, fontWeight = FontWeight.ExtraBold)
        Spacer(Modifier.height(8.dp))
        Text("Gestão de entregas, estoque e equipe", color = Color.DarkGray)
        Spacer(Modifier.height(36.dp))
        Text("Como deseja acessar?", fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(18.dp))
        Button(onClick = onAdmin, modifier = Modifier.fillMaxWidth().height(54.dp)) {
            Text("Acessar como ADM")
        }
        Spacer(Modifier.height(12.dp))
        OutlinedButton(onClick = onDriver, modifier = Modifier.fillMaxWidth().height(54.dp)) {
            Text("Acessar como entregador")
        }
        Spacer(Modifier.height(24.dp))
        Text("Versão inicial de desenvolvimento", color = Color.Gray, fontSize = 12.sp)
    }
}

@Composable
private fun AdminHome(onBack: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(18.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Nilson Entrega", color = Navy, fontSize = 25.sp, fontWeight = FontWeight.Bold)
                Text("Painel administrativo", color = Color.Gray)
            }
            OutlinedButton(onClick = onBack) { Text("Sair") }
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
                    Text("A integração do mapa e GPS será adicionada na próxima etapa.", color = Color.DarkGray)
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
private fun DriverHome(onBack: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Área do entregador", color = Navy, fontSize = 26.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(12.dp))
        Text("Aqui ficarão suas entregas, seu estoque do veículo e o fechamento do turno.")
        Spacer(Modifier.height(24.dp))
        Button(onClick = onBack) { Text("Voltar") }
    }
}
