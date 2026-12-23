package dev.nextdroider.oldestbrawl

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipInputStream

internal object IpaImporter {
    data class Report(val files: Int, val bytes: Long)

    private const val RESOURCE_PREFIX = "Payload/Brawl Stars.app/res/"
    private const val MAX_ENTRIES = 12000
    private const val MAX_ENTRY_BYTES = 256L * 1024L * 1024L
    private const val MAX_TOTAL_BYTES = 1024L * 1024L * 1024L

    suspend fun import(context: Context, uri: Uri, onProgress: (String, Float) -> Unit): Report =
        withContext(Dispatchers.IO) {
            val staging = File(context.filesDir, "game-import.tmp")
            val destination = File(context.filesDir, "game")
            val backup = File(context.filesDir, "game-backup.tmp")
            deleteRecursively(staging)
            deleteRecursively(backup)
            if (!staging.mkdirs()) error("Не удалось создать временную папку")
            var count = 0
            var total = 0L
            var foundResource = false
            try {
                val input = context.contentResolver.openInputStream(uri)
                    ?: error("Android не смог открыть выбранный IPA")
                ZipInputStream(BufferedInputStream(input)).use { zip ->
                    var entry = zip.nextEntry
                    var scanned = 0
                    while (entry != null) {
                        scanned++
                        if (scanned > MAX_ENTRIES) error("В архиве слишком много записей")
                        val rawName = entry.name
                        if (rawName.startsWith(RESOURCE_PREFIX) && !entry.isDirectory) {
                            val relative = rawName.removePrefix(RESOURCE_PREFIX)
                            val safe = safeRelativePath(relative) ?: error("Небезопасный путь в IPA: $rawName")
                            val target = File(staging, safe)
                            val root = staging.canonicalFile.toPath()
                            val canonicalTarget = target.canonicalFile.toPath()
                            if (!canonicalTarget.startsWith(root)) error("Путь выходит за пределы каталога ресурсов")
                            target.parentFile?.mkdirs()
                            var entryBytes = 0L
                            FileOutputStream(target).buffered().use { output ->
                                val buffer = ByteArray(64 * 1024)
                                while (true) {
                                    val read = zip.read(buffer)
                                    if (read < 0) break
                                    entryBytes += read
                                    total += read
                                    if (entryBytes > MAX_ENTRY_BYTES) error("Слишком большой файл: $relative")
                                    if (total > MAX_TOTAL_BYTES) error("Объём ресурсов превышает 1 ГБ")
                                    output.write(buffer, 0, read)
                                }
                            }
                            count++
                            foundResource = true
                            if (count % 20 == 0) onProgress("Извлечено файлов: $count", (count / 700f).coerceAtMost(0.95f))
                        }
                        zip.closeEntry()
                        entry = zip.nextEntry
                    }
                }
                if (!foundResource) error("В IPA не найден каталог $RESOURCE_PREFIX")
                onProgress("Проверка и установка ресурсов…", 0.97f)
                if (destination.exists() && !destination.renameTo(backup)) error("Не удалось сохранить предыдущую установку")
                if (!staging.renameTo(destination)) {
                    if (backup.exists()) backup.renameTo(destination)
                    error("Не удалось установить каталог ресурсов")
                }
                deleteRecursively(backup)
                onProgress("Импорт завершён", 1f)
                Report(count, total)
            } catch (t: Throwable) {
                deleteRecursively(staging)
                if (!destination.exists() && backup.exists()) backup.renameTo(destination)
                throw t
            }
        }

    private fun safeRelativePath(path: String): String? {
        if (path.isBlank() || path.startsWith("/") || path.contains('\\')) return null
        val parts = path.split('/')
        if (parts.any { it.isBlank() || it == "." || it == ".." }) return null
        return parts.joinToString(File.separator)
    }

    private fun deleteRecursively(file: File) {
        if (!file.exists()) return
        if (file.isDirectory) file.listFiles()?.forEach(::deleteRecursively)
        file.delete()
    }
}
