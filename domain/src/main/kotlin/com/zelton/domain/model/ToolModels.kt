package com.zelton.domain.model

enum class ToolCategory(
    val id: String,
    val displayName: String,
    val subtitle: String,
    val order: Int
) {
    IMAGE("image", "Image", "Compress, convert, resize, filter & inspect images", 1),
    PDF("pdf", "PDF", "Merge, split, rotate, extract & convert PDFs", 2),
    DEVELOPER("developer", "Developer", "Formatters, encoders, regex, hashes & generators", 3),
    TEXT("text", "Text", "Word count, cleanup, markdown, diff & extractors", 4),
    DATA("data", "Data", "CSV, JSON, SQL & tabular transforms", 5),
    AUDIO("audio", "Audio", "Trim, convert, waveform, speed & metadata", 6),
    VIDEO("video", "Video", "Compress, trim, thumbnails & GIF tools", 7),
    UTILITIES("utilities", "Utilities", "Calculators, converters, timers & QR scanner", 8),
    FILES("files", "Files", "ZIP archives, file inspector & checksums", 9)
}

enum class ToolInputType {
    TEXT,
    IMAGE,
    MULTI_IMAGE,
    PDF,
    MULTI_PDF,
    AUDIO,
    VIDEO,
    FILE,
    NONE
}

enum class ToolOutputType {
    TEXT,
    IMAGE,
    MULTI_IMAGE,
    PDF,
    AUDIO,
    VIDEO,
    FILE,
    STATS,
    NONE
}

sealed interface ToolOption {
    val key: String
    val label: String

    data class SelectOption(
        override val key: String,
        override val label: String,
        val choices: List<String>,
        val defaultValue: String
    ) : ToolOption

    data class ToggleOption(
        override val key: String,
        override val label: String,
        val defaultValue: Boolean
    ) : ToolOption

    data class SliderOption(
        override val key: String,
        override val label: String,
        val min: Float,
        val max: Float,
        val step: Float = 1f,
        val defaultValue: Float,
        val unit: String = ""
    ) : ToolOption

    data class TextOption(
        override val key: String,
        override val label: String,
        val placeholder: String = "",
        val defaultValue: String = "",
        val multiline: Boolean = false
    ) : ToolOption
}

data class ToolDefinition(
    val id: String,
    val name: String,
    val shortDescription: String,
    val category: ToolCategory,
    val tags: List<String> = emptyList(),
    val inputType: ToolInputType,
    val outputType: ToolOutputType,
    val supportsLivePreview: Boolean = false,
    val requiresNetwork: Boolean = false,
    val popularRank: Int = 100,
    val addedOrder: Int = 1,
    val supportedExtensions: List<String> = emptyList(),
    val sampleInput: String? = null,
    val options: List<ToolOption> = emptyList(),
    val actionLabel: String = "Process",
    val specialUiKey: String? = null
)

data class StatItem(
    val label: String,
    val value: String
)

data class GeneratedFile(
    val filePath: String,
    val displayName: String,
    val mimeType: String,
    val sizeBytes: Long,
    val relativePath: String? = null
)

data class ToolExecutionRequest(
    val textInput: String = "",
    val inputUris: List<String> = emptyList(),
    val options: Map<String, String> = emptyMap()
) {
    fun optionString(key: String, default: String): String = options[key] ?: default
    fun optionBoolean(key: String, default: Boolean): Boolean =
        options[key]?.toBooleanStrictOrNull() ?: default
    fun optionInt(key: String, default: Int): Int =
        options[key]?.toFloatOrNull()?.toInt() ?: default
    fun optionFloat(key: String, default: Float): Float =
        options[key]?.toFloatOrNull() ?: default
}

sealed interface ToolExecutionResult {
    data class TextOutput(
        val text: String,
        val extension: String = "txt",
        val mimeType: String = "text/plain",
        val stats: List<StatItem> = emptyList(),
        val secondaryPreview: String? = null
    ) : ToolExecutionResult

    data class FileOutput(
        val files: List<GeneratedFile>,
        val stats: List<StatItem> = emptyList(),
        val message: String = ""
    ) : ToolExecutionResult

    data class Error(
        val message: String,
        val line: Int? = null,
        val column: Int? = null
    ) : ToolExecutionResult
}

interface ZeltonTool {
    val definition: ToolDefinition
    suspend fun execute(
        request: ToolExecutionRequest,
        onProgress: (Float, String) -> Unit = { _, _ -> }
    ): ToolExecutionResult
}

enum class ToolSortOption(val label: String) {
    POPULAR("Popular"),
    ALPHABETICAL("A–Z"),
    RECENTLY_ADDED("Recently added"),
    RECENTLY_USED("Recently used")
}

enum class ThemeMode(val label: String) {
    DARK("Dark"),
    LIGHT("Light"),
    SYSTEM("System")
}

data class HistoryRecord(
    val id: Long = 0,
    val toolId: String,
    val toolName: String,
    val summary: String,
    val timestampMillis: Long
)

data class RecentFileRecord(
    val uri: String,
    val displayName: String,
    val mimeType: String,
    val sizeBytes: Long,
    val lastOpenedMillis: Long
)
