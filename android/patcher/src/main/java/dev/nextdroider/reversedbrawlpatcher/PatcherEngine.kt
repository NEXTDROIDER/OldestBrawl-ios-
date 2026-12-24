package dev.nextdroider.reversedbrawlpatcher

import android.content.ContentResolver
import android.net.Uri
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

internal object PatcherEngine {
    data class Scan(val textFiles: List<String>, val nativeLibraries: List<String>, val entries: Int)
    data class Result(val changedFiles: Int, val removedLibraries: Int, val outputBytes: Long)

    private const val MAX_ENTRIES = 40000
    private const val MAX_TEXT_ENTRY = 2 * 1024 * 1024
    private const val MAX_TOTAL_BYTES = 1024L * 1024L * 1024L
    private val textExtensions = setOf("json", "xml", "txt", "ini", "cfg", "conf", "properties", "yaml", "yml", "csv", "dat")

    fun scan(resolver: ContentResolver, source: Uri): Scan {
        val text = linkedSetOf<String>()
        val libs = linkedSetOf<String>()
        var count = 0
        resolver.openInputStream(source)?.use { raw ->
            ZipInputStream(BufferedInputStream(raw)).use { zip ->
                while (true) {
                    val entry = zip.nextEntry ?: break
                    count++
                    require(count <= MAX_ENTRIES) { "В APK слишком много записей" }
                    val name = safeName(entry.name) ?: error("Небезопасный путь: ${entry.name}")
                    if (!entry.isDirectory) {
                        if (name.startsWith("lib/") && name.endsWith(".so", true)) libs += name
                        val ext = name.substringAfterLast('.', "").lowercase()
                        if (ext in textExtensions && (entry.size < 0 || entry.size <= MAX_TEXT_ENTRY)) {
                            val bytes = readBounded(zip, MAX_TEXT_ENTRY + 1)
                            if (bytes.size <= MAX_TEXT_ENTRY && looksLikeText(bytes)) text += name
                        }
                    }
                    zip.closeEntry()
                }
            }
        } ?: error("Не удалось открыть APK")
        require(count > 0) { "Файл не похож на APK/ZIP" }
        return Scan(text.toList(), libs.toList(), count)
    }

    fun patch(
        resolver: ContentResolver,
        source: Uri,
        destination: Uri,
        oldIp: String,
        newIp: String,
        oldPort: String,
        newPort: String,
        textFiles: Set<String>,
        removeLibraries: Set<String>
    ): Result {
        require(validIpv4(oldIp)) { "Старый IP должен быть IPv4" }
        require(validIpv4(newIp)) { "Новый IP должен быть IPv4" }
        require(validPort(oldPort)) { "Старый порт должен быть от 1 до 65535" }
        require(validPort(newPort)) { "Новый порт должен быть от 1 до 65535" }
        require(textFiles.all { safeName(it) != null } && removeLibraries.all { safeName(it) != null }) { "Некорректный путь" }

        var changed = 0
        var removed = 0
        var total = 0L
        resolver.openInputStream(source)?.use { input ->
            resolver.openOutputStream(destination, "w")?.use { output ->
                ZipInputStream(BufferedInputStream(input)).use { zip ->
                    ZipOutputStream(BufferedOutputStream(output)).use { out ->
                        var count = 0
                        while (true) {
                            val entry = zip.nextEntry ?: break
                            count++
                            require(count <= MAX_ENTRIES) { "Превышен лимит записей" }
                            val name = safeName(entry.name) ?: error("Небезопасный путь: ${entry.name}")
                            if (entry.isDirectory) {
                                out.putNextEntry(ZipEntry(if (name.endsWith('/')) name else "$name/"))
                                out.closeEntry()
                            } else if (name in removeLibraries || isOldSignature(name)) {
                                removed++
                            } else {
                                val data = zip.readBytes()
                                total += data.size
                                require(total <= MAX_TOTAL_BYTES) { "Распакованный размер превышает 1 ГБ" }
                                val ext = name.substringAfterLast('.', "").lowercase()
                                val patched = if (name in textFiles && ext in textExtensions && looksLikeText(data)) {
                                    val before = data.toString(Charsets.UTF_8)
                                    val after = before.replace(oldIp, newIp).replace(oldPort, newPort)
                                    if (after != before) changed++
                                    after.toByteArray(Charsets.UTF_8)
                                } else data
                                out.putNextEntry(ZipEntry(name).apply { time = entry.time })
                                out.write(patched)
                                out.closeEntry()
                            }
                            zip.closeEntry()
                        }
                    }
                }
            } ?: error("Не удалось создать выходной файл")
        } ?: error("Не удалось прочитать исходный APK")
        return Result(changed, removed, total)
    }

    private fun safeName(name: String): String? {
        if (name.isBlank() || name.startsWith('/') || name.contains('\\')) return null
        val parts = name.trimEnd('/').split('/')
        if (parts.any { it.isBlank() || it == "." || it == ".." }) return null
        return name
    }

    private fun readBounded(input: InputStream, limit: Int): ByteArray {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        while (out.size() <= limit) {
            val read = input.read(buffer, 0, minOf(buffer.size, limit + 1 - out.size()))
            if (read < 0) break
            out.write(buffer, 0, read)
        }
        return out.toByteArray()
    }

    private fun looksLikeText(bytes: ByteArray): Boolean {
        if (bytes.any { it == 0.toByte() }) return false
        val sample = bytes.take(4096)
        if (sample.isEmpty()) return true
        val printable = sample.count { b ->
            val c = b.toInt() and 0xff
            c == 9 || c == 10 || c == 13 || c in 0x20..0x7e || c >= 0xc2
        }
        return printable.toDouble() / sample.size >= 0.85
    }

    private fun isOldSignature(name: String): Boolean {\n        val upper = name.uppercase()\n        return upper.startsWith("META-INF/") && (upper.endsWith(".RSA") || upper.endsWith(".DSA") || upper.endsWith(".EC") || upper.endsWith(".SF") || upper == "META-INF/MANIFEST.MF")\n    }\n\n    private fun validIpv4(value: String): Boolean {
        val parts = value.split('.')
        return parts.size == 4 && parts.all { it.toIntOrNull()?.let { n -> n in 0..255 } == true }
    }

    private fun validPort(value: String): Boolean = value.toIntOrNull()?.let { it in 1..65535 } == true
}
