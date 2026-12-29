package br.com.nilsonentrega

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.IntOffset
import kotlin.math.roundToInt
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun formatSupportMessageDate(timestamp: Long): String {
    if (timestamp <= 0L) return "Registrando data..."
    return SimpleDateFormat("dd/MM/yyyy HH:mm", Locale("pt", "BR")).format(Date(timestamp))
}

data class SupportConversation(
    val driverUid: String,
    val driverName: String,
    val lastMessage: String,
    val lastMessageAt: Long
)

data class SupportChatMessage(
    val id: String,
    val senderUid: String,
    val senderName: String,
    val body: String,
    val createdAt: Long
)

class SupportChatRepository(context: Context) {
    private val app = FirebaseApp.getApps(context.applicationContext).firstOrNull()
    private val db get() = app?.let { FirebaseFirestore.getInstance(it) }
    private val auth get() = FirebaseAuth.getInstance(app ?: throw IllegalStateException("Firebase não configurado."))

    fun listenConversations(done: (Result<List<SupportConversation>>) -> Unit): ListenerRegistration? {
        val database = db ?: run {
            done(Result.failure(IllegalStateException("Firebase não configurado.")))
            return null
        }
        return database.collection("support_chats")
            .addSnapshotListener { snapshot, error ->
                if (error != null) done(Result.failure(error))
                else if (snapshot != null) {
                    val items = snapshot.documents.map { d ->
                        SupportConversation(
                            d.id,
                            d.getString("driverName") ?: "Entregador",
                            d.getString("lastMessage") ?: "",
                            d.getTimestamp("lastMessageAt")?.toDate()?.time ?: 0L
                        )
                    }.sortedByDescending { it.lastMessageAt }
                    done(Result.success(items))
                }
            }
    }

    fun listenMessages(driverUid: String, done: (Result<List<SupportChatMessage>>) -> Unit): ListenerRegistration? {
        val database = db ?: run {
            done(Result.failure(IllegalStateException("Firebase não configurado.")))
            return null
        }
        return database.collection("support_chats").document(driverUid).collection("messages")
            .orderBy("createdAt")
            .addSnapshotListener { snapshot, error ->
                if (error != null) done(Result.failure(error))
                else if (snapshot != null) {
                    done(Result.success(snapshot.documents.map { d ->
                        SupportChatMessage(
                            d.id,
                            d.getString("senderUid") ?: "",
                            d.getString("senderName") ?: "Usuário",
                            d.getString("body") ?: "",
                            d.getTimestamp("createdAt")?.toDate()?.time ?: 0L
                        )
                    }))
                }
            }
    }

    fun sendMessage(driverUid: String, driverName: String, senderName: String, body: String, done: (Result<Unit>) -> Unit) {
        val database = db ?: return done(Result.failure(IllegalStateException("Firebase não configurado.")))
        val user = auth.currentUser ?: return done(Result.failure(IllegalStateException("Faça login novamente.")))
        val text = body.trim()
        if (text.isEmpty()) return done(Result.failure(IllegalArgumentException("Digite uma mensagem.")))
        val chat = database.collection("support_chats").document(driverUid)
        val message = mapOf(
            "senderUid" to user.uid,
            "senderName" to senderName,
            "body" to text,
            "createdAt" to FieldValue.serverTimestamp()
        )
        val summary = mapOf(
            "driverUid" to driverUid,
            "driverName" to driverName,
            "lastMessage" to text,
            "lastMessageAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        database.runBatch { batch ->
            batch.set(chat, summary, com.google.firebase.firestore.SetOptions.merge())
            batch.set(chat.collection("messages").document(), message)
        }.addOnSuccessListener { done(Result.success(Unit)) }
            .addOnFailureListener { done(Result.failure(it)) }
    }
}

@Composable
fun DriverSupportChatSection(driverName: String) {
    val context = LocalContext.current
    val repo = remember { SupportChatRepository(context) }
    val uid = remember { FirebaseAuth.getInstance(FirebaseApp.getInstance()).currentUser?.uid.orEmpty() }
    var messages by remember { mutableStateOf<List<SupportChatMessage>>(emptyList()) }
    var draft by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("Fale diretamente com o administrador.") }
    var sending by remember { mutableStateOf(false) }

    DisposableEffect(uid) {
        val listener = if (uid.isNotBlank()) repo.listenMessages(uid) { result ->
            result.onSuccess { messages = it }.onFailure { status = it.localizedMessage ?: "Não foi possível carregar o chat." }
        } else null
        onDispose { listener?.remove() }
    }

    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = CardSurface)) {
        Column(Modifier.padding(14.dp)) {
            Text("CHAT COM O ADMINISTRADOR", color = Navy, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
            Text("Precisa de ajuda? Envie uma mensagem aqui.", color = Muted, fontSize = 12.sp)
            Spacer(Modifier.height(8.dp))
            Column(Modifier.fillMaxWidth().heightIn(min = 70.dp, max = 230.dp).verticalScroll(rememberScrollState())) {
                if (messages.isEmpty()) Text("Sua conversa aparecerá aqui.", color = Muted, fontSize = 12.sp)
                messages.forEach { item ->
                    val mine = item.senderUid == uid
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start) {
                        Column(
                            Modifier.padding(vertical = 3.dp).background(
                                if (mine) LightBlue else Background,
                                RoundedCornerShape(12.dp)
                            ).padding(10.dp).widthIn(max = 270.dp)
                        ) {
                            Text(if (mine) "Você" else "Administrador", color = Blue, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            Text(item.body, color = Navy, fontSize = 13.sp)
                            Text(formatSupportMessageDate(item.createdAt), color = Muted, fontSize = 9.sp)
                        }
                    }
                }
            }
            OutlinedTextField(draft, { draft = it }, Modifier.fillMaxWidth(), label = { Text("Digite sua mensagem") }, maxLines = 3)
            Button(
                onClick = {
                    sending = true
                    repo.sendMessage(uid, driverName, driverName, draft) { result ->
                        sending = false
                        result.onSuccess { draft = ""; status = "Mensagem enviada." }
                            .onFailure { status = it.localizedMessage ?: "Falha ao enviar mensagem." }
                    }
                },
                enabled = !sending && draft.isNotBlank() && uid.isNotBlank(),
                modifier = Modifier.fillMaxWidth()
            ) { Text(if (sending) "Enviando..." else "Enviar mensagem") }
            Text(status, color = Muted, fontSize = 11.sp)
        }
    }
}

@Composable
fun SupportChatScreen(adminName: String, onBack: () -> Unit) {
    val context = LocalContext.current
    val repo = remember { SupportChatRepository(context) }
    var conversations by remember { mutableStateOf<List<SupportConversation>>(emptyList()) }
    var selected by remember { mutableStateOf<SupportConversation?>(null) }
    var messages by remember { mutableStateOf<List<SupportChatMessage>>(emptyList()) }
    var draft by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("Carregando conversas...") }
    var sending by remember { mutableStateOf(false) }

    DisposableEffect(repo) {
        val listener = repo.listenConversations { result ->
            result.onSuccess { conversations = it; status = if (it.isEmpty()) "Nenhum entregador chamou o suporte ainda." else "${it.size} conversa(s)." }
                .onFailure { status = it.localizedMessage ?: "Falha ao carregar conversas." }
        }
        onDispose { listener?.remove() }
    }
    DisposableEffect(selected?.driverUid) {
        val driverUid = selected?.driverUid
        val listener = if (driverUid != null) repo.listenMessages(driverUid) { result ->
            result.onSuccess { messages = it }.onFailure { status = it.localizedMessage ?: "Falha ao carregar mensagens." }
        } else null
        onDispose { listener?.remove() }
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("NILSON ENTREGA", color = Blue, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                Text("Chat de suporte", color = Navy, fontSize = 25.sp, fontWeight = FontWeight.Bold)
            }
            Button(onClick = onBack) { Text("Voltar") }
        }
        Text("Converse em particular com cada entregador.", color = Muted, fontSize = 12.sp)
        Text(status, color = Muted, fontSize = 12.sp, modifier = Modifier.padding(vertical = 8.dp))
        if (selected == null) {
            conversations.forEach { conversation ->
                Card(
                    onClick = { selected = conversation; messages = emptyList() },
                    modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
                    colors = CardDefaults.cardColors(containerColor = CardSurface)
                ) {
                    Column(Modifier.padding(14.dp)) {
                        Text(conversation.driverName, color = Navy, fontWeight = FontWeight.Bold)
                        Text(conversation.lastMessage, color = Muted, fontSize = 12.sp, maxLines = 2)
                    }
                }
            }
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(selected!!.driverName, color = Navy, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                TextButton(onClick = { selected = null; messages = emptyList() }) { Text("Conversas") }
            }
            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = CardSurface)) {
                Column(Modifier.padding(12.dp)) {
                    Column(Modifier.fillMaxWidth().heightIn(min = 100.dp, max = 430.dp).verticalScroll(rememberScrollState())) {
                        messages.forEach { item ->
                            val mine = item.senderUid == FirebaseAuth.getInstance().currentUser?.uid
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start) {
                                Column(Modifier.padding(vertical = 3.dp).background(if (mine) LightBlue else Background, RoundedCornerShape(12.dp)).padding(10.dp).widthIn(max = 280.dp)) {
                                    Text(if (mine) "Você" else selected!!.driverName, color = Blue, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    Text(item.body, color = Navy, fontSize = 13.sp)
                                    Text(formatSupportMessageDate(item.createdAt), color = Muted, fontSize = 9.sp)
                                }
                            }
                        }
                    }
                    OutlinedTextField(draft, { draft = it }, Modifier.fillMaxWidth(), label = { Text("Responder ao entregador") }, maxLines = 3)
                    Button(
                        onClick = {
                            val target = selected ?: return@Button
                            sending = true
                            repo.sendMessage(target.driverUid, target.driverName, adminName, draft) { result ->
                                sending = false
                                result.onSuccess { draft = ""; status = "Resposta enviada." }
                                    .onFailure { status = it.localizedMessage ?: "Falha ao enviar resposta." }
                            }
                        },
                        enabled = !sending && draft.isNotBlank(),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(if (sending) "Enviando..." else "Enviar resposta") }
                }
            }
        }
    }
}


@Composable
fun FloatingChatBubble(isAdmin: Boolean, onClick: () -> Unit) {
    val context = LocalContext.current
    val uid = remember { FirebaseAuth.getInstance(FirebaseApp.getInstance()).currentUser?.uid.orEmpty() }
    var unread by remember { mutableIntStateOf(0) }
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }
    val repo = remember { SupportChatRepository(context) }

    DisposableEffect(uid, isAdmin) {
        var messageListeners = mutableListOf<ListenerRegistration>()
        var conversationListener: ListenerRegistration? = null
        if (isAdmin) {
            conversationListener = repo.listenConversations { result ->
                result.onSuccess { conversations ->
                    messageListeners.forEach { it.remove() }
                    messageListeners.clear()
                    conversations.forEach { conversation ->
                        repo.listenMessages(conversation.driverUid) { messagesResult ->
                            messagesResult.onSuccess { list ->
                                val incoming = list.count { it.senderUid != uid }
                                val sentByAdmin = list.count { it.senderUid == uid }
                                unread = (unread + (incoming - sentByAdmin).coerceAtLeast(0)).coerceAtMost(99)
                            }
                        }?.let { messageListeners.add(it) }
                    }
                }
            }
        } else if (uid.isNotBlank()) {
            val listener = repo.listenMessages(uid) { result ->
                result.onSuccess { list ->
                    unread = list.count { it.senderUid != uid }.coerceAtMost(99)
                }
            }
            listener?.let { messageListeners.add(it) }
        }
        onDispose {
            conversationListener?.remove()
            messageListeners.forEach { it.remove() }
        }
    }

    Box(
        modifier = Modifier
            .offset { IntOffset(offsetX.roundToInt(), offsetY.roundToInt()) }
            .padding(12.dp)
            .size(58.dp)
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    offsetX += dragAmount.x
                    offsetY += dragAmount.y
                }
            }
            .background(Orange, CircleShape)
            .clickable {
                unread = 0
                onClick()
            },
        contentAlignment = Alignment.Center
    ) {
        Text("CHAT", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
        if (unread > 0) {
            Box(
                modifier = Modifier.align(Alignment.TopEnd).size(22.dp)
                    .background(Color(0xFFD92D20), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(if (unread > 99) "99+" else unread.toString(), color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}
