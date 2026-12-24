package dev.nextdroider.oldestbrawl

import java.io.File
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder

/** Read-only binary fingerprinting; no proprietary field meanings are guessed. */
internal object AssetFormatAnalyzer {
    private const val MAX_HEADER_BYTES = 128
    private const val MAX_WORDS = 24

    fun inspectScw(file: File): String = inspectUnknownContainer(file, "SCW / SC3D")
    fun inspectSc(file: File): String = inspectUnknownContainer(file, "SC resource")

    private fun inspectUnknownContainer(file: File, label: String): String {
        RandomAccessFile(file, "r").use { raf ->
            val count = minOf(raf.length(), MAX_HEADER_BYTES.toLong()).toInt()
            val header = ByteArray(count)
            if (count > 0) raf.readFully(header)
            val hex = header.take(96).joinToString(" ") { "%02X".format(it.toInt() and 0xff) }
            val ascii = printableRuns(header)
            val words = alignedWords(header)
            return buildString {
                appendLine("$label • бинарный отпечаток")
                appendLine("Размер: ${raf.length()} байт")
                appendLine("Первые ${header.size} байт (hex):")
                appendLine(hex.ifBlank { "(пустой файл)" })
                appendLine("ASCII-последовательности:")
                appendLine(ascii.ifEmpty { "(не обнаружены)" })
                appendLine("32-битные слова LE по выровненным смещениям:")
                appendLine(words.ifEmpty { "(недостаточно данных)" })
                append("Семантика полей не определена. Это диагностический дамп, не декодированная модель.")
            }
        }
    }

    private fun printableRuns(bytes: ByteArray): String {
        val runs = ArrayList<String>()
        val current = StringBuilder()
        var start = -1
        fun flush() {
            if (current.length >= 4) runs += "0x${start.toString(16).uppercase()}: $current"
            current.setLength(0)
            start = -1
        }
        bytes.forEachIndexed { index, value ->
            val c = value.toInt() and 0xff
            if (c in 0x20..0x7e) {
                if (start < 0) start = index
                current.append(c.toChar())
            } else flush()
        }
        flush()
        return runs.take(12).joinToString("\n")
    }

    private fun alignedWords(bytes: ByteArray): String {
        if (bytes.size < 4) return ""
        val buffer = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        return (0 until minOf(MAX_WORDS, bytes.size / 4)).joinToString("\n") { index ->
            val offset = index * 4
            val value = buffer.getInt(offset)
            "0x${offset.toString(16).uppercase().padStart(4, '0')}: 0x${value.toUInt().toString(16).uppercase().padStart(8, '0')} (${value.toLong() and 0xffffffffL})"
        }
    }
}
