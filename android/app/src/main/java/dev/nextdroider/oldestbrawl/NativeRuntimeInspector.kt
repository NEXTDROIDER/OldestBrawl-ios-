package dev.nextdroider.oldestbrawl

import android.content.Context
import android.os.Build
import java.io.File
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Performs read-only ELF header checks on imported native libraries.
 * It never loads an unverified game library into the app process.
 */
internal object NativeRuntimeInspector {
    data class ElfInfo(
        val file: String,
        val abiFolder: String,
        val elfClass: Int,
        val machine: Int,
        val machineName: String,
        val matchesFolder: Boolean,
        val size: Long
    )

    data class Result(
        val processAbi: String,
        val availableAbis: List<String>,
        val importedAbis: List<String>,
        val enginePresent: Boolean,
        val compatibleEnginePresent: Boolean,
        val libraries: List<ElfInfo>,
        val detail: String
    )

    fun inspect(context: Context): Result {
        val nativeRoot = File(context.filesDir, "game/native/lib")
        val abiDirs = nativeRoot.listFiles()?.filter { it.isDirectory }.orEmpty()
        val imported = abiDirs.map { it.name }.sorted()
        val processAbi = Build.SUPPORTED_ABIS.firstOrNull().orEmpty()
        val libraryFiles = abiDirs.flatMap { dir ->
            dir.listFiles()?.filter { it.isFile && it.extension.equals("so", true) }
                ?.map { it to dir.name }.orEmpty()
        }
        val infos = libraryFiles.mapNotNull { (file, abi) -> readElf(file, abi) }
            .sortedWith(compareBy<ElfInfo> { it.abiFolder }.thenBy { it.file })
        val engineFiles = libraryFiles.filter { it.first.name == "libg.so" }
        val enginePresent = engineFiles.isNotEmpty()
        val compatible = engineFiles.any { it.second == processAbi } &&
            infos.any { it.file == "libg.so" && it.abiFolder == processAbi && it.matchesFolder }
        val detail = when {
            !enginePresent -> "libg.so не найдена среди импортированных библиотек."
            compatible -> "Заголовок ELF libg.so соответствует ABI процесса ($processAbi). JNI-экспорты и DT_NEEDED ещё не проверены."
            engineFiles.any { it.second == processAbi } -> "libg.so найдена для $processAbi, но ELF-заголовок не прошёл проверку."
            else -> "libg.so есть, но нет проверенной библиотеки для ABI процесса ($processAbi)."
        }
        return Result(
            processAbi = processAbi,
            availableAbis = Build.SUPPORTED_ABIS.toList(),
            importedAbis = imported,
            enginePresent = enginePresent,
            compatibleEnginePresent = compatible,
            libraries = infos,
            detail = detail
        )
    }

    private fun readElf(file: File, abiFolder: String): ElfInfo? {
        return try {
            FileInputStream(file).use { input ->
                val header = ByteArray(20)
                var offset = 0
                while (offset < header.size) {
                    val count = input.read(header, offset, header.size - offset)
                    if (count <= 0) return null
                    offset += count
                }
                if (header[0] != 0x7f.toByte() || header[1] != 'E'.code.toByte() ||
                    header[2] != 'L'.code.toByte() || header[3] != 'F'.code.toByte()) return null
                val elfClass = header[4].toInt() and 0xff
                val data = header[5].toInt() and 0xff
                val order = when (data) {
                    1 -> ByteOrder.LITTLE_ENDIAN
                    2 -> ByteOrder.BIG_ENDIAN
                    else -> return null
                }
                val machine = ByteBuffer.wrap(header, 18, 2).order(order).short.toInt() and 0xffff
                val machineName = when (machine) {
                    3 -> "x86"
                    40 -> "ARM"
                    62 -> "x86_64"
                    183 -> "AArch64"
                    else -> "ELF machine $machine"
                }
                val expectedMachine = when (abiFolder) {
                    "armeabi", "armeabi-v7a" -> 40
                    "arm64-v8a" -> 183
                    "x86" -> 3
                    "x86_64" -> 62
                    else -> null
                }
                val expectedClass = if (abiFolder == "arm64-v8a" || abiFolder == "x86_64") 2 else 1
                ElfInfo(
                    file = file.name,
                    abiFolder = abiFolder,
                    elfClass = elfClass,
                    machine = machine,
                    machineName = machineName,
                    matchesFolder = expectedMachine == machine && elfClass == expectedClass,
                    size = file.length()
                )
            }
        } catch (_: Throwable) { null }
    }
}
