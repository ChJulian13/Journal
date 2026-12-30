package com.chjulian.journal.domain.usecase

import com.chjulian.journal.core.result.AppError
import com.chjulian.journal.core.result.Try
import com.chjulian.journal.domain.model.AiGenerationState
import com.chjulian.journal.domain.model.AutoFormatStyle
import com.chjulian.journal.domain.model.BackupImportSummary
import com.chjulian.journal.domain.model.CloudBackupConfig
import com.chjulian.journal.domain.model.LocalAiModelOption
import com.chjulian.journal.domain.model.LocalAiModelStatus
import com.chjulian.journal.domain.repository.BackupRepository
import com.chjulian.journal.domain.repository.LocalAiRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import javax.inject.Inject

class ImportLocalZipUseCase @Inject constructor(
    private val backupRepository: BackupRepository,
) {
    suspend operator fun invoke(sourceUriString: String): Try<BackupImportSummary> {
        if (sourceUriString.isBlank()) {
            return Try.Failure(AppError.Validation("No se seleccionó ningún archivo .zip."))
        }
        return backupRepository.importLocalZip(sourceUriString)
    }
}

class ObserveCloudBackupConfigUseCase @Inject constructor(
    private val backupRepository: BackupRepository,
) {
    operator fun invoke(): Flow<CloudBackupConfig> = backupRepository.observeCloudBackupConfig()
}

class UpdateCloudBackupConfigUseCase @Inject constructor(
    private val backupRepository: BackupRepository,
) {
    suspend operator fun invoke(config: CloudBackupConfig): Try<Unit> =
        backupRepository.updateCloudBackupConfig(config)
}

class BackupToDriveUseCase @Inject constructor(
    private val backupRepository: BackupRepository,
) {
    suspend operator fun invoke(accessToken: String, passphrase: String): Try<Long> {
        if (accessToken.isBlank()) {
            return Try.Failure(AppError.Security("Conecta tu cuenta de Google para respaldar."))
        }
        if (passphrase.length < MIN_PASSPHRASE_LENGTH) {
            return Try.Failure(
                AppError.Validation("La contraseña de seguridad debe tener al menos $MIN_PASSPHRASE_LENGTH caracteres."),
            )
        }
        if (passphrase.length > MAX_PASSPHRASE_LENGTH) {
            return Try.Failure(
                AppError.Validation("La contraseña de seguridad no puede superar los $MAX_PASSPHRASE_LENGTH caracteres."),
            )
        }
        return backupRepository.backupToGoogleDrive(accessToken, passphrase)
    }

    companion object {
        const val MIN_PASSPHRASE_LENGTH = 8
        const val MIN_RESTORE_PASSPHRASE_LENGTH = 6
        const val MAX_PASSPHRASE_LENGTH = 128
    }
}

class BackupToDriveWithSavedPassphraseUseCase @Inject constructor(
    private val backupRepository: BackupRepository,
) {
    suspend operator fun invoke(accessToken: String): Try<Long> {
        if (accessToken.isBlank()) {
            return Try.Failure(AppError.Security("Conecta tu cuenta de Google para respaldar."))
        }
        return backupRepository.backupToGoogleDriveWithSavedPassphrase(accessToken)
    }
}

class RestoreFromDriveUseCase @Inject constructor(
    private val backupRepository: BackupRepository,
) {
    suspend operator fun invoke(accessToken: String, passphrase: String): Try<BackupImportSummary> {
        if (accessToken.isBlank()) {
            return Try.Failure(AppError.Security("Conecta tu cuenta de Google para restaurar."))
        }
        if (passphrase.length < BackupToDriveUseCase.MIN_RESTORE_PASSPHRASE_LENGTH) {
            return Try.Failure(
                AppError.Validation(
                    "Ingresa tu contraseña de seguridad (mínimo ${BackupToDriveUseCase.MIN_RESTORE_PASSPHRASE_LENGTH} caracteres).",
                ),
            )
        }
        if (passphrase.length > BackupToDriveUseCase.MAX_PASSPHRASE_LENGTH) {
            return Try.Failure(
                AppError.Validation(
                    "La contraseña de seguridad no puede superar los ${BackupToDriveUseCase.MAX_PASSPHRASE_LENGTH} caracteres.",
                ),
            )
        }
        return backupRepository.restoreFromGoogleDrive(accessToken, passphrase)
    }
}

class DeleteCloudBackupUseCase @Inject constructor(
    private val backupRepository: BackupRepository,
) {
    suspend operator fun invoke(accessToken: String): Try<Boolean> {
        if (accessToken.isBlank()) {
            return Try.Failure(AppError.Security("Conecta tu cuenta de Google para eliminar la copia."))
        }
        return backupRepository.deleteFromGoogleDrive(accessToken)
    }
}

class ObserveLocalAiStatusUseCase @Inject constructor(
    private val localAiRepository: LocalAiRepository,
) {
    operator fun invoke(): Flow<LocalAiModelStatus> = localAiRepository.observeModelStatus()
}

class DownloadLocalAiModelUseCase @Inject constructor(
    private val localAiRepository: LocalAiRepository,
) {
    suspend operator fun invoke(option: LocalAiModelOption): Try<Unit> =
        localAiRepository.downloadModel(option)

    fun cancel() = localAiRepository.cancelDownload()
}

class ImportLocalAiModelUseCase @Inject constructor(
    private val localAiRepository: LocalAiRepository,
) {
    suspend operator fun invoke(sourceUriString: String): Try<Unit> =
        localAiRepository.importLocalModel(sourceUriString)
}

class DeleteLocalAiModelUseCase @Inject constructor(
    private val localAiRepository: LocalAiRepository,
) {
    suspend operator fun invoke(): Try<Unit> = localAiRepository.deleteModel()
}

class GenerateOfflineReflectionUseCase @Inject constructor(
    private val localAiRepository: LocalAiRepository,
) {
    operator fun invoke(entryText: String): Flow<AiGenerationState> {
        if (countWords(entryText) < MIN_WORDS_FOR_AI) {
            return flowOf(
                AiGenerationState.Error("Escribe al menos $MIN_WORDS_FOR_AI palabras para recibir una reflexión."),
            )
        }
        return localAiRepository.streamReflection(entryText)
    }

    companion object {
        const val MIN_WORDS_FOR_AI = 15
    }
}

class GenerateAutoFormatUseCase @Inject constructor(
    private val localAiRepository: LocalAiRepository,
) {
    operator fun invoke(entryText: String, style: AutoFormatStyle): Flow<AiGenerationState> {
        if (countWords(entryText) < GenerateOfflineReflectionUseCase.MIN_WORDS_FOR_AI) {
            return flowOf(
                AiGenerationState.Error(
                    "Escribe al menos ${GenerateOfflineReflectionUseCase.MIN_WORDS_FOR_AI} palabras para auto-formatear.",
                ),
            )
        }
        return localAiRepository.streamAutoFormat(entryText, style)
    }
}

class CancelLocalAiUseCase @Inject constructor(
    private val localAiRepository: LocalAiRepository,
) {
    operator fun invoke() = localAiRepository.cancelGeneration()
    fun release() = localAiRepository.releaseEngine()
}

private fun countWords(text: String): Int =
    text.trim().split(Regex("\\s+")).count { it.isNotBlank() }
