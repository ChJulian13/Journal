package com.chjulian.journal.domain.repository

import com.chjulian.journal.core.result.Try
import com.chjulian.journal.domain.model.AiGenerationState
import com.chjulian.journal.domain.model.AutoFormatStyle
import com.chjulian.journal.domain.model.BackupImportSummary
import com.chjulian.journal.domain.model.CloudBackupConfig
import com.chjulian.journal.domain.model.LocalAiModelOption
import com.chjulian.journal.domain.model.LocalAiModelStatus
import kotlinx.coroutines.flow.Flow

interface BackupRepository {
    fun observeCloudBackupConfig(): Flow<CloudBackupConfig>
    suspend fun updateCloudBackupConfig(config: CloudBackupConfig): Try<Unit>
    suspend fun importLocalZip(sourceUriString: String): Try<BackupImportSummary>
    suspend fun backupToGoogleDrive(accessToken: String, passphrase: String): Try<Long>
    suspend fun backupToGoogleDriveWithSavedPassphrase(accessToken: String): Try<Long>
    suspend fun restoreFromGoogleDrive(accessToken: String, passphrase: String): Try<BackupImportSummary>
    suspend fun deleteFromGoogleDrive(accessToken: String): Try<Boolean>
}

interface LocalAiRepository {
    fun observeModelStatus(): Flow<LocalAiModelStatus>
    suspend fun downloadModel(option: LocalAiModelOption): Try<Unit>
    fun cancelDownload()
    suspend fun importLocalModel(sourceUriString: String): Try<Unit>
    suspend fun deleteModel(): Try<Unit>
    fun streamReflection(entryText: String): Flow<AiGenerationState>
    fun streamAutoFormat(entryText: String, style: AutoFormatStyle): Flow<AiGenerationState>
    fun cancelGeneration()
    fun releaseEngine()
}

interface WidgetSyncNotifier {
    suspend fun notifyEntriesChanged()
    suspend fun notifyHabitsChanged()
}
