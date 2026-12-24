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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import dev.nextdroider.oldestbrawl.protocol.Packet
import dev.nextdroider.oldestbrawl.protocol.PacketClient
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
    var progress by remember { mutableStateOf("Ожидание APK") }
    var fraction by remember { mutableFloatStateOf(0f) }
    var result by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var resources by remember { mutableStateOf<List<GameResource>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var filter by remember { mutableStateOf("Все") }
    var selected by remember { mutableStateOf<GameResource?>(null) }
    var page by remember { mutableStateOf("home") }
    var host by remember { mutableStateOf("127.0.0.1") }
    var port by remember { mutableStateOf("9339") }
    var networkStatus by remember { mutableStateOf("Отключено") }
    var lastPacket by remember { mutableStateOf("Пакеты не получены") }
    var packetClient by remember { mutableStateOf<OnlineGameClient?>(null) }

    DisposableEffect(Unit) { onDispose { packetClient?.close() } }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null && !busy) {
            busy = true; error = null; result = null; fraction = 0f
            scope.launch {
                try {
                    val report = ApkImporter.import(context, uri) { message, value -> progress = message; fraction = value }
                    imported = true
                    result = "Импортировано ${report.files} записей • ${formatBytes(report.bytes)} • native .so: ${report.nativeLibraries}"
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

    LaunchedEffect(host, port) {
        val selectedPort = port.toIntOrNull()
        if (selectedPort != null && selectedPort in 1..65535 && host.isNotBlank()) {
            try { packetClient?.updateEndpoint(host, selectedPort) } catch (_: Throwable) { }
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
                listOf("home" to "Главная", "offline" to "Оффлайн", "resources" to "Ресурсы", "server" to "Онлайн").forEach { (id, title) ->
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
                        Text("Android client • два режима игры", color = Color.LightGray)
                        Spacer(Modifier.height(12.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Card(Modifier.weight(1f).clickable { page = "offline" }, colors = CardDefaults.cardColors(containerColor = panel), shape = RoundedCornerShape(16.dp)) {
                                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("OFFLINE", color = green, fontWeight = FontWeight.Black)
                                    Text("Локальный режим", fontWeight = FontWeight.Bold)
                                    Text("Без сервера", color = Color.LightGray, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                            Card(Modifier.weight(1f).clickable { page = "server" }, colors = CardDefaults.cardColors(containerColor = panel), shape = RoundedCornerShape(16.dp)) {
                                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("ONLINE", color = green, fontWeight = FontWeight.Black)
                                    Text("Сетевой режим", fontWeight = FontWeight.Bold)
                                    Text("Rust TCP server", color = Color.LightGray, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                        Spacer(Modifier.height(16.dp))
                        Card(colors = CardDefaults.cardColors(containerColor = panel), shape = RoundedCornerShape(18.dp)) {
                            Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(if (imported) "Ресурсы установлены" else "Первый запуск", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                Text(if (imported) "Ресурсы Android APK находятся во внутреннем хранилище. Повторный импорт не требуется." else "Выбери Android APK или ZIP с APK. Клиент извлечёт assets/ и native .so библиотеки.", color = Color.LightGray)
                                if (busy) {
                                    LinearProgressIndicator(progress = { fraction }, modifier = Modifier.fillMaxWidth())
                                    Text(progress, color = green)
                                } else {
                                    Button(onClick = { picker.launch(arrayOf("application/vnd.android.package-archive", "application/zip", "application/octet-stream", "*/*")) }, modifier = Modifier.fillMaxWidth()) {
                                        Text(if (imported) "Импортировать APK заново" else "Выбрать APK / ZIP")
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
                                StatusLine("Импорт APK", if (imported) "готов" else "ожидается")
                                StatusLine("Ресурсы", if (imported) "${resources.size} файлов" else "не установлены")
                                StatusLine("Локальное хранилище", "filesDir/game")
                                StatusLine("Рендерер SC3D", "не реализован")
                                StatusLine("Сервер", networkStatus)
                            }
                        }
                    }
                    "offline" -> {
                        Text("Оффлайн режим", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                        Text("Игра без подключения к серверу", color = Color.LightGray)
                        Spacer(Modifier.height(12.dp))
                        val audit = remember(imported, resources.size) { ResourceCatalog.audit(context) }
                        Card(colors = CardDefaults.cardColors(containerColor = panel), shape = RoundedCornerShape(16.dp)) {
                            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(if (imported) "Локальные ресурсы найдены" else "Сначала установи ресурсы", fontWeight = FontWeight.Bold)
                                Text(if (imported) "${resources.size} файлов доступны из внутреннего хранилища." else "Текущая сборка пока не содержит встроенного набора ресурсов. Импортируй поддерживаемый пакет ресурсов, чтобы продолжить.", color = Color.LightGray)
                                StatusLine("Сервер", "не используется")
                                StatusLine("Ресурсы", if (imported) "готовы" else "не установлены")
                                val nativeInfo = NativeRuntimeInspector.inspect(context)
                                StatusLine("libg.so", if (nativeInfo.enginePresent) "найдена" else "не найдена")
                                StatusLine("ABI процесса", nativeInfo.processAbi)
                                Text(nativeInfo.detail, color = Color.LightGray, style = MaterialTheme.typography.bodySmall)
                                Divider(color = Color.DarkGray)
                                Text("Аудит игровых ресурсов", fontWeight = FontWeight.Bold)
                                StatusLine("SCW модели", audit.scwFiles.toString())
                                StatusLine("CSV логика", audit.csvFiles.toString())
                                StatusLine("PVR текстуры", audit.pvrFiles.toString())
                                StatusLine("Общий объём", formatBytes(audit.totalBytes))
                                audit.requiredDirectories.forEach { (name, count) ->
                                    StatusLine("assets/$name", if (count > 0) "$count файлов" else "не найден")
                                }
                                if (audit.missingDirectories.isNotEmpty()) {
                                    Text("Не найдены/пусты: ${audit.missingDirectories.joinToString()}", color = Color(0xFFFFB36B), style = MaterialTheme.typography.bodySmall)
                                } else {
                                    Text("Основные каталоги ресурсов присутствуют.", color = green, style = MaterialTheme.typography.bodySmall)
                                }
                                if (nativeInfo.libraries.isNotEmpty()) {
                                    Text("Проверка ELF-библиотек", fontWeight = FontWeight.Bold)
                                    nativeInfo.libraries.forEach { lib ->
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text("${lib.abiFolder}/${lib.file}", color = Color.LightGray, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                                            Text(if (lib.matchesFolder) "${lib.machineName} ✓" else "${lib.machineName} ✕", color = if (lib.matchesFolder) green else Color(0xFFFF7777), style = MaterialTheme.typography.bodySmall)
                                        }
                                    }
                                } else {
                                    Text("ELF-библиотеки не найдены или имеют некорректный заголовок.", color = Color.LightGray, style = MaterialTheme.typography.bodySmall)
                                }
                                Button(onClick = { page = if (imported) "resources" else "home" }, modifier = Modifier.fillMaxWidth()) { Text(if (imported) "Открыть локальные ресурсы" else "Перейти к установке ресурсов") }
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
                        if (!imported) Text("Сначала импортируй Android APK на главной странице.", color = Color.LightGray)
                    }
                    else -> {
                        Text("Сервер", style = MaterialTheme.typography.headlineMedium)
                        Card(colors = CardDefaults.cardColors(containerColor = panel)) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Подключение к OldestBrawl Rust server", fontWeight = FontWeight.Bold)
                                OutlinedTextField(value = host, onValueChange = { host = it }, label = { Text("IP / hostname") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(value = port, onValueChange = { port = it.filter(Char::isDigit).take(5) }, label = { Text("TCP port") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
                                Button(onClick = {
                                    packetClient?.close()
                                    val client = OnlineGameClient()
                                    packetClient = client
                                    networkStatus = "Подключение…"
                                    lastPacket = "Ожидание ответа сервера"
                                    try {
                                        client.connect(host.trim(), port.toInt(), object : PacketClient.Listener {
                                            override fun onConnected() {
                                                scope.launch(Dispatchers.Main) {
                                                    networkStatus = "TCP подключён • отправка Login"
                                                    try { client.send(Packet(10101, byteArrayOf(), 0)) }
                                                    catch (t: Throwable) { networkStatus = "Ошибка отправки: ${t.message}" }
                                                }
                                            }
                                            override fun onPacket(packet: Packet) {
                                                scope.launch(Dispatchers.Main) {
                                                    lastPacket = "ID ${packet.messageId} • ${packet.payload.size} байт • ver ${packet.version}"
                                                    networkStatus = when (packet.messageId) {
                                                        20104 -> "LoginOk получен"
                                                        24101 -> "OwnHomeData получен"
                                                        20103 -> "LoginFailed получен"
                                                        else -> "Получен пакет ${packet.messageId}"
                                                    }
                                                }
                                            }
                                            override fun onDisconnected(cause: Throwable?) {
                                                scope.launch(Dispatchers.Main) {
                                                    if (cause != null) networkStatus = "Отключено: ${cause.message}" else networkStatus = "Отключено"
                                                }
                                            }
                                        })
                                    } catch (t: Throwable) { networkStatus = "Ошибка: ${t.message}" }
                                }, modifier = Modifier.fillMaxWidth()) { Text("Подключиться и отправить Login") }
                                OutlinedButton(onClick = { packetClient?.close(); packetClient = null; networkStatus = "Отключено" }, modifier = Modifier.fillMaxWidth()) { Text("Отключиться") }
                                StatusLine("Статус", networkStatus)
                                Text(lastPacket, color = Color.LightGray, style = MaterialTheme.typography.bodySmall)
                                Text("Поддержан сетевой формат сервера из текущего Rust-кода: 7-байтовый заголовок и RC4-поток. Игровые экраны и обработка OwnHomeData ещё не подключены.", color = Color.LightGray, style = MaterialTheme.typography.bodySmall)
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
