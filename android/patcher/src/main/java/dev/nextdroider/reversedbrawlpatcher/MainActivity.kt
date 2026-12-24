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

    private val pickApk = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            source = uri
            status.text = "Анализ APK…"
            executor.execute {
                try {
                    val found = PatcherEngine.scan(contentResolver, uri)
                    runOnUiThread {
                        scan = found
                        status.text = "Найдено записей: ${found.entries}; текстовых конфигов: ${found.textFiles.size}; .so: ${found.nativeLibraries.size}"
                        renderLists(found)
                        patchButton.isEnabled = true
                    }
                } catch (t: Throwable) {
                    runOnUiThread { status.text = "Ошибка: ${t.message}" }
                }
            }
        }
    }

    private val saveApk = registerForActivityResult(ActivityResultContracts.CreateDocument("application/vnd.android.package-archive")) { uri ->
        val input = source
        val found = scan
        if (uri != null && input != null && found != null) {
            val selectedText = textChecks.filterValues { it.isChecked }.keys.toSet()
            val selectedLibs = libChecks.filterValues { it.isChecked }.keys.toSet()
            patchButton.isEnabled = false
            status.text = "Патчинг…"
            executor.execute {
                try {
                    val result = PatcherEngine.patch(contentResolver, input, uri, oldIp.text.toString().trim(), newIp.text.toString().trim(), oldPort.text.toString().trim(), port.text.toString().trim(), selectedText, selectedLibs)
                    runOnUiThread {
                        status.text = "Готово: изменено конфигов ${result.changedFiles}, удалено .so ${result.removedLibraries}. APK перепакован, но НЕ подписан."
                        patchButton.isEnabled = true
                        Toast.makeText(this, "Сохранён неподписанный APK", Toast.LENGTH_LONG).show()
                    }
                } catch (t: Throwable) {
                    runOnUiThread { status.text = "Ошибка: ${t.message}"; patchButton.isEnabled = true }
                }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 24, 24, 24)
            setBackgroundColor(0xff10131a.toInt())
        }
        val scroll = ScrollView(this)
        val content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        fun label(value: String, size: Float = 15f) = TextView(this).apply { text = value; textSize = size; setTextColor(0xffffffff.toInt()); setPadding(0, 12, 0, 8) }
        fun field(hintText: String, value: String = "") = EditText(this).apply {
            hint = hintText; setSingleLine(true); setText(value); setTextColor(0xffffffff.toInt()); setHintTextColor(0xffaab2c0.toInt())
            setPadding(14, 10, 14, 10)
        }
        content.addView(label("REVERSED BRAWL PATCHER", 22f))
        content.addView(label("Выбери APK, укажи замену IP и отметь библиотеки для удаления."))
        val pick = Button(this).apply { text = "ВЫБРАТЬ ИСХОДНЫЙ APK"; setOnClickListener { pickApk.launch(arrayOf("application/vnd.android.package-archive", "application/zip", "application/octet-stream")) } }
        content.addView(pick)
        status = label("Ожидается APK")
        content.addView(status)
        content.addView(label("Старый IP (найденный адрес)"))
        oldIp = field("Например, 192.168.1.10")
        content.addView(oldIp)
        content.addView(label("Новый IP сервера"))
        newIp = field("Например, 192.168.1.50")
        content.addView(newIp)
        content.addView(label("Старый порт"))
        oldPort = field("9339", "9339")
        content.addView(oldPort)
        content.addView(label("Новый порт сервера"))
        port = field("9339", "9339")
        content.addView(port)
        content.addView(label("КОНФИГУРАЦИИ — выбери файлы для замены IP"))
        lists = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        content.addView(lists)
        content.addView(label("NATIVE .SO — отметь только ненужные библиотеки"))
        patchButton = Button(this).apply { text = "СОБРАТЬ PATCHED APK"; isEnabled = false; setOnClickListener { saveApk.launch("reversed-brawl-patched-unsigned.apk") } }
        content.addView(patchButton)
        content.addView(label("Важно: изменение APK снимает исходную подпись. Этот этап создаёт неподписанный APK; перед установкой его нужно подписать совместимым Android APK signer. Удаление библиотек может нарушить загрузку, если игра от них зависит.", 13f))
        scroll.addView(content)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
    }

    private fun renderLists(found: PatcherEngine.Scan) {
        lists.removeAllViews()
        textChecks.clear(); libChecks.clear()
        found.textFiles.forEach { name ->
            val cb = CheckBox(this).apply { text = name; setTextColor(0xffffffff.toInt()); isChecked = true }
            textChecks[name] = cb; lists.addView(cb)
        }
        found.nativeLibraries.forEach { name ->
            val cb = CheckBox(this).apply { text = name; setTextColor(0xffffc56e.toInt()); isChecked = false }
            libChecks[name] = cb; lists.addView(cb)
        }
        if (found.textFiles.isEmpty()) lists.addView(TextView(this).apply { text = "Текстовые конфиги не найдены"; setTextColor(0xffffffff.toInt()) })
        if (found.nativeLibraries.isEmpty()) lists.addView(TextView(this).apply { text = "Native-библиотеки не найдены"; setTextColor(0xffffffff.toInt()) })
    }

    override fun onDestroy() {
        executor.shutdown()
        super.onDestroy()
    }
}
