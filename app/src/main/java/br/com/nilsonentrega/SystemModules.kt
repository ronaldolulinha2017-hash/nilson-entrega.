package br.com.nilsonentrega

import android.content.Context
import androidx.compose.runtime.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.*
import androidx.compose.material3.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore

data class StockItem(val id: String, val name: String, val quantity: Int, val minimum: Int)
data class ExpenseItem(val id: String, val description: String, val amount: Double, val category: String, val createdAt: Long)
data class SystemMessage(val id: String, val body: String, val senderName: String, val createdAt: Long)

class SystemModulesRepository(context: Context) {
    private val app = FirebaseApp.getApps(context.applicationContext).firstOrNull()
    private val db get() = app?.let { FirebaseFirestore.getInstance(it) }
    private val uid get() = FirebaseAuth.getInstance(app ?: throw IllegalStateException("Firebase não configurado.")).currentUser?.uid

    fun loadStock(done: (Result<List<StockItem>>) -> Unit) {
        val database = db ?: return done(Result.failure(IllegalStateException("Firebase não configurado.")))
        database.collection("inventory").get().addOnSuccessListener { snap ->
            done(Result.success(snap.documents.map { d -> StockItem(d.id, d.getString("name") ?: "", (d.getLong("quantity") ?: 0).toInt(), (d.getLong("minimum") ?: 0).toInt()) }.sortedBy { it.name }))
        }.addOnFailureListener { done(Result.failure(it)) }
    }

    fun saveStock(id: String?, name: String, quantity: Int, minimum: Int, done: (Result<Unit>) -> Unit) {
        val database = db ?: return done(Result.failure(IllegalStateException("Firebase não configurado.")))
        val data = mapOf("name" to name.trim(), "quantity" to quantity, "minimum" to minimum, "updatedAt" to FieldValue.serverTimestamp(), "updatedBy" to uid.orEmpty())
        val task = if (id.isNullOrBlank()) database.collection("inventory").add(data) else database.collection("inventory").document(id).set(data)
        task.addOnSuccessListener { done(Result.success(Unit)) }.addOnFailureListener { done(Result.failure(it)) }
    }

    fun deleteStock(id: String, done: (Result<Unit>) -> Unit) {
        val database = db ?: return done(Result.failure(IllegalStateException("Firebase não configurado.")))
        database.collection("inventory").document(id).delete().addOnSuccessListener { done(Result.success(Unit)) }.addOnFailureListener { done(Result.failure(it)) }
    }

    fun loadExpenses(done: (Result<List<ExpenseItem>>) -> Unit) {
        val database = db ?: return done(Result.failure(IllegalStateException("Firebase não configurado.")))
        database.collection("expenses").get().addOnSuccessListener { snap ->
            done(Result.success(snap.documents.map { d -> ExpenseItem(d.id, d.getString("description") ?: "", d.getDouble("amount") ?: 0.0, d.getString("category") ?: "Geral", d.getTimestamp("createdAt")?.toDate()?.time ?: 0L) }.sortedByDescending { it.createdAt }))
        }.addOnFailureListener { done(Result.failure(it)) }
    }

    fun addExpense(description: String, amount: Double, category: String, done: (Result<Unit>) -> Unit) {
        val database = db ?: return done(Result.failure(IllegalStateException("Firebase não configurado.")))
        val data = mapOf("description" to description.trim(), "amount" to amount, "category" to category.trim(), "createdAt" to FieldValue.serverTimestamp(), "createdBy" to uid.orEmpty())
        database.collection("expenses").add(data).addOnSuccessListener { done(Result.success(Unit)) }.addOnFailureListener { done(Result.failure(it)) }
    }

    fun loadMessages(done: (Result<List<SystemMessage>>) -> Unit) {
        val database = db ?: return done(Result.failure(IllegalStateException("Firebase não configurado.")))
        database.collection("messages").whereEqualTo("recipientUid", "all").get().addOnSuccessListener { snap ->
            done(Result.success(snap.documents.map { d -> SystemMessage(d.id, d.getString("body") ?: "", d.getString("senderName") ?: "Admin", d.getTimestamp("createdAt")?.toDate()?.time ?: 0L) }.sortedByDescending { it.createdAt }))
        }.addOnFailureListener { done(Result.failure(it)) }
    }

    fun sendBroadcast(body: String, senderName: String, done: (Result<Unit>) -> Unit) {
        val database = db ?: return done(Result.failure(IllegalStateException("Firebase não configurado.")))
        val data = mapOf("body" to body.trim(), "senderName" to senderName, "senderUid" to uid.orEmpty(), "recipientUid" to "all", "createdAt" to FieldValue.serverTimestamp())
        database.collection("messages").add(data).addOnSuccessListener { done(Result.success(Unit)) }.addOnFailureListener { done(Result.failure(it)) }
    }
}

@Composable
private fun ModuleHeader(title: String, onBack: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text("NILSON ENTREGA", color = Blue, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
            Text(title, color = Navy, fontSize = 25.sp, fontWeight = FontWeight.Bold)
        }
        Button(onClick = onBack) { Text("Voltar") }
    }
    Spacer(Modifier.height(14.dp))
}

@Composable
fun InventoryScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val repo = remember { SystemModulesRepository(context) }
    var items by remember { mutableStateOf<List<StockItem>>(emptyList()) }
    var name by remember { mutableStateOf("") }
    var quantity by remember { mutableStateOf("0") }
    var minimum by remember { mutableStateOf("0") }
    var editingId by remember { mutableStateOf<String?>(null) }
    var message by remember { mutableStateOf("Carregando estoque...") }
    var busy by remember { mutableStateOf(false) }
    fun refresh() { repo.loadStock { r -> r.onSuccess { items = it; message = "${it.size} item(ns) no estoque." }.onFailure { message = it.localizedMessage ?: "Falha ao carregar estoque. Confira as regras do Firestore." } } }
    LaunchedEffect(Unit) { refresh() }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        ModuleHeader("Estoque", onBack)
        Text("Cadastro e controle de produtos", color = Muted, fontSize = 13.sp)
        OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(), label = { Text("Produto") }, singleLine = true)
        OutlinedTextField(quantity, { quantity = it.filter(Char::isDigit) }, Modifier.fillMaxWidth(), label = { Text("Quantidade atual") }, singleLine = true)
        OutlinedTextField(minimum, { minimum = it.filter(Char::isDigit) }, Modifier.fillMaxWidth(), label = { Text("Estoque mínimo") }, singleLine = true)
        Button(onClick = {
            val q = quantity.toIntOrNull(); val m = minimum.toIntOrNull()
            if (name.isBlank() || q == null || m == null) message = "Informe produto e quantidades válidas."
            else { busy = true; repo.saveStock(editingId, name, q, m) { r -> busy = false; r.onSuccess { name = ""; quantity = "0"; minimum = "0"; editingId = null; message = "Estoque salvo."; refresh() }.onFailure { message = it.localizedMessage ?: "Não foi possível salvar." } } }
        }, enabled = !busy, modifier = Modifier.fillMaxWidth()) { Text(if (editingId == null) "Adicionar produto" else "Salvar alterações") }
        Text(message, color = Muted, fontSize = 12.sp)
        items.forEach { item ->
            Card(Modifier.fillMaxWidth().padding(vertical = 5.dp), colors = CardDefaults.cardColors(containerColor = CardSurface)) {
                Column(Modifier.padding(12.dp)) {
                    Text(item.name, color = Navy, fontWeight = FontWeight.Bold)
                    Text("Quantidade: ${item.quantity} · Mínimo: ${item.minimum}", color = if (item.quantity <= item.minimum) Color(0xFFB54747) else Muted)
                    Row {
                        TextButton(onClick = { editingId = item.id; name = item.name; quantity = item.quantity.toString(); minimum = item.minimum.toString() }) { Text("Editar") }
                        TextButton(onClick = { repo.deleteStock(item.id) { r -> r.onSuccess { message = "Produto excluído."; refresh() }.onFailure { message = it.localizedMessage ?: "Falha ao excluir." } } }) { Text("Excluir") }
                    }
                }
            }
        }
    }
}

@Composable
fun FinanceScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val repo = remember { SystemModulesRepository(context) }
    val ordersRepo = remember { OrderRepository(context) }
    var expenses by remember { mutableStateOf<List<ExpenseItem>>(emptyList()) }
    var completedOrders by remember { mutableStateOf<List<DeliveryOrder>>(emptyList()) }
    var description by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Operacional") }
    var message by remember { mutableStateOf("Carregando financeiro...") }
    var busy by remember { mutableStateOf(false) }
    fun refresh() {
        repo.loadExpenses { r -> r.onSuccess { expenses = it }.onFailure { message = it.localizedMessage ?: "Erro ao carregar despesas." } }
        ordersRepo.loadOrders { r -> r.onSuccess { completedOrders = it.filter { order -> order.status == "concluida" }; message = "Financeiro atualizado." }.onFailure { message = it.localizedMessage ?: "Erro ao carregar recebimentos." } }
    }
    LaunchedEffect(Unit) { refresh() }
    val revenue = completedOrders.sumOf { it.amountReceived }
    val expenseTotal = expenses.sumOf { it.amount }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        ModuleHeader("Financeiro", onBack)
        Text("Resumo dos pedidos concluídos e despesas lançadas", color = Muted, fontSize = 12.sp)
        SummaryCard("Recebido", "R$ ${"%.2f".format(revenue)}", "${completedOrders.size} entrega(s) concluída(s)", Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        SummaryCard("Despesas", "R$ ${"%.2f".format(expenseTotal)}", "${expenses.size} lançamento(s)", Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        SummaryCard("Saldo calculado", "R$ ${"%.2f".format(revenue - expenseTotal)}", "Recebimentos menos despesas", Modifier.fillMaxWidth())
        Spacer(Modifier.height(16.dp))
        Text("Lançar despesa", color = Navy, fontWeight = FontWeight.Bold)
        OutlinedTextField(description, { description = it }, Modifier.fillMaxWidth(), label = { Text("Descrição") }, singleLine = true)
        OutlinedTextField(amount, { amount = it }, Modifier.fillMaxWidth(), label = { Text("Valor (ex.: 25,00)") }, singleLine = true)
        OutlinedTextField(category, { category = it }, Modifier.fillMaxWidth(), label = { Text("Categoria") }, singleLine = true)
        Button(onClick = {
            val value = amount.trim().replace(",", ".").toDoubleOrNull()
            if (description.isBlank() || value == null || value <= 0) message = "Informe descrição e valor maior que zero."
            else { busy = true; repo.addExpense(description, value, category) { r -> busy = false; r.onSuccess { description = ""; amount = ""; message = "Despesa registrada."; refresh() }.onFailure { message = it.localizedMessage ?: "Falha ao registrar despesa." } } }
        }, enabled = !busy, modifier = Modifier.fillMaxWidth()) { Text("Registrar despesa") }
        Text(message, color = Muted, fontSize = 12.sp)
        Text("Últimas despesas", color = Navy, fontWeight = FontWeight.Bold)
        expenses.forEach { e -> Text("• ${e.description} — R$ ${"%.2f".format(e.amount)} (${e.category})", color = Muted, modifier = Modifier.padding(vertical = 5.dp)) }
        Spacer(Modifier.height(12.dp))
        Text("Entregas recebidas", color = Navy, fontWeight = FontWeight.Bold)
        completedOrders.forEach { o -> Text("• ${o.customerName} — R$ ${"%.2f".format(o.amountReceived)} · ${o.paymentMethodFinal}", color = Muted, modifier = Modifier.padding(vertical = 4.dp)) }
        Button(onClick = { refresh() }, modifier = Modifier.fillMaxWidth()) { Text("Atualizar financeiro") }
    }
}

@Composable
fun MessagesScreen(senderName: String, onBack: () -> Unit) {
    val context = LocalContext.current
    val repo = remember { SystemModulesRepository(context) }
    var messages by remember { mutableStateOf<List<SystemMessage>>(emptyList()) }
    var body by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("Carregando mensagens...") }
    var busy by remember { mutableStateOf(false) }
    fun refresh() { repo.loadMessages { r -> r.onSuccess { messages = it; status = "${it.size} comunicado(s)." }.onFailure { status = it.localizedMessage ?: "Falha ao carregar mensagens." } } }
    LaunchedEffect(Unit) { refresh() }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        ModuleHeader("Mensagens", onBack)
        Text("Comunicados enviados para todos os entregadores", color = Muted, fontSize = 12.sp)
        OutlinedTextField(body, { body = it }, Modifier.fillMaxWidth(), label = { Text("Digite o comunicado") }, minLines = 3)
        Button(onClick = {
            if (body.isBlank()) status = "Digite uma mensagem antes de enviar."
            else { busy = true; repo.sendBroadcast(body, senderName) { r -> busy = false; r.onSuccess { body = ""; status = "Comunicado enviado para os entregadores."; refresh() }.onFailure { status = it.localizedMessage ?: "Falha ao enviar. Confira as regras do Firestore." } } }
        }, enabled = !busy, modifier = Modifier.fillMaxWidth()) { Text(if (busy) "Enviando..." else "Enviar para equipe") }
        Text(status, color = Muted, fontSize = 12.sp)
        messages.forEach { m -> Card(Modifier.fillMaxWidth().padding(vertical = 5.dp), colors = CardDefaults.cardColors(containerColor = CardSurface)) {
            Column(Modifier.padding(12.dp)) {
                Text(m.senderName, color = Navy, fontWeight = FontWeight.Bold)
                Text(m.body, color = Navy)
            }
        } }
        Button(onClick = { refresh() }, modifier = Modifier.fillMaxWidth()) { Text("Atualizar mensagens") }
    }
}

@Composable
fun DriverMessagesSection() {
    val context = LocalContext.current
    val repo = remember { SystemModulesRepository(context) }
    var messages by remember { mutableStateOf<List<SystemMessage>>(emptyList()) }
    LaunchedEffect(Unit) { repo.loadMessages { it.onSuccess { list -> messages = list } } }
    Column {
        Text("Comunicados do depósito", color = Navy, fontWeight = FontWeight.Bold, fontSize = 18.sp)
        if (messages.isEmpty()) Text("Nenhum comunicado no momento.", color = Muted, fontSize = 12.sp)
        messages.take(10).forEach { m ->
            Card(Modifier.fillMaxWidth().padding(vertical = 4.dp), colors = CardDefaults.cardColors(containerColor = CardSurface)) {
                Column(Modifier.padding(10.dp)) {
                    Text(m.senderName, color = Blue, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    Text(m.body, color = Navy, fontSize = 13.sp)
                }
            }
        }
    }
}
