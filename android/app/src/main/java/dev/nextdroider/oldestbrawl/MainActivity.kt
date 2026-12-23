package dev.nextdroider.oldestbrawl

import android.media.MediaPlayer
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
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
    var imported by remember { mutableStateOf(ResourceCatalog.isInstalled(context)) }
    var busy by remember { mutableStateOf(false) }
    var progress by remember { mutableStateOf("Ожидание IPA") }
    var fraction by remember { mutableFloatStateOf(0f) }
    var result by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var resources by remember { mutableStateOf<List<GameResource>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var filter by remember { mutableStateOf("Все") }
    var selected by remember { mutableStateOf<GameResource?>(null) }
    var page by remember { mutableStateOf("home") }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null && !busy) {
            busy = true; error = null; result = null; fraction = 0f
            scope.launch {
                try {
                    val report = IpaImporter.import(context, uri) { message, value -> progress = message; fraction = value }
                    imported = true
                    result = "Импортировано ${report.files} файлов • ${formatBytes(report.bytes)}"
                    progress = "Готово"; fraction = 1f
                    page = "resources"
                    resources = ResourceCatalog.scan(context)
                } catch (t: Throwable) {
                    error = t.message ?: t.javaClass.simpleName
                    progress = "Импорт не завершён"
                } finally { busy = false }
            }
        }
    }

    LaunchedEffect(imported) {
        if (imported && resources.isEmpty()) {
            loading = true
            resources = withContext(Dispatchers.IO) { ResourceCatalog.scan(context) }
            loading = false
        }
    }

    MaterialTheme(colorScheme = darkColorScheme(primary = green, background = bg, surface = panel, onSurface = Color.White)) {
        Scaffold(containerColor = bg, bottomBar = {
            NavigationBar(containerColor = panel) {
                listOf("home" to "Главная", "resources" to "Ресурсы", "server" to "Сервер").forEach { (id, title) ->
                    NavigationBarItem(selected = page == id, onClick = { page = id }, icon = { Text(when(id) { "home" -> "⌂"; "resources" -> "▦"; else -> "⇄" }) }, label = { Text(title) })
                }
            }
        }) { padding ->
            Column(Modifier.fillMaxSize().padding(padding).padding(18.dp)) {
                Text("OLDEST BRAWL", color = green, fontWeight = FontWeight.Black)
                Spacer(Modifier.height(12.dp))
                when (page) {
                    "home" -> {
                        Text("Brawl Stars 1.1714", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                        Text("Android client • local resource runtime", color = Color.LightGray)
                        Spacer(Modifier.height(16.dp))
                        Card(colors = CardDefaults.cardColors(containerColor = panel), shape = RoundedCornerShape(18.dp)) {
                            Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(if (imported) "Ресурсы установлены" else "Первый запуск", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                Text(if (imported) "Ресурсы находятся во внутреннем хранилище. IPA повторно выбирать не нужно." else "Выбери IPA. Клиент извлечёт Payload/Brawl Stars.app/res автоматически.", color = Color.LightGray)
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
                                if (imported) OutlinedButton(onClick = { page = "resources" }, modifier = Modifier.fillMaxWidth()) { Text("Открыть ресурсы") }
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                        Card(colors = CardDefaults.cardColors(containerColor = panel)) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                Text("Состояние клиента", fontWeight = FontWeight.Bold)
                                StatusLine("Импорт IPA", if (imported) "готов" else "ожидается")
                                StatusLine("Ресурсы", if (imported) "${resources.size} файлов" else "не установлены")
                                StatusLine("Локальное хранилище", "filesDir/game")
                                StatusLine("Рендерер SC3D", "не реализован")
                                StatusLine("Сервер", "не подключён")
                            }
                        }
                    }
                    "resources" -> {
                        Text("Каталог ресурсов", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                        Text("${resources.size} файлов • ${formatBytes(resources.sumOf { it.size })}", color = Color.LightGray)
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            listOf("Все", "SCW", "SC", "PVR", "Изображения", "Аудио").forEach { value ->
                                FilterChip(selected = filter == value, onClick = { filter = value }, label = { Text(value) })
                            }
                        }
                        if (loading) LinearProgressIndicator(Modifier.fillMaxWidth())
                        val shown = resources.filter { matchesFilter(it, filter) }
                        Text("${shown.size} элементов", color = Color.LightGray, style = MaterialTheme.typography.labelSmall)
                        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            items(shown, key = { it.relativePath }) { item ->
                                Row(Modifier.fillMaxWidth().background(panel, RoundedCornerShape(10.dp)).clickable { selected = item }.padding(11.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(item.extension.uppercase(), color = green, modifier = Modifier.width(66.dp), fontWeight = FontWeight.Bold)
                                    Column(Modifier.weight(1f)) {
                                        Text(item.name, maxLines = 1)
                                        Text(item.relativePath, color = Color.Gray, maxLines = 1, style = MaterialTheme.typography.labelSmall)
                                    }
                                    Text(formatBytes(item.size), color = Color.LightGray, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                        if (!imported) Text("Сначала импортируй IPA на главной странице.", color = Color.LightGray)
                    }
                    else -> {
                        Text("Сервер", style = MaterialTheme.typography.headlineMedium)
                        Card(colors = CardDefaults.cardColors(containerColor = panel)) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("TCP-клиент подготовлен в модуле protocol.")
                                Text("Формат handshake, ключи и последовательность входа для версии 1.1714 пока не подтверждены. Автоматическое соединение отключено.", color = Color.LightGray)
                                Text("Статус: offline", color = green)
                            }
                        }
                    }
                }
            }
        }
    }
    selected?.let { ResourceDetails(it) { selected = null } }
}

@Composable
private fun StatusLine(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = Color.LightGray)
        Text(value, color = green, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun ResourceDetails(resource: GameResource, close: () -> Unit) {
    val context = LocalContext.current
    var header by remember(resource.relativePath) { mutableStateOf("Чтение файла…") }
    var playing by remember { mutableStateOf(false) }
    var player by remember { mutableStateOf<MediaPlayer?>(null) }
    DisposableEffect(resource) { onDispose { player?.release() } }
    LaunchedEffect(resource) { header = withContext(Dispatchers.IO) { ResourceCatalog.inspect(resource.file) } }
    AlertDialog(
        onDismissRequest = close,
        confirmButton = { TextButton(onClick = close) { Text("Закрыть") } },
        title = { Text(resource.name) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("${resource.relativePath} • ${formatBytes(resource.size)}", style = MaterialTheme.typography.bodySmall)
                if (resource.extension in setOf("png", "jpg", "jpeg", "webp")) {
                    AsyncImage(model = resource.file, contentDescription = resource.name, modifier = Modifier.fillMaxWidth().height(180.dp))
                }
                if (resource.extension in setOf("wav", "m4a", "mp3", "ogg")) {
                    Button(onClick = {
                        if (playing) { player?.pause(); playing = false }
                        else {
                            try {
                                if (player == null) player = MediaPlayer().apply { setDataSource(resource.file.absolutePath); prepare() }
                                player?.start(); playing = true
                                player?.setOnCompletionListener { playing = false }
                            } catch (_: Throwable) { playing = false }
                        }
                    }) { Text(if (playing) "Пауза" else "Прослушать") }
                }
                Text(header, style = MaterialTheme.typography.bodySmall)
            }
        }
    )
}

private fun matchesFilter(item: GameResource, filter: String): Boolean = when (filter) {
    "Все" -> true
    "SCW" -> item.extension == "scw"
    "SC" -> item.extension == "sc"
    "PVR" -> item.extension == "pvr"
    "Изображения" -> item.extension in setOf("png", "jpg", "jpeg", "webp")
    "Аудио" -> item.extension in setOf("wav", "m4a", "mp3", "ogg")
    else -> true
}

private fun formatBytes(bytes: Long): String = when {
    bytes < 1024 -> "$bytes B"
    bytes < 1024 * 1024 -> String.format(Locale.US, "%.1f KB", bytes / 1024.0)
    else -> String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0))
}
