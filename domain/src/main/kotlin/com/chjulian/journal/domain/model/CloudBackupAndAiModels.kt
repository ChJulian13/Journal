package com.chjulian.journal.domain.model

data class BackupImportSummary(
    val importedCount: Int,
    val updatedCount: Int,
    val skippedCount: Int,
    val mediaCount: Int,
)

enum class CloudBackupFrequency(
    val label: String,
    val optionLabel: String,
    val intervalDays: Long,
) {
    DAILY("Diariamente", "Diariamente", 1L),
    WEEKLY("Semanalmente", "Semanalmente", 7L),
    MONTHLY("Mensualmente", "Mensualmente", 30L),
    MANUAL_ONLY("Solo cuando toco \"Crear copia\"", "Solo cuando toco \"Crear copia\"", 0L),
    DISABLED("Desactivado", "Desactivar", 0L);

    val isAutomatic: Boolean
        get() = intervalDays > 0L
}

data class CloudBackupConfig(
    val connected: Boolean = false,
    val frequency: CloudBackupFrequency = CloudBackupFrequency.MANUAL_ONLY,
    val wifiOnly: Boolean = true,
    val hasSavedAutoPassphrase: Boolean = false,
    val lastBackupEpochMs: Long = 0L,
    val lastBackupSizeBytes: Long = 0L,
) {
    val autoBackupWifiEnabled: Boolean
        get() = frequency.isAutomatic && wifiOnly
}

sealed interface CloudBackupState {
    data object Idle : CloudBackupState
    data class Working(val message: String) : CloudBackupState
    data class Success(val message: String, val timestampEpochMs: Long) : CloudBackupState
    data class Error(val message: String) : CloudBackupState
}

enum class AutoFormatStyle(val label: String, val description: String) {
    SIMPLE("Simple", "Párrafos claros y ortografía pulida"),
    EXPRESSIVE("Expresivo", "Tono reflexivo con subtítulos suaves"),
}

enum class LocalAiModelOption(
    val displayName: String,
    val fileName: String,
    val downloadUrl: String,
    val approxSizeBytes: Long,
    val approxSizeLabel: String,
    val description: String,
) {
    QWEN_0_6B(
        displayName = "Qwen3 0.6B",
        fileName = "Qwen3-0.6B.litertlm",
        downloadUrl = "https://huggingface.co/litert-community/Qwen3-0.6B/resolve/main/Qwen3-0.6B.litertlm",
        approxSizeBytes = 600_000_000L,
        approxSizeLabel = "~600 MB",
        description = "Ligero y rápido. Recomendado para la mayoría de teléfonos.",
    ),
    GEMMA_4_E2B(
        displayName = "Gemma 4 E2B",
        fileName = "gemma-4-E2B-it.litertlm",
        downloadUrl = "https://huggingface.co/litert-community/gemma-4-E2B-it-litert-lm/resolve/main/gemma-4-E2B-it.litertlm",
        approxSizeBytes = 2_600_000_000L,
        approxSizeLabel = "~2.6 GB",
        description = "Respuestas más detalladas. Ideal para teléfonos con mayor memoria.",
    ),
}

sealed interface LocalAiModelStatus {
    data object NotInstalled : LocalAiModelStatus
    data class Downloading(
        val option: LocalAiModelOption,
        val bytesDownloaded: Long,
        val totalBytes: Long,
    ) : LocalAiModelStatus {
        val fraction: Float
            get() = if (totalBytes <= 0L) 0f else (bytesDownloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
    }

    data class Ready(
        val modelPath: String,
        val modelLabel: String,
        val option: LocalAiModelOption?,
        val fileSizeBytes: Long,
    ) : LocalAiModelStatus

    data class Error(val message: String) : LocalAiModelStatus
}

sealed interface AiGenerationState {
    data object Idle : AiGenerationState
    data class LoadingModel(val message: String = "Cargando modelo local...") : AiGenerationState
    data class Streaming(val partialText: String) : AiGenerationState
    data class Completed(val finalText: String) : AiGenerationState
    data class Error(val message: String) : AiGenerationState
}

data class WidgetSnapshot(
    val currentStreakDays: Int = 0,
    val entriesToday: Int = 0,
    val promptOfTheDay: String = "¿Cómo te sientes hoy?",
)
