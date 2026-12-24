package dev.nextdroider.oldestbrawl

import android.content.Context
import java.io.File
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Locale

internal data class GameResource(val file: File, val relativePath: String) {
    val name: String get() = file.name
    val extension: String get() = file.extension.lowercase(Locale.ROOT)
    val size: Long get() = file.length()
}

internal data class ResourceAudit(
    val totalFiles: Int,
    val totalBytes: Long,
    val countsByExtension: Map<String, Int>,
    val requiredDirectories: Map<String, Int>,
    val missingDirectories: List<String>,
    val scwFiles: Int,
    val csvFiles: Int,
    val pvrFiles: Int
)

internal object ResourceCatalog {
    private val supported = setOf("scw","sc","pvr","csv","png","jpg","jpeg","webp","wav","m4a","mp3","ogg","fnt","otf","ttf","fsh","vsh","json","xml","bin")

    fun isInstalled(context: Context): Boolean {
        val root = File(context.filesDir, "game")
        return root.isDirectory && File(root, ".android-apk-imported").isFile
    }

    fun scan(context: Context): List<GameResource> {
        val root = File(context.filesDir, "game")
        if (!root.isDirectory) return emptyList()
        val result = ArrayList<GameResource>()
        val stack = ArrayDeque<File>()
        stack.add(root)
        while (stack.isNotEmpty() && result.size < 20000) {
            val dir = stack.removeLast()
            dir.listFiles()?.forEach { child ->
                if (child.isDirectory) stack.add(child)
                else if (child.isFile && child.extension.lowercase(Locale.ROOT) in supported) {
                    result.add(GameResource(child, child.relativeTo(root).invariantSeparatorsPath))
                }
            }
        }
        return result.sortedBy { it.relativePath.lowercase(Locale.ROOT) }
    }

    fun audit(context: Context): ResourceAudit {
        val root = File(context.filesDir, "game/assets")
        val files = scan(context).filter { it.relativePath.startsWith("assets/") }
        val counts = files.groupingBy { it.extension.ifBlank { "(без расширения)" } }.eachCount().toSortedMap()
        val required = listOf("sc3d", "csv_logic", "sc").associateWith { name ->
            val dir = File(root, name)
            if (dir.isDirectory) dir.walkTopDown().count { it.isFile } else 0
        }
        return ResourceAudit(
            totalFiles = files.size,
            totalBytes = files.sumOf { it.size },
            countsByExtension = counts,
            requiredDirectories = required,
            missingDirectories = required.filterValues { it == 0 }.keys.toList(),
            scwFiles = counts["scw"] ?: 0,
            csvFiles = counts["csv"] ?: 0,
            pvrFiles = counts["pvr"] ?: 0
        )
    }

    fun inspect(file: File): String {
        return try {
            RandomAccessFile(file, "r").use { raf ->
                val n = minOf(64L, raf.length()).toInt()
                val bytes = ByteArray(n)
                raf.readFully(bytes)
                val hex = bytes.take(32).joinToString(" ") { "%02X".format(it) }
                when (file.extension.lowercase(Locale.ROOT)) {
                    "scw" -> {
                        val ascii = bytes.take(4).map { it.toInt().toChar() }.joinToString("")
                        "SCW header: ${ascii.ifBlank { "нет ASCII-сигнатуры" }}\nHex: $hex\nРазмер: ${raf.length()} байт. Формат геометрии пока не декодируется."
                    }
                    "sc" -> "SC binary resource\nHex: $hex\nРазмер: ${raf.length()} байт. Структура контейнера пока не подтверждена."
                    "pvr" -> inspectPvr(raf, bytes, hex)
                    "csv" -> {
                        raf.seek(0)
                        val line = ByteArray(minOf(512L, raf.length()).toInt())
                        raf.readFully(line)
                        "CSV preview:\n" + line.toString(Charsets.UTF_8).take(500)
                    }
                    "fsh", "vsh" -> "Shader source/header\nHex: $hex"
                    else -> "Header: $hex"
                }
            }
        } catch (t: Throwable) { "Не удалось прочитать: ${t.message}" }
    }

    private fun inspectPvr(raf: RandomAccessFile, bytes: ByteArray, hex: String): String {
        if (bytes.size >= 52) {
            val b = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
            val magic = b.int
            if (magic == 0x03525650) {
                b.int // flags
                val pixelLow = b.int
                val pixelHigh = b.int
                val colourSpace = b.int
                val channelType = b.int
                val height = b.int
                val width = b.int
                val depth = b.int
                val surfaces = b.int
                val faces = b.int
                val mipmaps = b.int
                val metadata = b.int
                return "PVR v3\nРазмер: ${width}×${height}×${depth}\nPixel format: 0x${pixelHigh.toUInt().toString(16)}${pixelLow.toUInt().toString(16).padStart(8,'0')}\nColour space: $colourSpace • Channel type: $channelType\nSurfaces: $surfaces • Faces: $faces • Mipmaps: $mipmaps • Metadata: $metadata bytes\nФайл: ${raf.length()} байт\nHex: $hex"
            }
        }
        return "PVR container (старый/неизвестный вариант заголовка)\nФайл: ${raf.length()} байт\nHex: $hex"
    }
}
