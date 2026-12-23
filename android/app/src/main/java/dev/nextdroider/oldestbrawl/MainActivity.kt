package dev.nextdroider.oldestbrawl

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale

private val bg = Color(0xFF10131A)
private val panel = Color(0xFF1C2330)
private val green = Color(0xFF69E58E)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { OldestBrawlApp() }
    }
}

@Composable
private fun OldestBrawlApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = remember { context.getSharedPreferences("client", 0) }
    var imported by remember { mutableStateOf(File(context.filesDir, "game").let { it.exists() && it.isDirectory }) }
    var busy by remember { mutableStateOf(false) }
    var progress by remember { mutableStateOf("Ожидание IPA") }
    var fraction by remember { mutableFloatStateOf(0f) }
    var result by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null && !busy) {
            busy = true
            error = null
            result = null
            fraction = 0f
            scope.launch {
                try {
                    val report = IpaImporter.import(context, uri) { message, value ->
                        progress = message
                        fraction = value.coerceIn(0f, 1f)
                    }
                    imported = true
                    prefs.edit().putBoolean("resources_imported", true)
                        .putInt("resource_count", report.files)
                        .putLong("resource_bytes", report.bytes).apply()
                    result = "Импорт завершён: ${report.files} файлов, ${formatBytes(report.bytes)}"
                    progress = "Готово"
                    fraction = 1f
                } catch (t: Throwable) {
                    error = t.message ?: t.javaClass.simpleName
                    progress = "Импорт не завершён"
                } finally {
                    busy = false
                }
            }
        }
    }

    MaterialTheme(colorScheme = darkColorScheme(primary = green, background = bg, surface = panel, onSurface = Color.White)) {
        Surface(Modifier.fillMaxSize(), color = bg) {
            Column(Modifier.fillMaxSize().padding(22.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
                Text("OLDEST BRAWL", color = green, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Black)
                Text("Brawl Stars 1.1714", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text("Android client • offline resource setup", color = Color.LightGray)
                Card(colors = CardDefaults.cardColors(containerColor = panel), shape = RoundedCornerShape(18.dp)) {
                    Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(if (imported) "Игровые ресурсы установлены" else "Первый запуск", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text(
                            if (imported) "Ресурсы находятся во внутреннем хранилище приложения. IPA повторно выбирать не нужно."
                            else "Выбери IPA Brawl Stars 1.1714. Клиент сам распакует Payload/Brawl Stars.app/res во внутреннее хранилище.",
                            color = Color.LightGray
                        )
                        if (busy) {
                            LinearProgressIndicator(progress = { fraction }, modifier = Modifier.fillMaxWidth())
                            Text(progress, color = green)
                        } else {
                            Button(onClick = { picker.launch(arrayOf("application/octet-stream", "application/zip", "*/*")) }, modifier = Modifier.fillMaxWidth()) {
                                Text(if (imported) "Импортировать IPA заново" else "Выбрать IPA")
                            }
                        }
                        result?.let { Text(it, color = green) }
                        error?.let { Text("Ошибка: $it", color = Color(0xFFFF7777)) }
                    }
                }
                Card(colors = CardDefaults.cardColors(containerColor = panel), shape = RoundedCornerShape(18.dp)) {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Статус клиента", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        StatusLine("Импорт IPA", if (imported) "готов" else "ожидается")
                        StatusLine("Хранилище", "внутреннее / filesDir/game")
                        StatusLine("Ресурсы", "SC3D, SC, CSV, SFX, music, shader, font")
                        StatusLine("Игровой движок", "декодеры и рендерер ещё в разработке")
                        StatusLine("Сервер", "не подключён")
                    }
                }
                Spacer(Modifier.weight(1f))
                Text("Импорт выполняется локально. Исходный IPA не отправляется на сервер.", color = Color.Gray, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun StatusLine(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = Color.LightGray, style = MaterialTheme.typography.bodyMedium)
        Text(value, color = green, style = MaterialTheme.typography.bodySmall)
    }
}

private fun formatBytes(bytes: Long): String = when {
    bytes < 1024 -> "$bytes B"
    bytes < 1024 * 1024 -> String.format(Locale.US, "%.1f KB", bytes / 1024.0)
    else -> String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0))
}
