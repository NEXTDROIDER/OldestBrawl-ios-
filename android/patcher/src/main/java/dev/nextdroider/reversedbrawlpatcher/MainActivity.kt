package dev.nextdroider.reversedbrawlpatcher

import android.app.Activity
import android.net.Uri
import android.os.Bundle
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

class MainActivity : Activity() {
    private val executor = Executors.newSingleThreadExecutor()
    private var source: Uri? = null
    private var scan: PatcherEngine.Scan? = null
    private val textChecks = linkedMapOf<String, CheckBox>()
    private val libChecks = linkedMapOf<String, CheckBox>()
    private lateinit var status: TextView
    private lateinit var oldIp: EditText
    private lateinit var newIp: EditText
    private lateinit var oldPort: EditText
    private lateinit var port: EditText
    private lateinit var lists: LinearLayout
    private lateinit var patchButton: Button
    private lateinit var downloadButton: Button

    private val apkUrl = "https://dl.allbrawls.net/download?token=1ZmNh5UPBsLPwhuL2mQOGmyIbX-LRbQuLIHgdzjj7E_oP0kbeiY5TAC5uPBo9Zaxa0dzTUj0qilR-PS2G_yJpWdfE2R3xWQkRBbUGHxDZLBqjj00SfqIu8jGgIfyeaQ0gqRjAvsMV-xGiS6y79PfrsPPai_l7BFy4U1aIkRByIWpIxFM876WVMU&ext=.apk"
    private val offlineLibraries = setOf("libreversed.script.so", "libreversed.config.so", "libreversed.so")

    private val pickApk = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) analyze(uri)
    }

    private val saveApk = registerForActivityResult(ActivityResultContracts.CreateDocument("application/vnd.android.package-archive")) { uri ->
        val input = source
        val found = scan
        if (uri != null && input != null && found != null) {
            val selectedText = textChecks.filterValues { it.isChecked }.keys.toSet()
            val selectedLibs = libChecks.filterValues { it.isChecked }.keys.toSet()
            patchButton.isEnabled = false
            status.text = "Патчинг APK…"
            executor.execute {
                try {
                    val result = PatcherEngine.patch(contentResolver, input, uri, oldIp.text.toString().trim(), newIp.text.toString().trim(), oldPort.text.toString().trim(), port.text.toString().trim(), selectedText, selectedLibs)
                    runOnUiThread {
                        status.text = "Готово: изменено конфигов ${result.changedFiles}; удалено библиотек ${result.removedLibraries}. APK НЕ подписан."
                        patchButton.isEnabled = true
                        Toast.makeText(this, "Сохранён неподписанный APK", Toast.LENGTH_LONG).show()
                    }
                } catch (t: Throwable) {
                    runOnUiThread { status.text = "Ошибка: ${t.message}"; patchButton.isEnabled = true }
                }
            }
        }
    }

    private fun downloadOriginal() {
        downloadButton.isEnabled = false
        patchButton.isEnabled = false
        status.text = "Скачиваю APK с allbrawls.net…"
        executor.execute {
            var connection: HttpURLConnection? = null
            try {
                connection = (URL(apkUrl).openConnection() as HttpURLConnection).apply {
                    instanceFollowRedirects = true
                    connectTimeout = 20000
                    readTimeout = 60000
                    requestMethod = "GET"
                    setRequestProperty("User-Agent", "ReversedBrawlPatcher/1.0")
                }
                val code = connection.responseCode
                require(code in 200..299) { "Сервер вернул HTTP $code" }
                val file = File(cacheDir, "allbrawls-source.apk")
                connection.inputStream.use { input ->
                    file.outputStream().use { output ->
                        val buffer = ByteArray(64 * 1024)
                        var total = 0L
                        while (true) {
                            val n = input.read(buffer)
                            if (n < 0) break
                            total += n
                            require(total <= 1024L * 1024L * 1024L) { "APK больше 1 ГБ" }
                            output.write(buffer, 0, n)
                        }
                    }
                }
                require(file.length() > 1024 && file.inputStream().use { it.read() } == 0x50) { "Скачанный файл не похож на APK" }
                analyzeOnWorker(Uri.fromFile(file))
            } catch (t: Throwable) {
                runOnUiThread { status.text = "Ошибка скачивания: ${t.message}"; downloadButton.isEnabled = true }
            } finally {
                connection?.disconnect()
            }
        }
    }

    private fun analyze(uri: Uri) {
        downloadButton.isEnabled = false
        status.text = "Анализ APK…"
        executor.execute { analyzeOnWorker(uri) }
    }

    private fun analyzeOnWorker(uri: Uri) {
        try {
            val found = PatcherEngine.scan(contentResolver, uri)
            runOnUiThread {
                source = uri
                scan = found
                status.text = "APK готов. Записей: ${found.entries}; конфигов: ${found.textFiles.size}; .so: ${found.nativeLibraries.size}"
                renderLists(found)
                patchButton.isEnabled = true
                downloadButton.isEnabled = true
            }
        } catch (t: Throwable) {
            runOnUiThread { status.text = "Ошибка анализа: ${t.message}"; downloadButton.isEnabled = true }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(24, 24, 24, 24); setBackgroundColor(0xff10131a.toInt()) }
        val scroll = ScrollView(this)
        val content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        fun label(value: String, size: Float = 15f) = TextView(this).apply { text = value; textSize = size; setTextColor(0xffffffff.toInt()); setPadding(0, 12, 0, 8) }
        fun field(hintText: String, value: String = "") = EditText(this).apply { hint = hintText; setSingleLine(true); setText(value); setTextColor(0xffffffff.toInt()); setHintTextColor(0xffaab2c0.toInt()); setPadding(14, 10, 14, 10) }
        content.addView(label("REVERSED BRAWL PATCHER", 22f))
        content.addView(label("Скачивает нужный AllBrawls APK и готовит его к патчингу."))
        downloadButton = Button(this).apply { text = "СКАЧАТЬ ИМЕННО ЭТОТ APK"; setOnClickListener { downloadOriginal() } }
        content.addView(downloadButton)
        content.addView(Button(this).apply { text = "ИЛИ ВЫБРАТЬ APK ВРУЧНУЮ"; setOnClickListener { pickApk.launch(arrayOf("application/vnd.android.package-archive", "application/zip", "application/octet-stream")) } })
        status = label("Нажми «Скачать»")
        content.addView(status)
        content.addView(label("Старый IP (если знаешь)")); oldIp = field("Например, 192.168.1.10"); content.addView(oldIp)
        content.addView(label("Новый IP сервера")); newIp = field("Например, 192.168.1.50"); content.addView(newIp)
        content.addView(label("Старый порт")); oldPort = field("9339", "9339"); content.addView(oldPort)
        content.addView(label("Новый порт")); port = field("9339", "9339"); content.addView(port)
        content.addView(label("КОНФИГИ — выбери файлы для замены"))
        lists = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        content.addView(lists)
        content.addView(label("ОФЛАЙН-БИБЛИОТЕКИ — отмечены по твоему скриншоту"))
        patchButton = Button(this).apply { text = "СОБРАТЬ PATCHED APK"; isEnabled = false; setOnClickListener { saveApk.launch("reversed-brawl-patched-unsigned.apk") } }
        content.addView(patchButton)
        content.addView(label("Удаляются только libreversed.script.so, libreversed.config.so и libreversed.so во всех ABI-папках. Выходной APK перепаковывается и требует подписи перед установкой.", 13f))
        scroll.addView(content)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
    }

    private fun renderLists(found: PatcherEngine.Scan) {
        lists.removeAllViews(); textChecks.clear(); libChecks.clear()
        found.textFiles.forEach { name ->
            val cb = CheckBox(this).apply { text = name; setTextColor(0xffffffff.toInt()); isChecked = true }
            textChecks[name] = cb; lists.addView(cb)
        }
        found.nativeLibraries.forEach { name ->
            val cb = CheckBox(this).apply {
                text = name
                val isOffline = name.substringAfterLast('/').lowercase() in offlineLibraries
                setTextColor(if (isOffline) 0xffffc56e.toInt() else 0xffffffff.toInt())
                isChecked = isOffline
            }
            libChecks[name] = cb; lists.addView(cb)
        }
        if (found.textFiles.isEmpty()) lists.addView(TextView(this).apply { text = "Текстовые конфиги не найдены"; setTextColor(-1) })
        if (found.nativeLibraries.isEmpty()) lists.addView(TextView(this).apply { text = "Native-библиотеки не найдены"; setTextColor(-1) })
    }

    override fun onDestroy() { executor.shutdown(); super.onDestroy() }
}
