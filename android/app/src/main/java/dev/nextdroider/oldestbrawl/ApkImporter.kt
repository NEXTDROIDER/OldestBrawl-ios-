package dev.nextdroider.oldestbrawl

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipFile

/**
 * Imports the Android game APK directly. It also accepts a ZIP wrapper that
 * contains the APK. Game assets and ARM native libraries are kept separately.
 */
internal object ApkImporter {
    data class Report(val files: Int, val bytes: Long, val nativeLibraries: Int)

    private const val MAX_ENTRIES = 24000
    private const val MAX_ENTRY_BYTES = 256L * 1024L * 1024L
    private const val MAX_TOTAL_BYTES = 1024L * 1024L * 1024L

    suspend fun import(
        context: Context,
        uri: Uri,
        onProgress: (String, Float) -> Unit
    ): Report = withContext(Dispatchers.IO) {
        val inputCopy = File(context.cacheDir, "oldestbrawl-source.zip")
        val nestedApk = File(context.cacheDir, "oldestbrawl-nested.apk")
        val staging = File(context.filesDir, "game-import.tmp")
        val destination = File(context.filesDir, "game")
        val backup = File(context.filesDir, "game-backup.tmp")
        staging.deleteRecursively()
        backup.deleteRecursively()
        inputCopy.delete()
        nestedApk.delete()
        if (!staging.mkdirs()) error("Не удалось создать временную папку")

        try {
            context.contentResolver.openInputStream(uri)?.use { source ->
                inputCopy.outputStream().buffered().use { target -> source.copyTo(target) }
            } ?: error("Android не смог открыть выбранный APK/ZIP")

            var sourceZip = inputCopy
            var foundGameEntries = false
            ZipFile(inputCopy).use { outer ->
                foundGameEntries = outer.entries().asSequence().any {
                    !it.isDirectory && (it.name.startsWith("assets/") || it.name.startsWith("lib/"))
                }
                if (!foundGameEntries) {
                    val apkEntry = outer.entries().asSequence().firstOrNull {
                        !it.isDirectory && it.name.endsWith(".apk", ignoreCase = true)
                    } ?: error("В ZIP не найден APK и нет каталогов assets/ или lib/")
                    outer.getInputStream(apkEntry).use { source ->
                        nestedApk.outputStream().buffered().use { target -> source.copyTo(target) }
                    }
                    sourceZip = nestedApk
                }
            }

            var count = 0
            var nativeCount = 0
            var total = 0L
            ZipFile(sourceZip).use { zip ->
                val entries = zip.entries()
                while (entries.hasMoreElements()) {
                    val entry = entries.nextElement()
                    if (entry.isDirectory) continue
                    count++
                    if (count > MAX_ENTRIES) error("В APK слишком много файлов")
                    val targetRelative = when {
                        entry.name.startsWith("assets/") -> entry.name
                        entry.name.startsWith("lib/") && entry.name.endsWith(".so") -> "native/" + entry.name
                        else -> null
                    } ?: continue

                    val safe = safeRelativePath(targetRelative)
                        ?: error("Небезопасный путь в APK: ${entry.name}")
                    val target = File(staging, safe)
                    if (!target.canonicalFile.toPath().startsWith(staging.canonicalFile.toPath())) {
                        error("Путь выходит за пределы каталога ресурсов")
                    }
                    target.parentFile?.mkdirs()
                    var entryBytes = 0L
                    zip.getInputStream(entry).use { source ->
                        target.outputStream().buffered().use { output ->
                            val buffer = ByteArray(64 * 1024)
                            while (true) {
                                val read = source.read(buffer)
                                if (read < 0) break
                                entryBytes += read
                                total += read
                                if (entryBytes > MAX_ENTRY_BYTES) error("Слишком большой файл: ${entry.name}")
                                if (total > 1024L * 1024L * 1024L) error("Распакованные данные превышают 1 ГБ")
                                output.write(buffer, 0, read)
                            }
                        }
                    }
                    if (targetRelative.startsWith("native/")) nativeCount++
                    if (count % 100 == 0) onProgress("Проверено записей: $count", 0.2f)
                }
            }

            val assetRoot = File(staging, "assets")
            if (!assetRoot.isDirectory || assetRoot.listFiles().isNullOrEmpty()) {
                error("В APK не найден каталог assets/")
            }
            File(staging, ".android-apk-imported").writeText("OldestBrawl Android APK resources\\n")
            onProgress("Установка ресурсов и native-библиотек…", 0.95f)
            if (destination.exists() && !destination.renameTo(backup)) {
                error("Не удалось сохранить предыдущую установку")
            }
            if (!staging.renameTo(destination)) {
                if (backup.exists()) backup.renameTo(destination)
                error("Не удалось установить ресурсы")
            }
            backup.deleteRecursively()
            onProgress("Импорт APK завершён", 1f)
            Report(count, total, nativeCount)
        } catch (t: Throwable) {
            staging.deleteRecursively()
            if (!destination.exists() && backup.exists()) backup.renameTo(destination)
            throw t
        } finally {
            inputCopy.delete()
            nestedApk.delete()
        }
    }

    private fun safeRelativePath(path: String): String? {
        if (path.isBlank() || path.startsWith("/") || path.contains('\\')) return null
        val parts = path.split('/')
        if (parts.any { it.isBlank() || it == "." || it == ".." }) return null
        return parts.joinToString(File.separator)
    }
}
