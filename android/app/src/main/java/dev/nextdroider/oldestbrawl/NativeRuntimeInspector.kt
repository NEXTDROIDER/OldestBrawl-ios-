package dev.nextdroider.oldestbrawl

import android.content.Context
import android.os.Build
import java.io.File

/**
 * Reports whether the imported native engine has an ABI matching this process.
 * It intentionally does not dlopen libg.so: the game-specific JNI entry points
 * and dependent libraries must be verified before native startup is attempted.
 */
internal object NativeRuntimeInspector {
    data class Result(
        val processAbi: String,
        val availableAbis: List<String>,
        val importedAbis: List<String>,
        val enginePresent: Boolean,
        val compatibleEnginePresent: Boolean,
        val detail: String
    )

    fun inspect(context: Context): Result {
        val nativeRoot = File(context.filesDir, "game/native/lib")
        val imported = nativeRoot.listFiles()
            ?.filter { it.isDirectory }
            ?.map { it.name }
            ?.sorted()
            .orEmpty()
        val processAbi = Build.SUPPORTED_ABIS.firstOrNull().orEmpty()
        val engineFiles = imported.map { abi ->
            abi to File(nativeRoot, "$abi/libg.so")
        }.toMap()
        val enginePresent = engineFiles.values.any { it.isFile }
        val compatible = engineFiles[processAbi]?.isFile == true
        val detail = when {
            !enginePresent -> "libg.so не найден среди импортированных библиотек."
            compatible -> "Найдена libg.so для ABI процесса ($processAbi), но JNI-интерфейс и зависимости ещё не проверены."
            else -> "libg.so присутствует, но ABI не совпадает с ABI процесса ($processAbi). Нужна совместимая сборка приложения или библиотеки."
        }
        return Result(
            processAbi = processAbi,
            availableAbis = Build.SUPPORTED_ABIS.toList(),
            importedAbis = imported,
            enginePresent = enginePresent,
            compatibleEnginePresent = compatible,
            detail = detail
        )
    }
}
