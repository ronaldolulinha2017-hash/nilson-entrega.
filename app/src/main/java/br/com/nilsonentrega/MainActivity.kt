package br.com.nilsonentrega

import android.Manifest
import android.app.Activity
import android.content.Context
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import java.util.Locale
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import org.json.JSONObject
import kotlin.math.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.delay
import android.content.Intent
import android.net.Uri
import android.content.pm.PackageManager
import android.os.Build
import android.os.PowerManager
import android.os.Bundle
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import androidx.compose.ui.viewinterop.AndroidView
import org.maplibre.android.MapLibre
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.annotations.MarkerOptions
import org.maplibre.android.annotations.IconFactory
import com.google.firebase.auth.FirebaseAuth
import androidx.activity.compose.BackHandler
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.app.ActivityCompat
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.ElectricBolt
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.TextButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.ui.window.Dialog
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Composable
import android.widget.Toast
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val LocalDarkMode = androidx.compose.runtime.compositionLocalOf { false }
val Navy: Color @Composable get() = if (LocalDarkMode.current) Color(0xFFE8EEF9) else Color(0xFF09265F)
val Orange: Color @Composable get() = Color(0xFFFF7A1A)
val Blue: Color @Composable get() = if (LocalDarkMode.current) Color(0xFF8DBBFF) else Color(0xFF1457A6)
val LightBlue: Color @Composable get() = if (LocalDarkMode.current) Color(0xFF24354D) else Color(0xFFEAF2FC)
val Background: Color @Composable get() = if (LocalDarkMode.current) Color(0xFF101722) else Color(0xFFF4F7FC)
val Muted: Color @Composable get() = if (LocalDarkMode.current) Color(0xFFABB8CA) else Color(0xFF63718A)
val CardSurface: Color @Composable get() = if (LocalDarkMode.current) Color(0xFF1B2736) else Color.White

class MainActivity : ComponentActivity() {
    private fun enableImmersiveMode() {
        window.statusBarColor = android.graphics.Color.TRANSPARENT
        window.navigationBarColor = android.graphics.Color.TRANSPARENT
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).apply {
            hide(WindowInsetsCompat.Type.statusBars() or WindowInsetsCompat.Type.navigationBars())
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableImmersiveMode()
        ChatNotificationHelper.createChannel(this)
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.POST_NOTIFICATIONS), 3001)
        }
        setContent {
            MaterialTheme(colorScheme = lightColorScheme(
                primary = Orange,
                onPrimary = Color.White,
                secondary = Navy,
                onSecondary = Color.White,
                tertiary = Blue,
                background = Background,
                onBackground = Navy,
                surface = Color.White,
                onSurface = Navy,
                surfaceVariant = LightBlue,
                outline = Color(0xFFD6E0EF)
            )) {
                UpdateChecker()
                NilsonEntregaApp()
            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) enableImmersiveMode()
    }
}

private enum class AppRole { LOGIN, ADMIN, DRIVER, TEAM, ORDERS, INVENTORY, FINANCE, MESSAGES, SUPPORT_CHAT }

@Composable
fun NilsonEntregaApp() {
    val context = LocalContext.current
    val authRepository = remember { AuthRepository(context) }
    val preferences = remember {
        context.getSharedPreferences("nilson_entrega_preferences", Context.MODE_PRIVATE)
    }
    var savedEmail by remember {
        mutableStateOf(preferences.getString("saved_email", "").orEmpty())
    }
    var darkMode by remember { mutableStateOf(preferences.getBoolean("dark_mode", false)) }
    var role by remember { mutableStateOf(AppRole.LOGIN) }
    var userName by remember { mutableStateOf("") }
    var showExitDialog by remember { mutableStateOf(false) }
    var showBackgroundPrompt by remember { mutableStateOf(false) }
    var lastBackPress by remember { mutableStateOf(0L) }
    var showDriverChat by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        delay(1800)
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        showBackgroundPrompt = Build.VERSION.SDK_INT >= Build.VERSION_CODES.M &&
            !powerManager.isIgnoringBatteryOptimizations(context.packageName)
        authRepository.restoreSession { result ->
            result?.onSuccess { profile ->
                userName = profile.name
                registerChatDeviceToken(context)
                role = if (profile.role == "admin") AppRole.ADMIN else AppRole.DRIVER
            }
        }
    }

    BackHandler {
        if (showExitDialog) {
            showExitDialog = false
        } else if (showDriverChat) {
            showDriverChat = false
        } else if (role == AppRole.TEAM || role == AppRole.ORDERS || role == AppRole.INVENTORY || role == AppRole.FINANCE || role == AppRole.MESSAGES || role == AppRole.SUPPORT_CHAT) {
            role = AppRole.ADMIN
        } else {
            val now = System.currentTimeMillis()
            if (now - lastBackPress <= 2000L) {
                showExitDialog = true
            } else {
                lastBackPress = now
                Toast.makeText(context, "Pressione voltar novamente para sair.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    if (showBackgroundPrompt) {
        AlertDialog(
            onDismissRequest = { showBackgroundPrompt = false },
            title = { Text("Ativar funcionamento em segundo plano") },
            text = { Text("Para receber avisos de novas entregas e mensagens mesmo com a tela apagada, autorize o Nilson Entrega a não ser limitado pela economia de bateria. O Android abrirá uma tela do sistema para você confirmar.") },
            confirmButton = {
                TextButton(onClick = {
                    showBackgroundPrompt = false
                    try {
                        context.startActivity(
                            Intent(
                                android.provider.Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                                Uri.parse("package:" + context.packageName)
                            )
                        )
                    } catch (_: Exception) {
                        context.startActivity(Intent(android.provider.Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
                    }
                }) { Text("Autorizar no Android") }
            },
            dismissButton = {
                TextButton(onClick = { showBackgroundPrompt = false }) { Text("Agora não") }
            }
        )
    }

    if (showExitDialog) {
        AlertDialog(
            onDismissRequest = { showExitDialog = false },
            title = { Text("Fechar aplicativo?") },
            text = { Text("Deseja realmente sair do Nilson Entrega?") },
            confirmButton = {
                TextButton(onClick = {
                    showExitDialog = false
                    (context as? Activity)?.finish()
                }) { Text("Sim, fechar") }
            },
            dismissButton = {
                TextButton(onClick = { showExitDialog = false }) { Text("Continuar no aplicativo") }
            }
        )
    }

    val appScheme = if (darkMode) darkColorScheme(
        primary = Color(0xFFFF7A1A), onPrimary = Color.White, secondary = Color(0xFFE8EEF9),
        onSecondary = Color(0xFF101722), tertiary = Color(0xFF8DBBFF),
        background = Color(0xFF101722), onBackground = Color(0xFFE8EEF9),
        surface = Color(0xFF1B2736), onSurface = Color(0xFFE8EEF9),
        surfaceVariant = Color(0xFF24354D), onSurfaceVariant = Color(0xFFE8EEF9)
    ) else lightColorScheme(
        primary = Color(0xFFFF7A1A), onPrimary = Color.White, secondary = Color(0xFF09265F),
        onSecondary = Color.White, tertiary = Color(0xFF1457A6),
        background = Color(0xFFF4F7FC), onBackground = Color(0xFF09265F),
        surface = Color.White, onSurface = Color(0xFF09265F),
        surfaceVariant = Color(0xFFEAF2FC), onSurfaceVariant = Color(0xFF09265F)
    )
    MaterialTheme(colorScheme = appScheme) {
      CompositionLocalProvider(LocalDarkMode provides darkMode) {
       Surface(modifier = Modifier.fillMaxSize(), color = Background) {
        Box(modifier = Modifier.fillMaxSize()) {
        when (role) {
            AppRole.LOGIN -> LoginScreen(
                initialEmail = savedEmail,
                onLogin = { email, password, onResult ->
                    authRepository.signIn(email, password) { result ->
                        result.onSuccess { profile ->
                            registerChatDeviceToken(context)
                            savedEmail = email.trim()
                            preferences.edit().putString("saved_email", savedEmail).apply()
                            userName = profile.name
                            role = if (profile.role == "admin") AppRole.ADMIN else if (profile.role == "driver" || profile.role == "entregador") AppRole.DRIVER else AppRole.LOGIN
                        }
                        onResult(result.map { Unit })
                    }
                }
            )
            AppRole.ADMIN -> AdminHome(userName, darkMode, { darkMode = !darkMode; preferences.edit().putBoolean("dark_mode", !darkMode).apply() }, onOpenTeam = { role = AppRole.TEAM }, onOpenOrders = { role = AppRole.ORDERS }, onOpenInventory = { role = AppRole.INVENTORY }, onOpenFinance = { role = AppRole.FINANCE }, onOpenMessages = { role = AppRole.MESSAGES }, onOpenSupportChat = { role = AppRole.SUPPORT_CHAT }) {
                authRepository.signOut()
                role = AppRole.LOGIN
            }
            AppRole.TEAM -> TeamScreen(onBack = { role = AppRole.ADMIN })
            AppRole.ORDERS -> OrdersScreen(onBack = { role = AppRole.ADMIN })
            AppRole.INVENTORY -> InventoryScreen(onBack = { role = AppRole.ADMIN })
            AppRole.FINANCE -> FinanceScreen(onBack = { role = AppRole.ADMIN })
            AppRole.MESSAGES -> MessagesScreen(userName, onBack = { role = AppRole.ADMIN })
            AppRole.SUPPORT_CHAT -> SupportChatScreen(userName, onBack = { role = AppRole.ADMIN })
            AppRole.DRIVER -> DriverHome(userName, darkMode, { darkMode = !darkMode; preferences.edit().putBoolean("dark_mode", !darkMode).apply() }) {
                authRepository.signOut()
                role = AppRole.LOGIN
            }
        }
        if (role == AppRole.DRIVER || (role != AppRole.LOGIN && role != AppRole.SUPPORT_CHAT)) {
            FloatingChatBubble(isAdmin = role != AppRole.DRIVER, onClick = {
                if (role == AppRole.DRIVER) showDriverChat = true else role = AppRole.SUPPORT_CHAT
            })
        }
        if (showDriverChat && role == AppRole.DRIVER) {
            Dialog(onDismissRequest = { showDriverChat = false }) {
                Surface(Modifier.fillMaxWidth().heightIn(max = 650.dp), shape = RoundedCornerShape(22.dp), color = CardSurface) {
                    Column(Modifier.verticalScroll(rememberScrollState()).padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Chat com administrador", color = Navy, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                            TextButton(onClick = { showDriverChat = false }) { Text("Fechar") }
                        }
                        DriverSupportChatSection(userName)
                    }
                }
            }
        }
       }
      }
    }
}
}

@Composable
private fun LoginScreen(
    initialEmail: String,
    onLogin: (String, String, (Result<Unit>) -> Unit) -> Unit
) {
    var email by remember { mutableStateOf(initialEmail) }
    var password by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("Entre com seu e-mail e senha cadastrados.") }
    var isLoading by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("NILSON", color = Navy, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
        Text("ENTREGA", color = Orange, fontSize = 34.sp, fontWeight = FontWeight.ExtraBold)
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
private fun AdminHome(userName: String, darkMode: Boolean, onToggleDarkMode: () -> Unit, onOpenTeam: () -> Unit, onOpenOrders: () -> Unit, onOpenInventory: () -> Unit, onOpenFinance: () -> Unit, onOpenMessages: () -> Unit, onOpenSupportChat: () -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    val locationRepository = remember { LiveLocationRepository(context) }
    var liveDrivers by remember { mutableStateOf<List<LiveDriverLocation>>(emptyList()) }
    var locationMessage by remember { mutableStateOf("Conectando ao acompanhamento GPS...") }
    var selectedDriverUid by remember { mutableStateOf<String?>(null) }
    var mapFullScreen by remember { mutableStateOf(false) }
    BackHandler(enabled = mapFullScreen) { mapFullScreen = false }
    val driverAddresses = remember { mutableStateMapOf<String, String>() }
    val lastAddressLookup = remember { mutableMapOf<String, Pair<Pair<Double, Double>, Long>>() }

    LaunchedEffect(liveDrivers) {
        for (driver in liveDrivers) {
            val lat = driver.latitude ?: continue
            val lon = driver.longitude ?: continue
            val now = System.currentTimeMillis()
            val previous = lastAddressLookup[driver.uid]
            val movedMeters = if (previous == null) Double.POSITIVE_INFINITY else {
                val lat1 = Math.toRadians(previous.first.first)
                val lat2 = Math.toRadians(lat)
                val dLat = lat2 - lat1
                val dLon = Math.toRadians(lon - previous.first.second)
                val a = sin(dLat / 2).pow(2) + cos(lat1) * cos(lat2) * sin(dLon / 2).pow(2)
                6371000.0 * 2 * atan2(sqrt(a), sqrt(1 - a))
            }
            val dueForRefresh = previous == null || movedMeters >= 100.0 || now - previous.second >= 180_000L
            if (!dueForRefresh) continue

            lastAddressLookup[driver.uid] = (lat to lon) to now
            driverAddresses[driver.uid] = "Consultando endereço aproximado..."
            val addressText = withContext(Dispatchers.IO) {
                try {
                    if (!Geocoder.isPresent()) return@withContext "Endereço não disponível neste aparelho."
                    @Suppress("DEPRECATION")
                    val results = Geocoder(context, Locale("pt", "BR")).getFromLocation(lat, lon, 1)
                    val address = results?.firstOrNull()
                        ?: return@withContext "Endereço não identificado nesta localização."
                    val street = address.thoroughfare ?: address.featureName
                    val number = address.subThoroughfare
                    val neighborhood = address.subLocality ?: address.locality
                    val main = listOfNotNull(street, number).filter { it.isNotBlank() }.joinToString(", ")
                    val details = listOfNotNull(neighborhood, address.locality)
                        .filter { it.isNotBlank() }.distinct().joinToString(" · ")
                    when {
                        main.isNotBlank() && details.isNotBlank() -> "$main · $details"
                        main.isNotBlank() -> main
                        details.isNotBlank() -> details
                        else -> "Endereço não identificado nesta localização."
                    }
                } catch (_: Exception) {
                    "Não foi possível consultar o endereço agora."
                }
            }
            driverAddresses[driver.uid] = addressText
        }
    }

    DisposableEffect(locationRepository) {
        val registration = locationRepository.listen { result ->
            result.onSuccess { drivers ->
                liveDrivers = drivers
                locationMessage = if (drivers.isEmpty()) {
                    "Nenhum entregador enviou localização ainda."
                } else {
                    "${drivers.count { it.active }} entregador(es) com GPS ativo."
                }
            }.onFailure { error ->
                locationMessage = error.localizedMessage ?: "Não foi possível carregar as localizações."
            }
        }
        onDispose { registration?.remove() }
    }

    if (mapFullScreen) {
        Box(Modifier.fillMaxSize()) {
            DriversLiveMap(liveDrivers, selectedDriverUid, Modifier.fillMaxSize(), onExpand = {}, fullScreen = true)
        }
    } else {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("NILSON ENTREGA", color = Orange, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                Text("Olá, $userName", color = Navy, fontSize = 23.sp, fontWeight = FontWeight.Bold)
                Text("Painel administrativo", color = Muted, fontSize = 13.sp)
            }
            TextButton(onClick = onToggleDarkMode) { Text(if (darkMode) "☀️" else "🌙") }
            Button(onClick = onBack) { Text("Sair") }
        }

        Spacer(Modifier.height(18.dp))
        BackgroundPermissionBanner()
        Spacer(Modifier.height(10.dp))
        Text("Visão geral", color = Navy, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SummaryCard("Entregadores", liveDrivers.size.toString(), "com localização", Modifier.weight(1f))
            SummaryCard("GPS ativo", liveDrivers.count { it.active }.toString(), "em compartilhamento", Modifier.weight(1f))
        }

        Spacer(Modifier.height(20.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Localização dos entregadores", color = Navy, fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            Text("AO VIVO", color = Color(0xFF188653), fontSize = 10.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(6.dp))
        Text(locationMessage, color = Muted, fontSize = 12.sp)
        Spacer(Modifier.height(8.dp))
        DriversLiveMap(liveDrivers, selectedDriverUid, onExpand = { mapFullScreen = true })
        Spacer(Modifier.height(12.dp))

        if (liveDrivers.isEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = CardSurface)
            ) {
                Text(
                    "Quando um entregador iniciar o GPS, a posição dele aparecerá aqui automaticamente.",
                    modifier = Modifier.padding(16.dp),
                    color = Muted,
                    fontSize = 13.sp
                )
            }
        } else {
            liveDrivers.forEach { driver ->
                Card(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = CardSurface)
                ) {
                    Column(Modifier.fillMaxWidth().padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                Modifier.size(10.dp).background(
                                    if (driver.active) Color(0xFF188653) else Color(0xFF9AA6B5),
                                    CircleShape
                                )
                            )
                            Spacer(Modifier.size(9.dp))
                            Text(
                                driver.name,
                                color = if (selectedDriverUid == driver.uid) Blue else Navy,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f).clickable { selectedDriverUid = driver.uid }
                            )
                            Text(
                                if (driver.active) "GPS ATIVO" else "GPS INATIVO",
                                color = if (driver.active) (if (darkMode) Color(0xFF63D99B) else Color(0xFF188653)) else Muted,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (driver.latitude != null && driver.longitude != null) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "Endereço aproximado: ${driverAddresses[driver.uid] ?: "Aguardando consulta..."}",
                                color = Blue,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                "Lat: ${"%.5f".format(driver.latitude)} · Long: ${"%.5f".format(driver.longitude)}",
                                color = Muted,
                                fontSize = 11.sp
                            )
                            if (driver.accuracy != null) {
                                Text("Precisão aproximada: ${driver.accuracy.toInt()} m", color = Muted, fontSize = 11.sp)
                            }
                            Button(
                                onClick = {
                                    val uri = Uri.parse("geo:${driver.latitude},${driver.longitude}?q=${driver.latitude},${driver.longitude}(${Uri.encode(driver.name)})")
                                    context.startActivity(Intent(Intent.ACTION_VIEW, uri))
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("Abrir posição no Google Maps") }
                        } else {
                            Text("Aguardando a primeira posição GPS.", color = Muted, fontSize = 11.sp)
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(18.dp))
        Text("Central de gerenciamento", color = Navy, fontSize = 19.sp, fontWeight = FontWeight.Bold)
        Text("Acesse cada área por cartões organizados.", color = Muted, fontSize = 12.sp)
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            DashboardActionCard("Entregas", "Pedidos e designações", "📦", Modifier.weight(1f), onOpenOrders)
            DashboardActionCard("Equipe", "Entregadores e acessos", "👥", Modifier.weight(1f), onOpenTeam)
        }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            DashboardActionCard("Estoque", "Produtos e quantidades", "🧾", Modifier.weight(1f), onOpenInventory)
            DashboardActionCard("Financeiro", "Caixa e despesas", "💰", Modifier.weight(1f), onOpenFinance)
        }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            DashboardActionCard("Avisos", "Comunicados gerais", "📢", Modifier.weight(1f), onOpenMessages)
            DashboardActionCard("Chat de suporte", "Conversas individuais", "💬", Modifier.weight(1f), onOpenSupportChat)
        }
        Spacer(Modifier.height(18.dp))
    }
    }
}

@Composable
private fun DriversLiveMap(
    drivers: List<LiveDriverLocation>,
    selectedDriverUid: String?,
    modifier: Modifier = Modifier,
    onExpand: () -> Unit = {},
    fullScreen: Boolean = false
) {
    val context = LocalContext.current
    val mapView = remember(context) {
        MapLibre.getInstance(context)
        MapView(context)
    }
    var map by remember { mutableStateOf<MapLibreMap?>(null) }
    var styleReady by remember { mutableStateOf(false) }
    val courierIcon = remember(context) { IconFactory.getInstance(context).fromBitmap(createCourierMarkerBitmap()) }

    DisposableEffect(mapView) {
        mapView.onCreate(null)
        mapView.onStart()
        mapView.onResume()
        mapView.getMapAsync { readyMap ->
            readyMap.addOnMapClickListener {
                onExpand()
                true
            }
            readyMap.uiSettings.apply {
                isScrollGesturesEnabled = true
                isZoomGesturesEnabled = true
                isRotateGesturesEnabled = false
                isTiltGesturesEnabled = false
                isDoubleTapGesturesEnabled = false
                isQuickZoomGesturesEnabled = false
            }
            readyMap.setStyle("https://tiles.openfreemap.org/styles/liberty") {
                map = readyMap
                styleReady = true
            }
        }
        onDispose {
            mapView.onPause()
            mapView.onStop()
            mapView.onDestroy()
        }
    }

    LaunchedEffect(drivers, map, styleReady) {
        val currentMap = map
        if (currentMap != null && styleReady) {
            currentMap.clear()
            val nowMillis = System.currentTimeMillis()
            // Mantém a última posição conhecida visível mesmo quando o aparelho parou
            // de enviar atualizações. O painel identifica claramente quando ela está antiga.
            val withCoordinates = drivers.filter {
                it.latitude != null && it.longitude != null &&
                    it.latitude in -90.0..90.0 && it.longitude in -180.0..180.0
            }
            withCoordinates.forEach { driver ->
                val ageMillis = driver.updatedAtMillis?.let { (nowMillis - it).coerceAtLeast(0L) }
                val fresh = ageMillis != null && ageMillis <= 45_000L &&
                    (driver.accuracy == null || driver.accuracy <= 120.0)
                val ageText = when {
                    ageMillis == null -> "horário desconhecido"
                    ageMillis < 60_000L -> "atualizado há ${ageMillis / 1000}s"
                    else -> "última posição há ${ageMillis / 60_000L} min"
                }
                val point = LatLng(driver.latitude!!, driver.longitude!!)
                currentMap.addMarker(
                    MarkerOptions()
                        .position(point)
                        .icon(courierIcon)
                        .title(driver.name + if (fresh) "" else " · posição antiga")
                        .snippet(
                            "${if (fresh && driver.active) "GPS ao vivo" else "Última posição conhecida"} · $ageText" +
                                (driver.accuracy?.let { " · precisão ±${it.toInt()} m" } ?: "")
                        )
                )
            }
        }
    }

    val selectedPosition = drivers.firstOrNull { it.uid == selectedDriverUid }?.let {
        if (it.latitude != null && it.longitude != null) it.latitude to it.longitude else null
    }
    LaunchedEffect(map, styleReady, selectedDriverUid, selectedPosition, drivers.size) {
        val currentMap = map
        if (currentMap != null && styleReady) {
            val withCoordinates = drivers.filter {
                it.latitude != null && it.longitude != null &&
                    it.latitude in -90.0..90.0 && it.longitude in -180.0..180.0
            }
            if (withCoordinates.isNotEmpty()) {
                val selected = withCoordinates.firstOrNull { it.uid == selectedDriverUid }
                val centerLat = selected?.latitude ?: withCoordinates.mapNotNull { it.latitude }.average()
                val centerLon = selected?.longitude ?: withCoordinates.mapNotNull { it.longitude }.average()
                val zoom = if (selected != null) 18.5 else if (withCoordinates.size == 1) 17.5 else 13.0
                currentMap.animateCamera(
                    CameraUpdateFactory.newLatLngZoom(LatLng(centerLat, centerLon), zoom)
                )
            }
        }
    }

    Card(
        modifier = if (fullScreen) modifier.fillMaxSize() else modifier.fillMaxWidth().height(310.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFE8EEF2))
    ) {
        Box(Modifier.fillMaxSize()) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { mapView }
            )
            if (!styleReady) {
                Text(
                    "Carregando mapa…",
                    modifier = Modifier.align(Alignment.Center)
                        .background(Color.White.copy(alpha = 0.92f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    color = Color(0xFF09265F),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
            } else if (drivers.none { it.latitude != null && it.longitude != null }) {
                Text(
                    "Mapa carregado · aguardando localização do entregador",
                    modifier = Modifier.align(Alignment.TopCenter)
                        .padding(8.dp)
                        .background(Color.White.copy(alpha = 0.94f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    color = Color(0xFF09265F),
                    fontSize = 11.sp
                )
            }
        }
    }
}


private fun createCourierMarkerBitmap(): Bitmap {
    val bitmap = Bitmap.createBitmap(112, 132, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    // Sombra e rodas do veículo visto de cima.
    paint.color = android.graphics.Color.argb(65, 0, 0, 0)
    canvas.drawOval(RectF(18f, 112f, 94f, 126f), paint)
    paint.color = android.graphics.Color.rgb(35, 39, 45)
    canvas.drawRoundRect(RectF(15f, 30f, 30f, 52f), 5f, 5f, paint)
    canvas.drawRoundRect(RectF(82f, 30f, 97f, 52f), 5f, 5f, paint)
    canvas.drawRoundRect(RectF(15f, 82f, 30f, 104f), 5f, 5f, paint)
    canvas.drawRoundRect(RectF(82f, 82f, 97f, 104f), 5f, 5f, paint)

    // Carroceria clara e caçamba, em formato de picape compacta Ford Courier.
    paint.color = android.graphics.Color.rgb(238, 241, 244)
    canvas.drawRoundRect(RectF(25f, 12f, 87f, 116f), 13f, 13f, paint)
    paint.color = android.graphics.Color.rgb(170, 181, 191)
    canvas.drawRoundRect(RectF(31f, 19f, 81f, 45f), 5f, 5f, paint)
    paint.color = android.graphics.Color.rgb(205, 213, 220)
    canvas.drawRoundRect(RectF(31f, 50f, 81f, 83f), 6f, 6f, paint)
    paint.color = android.graphics.Color.rgb(65, 104, 133)
    canvas.drawRoundRect(RectF(33f, 54f, 79f, 79f), 5f, 5f, paint)
    paint.color = android.graphics.Color.rgb(170, 181, 191)
    canvas.drawRoundRect(RectF(31f, 87f, 81f, 108f), 4f, 4f, paint)
    paint.color = android.graphics.Color.rgb(255, 246, 194)
    canvas.drawRoundRect(RectF(29f, 12f, 42f, 17f), 2f, 2f, paint)
    canvas.drawRoundRect(RectF(70f, 12f, 83f, 17f), 2f, 2f, paint)
    paint.color = android.graphics.Color.rgb(190, 48, 43)
    canvas.drawRoundRect(RectF(29f, 111f, 42f, 115f), 2f, 2f, paint)
    canvas.drawRoundRect(RectF(70f, 111f, 83f, 115f), 2f, 2f, paint)
    return bitmap
}

@Composable
fun SummaryCard(title: String, value: String, detail: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = CardSurface)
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
        colors = CardDefaults.cardColors(containerColor = CardSurface)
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
    var driverName by remember { mutableStateOf("") }
    var driverEmail by remember { mutableStateOf("") }
    var creating by remember { mutableStateOf(false) }
    var createdAccount by remember { mutableStateOf<DriverAccountCreation?>(null) }

    fun refresh() {
        loading = true
        message = "Atualizando cadastros..."
        repository.loadMembers { result ->
            loading = false
            result.onSuccess { list ->
                members = list
                message = if (list.isEmpty()) "Nenhum perfil cadastrado." else "${list.size} perfil(is) encontrado(s)."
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
                Text("Cadastro e gerenciamento de entregadores", color = Muted, fontSize = 12.sp)
            }
            Button(onClick = onBack) { Text("Voltar") }
        }
        Spacer(Modifier.height(16.dp))
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = CardSurface)
        ) {
            Column(Modifier.fillMaxWidth().padding(16.dp)) {
                Text("Cadastrar novo entregador", color = Navy, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                Text("O administrador cria o acesso. O entregador entra no aplicativo com o e-mail e a senha inicial.", color = Muted, fontSize = 12.sp)
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = driverName,
                    onValueChange = { driverName = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Nome completo") },
                    singleLine = true,
                    enabled = !creating
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = driverEmail,
                    onValueChange = { driverEmail = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("E-mail do entregador") },
                    singleLine = true,
                    enabled = !creating
                )
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = {
                        val name = driverName.trim()
                        val email = driverEmail.trim()
                        if (name.length < 3) {
                            message = "Informe o nome completo do entregador."
                        } else if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                            message = "Informe um e-mail válido."
                        } else {
                            creating = true
                            createdAccount = null
                            message = "Criando conta segura no Firebase..."
                            repository.createDriver(name, email) { result ->
                                creating = false
                                result.onSuccess { account ->
                                    createdAccount = account
                                    driverName = ""
                                    driverEmail = ""
                                    message = "Entregador cadastrado com sucesso."
                                    refresh()
                                }.onFailure { error ->
                                    message = error.localizedMessage ?: "Não foi possível criar a conta."
                                }
                            }
                        }
                    },
                    enabled = !creating,
                    modifier = Modifier.fillMaxWidth()
                ) { Text(if (creating) "Cadastrando..." else "CADASTRAR ENTREGADOR") }

                createdAccount?.let { account ->
                    Spacer(Modifier.height(12.dp))
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = LightBlue)
                    ) {
                        Column(Modifier.padding(12.dp)) {
                            Text("Acesso criado", color = Navy, fontWeight = FontWeight.Bold)
                            Text("Nome: ${account.name}", color = Navy, fontSize = 12.sp)
                            Text("E-mail: ${account.email}", color = Navy, fontSize = 12.sp)
                            Spacer(Modifier.height(6.dp))
                            Text("Senha inicial (mostrada somente agora):", color = Muted, fontSize = 11.sp)
                            Text(account.temporaryPassword, color = Blue, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                            Spacer(Modifier.height(6.dp))
                            Text("Passe essa senha ao entregador. Oriente-o a manter os dados de acesso em segurança.", color = Muted, fontSize = 11.sp)
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Equipe cadastrada", color = Navy, fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            TextButton(onClick = { refresh() }, enabled = !loading) { Text(if (loading) "Carregando..." else "Atualizar") }
        }
        Text(message, color = Muted, fontSize = 12.sp)
        Spacer(Modifier.height(8.dp))
        members.forEach { member ->
            Card(
                modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = CardSurface)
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
    }
}



private data class AddressSuggestion(
    val display: String,
    val neighborhood: String,
    val latitude: Double,
    val longitude: Double
)

private fun currentAddressSearchLocation(context: Context): Location? {
    val fineGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
    val coarseGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
    if (!fineGranted && !coarseGranted) return null
    return try {
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        listOf(LocationManager.NETWORK_PROVIDER, LocationManager.GPS_PROVIDER)
            .filter { provider -> runCatching { manager.isProviderEnabled(provider) }.getOrDefault(false) }
            .mapNotNull { provider -> runCatching { manager.getLastKnownLocation(provider) }.getOrNull() }
            .maxByOrNull { it.time }
    } catch (_: Exception) {
        null
    }
}

private suspend fun searchPhotonAddresses(context: Context, query: String): List<AddressSuggestion> = withContext(Dispatchers.IO) {
    val cleanedQuery = query.trim()
    if (cleanedQuery.length < 3) return@withContext emptyList()

    // Região atendida: Nova Odessa, Sumaré e Americana (SP).
    // O retângulo cobre as três cidades e prioriza o centro da região,
    // sem depender de o GPS do aparelho estar ligado.
    val regionLat = -22.78
    val regionLon = -47.30
    val west = -47.43
    val north = -22.64
    val east = -47.15
    val south = -22.93
    val allowedCities = setOf("nova odessa", "sumare", "americana")

    fun valid(value: String?): String? =
        value?.trim()?.takeIf { it.isNotEmpty() && it != "null" }

    fun normalized(value: String): String =
        java.text.Normalizer.normalize(value, java.text.Normalizer.Form.NFD)
            .replace(Regex("\\p{Mn}+"), "")
            .lowercase(Locale.ROOT)
            .trim()

    fun isInRegion(latitude: Double, longitude: Double): Boolean =
        latitude in south..north && longitude in west..east

    fun cityIsAllowed(city: String): Boolean =
        normalized(city).let { normalizedCity ->
            allowedCities.any { normalizedCity == it || normalizedCity.startsWith("$it ") }
        }

    fun parsePhoton(body: String): List<AddressSuggestion> {
        val features = JSONObject(body).optJSONArray("features") ?: return emptyList()
        val results = mutableListOf<AddressSuggestion>()
        for (index in 0 until features.length()) {
            val feature = features.optJSONObject(index) ?: continue
            val properties = feature.optJSONObject("properties") ?: continue
            val coordinates = feature.optJSONObject("geometry")?.optJSONArray("coordinates") ?: continue
            if (coordinates.length() < 2) continue
            val longitude = coordinates.optDouble(0, Double.NaN)
            val latitude = coordinates.optDouble(1, Double.NaN)
            if (!latitude.isFinite() || !longitude.isFinite() || !isInRegion(latitude, longitude)) continue

            val city = listOf("city", "town", "village", "municipality")
                .mapNotNull { valid(properties.optString(it)) }
                .firstOrNull { cityIsAllowed(it) }
                ?: continue

            val street = valid(properties.optString("street"))
            val name = valid(properties.optString("name"))
            val number = valid(properties.optString("housenumber"))
            val main = listOfNotNull(street ?: name, number).joinToString(", ")
            if (main.isBlank()) continue

            val neighborhood = listOf("district", "locality", "suburb")
                .mapNotNull { valid(properties.optString(it)) }
                .distinct().firstOrNull().orEmpty()
            val display = (listOf(main) +
                listOfNotNull(neighborhood.takeIf { it.isNotBlank() }) +
                listOf(city, "SP"))
                .distinct().joinToString(" - ")
            if (results.none { it.display.equals(display, ignoreCase = true) }) {
                results.add(AddressSuggestion(display, neighborhood, latitude, longitude))
            }
        }
        return results
    }

    fun parseNominatim(body: String): List<AddressSuggestion> {
        val items = org.json.JSONArray(body)
        val results = mutableListOf<AddressSuggestion>()
        for (index in 0 until items.length()) {
            val item = items.optJSONObject(index) ?: continue
            val address = item.optJSONObject("address") ?: continue
            val latitude = item.optString("lat").toDoubleOrNull() ?: continue
            val longitude = item.optString("lon").toDoubleOrNull() ?: continue
            if (!isInRegion(latitude, longitude)) continue

            val city = listOf("city", "town", "village", "municipality")
                .mapNotNull { valid(address.optString(it)) }
                .firstOrNull { cityIsAllowed(it) }
                ?: continue

            val street = valid(address.optString("road"))
                ?: valid(address.optString("pedestrian"))
                ?: valid(address.optString("residential"))
                ?: valid(item.optString("name"))
                ?: continue
            val number = valid(address.optString("house_number"))
            val main = listOfNotNull(street, number).joinToString(", ")
            val neighborhood = valid(address.optString("neighbourhood"))
                ?: valid(address.optString("suburb"))
                ?: valid(address.optString("city_district")).orEmpty()
            val display = (listOf(main) +
                listOfNotNull(neighborhood.takeIf { it.isNotBlank() }) +
                listOf(city, "SP"))
                .distinct().joinToString(" - ")
            if (results.none { it.display.equals(display, ignoreCase = true) }) {
                results.add(AddressSuggestion(display, neighborhood, latitude, longitude))
            }
        }
        return results
    }

    var photonConnection: HttpURLConnection? = null
    try {
        val encoded = URLEncoder.encode(cleanedQuery, "UTF-8")
        val photonUrl = URL(
            "https://photon.komoot.io/api/?q=$encoded&limit=30&lang=pt" +
                "&lat=$regionLat&lon=$regionLon&bbox=$west,$south,$east,$north"
        )
        photonConnection = (photonUrl.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10000
            readTimeout = 10000
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "NilsonEntrega-Android/1.0 (address autocomplete)")
        }
        if (photonConnection.responseCode in 200..299) {
            val body = photonConnection.inputStream.bufferedReader().use { it.readText() }
            val photonResults = parsePhoton(body)
            if (photonResults.isNotEmpty()) return@withContext photonResults.take(8)
        }
    } catch (_: Exception) {
        // Se o serviço principal falhar, tenta a fonte alternativa.
    } finally {
        photonConnection?.disconnect()
    }

    var fallbackConnection: HttpURLConnection? = null
    try {
        val encoded = URLEncoder.encode(cleanedQuery, "UTF-8")
        val viewBox = "&viewbox=$west,$north,$east,$south&bounded=1"
        val fallbackUrl = URL(
            "https://nominatim.openstreetmap.org/search?format=jsonv2&addressdetails=1" +
                "&countrycodes=br&limit=30&q=$encoded$viewBox"
        )
        fallbackConnection = (fallbackUrl.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10000
            readTimeout = 10000
            setRequestProperty("Accept", "application/json")
            setRequestProperty("Accept-Language", "pt-BR,pt;q=0.9")
            setRequestProperty("User-Agent", "NilsonEntrega-Android/1.0 (address autocomplete)")
        }
        if (fallbackConnection.responseCode !in 200..299) return@withContext emptyList()
        val body = fallbackConnection.inputStream.bufferedReader().use { it.readText() }
        parseNominatim(body).take(8)
    } catch (_: Exception) {
        emptyList()
    } finally {
        fallbackConnection?.disconnect()
    }
}

private fun catalogProductImage(index: Int): String = when (index) {
    0 -> "https://dojiw2m9tvv09.cloudfront.net/82036/product/bidon201353.png"
    1 -> "https://varanda.vtexassets.com/arquivos/ids/162775/7898014855104_1.jpg?v=638967451992570000"
    2 -> "https://aguamineralcristalina.com.br/uploads/%C3%81gua_Mineral_Cristalina_Sem_G%C3%A1s_1%2C5litros1.png"
    3 -> "https://images.tcdn.com.br/img/img_prod/1023690/agua_mineral_crystal_com_gas_500_ml_com_12_7885_1_6ced39bcb78ecaf9d11e598967e15773.jpg"
    4 -> "https://www.ewines.co.il/cdn/shop/files/600X600_13_201aa62a-c288-4e18-af7a-0de6f2e8c57a.png?v=1775549184"
    5 -> "https://images.tcdn.com.br/img/img_prod/635132/bomba_eletrica_recarregavel_para_galao_de_agua_ta04_2193_2_20200305161021.jpg"
    6 -> "https://a.allegroimg.com/original/112063/716672d74a9fb049f473e894059c/POMPKA-KRANIK-DO-WODY-GALONOWEJ-DOZOWNIK-DYSTRYBUTOR-NALEWAK-18-9-GALONOW"
    7, 8 -> "https://cdn.globalso.com/ltanks/16807670561.png"
    9 -> "https://media.cdn.bauhaus/m/1494884/12.jpg"
    10 -> "https://www.solucoesindustriais.com.br/images/produtos/imagens_11660/saco-de-gelo-em-sp_11660_295270_1578593635313_cover.jpg"
    11 -> "https://images.tcdn.com.br/img/img_prod/1100542/regulador_gas_506_1_a_lianca_27045_1_e2a54c28c80a933d95626f7a9cc1ce25.jpg"
    12 -> "https://www.campingvaruhuset.se/bilder/artiklar/69537.jpg?m=1652194080"
    else -> "https://images.tcdn.com.br/img/img_prod/1022541/abracadeira_rosca_sem_fim_inox_abertura_22_x_32_mm_f_14_mm_10_unidades_euroaco_20094_1_f21c23dcb032d40b0faa743d850e95b8.jpg"
}

private fun distanceBetweenMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
    val earthRadius = 6_371_000.0
    val dLat = Math.toRadians(lat2 - lat1)
    val dLon = Math.toRadians(lon2 - lon1)
    val a = sin(dLat / 2).pow(2) + cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
    return earthRadius * 2 * atan2(sqrt(a), sqrt(1 - a))
}

private fun catalogIconBackground(index: Int): Color = Color.White

@Composable
private fun OrdersScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val repository = remember { OrderRepository(context) }
    var customer by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var neighborhood by remember { mutableStateOf("") }
    var addressLatitude by remember { mutableStateOf<Double?>(null) }
    var addressLongitude by remember { mutableStateOf<Double?>(null) }
    var addressSuggestions by remember { mutableStateOf<List<AddressSuggestion>>(emptyList()) }
    var addressSearchLoading by remember { mutableStateOf(false) }
    var addressWasSelected by remember { mutableStateOf(false) }
    var products by remember { mutableStateOf("") }
    val catalogItems = remember {
        listOf(
            Triple("20L", "Galão de água 20 litros", "Água sem gás · tampa azul"),
            Triple("1,5L +", "Água 1,5 litro com gás", "Garrafa sem marca · tampa vermelha"),
            Triple("1,5L", "Água 1,5 litro sem gás", "Garrafa sem marca · tampa azul"),
            Triple("500 +", "Fardo de água 500 ml com gás", "12 unidades · tampa vermelha"),
            Triple("500", "Fardo de água 500 ml sem gás", "12 unidades · tampa azul"),
            Triple("ELÉT.", "Bombinha elétrica para galão", "Compatível com galões de 10 e 20 litros"),
            Triple("MAN.", "Bombinha manual para galão", "Compatível com galões de 10 e 20 litros"),
            Triple("GÁS", "Gás com troca", "Botijão com devolução do vazio"),
            Triple("GÁS", "Gás sem troca", "Botijão sem devolução do vazio"),
            Triple("CARV.", "Carvão", "Saco de carvão"),
            Triple("GELO", "Gelo", "Saco de gelo"),
            Triple("REG.", "Registro de gás", "Acessório para botijão"),
            Triple("MANG.", "Mangueira de gás", "Mangueira para gás"),
            Triple("ABR.", "Abraçadeiras", "Acessório para mangueira")
        )
    }
    val catalogQuantities = remember { mutableStateMapOf<String, Int>() }
    var total by remember { mutableStateOf("") }
    var payment by remember { mutableStateOf("Dinheiro") }
    var notes by remember { mutableStateOf("") }
    var orders by remember { mutableStateOf<List<DeliveryOrder>>(emptyList()) }
    var drivers by remember { mutableStateOf<List<TeamMember>>(emptyList()) }
    val liveLocationRepository = remember { LiveLocationRepository(context) }
    var liveDrivers by remember { mutableStateOf<List<LiveDriverLocation>>(emptyList()) }
    var liveLocationMessage by remember { mutableStateOf("Atualizando localizações dos entregadores...") }
    var assigningOrderId by remember { mutableStateOf<String?>(null) }
    var resolvingOrderLocation by remember { mutableStateOf(false) }
    var assignmentCoordinates by remember { mutableStateOf<Pair<Double, Double>?>(null) }
    var message by remember { mutableStateOf("Carregando pedidos...") }
    var loading by remember { mutableStateOf(false) }
    var deleteConfirmation by remember { mutableStateOf<DeliveryOrder?>(null) }
    var driverVisibilityConfirmation by remember { mutableStateOf<DeliveryOrder?>(null) }
    var cancelConfirmation by remember { mutableStateOf<DeliveryOrder?>(null) }

    fun refresh() {
        message = "Atualizando pedidos..."
        repository.loadOrders { result ->
            result.onSuccess {
                orders = it
                message = "${it.size} pedido(s) cadastrado(s)."
            }.onFailure {
                message = it.localizedMessage ?: "Não foi possível carregar os pedidos. Verifique as regras do Firestore."
            }
        }
    }
    LaunchedEffect(address, addressWasSelected) {
        if (addressWasSelected || address.trim().length < 3) {
            addressSuggestions = emptyList()
            addressSearchLoading = false
        } else {
            delay(1100)
            addressSearchLoading = true
            val typedQuery = address.trim()
            val results = searchPhotonAddresses(context, typedQuery)
            if (address.trim() == typedQuery && !addressWasSelected) {
                addressSuggestions = results
            }
            addressSearchLoading = false
        }
    }

    LaunchedEffect(Unit) {
        refresh()
        TeamRepository(context).loadMembers { result ->
            result.onSuccess { list ->
                drivers = list.filter { it.active && (it.role == "driver" || it.role == "entregador") }
            }
        }
    }
    DisposableEffect(liveLocationRepository) {
        val registration = liveLocationRepository.listen { result ->
            result.onSuccess {
                liveDrivers = it
                liveLocationMessage = if (it.any { driver -> driver.active }) "Localizações recebidas." else "Nenhum entregador está compartilhando GPS no momento."
            }.onFailure {
                liveLocationMessage = it.localizedMessage ?: "Não foi possível consultar o GPS dos entregadores."
            }
        }
        onDispose { registration?.remove() }
    }
    LaunchedEffect(assigningOrderId, orders) {
        val selectedOrder = orders.firstOrNull { it.id == assigningOrderId }
        if (selectedOrder != null) {
            assignmentCoordinates = if (selectedOrder.addressLatitude != null && selectedOrder.addressLongitude != null) {
                selectedOrder.addressLatitude to selectedOrder.addressLongitude
            } else null
            if (assignmentCoordinates == null) {
                resolvingOrderLocation = true
                val query = listOf(selectedOrder.address, selectedOrder.neighborhood).filter { it.isNotBlank() }.joinToString(", ")
                val found = searchPhotonAddresses(context, query)
                assignmentCoordinates = found.firstOrNull()?.let { it.latitude to it.longitude }
                resolvingOrderLocation = false
            }
        } else {
            assignmentCoordinates = null
            resolvingOrderLocation = false
        }
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("NILSON ENTREGA", color = Blue, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                Text("Entregas", color = Navy, fontSize = 25.sp, fontWeight = FontWeight.Bold)
                Text("Cadastro e consulta de pedidos", color = Muted, fontSize = 12.sp)
            }
            Button(onClick = onBack) { Text("Voltar") }
        }
        Spacer(Modifier.height(14.dp))
        Text("Novo pedido", color = Navy, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        OutlinedTextField(customer, { customer = it }, Modifier.fillMaxWidth(), label = { Text("Nome do cliente") }, singleLine = true)
        OutlinedTextField(phone, { phone = it }, Modifier.fillMaxWidth(), label = { Text("Telefone") }, singleLine = true)
        OutlinedTextField(
            value = address,
            onValueChange = {
                address = it

                addressLatitude = null

                addressLongitude = null
                addressWasSelected = false
            },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Endereço completo") },
            placeholder = { Text("Digite rua, avenida ou CEP") },
            singleLine = true
        )
        if (addressSearchLoading) {
            Text("Buscando endereços...", color = Muted, fontSize = 11.sp, modifier = Modifier.padding(start = 8.dp, top = 4.dp))
        }
        if (addressSuggestions.isNotEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = CardSurface)
            ) {
                Column {
                    addressSuggestions.forEach { suggestion ->
                        Row(
                            modifier = Modifier.fillMaxWidth()
                                .clickable {
                                    address = suggestion.display
                                    if (suggestion.neighborhood.isNotBlank()) neighborhood = suggestion.neighborhood
                                    addressLatitude = suggestion.latitude
                                    addressLongitude = suggestion.longitude
                                    addressWasSelected = true
                                    addressSuggestions = emptyList()
                                }
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("📍", modifier = Modifier.padding(end = 10.dp))
                            Text(suggestion.display, color = Navy, fontSize = 13.sp)
                        }
                    }
                }
            }
        }
        OutlinedTextField(neighborhood, { neighborhood = it }, Modifier.fillMaxWidth(), label = { Text("Bairro") }, singleLine = true)
        Text("CATÁLOGO DE PRODUTOS", color = Navy, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
        Text("Escolha os itens e as quantidades para esta entrega.", color = Muted, fontSize = 12.sp)
        catalogItems.forEach { item ->
            val key = item.second
            val quantity = catalogQuantities[key] ?: 0
            Card(
                modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                shape = RoundedCornerShape(13.dp),
                colors = CardDefaults.cardColors(containerColor = CardSurface)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    coil.compose.AsyncImage(
                        model = catalogProductImage(catalogItems.indexOf(item)),
                        contentDescription = item.second,
                        contentScale = androidx.compose.ui.layout.ContentScale.Fit,
                        error = if (catalogItems.indexOf(item) == 3) painterResource(id = R.drawable.ic_sparkling_water_pack) else null,
                        placeholder = if (catalogItems.indexOf(item) == 3) painterResource(id = R.drawable.ic_sparkling_water_pack) else null,
                        modifier = Modifier
                            .size(72.dp)
                            .background(catalogIconBackground(catalogItems.indexOf(item)), RoundedCornerShape(12.dp))
                            .padding(4.dp)
                    )
                    Spacer(Modifier.size(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(item.second, color = Navy, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Text(item.third, color = Muted, fontSize = 10.sp)
                    }
                    TextButton(onClick = {
                        catalogQuantities[key] = (quantity - 1).coerceAtLeast(0)
                    }, enabled = quantity > 0) { Text("−") }
                    Text(quantity.toString(), color = Navy, fontWeight = FontWeight.Bold)
                    TextButton(onClick = {
                        catalogQuantities[key] = quantity + 1
                    }) { Text("+") }
                }
            }
        }
        Button(
            onClick = {
                val selected = catalogItems.mapNotNull { item ->
                    val quantity = catalogQuantities[item.second] ?: 0
                    if (quantity > 0) "${quantity}x ${item.second}" else null
                }
                if (selected.isEmpty()) {
                    message = "Escolha pelo menos um produto no catálogo."
                } else {
                    products = (listOf(products.trim().takeIf { it.isNotBlank() }) + selected)
                        .filterNotNull().joinToString("\\n")
                    catalogQuantities.clear()
                    message = "Produtos adicionados ao pedido."
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Adicionar produtos selecionados") }
        OutlinedTextField(products, { products = it }, Modifier.fillMaxWidth(), label = { Text("Resumo dos produtos do pedido") }, minLines = 2)
        OutlinedTextField(total, { total = it }, Modifier.fillMaxWidth(), label = { Text("Valor total (ex.: 35,00)") }, singleLine = true)
        OutlinedTextField(payment, { payment = it }, Modifier.fillMaxWidth(), label = { Text("Forma de pagamento") }, singleLine = true)
        OutlinedTextField(notes, { notes = it }, Modifier.fillMaxWidth(), label = { Text("Observações (opcional)") }, minLines = 2)
        Spacer(Modifier.height(10.dp))
        Button(
            onClick = {
                val amount = total.trim().replace(",", ".").toDoubleOrNull()
                if (customer.isBlank() || address.isBlank() || products.isBlank() || amount == null || amount < 0) {
                    message = "Preencha cliente, endereço, produtos e um valor válido."
                } else {
                    loading = true
                    message = "Salvando pedido..."
                    repository.createOrder(customer, phone, address, neighborhood, products, amount, payment, notes, addressLatitude, addressLongitude) { result ->
                        loading = false
                        result.onSuccess {
                            customer = ""; phone = ""; address = ""; neighborhood = ""

                            addressLatitude = null; addressLongitude = null
                            addressSuggestions = emptyList(); addressWasSelected = false
                            products = ""; total = ""; notes = ""
                            message = "Pedido salvo com sucesso."
                            refresh()
                        }.onFailure {
                            message = it.localizedMessage ?: "Falha ao salvar. Verifique as regras do Firestore."
                        }
                    }
                }
            },
            enabled = !loading,
            modifier = Modifier.fillMaxWidth().height(50.dp)
        ) { Text(if (loading) "Salvando..." else "Salvar pedido") }
        Spacer(Modifier.height(8.dp))
        Text(message, color = Muted, fontSize = 12.sp)
        Spacer(Modifier.height(18.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Pedidos cadastrados", color = Navy, fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            Button(onClick = { refresh() }) { Text("Atualizar") }
        }
        orders.forEach { order ->
            Card(Modifier.fillMaxWidth().padding(vertical = 5.dp), shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = CardSurface)) {
                Column(Modifier.padding(14.dp)) {
                    Text(order.customerName, color = Navy, fontWeight = FontWeight.Bold)
                    Text("${order.address} · ${order.neighborhood}", color = Muted, fontSize = 12.sp)
                    Text(order.products, color = Navy, fontSize = 13.sp)
                    Text("R$ ${"%.2f".format(order.total)} · ${order.paymentMethod}", color = Blue, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    Text("Status: ${order.status.replace('_', ' ')}", color = Muted, fontSize = 11.sp)
                    if (order.assignedDriverName.isNotBlank()) {
                        Text("Entregador: ${order.assignedDriverName}", color = Blue, fontSize = 12.sp)
                        if (order.driverHidden) {
                            Text("Esta entrega está oculta na tela do entregador.", color = Muted, fontSize = 11.sp)
                        }
                        if (order.status !in listOf("concluida", "cancelada", "recusada")) {
                            Button(
                                onClick = {
                                    if (order.driverHidden) {
                                        loading = true
                                        repository.setDriverOrderVisibility(order.id, true) { result ->
                                            loading = false
                                            result.onSuccess {
                                                message = "Entrega restaurada na tela de ${order.assignedDriverName}."
                                                refresh()
                                            }.onFailure { error ->
                                                message = error.localizedMessage ?: "Não foi possível restaurar a entrega."
                                            }
                                        }
                                    } else {
                                        driverVisibilityConfirmation = order
                                    }
                                },
                                enabled = !loading,
                                modifier = Modifier.fillMaxWidth().padding(top = 6.dp)
                            ) {
                                Text(if (order.driverHidden) "Mostrar novamente ao entregador" else "Retirar da tela do entregador")
                            }
                        }
                    }
                    if (order.assignedDriverName.isNotBlank() && order.status !in listOf("concluida", "cancelada", "recusada")) {
                        Button(onClick = { assigningOrderId = if (assigningOrderId == order.id) null else order.id }, enabled = !loading, modifier = Modifier.fillMaxWidth().padding(top = 5.dp)) {
                            Text(if (assigningOrderId == order.id) "Fechar transferência" else "Transferir para outro entregador")
                        }
                        Button(onClick = { cancelConfirmation = order }, enabled = !loading, modifier = Modifier.fillMaxWidth().padding(top = 4.dp)) { Text("Cancelar entrega") }
                    }
                    if (order.assignedDriverName.isBlank() && order.status !in listOf("concluida", "cancelada", "recusada")) {
                        Button(
                            onClick = { cancelConfirmation = order },
                            enabled = !loading,
                            modifier = Modifier.fillMaxWidth().padding(top = 5.dp)
                        ) { Text("Cancelar entrega") }
                    }
                    if (order.refusalReason.isNotBlank()) Text("Motivo da recusa: ${order.refusalReason}", color = Color(0xFFB54747), fontSize = 12.sp)
                    if (order.status.lowercase() in listOf("recusada", "cancelada", "cancelado", "cancelada pelo cliente", "cancelado pelo cliente")) {
                        Spacer(Modifier.height(8.dp))
                        Button(
                            onClick = { deleteConfirmation = order },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Apagar entrega recusada / cancelada") }
                    }
                    if (order.status == "concluida") {
                        Text("Pagamento recebido: ${order.paymentMethodFinal} · R$ ${"%.2f".format(order.amountReceived)}", color = Blue, fontSize = 12.sp)
                        if (order.changeDue > 0) Text("Troco: R$ ${"%.2f".format(order.changeDue)}", color = Navy, fontSize = 12.sp)
                    }
                    if (order.status == "aguardando_atribuicao" || (order.assignedDriverName.isNotBlank() && order.status !in listOf("concluida", "cancelada", "recusada"))) {
                        if (order.assignedDriverName.isBlank()) {
                            Spacer(Modifier.height(8.dp))
                            Button(
                                onClick = { assigningOrderId = if (assigningOrderId == order.id) null else order.id },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text(if (assigningOrderId == order.id) "Fechar seleção" else "Escolher entregador") }
                        }
                        if (assigningOrderId == order.id) {
                            Text("Entregadores por proximidade (distância aproximada em linha reta):", color = Navy, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                            Text(liveLocationMessage, color = Muted, fontSize = 11.sp)
                            if (resolvingOrderLocation) {
                                Text("Localizando o endereço da entrega no mapa...", color = Blue, fontSize = 12.sp)
                            } else if (assignmentCoordinates == null) {
                                Text("Não foi possível localizar este endereço automaticamente. Confira rua, número e bairro e tente novamente.", color = Color(0xFFB54747), fontSize = 12.sp)
                            } else {
                                val nowMillis = System.currentTimeMillis()
                                val target = assignmentCoordinates
                                val rankedDrivers = drivers.mapNotNull { driver ->
                                    val gps = liveDrivers.firstOrNull { it.uid == driver.id }
                                    val lat = gps?.latitude
                                    val lon = gps?.longitude
                                    val updated = gps?.updatedAtMillis
                                    if (driver.id == order.assignedDriverId || gps?.active != true || lat == null || lon == null || updated == null || nowMillis - updated > 180_000L) null
                                    else driver to distanceBetweenMeters(target!!.first, target.second, lat, lon)
                                }.sortedBy { it.second }
                                if (rankedDrivers.isEmpty()) {
                                    Text("Nenhum entregador ativo com GPS recente. Peça aos entregadores que iniciem o turno e atualizem a localização.", color = Muted, fontSize = 12.sp)
                                } else {
                                    rankedDrivers.forEachIndexed { index, ranked ->
                                        val driver = ranked.first
                                        val distanceKm = ranked.second / 1000.0
                                        Button(
                                            onClick = {
                                                loading = true
                                                message = "Atribuindo pedido para ${driver.name}..."
                                                repository.assignOrder(order.id, driver.id, driver.name) { result ->
                                                    loading = false
                                                    result.onSuccess {
                                                        assigningOrderId = null
                                                        message = if (order.assignedDriverName.isNotBlank()) "Entrega transferida para ${driver.name}. Aguardando aceite." else "Pedido atribuído a ${driver.name}. Aguardando aceite."
                                                        refresh()
                                                    }.onFailure {
                                                        message = it.localizedMessage ?: "Não foi possível atribuir o pedido."
                                                    }
                                                }
                                            },
                                            enabled = !loading,
                                            modifier = Modifier.fillMaxWidth().padding(top = 5.dp)
                                        ) {
                                            Text("${index + 1}º · ${driver.name} — ${if (distanceKm < 1.0) "${(distanceKm * 1000).toInt()} m" else "%.1f km".format(distanceKm)}")
                                        }
                                    }
                                }
                            }
                        }
                    } else if (order.status == "aguardando_aceite") {
                        Text("Entregador: pedido enviado para aceite.", color = Blue, fontSize = 11.sp)
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        Text("A atribuição manual envia o pedido para o entregador selecionado. O aceite ou a recusa pelo entregador será ativado na próxima etapa.", color = Muted, fontSize = 11.sp)
    }
    cancelConfirmation?.let { selected ->
        AlertDialog(
            onDismissRequest = { cancelConfirmation = null },
            title = { Text("Cancelar entrega?") },
            text = {
                Text("A entrega de ${selected.customerName} será marcada como cancelada e retirada da tela de ${selected.assignedDriverName}. O entregador ficará livre para receber outra entrega. O registro continuará no painel administrativo.")
            },
            confirmButton = {
                TextButton(onClick = {
                    loading = true
                    repository.cancelOrder(selected.id) { result ->
                        loading = false
                        result.onSuccess {
                            cancelConfirmation = null
                            assigningOrderId = null
                            message = "Entrega cancelada. O entregador foi liberado."
                            refresh()
                        }.onFailure { error ->
                            message = error.localizedMessage ?: "Não foi possível cancelar a entrega."
                        }
                    }
                }, enabled = !loading) { Text("Confirmar cancelamento") }
            },
            dismissButton = {
                TextButton(onClick = { cancelConfirmation = null }) { Text("Voltar") }
            }
        )
    }

    driverVisibilityConfirmation?.let { selected ->
        AlertDialog(
            onDismissRequest = { driverVisibilityConfirmation = null },
            title = { Text("Retirar entrega do entregador?") },
            text = {
                Text("A entrega de ${selected.customerName} será removida da tela de ${selected.assignedDriverName}. Ela continuará no painel administrativo, com o status e o histórico preservados. Isso não cancela a entrega.")
            },
            confirmButton = {
                TextButton(onClick = {
                    loading = true
                    repository.setDriverOrderVisibility(selected.id, false) { result ->
                        loading = false
                        result.onSuccess {
                            driverVisibilityConfirmation = null
                            message = "Entrega retirada da tela do entregador. Histórico preservado."
                            refresh()
                        }.onFailure { error ->
                            message = error.localizedMessage ?: "Não foi possível retirar a entrega."
                        }
                    }
                }, enabled = !loading) { Text("Retirar") }
            },
            dismissButton = {
                TextButton(onClick = { driverVisibilityConfirmation = null }) { Text("Cancelar") }
            }
        )
    }

    deleteConfirmation?.let { selected ->
        AlertDialog(
            onDismissRequest = { deleteConfirmation = null },
            title = { Text("Apagar esta entrega?") },
            text = { Text("A entrega de ${selected.customerName} será excluída permanentemente do gerenciador.") },
            confirmButton = {
                TextButton(onClick = {
                    loading = true
                    repository.deleteOrder(selected.id) { result ->
                        loading = false
                        result.onSuccess {
                            deleteConfirmation = null
                            message = "Entrega apagada."
                            refresh()
                        }.onFailure { error ->
                            message = error.localizedMessage ?: "Não foi possível apagar a entrega."
                        }
                    }
                }, enabled = !loading) { Text("Apagar") }
            },
            dismissButton = { TextButton(onClick = { deleteConfirmation = null }) { Text("Cancelar") } }
        )
    }
}

@Composable
private fun DriverHome(userName: String, darkMode: Boolean, onToggleDarkMode: () -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    val repository = remember { OrderRepository(context) }
    var orders by remember { mutableStateOf<List<DeliveryOrder>>(emptyList()) }
    var message by remember { mutableStateOf("Carregando suas entregas...") }
    var loading by remember { mutableStateOf(false) }
    var refusalReasons by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var receivedAmounts by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var finalPaymentMethods by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var incomingDelivery by remember { mutableStateOf<DeliveryOrder?>(null) }
    var gpsActive by remember { mutableStateOf(false) }
    var locationReady by remember { mutableStateOf(false) }
    var driverLiveLocation by remember { mutableStateOf<LiveDriverLocation?>(null) }
    val liveLocationRepository = remember { LiveLocationRepository(context) }
    val currentDriverUid = FirebaseAuth.getInstance().currentUser?.uid
    val openDeliveryStatuses = remember { setOf("novo", "aguardando_aceite", "aceita", "a_caminho", "chegada_local", "em_andamento") }
    val openDeliveries = orders.count { it.status in openDeliveryStatuses }
    val completedDeliveries = orders.count { it.status == "concluida" }

    // A tela do entregador acompanha diretamente seu próprio documento GPS.
    // Não usa a consulta geral de usuários, que é restrita ao perfil ADM nas regras.
    DisposableEffect(liveLocationRepository, currentDriverUid) {
        val registration = currentDriverUid?.let { uid ->
            liveLocationRepository.listenForDriver(uid) { result ->
                result.onSuccess { location -> if (location != null) driverLiveLocation = location }
                    .onFailure { error ->
                        message = error.localizedMessage ?: "Não foi possível receber sua localização."
                    }
            }
        }
        onDispose {
            registration?.remove()
            // Sair da conta ou fechar a área do entregador encerra o turno e
            // grava active=false para o painel administrativo imediatamente.
            context.stopService(Intent(context, DriverLocationService::class.java))
        }
    }

    // Usa a última posição do próprio aparelho para centralizar o mapa
    // imediatamente, sem depender da primeira gravação no Firestore.
    LaunchedEffect(currentDriverUid) {
        if (currentDriverUid != null && driverLiveLocation == null) {
            val lastKnown = currentAddressSearchLocation(context)
            if (lastKnown != null && System.currentTimeMillis() - lastKnown.time <= 120_000L) {
                driverLiveLocation = LiveDriverLocation(
                    uid = currentDriverUid,
                    name = "Minha localização",
                    active = false,
                    latitude = lastKnown.latitude,
                    longitude = lastKnown.longitude,
                    accuracy = if (lastKnown.hasAccuracy()) lastKnown.accuracy.toDouble() else null,
                    updatedAtMillis = lastKnown.time
                )
            }
        }
    }

    fun deviceLocationEnabled(): Boolean {
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as android.location.LocationManager
        return try {
            manager.isProviderEnabled(android.location.LocationManager.GPS_PROVIDER) ||
                manager.isProviderEnabled(android.location.LocationManager.NETWORK_PROVIDER)
        } catch (_: Exception) { false }
    }

    fun startGps() {
        val intent = Intent(context, DriverLocationService::class.java).setAction(DriverLocationService.ACTION_START)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) context.startForegroundService(intent) else context.startService(intent)
        gpsActive = true
        locationReady = deviceLocationEnabled()
        message = "GPS do turno ativado. Sua localização será compartilhada com o administrador."
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val granted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted && deviceLocationEnabled()) {
            locationReady = true
            message = "Localização liberada. Toque em FICAR ONLINE quando estiver pronto."
        } else if (granted) {
            locationReady = false
            message = "Ative a localização do celular para continuar."
        } else {
            locationReady = false
            message = "A permissão de localização é obrigatória para usar o aplicativo como entregador."
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    fun refresh() {
        message = "Atualizando suas entregas..."
        repository.loadAssignedOrders { result ->
            result.onSuccess {
                orders = it
                message = "${it.size} entrega(s) atribuída(s)."
            }.onFailure {
                message = it.localizedMessage ?: "Não foi possível carregar suas entregas."
            }
        }
    }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (!fine && !coarse) {
            locationPermissionLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
        } else if (deviceLocationEnabled()) {
            locationReady = true
            gpsActive = false
        } else {
            locationReady = false
            message = "Ative a localização do celular para continuar."
        }
        refresh()
    }

    DisposableEffect(repository) {
        var firstSnapshot = true
        val seenOrderIds = mutableSetOf<String>()
        val registration = repository.listenAssignedOrders { result ->
            result.onSuccess { assigned ->
                orders = assigned
                message = "${assigned.size} entrega(s) atribuída(s)."
                if (firstSnapshot) {
                    seenOrderIds.addAll(assigned.map { it.id })
                    firstSnapshot = false
                } else {
                    assigned.filter { it.status == "aguardando_aceite" && seenOrderIds.add(it.id) }.forEach { order ->
                        DeliveryNotifications.show(context, order.id, order.customerName, order.address)
                        incomingDelivery = order
                    }
                }
            }.onFailure { error ->
                message = error.localizedMessage ?: "Não foi possível acompanhar novas entregas."
            }
        }
        onDispose { registration?.remove() }
    }

    // Conta um dia somente quando o entregador abre o app com entrega em andamento.
    val usageTracker = remember { DeliveryUsageTracker(context) }
    LaunchedEffect(openDeliveries) {
        if (openDeliveries > 0) usageTracker.markActiveDeliveryDay()
    }

    incomingDelivery?.let { order ->
        AlertDialog(
            onDismissRequest = { incomingDelivery = null },
            title = { Text("NOVA ENTREGA!", color = Orange, fontWeight = FontWeight.ExtraBold) },
            text = {
                Column {
                    Text(order.customerName, color = Navy, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Spacer(Modifier.height(6.dp))
                    Text(order.address + if (order.neighborhood.isNotBlank()) " · " + order.neighborhood else "", color = Muted)
                    Spacer(Modifier.height(6.dp))
                    Text(order.products, color = Navy)
                    Text("Total: R$ " + "%.2f".format(order.total), color = Blue, fontWeight = FontWeight.Bold)
                    Text("Abra Minhas entregas para aceitar ou recusar.", color = Muted, fontSize = 12.sp)
                }
            },
            confirmButton = { TextButton(onClick = { incomingDelivery = null }) { Text("Ver entrega") } },
            dismissButton = { TextButton(onClick = { incomingDelivery = null }) { Text("Depois") } }
        )
    }

    LaunchedEffect(Unit) {
        while (true) {
            delay(2500)
            val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
            val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
            if ((!fine && !coarse) || !deviceLocationEnabled()) {
                if (locationReady) {
                    locationReady = false
                    if (gpsActive) {
                        gpsActive = false
                        context.stopService(Intent(context, DriverLocationService::class.java).setAction(DriverLocationService.ACTION_STOP))
                        message = "Você ficou offline porque a localização foi desligada." 
                    }
                }
            }
        }
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("NILSON ENTREGA", color = Blue, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                Text("Olá, $userName", color = Navy, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                Text("Área do entregador", color = Muted, fontSize = 12.sp)
            }
            TextButton(onClick = onToggleDarkMode) { Text(if (darkMode) "☀️" else "🌙") }
            Button(onClick = onBack) { Text("Sair") }
        }
        Spacer(Modifier.height(16.dp))
        BackgroundPermissionBanner()
        Spacer(Modifier.height(10.dp))
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = if (gpsActive) Color(0xFF123C2C) else Color(0xFF10284F))
        ) {
            Column(Modifier.fillMaxWidth().padding(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("STATUS DO ENTREGADOR", color = Color.White.copy(alpha = 0.72f), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(5.dp))
                        Text(if (gpsActive) "Você está ONLINE" else "Você está OFFLINE", color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.ExtraBold)
                        Text(if (gpsActive) "Sua localização está sendo compartilhada" else "Fique online para receber novas entregas", color = Color.White.copy(alpha = 0.82f), fontSize = 12.sp)
                    }
                    Box(Modifier.size(48.dp).background(if (gpsActive) Color(0xFF27AE70) else Color(0xFF53647D), CircleShape), contentAlignment = Alignment.Center) {
                        Text(if (gpsActive) "ON" else "OFF", color = Color.White, fontWeight = FontWeight.ExtraBold)
                    }
                }
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Column(Modifier.weight(1f).background(Color.White.copy(alpha = 0.10f), RoundedCornerShape(12.dp)).padding(11.dp)) {
                        Text(openDeliveries.toString(), color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                        Text("Em aberto", color = Color.White.copy(alpha = 0.78f), fontSize = 11.sp)
                    }
                    Column(Modifier.weight(1f).background(Color.White.copy(alpha = 0.10f), RoundedCornerShape(12.dp)).padding(11.dp)) {
                        Text(completedDeliveries.toString(), color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                        Text("Concluídas", color = Color.White.copy(alpha = 0.78f), fontSize = 11.sp)
                    }
                }
                Spacer(Modifier.height(14.dp))
                Button(
                    onClick = {
                        if (gpsActive) {
                            if (openDeliveries > 0) {
                                message = "Você não pode ficar offline: ainda tem $openDeliveries entrega(s) em aberto."
                            } else {
                                context.stopService(Intent(context, DriverLocationService::class.java).setAction(DriverLocationService.ACTION_STOP))
                                gpsActive = false
                                message = "Turno encerrado. Você está offline."
                            }
                        } else {
                            val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                            val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
                            if (!fine && !coarse) {
                                locationPermissionLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                            } else if (!deviceLocationEnabled()) {
                                context.startActivity(Intent(android.provider.Settings.ACTION_LOCATION_SOURCE_SETTINGS))
                                message = "Ative a localização do celular para ficar online."
                            } else {
                                locationReady = true
                                startGps()
                            }
                        }
                    },
                    enabled = !gpsActive || openDeliveries == 0,
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                        containerColor = if (gpsActive) Color(0xFF53647D) else Orange,
                        contentColor = Color.White,
                        disabledContainerColor = Color(0xFF53647D),
                        disabledContentColor = Color.White.copy(alpha = 0.65f)
                    ),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(if (gpsActive) {
                        if (openDeliveries > 0) "OFFLINE BLOQUEADO • $openDeliveries EM ABERTO" else "FICAR OFFLINE"
                    } else "FICAR ONLINE", fontWeight = FontWeight.ExtraBold)
                }
                if (gpsActive && openDeliveries > 0) {
                    Spacer(Modifier.height(8.dp))
                    Text("Conclua todas as entregas antes de encerrar o turno.", color = Color.White.copy(alpha = 0.88f), fontSize = 12.sp)
                }
                if (!locationReady && !gpsActive) {
                    Spacer(Modifier.height(8.dp))
                    Text("Para ficar online, permita a localização e mantenha o GPS do celular ativado.", color = Color.White.copy(alpha = 0.82f), fontSize = 12.sp)
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        Text("Sua localização no mapa", color = Navy, fontSize = 19.sp, fontWeight = FontWeight.Bold)
        Text(
            if (gpsActive && driverLiveLocation?.latitude != null) "Sua posição está sendo atualizada e compartilhada com o administrador."
            else if (gpsActive) "GPS ligado. Aguardando a primeira posição do aparelho..."
            else "Fique online para mostrar sua posição no mapa.",
            color = Muted,
            fontSize = 12.sp
        )
        Spacer(Modifier.height(8.dp))
        // O mapa deve aparecer mesmo antes da primeira leitura do GPS.
        // Antes, a tela mostrava apenas um cartão vazio e só criava o mapa
        // depois que a localização chegava, dando a impressão de mapa quebrado.
        DriversLiveMap(
            drivers = listOfNotNull(
                driverLiveLocation?.takeIf {
                    it.latitude != null && it.longitude != null
                }
            ),
            selectedDriverUid = currentDriverUid,
            modifier = Modifier.fillMaxWidth()
        )
        driverLiveLocation?.accuracy?.let { accuracy ->
            Text("Precisão informada pelo aparelho: aproximadamente ±${accuracy.toInt()} m", color = Muted, fontSize = 11.sp)
        }
        Spacer(Modifier.height(14.dp))
        Text("Comunicação", color = Navy, fontSize = 19.sp, fontWeight = FontWeight.Bold)
        DriverMessagesSection()
        Spacer(Modifier.height(10.dp))
        DriverSupportChatSection(userName)
        Spacer(Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Minhas entregas", color = Navy, fontSize = 19.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            TextButton(onClick = { refresh() }) { Text("Atualizar") }
        }
        Text(message, color = Muted, fontSize = 12.sp)
        orders.forEach { order ->
            Card(
                Modifier.fillMaxWidth().padding(vertical = 8.dp),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = CardSurface),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text("CLIENTE", color = Muted, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    Text(order.customerName, color = Navy, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp)
                    Spacer(Modifier.height(10.dp))
                    Column(Modifier.fillMaxWidth().background(LightBlue, RoundedCornerShape(14.dp)).padding(13.dp)) {
                        Text("ENDEREÇO DA ENTREGA", color = Blue, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                        Spacer(Modifier.height(4.dp))
                        Text(order.address + if (order.neighborhood.isNotBlank()) " · ${order.neighborhood}" else "", color = Navy, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    }
                    Spacer(Modifier.height(9.dp))
                    Column(Modifier.fillMaxWidth().background(Color(0xFFFFF2E8), RoundedCornerShape(14.dp)).padding(13.dp)) {
                        Text("PEDIDO DO CLIENTE", color = Color(0xFFB65312), fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                        Spacer(Modifier.height(5.dp))
                        Text(order.products, color = Color(0xFF71330C), fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    }
                    Spacer(Modifier.height(9.dp))
                    Row(Modifier.fillMaxWidth().background(Color(0xFFE8F5EE), RoundedCornerShape(14.dp)).padding(13.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("VALOR A COBRAR", color = Color(0xFF26734D), fontWeight = FontWeight.Bold, fontSize = 11.sp)
                            Text("R$ ${"%.2f".format(order.total)}", color = Color(0xFF14633D), fontWeight = FontWeight.ExtraBold, fontSize = 23.sp)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Pagamento", color = Muted, fontSize = 11.sp)
                            Text(order.paymentMethod, color = Navy, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text("STATUS: ${order.status.replace("_", " ").uppercase()}", color = Blue, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    if (order.status == "aguardando_aceite") {
                        Spacer(Modifier.height(8.dp))
                        Button(
                            onClick = {
                                loading = true
                                repository.respondToOrder(order.id, true, "") { result ->
                                    loading = false
                                    result.onSuccess { message = "Entrega aceita."; refresh() }
                                        .onFailure { message = it.localizedMessage ?: "Não foi possível aceitar." }
                                }
                            },
                            enabled = !loading,
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Aceitar entrega") }
                        OutlinedTextField(
                            value = refusalReasons[order.id] ?: "",
                            onValueChange = { refusalReasons = refusalReasons + (order.id to it) },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Motivo obrigatório para recusar") },
                            minLines = 2
                        )
                        Button(
                            onClick = {
                                val reason = refusalReasons[order.id]?.trim().orEmpty()
                                if (reason.isBlank()) {
                                    message = "Informe o motivo da recusa."
                                } else {
                                    loading = true
                                    repository.respondToOrder(order.id, false, reason) { result ->
                                        loading = false
                                        result.onSuccess { message = "Recusa enviada ao ADM."; refresh() }
                                            .onFailure { message = it.localizedMessage ?: "Não foi possível recusar." }
                                    }
                                }
                            },
                            enabled = !loading,
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Recusar entrega") }
                    }
                    if (order.status == "aceita") {
                        Button(
                            onClick = {
                                loading = true
                                repository.updateDeliveryProgress(order.id, "a_caminho") { result ->
                                    loading = false
                                    result.onSuccess {
                                        message = "Entrega iniciada. Abrindo navegação; sua localização será compartilhada com o administrador."
                                        if (locationReady && !gpsActive) startGps()
                                        refresh()
                                        try {
                                            val nav = Intent(Intent.ACTION_VIEW, Uri.parse("google.navigation:q=" + Uri.encode(order.address + " " + order.neighborhood)))
                                            nav.setPackage("com.google.android.apps.maps")
                                            context.startActivity(nav)
                                        } catch (_: Exception) {
                                            try {
                                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=" + Uri.encode(order.address + " " + order.neighborhood))))
                                            } catch (_: Exception) {
                                                message = "Entrega iniciada. Não foi possível abrir o mapa neste aparelho."
                                            }
                                        }
                                    }.onFailure { message = it.localizedMessage ?: "Não foi possível iniciar a rota." }
                                }
                            },
                            enabled = !loading,
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("INICIAR ENTREGA E ABRIR ROTA", fontWeight = FontWeight.ExtraBold, fontSize = 14.sp) }
                    }
                    if (order.status == "a_caminho") {
                        Text("GPS ativo: o Nilson Entrega continua compartilhando sua localização durante o trajeto.", color = Color(0xFF16864A), fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        Button(
                            onClick = {
                                try {
                                    val nav = Intent(Intent.ACTION_VIEW, Uri.parse("google.navigation:q=" + Uri.encode(order.address + " " + order.neighborhood)))
                                    nav.setPackage("com.google.android.apps.maps")
                                    context.startActivity(nav)
                                } catch (_: Exception) {
                                    try { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=" + Uri.encode(order.address + " " + order.neighborhood)))) }
                                    catch (_: Exception) { message = "Não foi possível abrir o mapa neste aparelho." }
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("ABRIR NAVEGAÇÃO", fontWeight = FontWeight.Bold, fontSize = 14.sp) }
                        Button(
                            onClick = {
                                loading = true
                                repository.updateDeliveryProgress(order.id, "chegada_local") { result ->
                                    loading = false
                                    result.onSuccess { message = "Chegada ao endereço registrada."; refresh() }
                                        .onFailure { message = it.localizedMessage ?: "Não foi possível registrar a chegada." }
                                }
                            },
                            enabled = !loading,
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("DAR CHEGADA", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp) }
                    }
                    if (order.status == "chegada_local") {
                        Text("Chegada registrada no cliente", color = Color(0xFF16864A), fontWeight = FontWeight.Bold)
                        Text("Confirme o pagamento para finalizar esta entrega.", color = Muted, fontSize = 12.sp)
                        Text("Finalizar entrega", color = Navy, fontWeight = FontWeight.Bold)
                        OutlinedTextField(
                            value = finalPaymentMethods[order.id] ?: order.paymentMethod,
                            onValueChange = { finalPaymentMethods = finalPaymentMethods + (order.id to it) },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Forma de pagamento recebida") },
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = receivedAmounts[order.id] ?: "",
                            onValueChange = { receivedAmounts = receivedAmounts + (order.id to it) },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Valor recebido (ex.: 40,00)") },
                            singleLine = true
                        )
                        Button(
                            onClick = {
                                val method = (finalPaymentMethods[order.id] ?: order.paymentMethod).trim()
                                val amount = (receivedAmounts[order.id] ?: "").trim().replace(",", ".").toDoubleOrNull()
                                if (method.isBlank() || amount == null || amount < order.total) {
                                    message = "Informe a forma de pagamento e um valor recebido igual ou maior que o total (R$ ${"%.2f".format(order.total)})."
                                } else {
                                    loading = true
                                    repository.updateDeliveryProgress(order.id, "concluida", method, amount, order.total) { result ->
                                        loading = false
                                        result.onSuccess {
                                            message = if (method.equals("Dinheiro", true) && amount > order.total)
                                                "Entrega concluída. Troco: R$ ${"%.2f".format(amount - order.total)}."
                                            else "Entrega concluída e pagamento registrado."
                                            refresh()
                                        }.onFailure { message = it.localizedMessage ?: "Não foi possível concluir a entrega." }
                                    }
                                }
                            },
                            enabled = !loading,
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("FINALIZAR ENTREGA", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp) }
                    }
                    if (order.status == "concluida") {
                        Text("Concluída · ${order.paymentMethodFinal} · recebido R$ ${"%.2f".format(order.amountReceived)}", color = Color(0xFF188653), fontSize = 12.sp)
                        if (order.changeDue > 0) Text("Troco: R$ ${"%.2f".format(order.changeDue)}", color = Navy, fontSize = 12.sp)
                    }
                    if (order.status == "recusada" && order.refusalReason.isNotBlank()) {
                        Text("Motivo registrado: ${order.refusalReason}", color = Color(0xFFB54747), fontSize = 12.sp)
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Text("O GPS e o mapa acompanham sua posição enquanto o turno estiver ativo. Encerre o compartilhamento ao terminar o expediente.", color = Muted, fontSize = 11.sp)
    }
}

@Composable
private fun BackgroundPermissionBanner() {
    val context = LocalContext.current
    var allowed by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) {
        while (true) {
            val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
            allowed = Build.VERSION.SDK_INT < Build.VERSION_CODES.M ||
                powerManager.isIgnoringBatteryOptimizations(context.packageName)
            delay(2500)
        }
    }
    if (!allowed) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF2D9))
        ) {
            Text(
                "⚠️ Segundo plano não autorizado. Os avisos de entregas e mensagens podem atrasar. Autorize quando o Android solicitar ao abrir o aplicativo.",
                modifier = Modifier.padding(12.dp),
                color = Color(0xFF805000),
                fontSize = 12.sp
            )
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun DashboardActionCard(
    title: String,
    subtitle: String,
    icon: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = CardSurface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(Modifier.fillMaxWidth().padding(14.dp)) {
            Text(icon, fontSize = 24.sp)
            Spacer(Modifier.height(8.dp))
            Text(title, color = Navy, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            Text(subtitle, color = Muted, fontSize = 11.sp)
        }
    }
}
