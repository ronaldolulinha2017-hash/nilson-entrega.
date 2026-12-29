package br.com.nilsonentrega

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

private data class AppUpdate(
    val versionCode: Int,
    val versionName: String,
    val apkUrl: String,
    val notes: String
)

@Composable
fun UpdateChecker() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var update by remember { mutableStateOf<AppUpdate?>(null) }
    var downloadedApk by remember { mutableStateOf<File?>(null) }
    var checking by remember { mutableStateOf(true) }
    var downloading by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        val available = withContext(Dispatchers.IO) { findAvailableUpdate(context) }
        checking = false
        if (available != null) {
            update = available
            notifyUpdateAvailable(context, available)
        }
    }

    val currentUpdate = update
    if (currentUpdate != null) {
        AlertDialog(
            onDismissRequest = { if (!downloading) update = null },
            title = { Text("Atualização disponível") },
            text = {
                androidx.compose.foundation.layout.Column {
                    Text("Nova versão do Nilson Entrega: ${currentUpdate.versionName}")
                    if (currentUpdate.notes.isNotBlank()) {
                        Text(currentUpdate.notes.take(500))
                    }
                    if (downloading) Text("Baixando atualização...")
                    if (downloadedApk != null) Text("Download concluído. Toque em instalar.")
                }
            },
            confirmButton = {
                Button(
                    enabled = !downloading,
                    onClick = {
                        val existing = downloadedApk
                        if (existing != null) {
                            installUpdate(context, existing)
                        } else {
                            scope.launch {
                                downloading = true
                                val file = withContext(Dispatchers.IO) {
                                    downloadUpdate(context, currentUpdate.apkUrl)
                                }
                                downloading = false
                                if (file != null) {
                                    downloadedApk = file
                                    installUpdate(context, file)
                                } else {
                                    Toast.makeText(context, "Não foi possível baixar a atualização. Tente novamente.", Toast.LENGTH_LONG).show()
                                }
                            }
                        }
                    }
                ) { Text(if (downloadedApk == null) "Atualizar agora" else "Instalar atualização") }
            },
            dismissButton = {
                TextButton(onClick = { update = null }) { Text("Depois") }
            }
        )
    }
}

private fun findAvailableUpdate(context: Context): AppUpdate? {
    return try {
        val connection = (URL("https://api.github.com/repos/ronaldolulinha2017-hash/nilson-entrega./releases/latest").openConnection() as HttpURLConnection).apply {
            connectTimeout = 10000
            readTimeout = 10000
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "Nilson-Entrega-Android")
        }
        val json = connection.inputStream.bufferedReader().use { it.readText() }
        connection.disconnect()
        val release = JSONObject(json)
        val tag = release.optString("tag_name")
        val latestCode = tag.removePrefix("build-").toIntOrNull() ?: return null
        val currentCode = if (Build.VERSION.SDK_INT >= 28) {
            context.packageManager.getPackageInfo(context.packageName, 0).longVersionCode.toInt()
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(context.packageName, 0).versionCode
        }
        if (latestCode <= currentCode) return null
        val assets = release.optJSONArray("assets") ?: return null
        var apkUrl = ""
        for (i in 0 until assets.length()) {
            val asset = assets.getJSONObject(i)
            if (asset.optString("name") == "NilsonEntrega.apk") {
                apkUrl = asset.optString("browser_download_url")
                break
            }
        }
        if (apkUrl.isBlank()) return null
        AppUpdate(latestCode, release.optString("name", tag), apkUrl, release.optString("body"))
    } catch (_: Exception) {
        null
    }
}

private fun notifyUpdateAvailable(context: Context, update: AppUpdate) {
    try {
        val channelId = "app_updates"
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= 26) {
            manager.createNotificationChannel(NotificationChannel(channelId, "Atualizações do aplicativo", NotificationManager.IMPORTANCE_DEFAULT))
        }
        val openApp = PendingIntent.getActivity(
            context, 8102, Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(android.R.drawable.stat_sys_download_done)
            .setContentTitle("Atualização do Nilson Entrega")
            .setContentText("A versão ${update.versionName} está disponível.")
            .setStyle(NotificationCompat.BigTextStyle().bigText("Uma nova versão do Nilson Entrega está disponível. Abra o aplicativo para atualizar."))
            .setContentIntent(openApp)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(context).notify(8102, notification)
    } catch (_: Exception) {
        // O aplicativo continua funcionando mesmo se as notificações estiverem bloqueadas.
    }
}

private fun downloadUpdate(context: Context, url: String): File? {
    return try {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15000
            readTimeout = 30000
            instanceFollowRedirects = true
        }
        connection.inputStream.use { input ->
            val output = File(context.cacheDir, "NilsonEntrega-update.apk")
            output.outputStream().use { file -> input.copyTo(file) }
            connection.disconnect()
            output
        }
    } catch (_: Exception) {
        null
    }
}

private fun installUpdate(context: Context, apk: File) {
    try {
        if (Build.VERSION.SDK_INT >= 26 && !context.packageManager.canRequestPackageInstalls()) {
            val settingsIntent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(settingsIntent)
            Toast.makeText(context, "Autorize a instalação pelo Nilson Entrega e toque em Instalar atualização novamente.", Toast.LENGTH_LONG).show()
            return
        }
        val apkUri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", apk)
        val installIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(apkUri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(installIntent)
    } catch (error: Exception) {
        Toast.makeText(context, "Não foi possível abrir o instalador: ${error.localizedMessage}", Toast.LENGTH_LONG).show()
    }
}
