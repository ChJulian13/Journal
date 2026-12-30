package com.chjulian.journal.data.backup

import android.content.Context
import android.net.Uri
import com.chjulian.journal.core.config.JournalFeatureFlags
import com.chjulian.journal.core.coroutines.DispatcherProvider
import com.chjulian.journal.core.result.AppError
import com.chjulian.journal.core.result.Try
import com.chjulian.journal.core.result.tryCatching
import com.chjulian.journal.core.time.Clock
import com.chjulian.journal.data.export.ZipExportGenerator
import com.chjulian.journal.data.export.buildExportManifestPreferences
import com.chjulian.journal.data.export.buildExportManifestProfile
import com.chjulian.journal.data.export.buildMemoriesAndHabitsExportData
import com.chjulian.journal.data.local.CollectionDao
import com.chjulian.journal.data.local.HabitDao
import com.chjulian.journal.data.local.JournalDao
import com.chjulian.journal.data.local.ProfileDao
import com.chjulian.journal.data.local.TimeCapsuleDao
import com.chjulian.journal.data.mapper.toDomain
import com.chjulian.journal.data.media.LocalMediaStore
import com.chjulian.journal.data.preferences.PreferencesDataStore
import com.chjulian.journal.data.reminder.toDto
import com.chjulian.journal.data.security.CloudBackupPassphraseStore
import com.chjulian.journal.domain.model.BackupImportSummary
import com.chjulian.journal.domain.model.CloudBackupConfig
import com.chjulian.journal.domain.model.CloudBackupFrequency
import com.chjulian.journal.domain.repository.BackupRepository
import com.chjulian.journal.domain.repository.WidgetSyncNotifier
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.ByteArrayInputStream
import java.io.File
import java.io.FileOutputStream
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BackupRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val journalDao: JournalDao,
    private val profileDao: ProfileDao,
    private val collectionDao: CollectionDao,
    private val timeCapsuleDao: TimeCapsuleDao,
    private val habitDao: HabitDao,
    private val localMediaStore: LocalMediaStore,
    private val zipExportGenerator: ZipExportGenerator,
    private val zipBackupImporter: ZipBackupImporter,
    private val googleDriveAppDataClient: GoogleDriveAppDataClient,
    private val preferencesDataStore: PreferencesDataStore,
    private val passphraseStore: CloudBackupPassphraseStore,
    private val cloudBackupScheduler: CloudBackupScheduler,
    private val notificationHelper: BackupNotificationHelper,
    private val featureFlags: JournalFeatureFlags,
    private val widgetSyncNotifier: WidgetSyncNotifier,
    private val clock: Clock,
    private val dispatcherProvider: DispatcherProvider,
) : BackupRepository {

    override fun observeCloudBackupConfig(): Flow<CloudBackupConfig> =
        preferencesDataStore.cloudBackupConfigFlow

    override suspend fun updateCloudBackupConfig(config: CloudBackupConfig): Try<Unit> =
        withContext(dispatcherProvider.io) {
            tryCatching(errorMapper = { AppError.Storage("No se pudo guardar la configuración de copia en la nube.") }) {
                if (!featureFlags.cloudBackupEnabled) {
                    cloudBackupScheduler.cancel()
                    preferencesDataStore.saveCloudBackupConfig(
                        CloudBackupConfig(frequency = CloudBackupFrequency.DISABLED),
                    )
                    return@tryCatching
                }

                if (config.frequency == CloudBackupFrequency.DISABLED) {
                    passphraseStore.clear()
                    val disabled = config.copy(hasSavedAutoPassphrase = false)
                    preferencesDataStore.saveCloudBackupConfig(disabled)
                    cloudBackupScheduler.cancel()
                } else {
                    val normalized = config.copy(hasSavedAutoPassphrase = passphraseStore.hasSaved())
                    preferencesDataStore.saveCloudBackupConfig(normalized)
                    cloudBackupScheduler.syncSchedule(normalized)
                }
            }
        }

    override suspend fun importLocalZip(sourceUriString: String): Try<BackupImportSummary> =
        withContext(dispatcherProvider.io) {
            tryCatching(errorMapper = ::mapBackupError) {
                val uri = Uri.parse(sourceUriString)
                val inputStream = context.contentResolver.openInputStream(uri)
                    ?: error("No se pudo abrir el archivo de respaldo seleccionado.")
                val mediaRootDir = File(context.filesDir, LocalMediaStore.MEDIA_ROOT_DIR)
                val summary = inputStream.use { stream ->
                    zipBackupImporter.importFromStream(
                        inputStream = stream,
                        mediaRootDir = mediaRootDir,
                    )
                }
                if (summary.importedCount > 0 || summary.updatedCount > 0) {
                    runCatching { widgetSyncNotifier.notifyEntriesChanged() }
                }
                summary
            }
        }

    override suspend fun backupToGoogleDrive(
        accessToken: String,
        passphrase: String,
    ): Try<Long> = withContext(dispatcherProvider.io) {
        tryCatching(errorMapper = ::mapBackupError) {
            require(passphrase.isNotBlank()) { "Debes introducir una contraseña para cifrar la copia." }
            val nowMs = clock.nowEpochMillis()
            val tempZipFile = File.createTempFile("journal_drive_backup_", ".zip", context.cacheDir)
            var backupCompleted = false
            try {
                notificationHelper.showProgress(
                    title = "Copia de seguridad",
                    message = "Preparando tus entradas y archivos…",
                    progress = 15,
                    max = 100,
                    indeterminate = false,
                )
                val entries = journalDao.getEntriesForExport(includeTrash = true).map { it.toDomain() }
                val exportProfile = buildExportManifestProfile(profileDao, preferencesDataStore)
                val profilePhotoPath = profileDao.getProfile()?.avatarPhotoRelativePath
                val exportPreferences = buildExportManifestPreferences(preferencesDataStore)
                val exportReminders = preferencesDataStore.reminderConfigFlow.first().toDto()
                val memoriesAndHabits = buildMemoriesAndHabitsExportData(
                    collectionDao = collectionDao,
                    timeCapsuleDao = timeCapsuleDao,
                    habitDao = habitDao,
                    exportedEntryIds = entries.map { it.id }.toSet(),
                )
                FileOutputStream(tempZipFile).use { output ->
                    zipExportGenerator.writeExport(
                        entries = entries,
                        includeMedia = true,
                        exportedAtEpochMs = nowMs,
                        outputStream = output,
                        mediaFileResolver = { relativePath ->
                            runCatching { localMediaStore.resolveMediaFile(relativePath) }.getOrNull()
                        },
                        profile = exportProfile,
                        memoriesAndHabits = memoriesAndHabits,
                        avatarPhotoRelativePath = profilePhotoPath,
                        preferences = exportPreferences,
                        reminders = exportReminders,
                    )
                }

                notificationHelper.showProgress(
                    title = "Copia de seguridad",
                    message = "Protegiendo tu copia…",
                    progress = 55,
                    max = 100,
                    indeterminate = false,
                )
                val encryptedBytes = BackupCrypto.encrypt(
                    plaintext = tempZipFile.readBytes(),
                    passphrase = passphrase,
                )

                notificationHelper.showProgress(
                    title = "Copia de seguridad",
                    message = "Subiendo copia a Google Drive…",
                    progress = 80,
                    max = 100,
                    indeterminate = false,
                )
                val uploadedSizeBytes = googleDriveAppDataClient.uploadBackup(
                    accessToken = accessToken,
                    encryptedBytes = encryptedBytes,
                )

                runCatching { passphraseStore.save(passphrase) }
                val currentConfig = preferencesDataStore.getCloudBackupConfig()
                val updatedConfig = currentConfig.copy(
                    connected = true,
                    hasSavedAutoPassphrase = passphraseStore.hasSaved(),
                    lastBackupEpochMs = nowMs,
                    lastBackupSizeBytes = uploadedSizeBytes,
                )
                preferencesDataStore.saveCloudBackupConfig(updatedConfig)
                if (featureFlags.cloudBackupEnabled) {
                    cloudBackupScheduler.syncSchedule(updatedConfig)
                }
                backupCompleted = true
                notificationHelper.showCompleted("Tu diario se respaldó en Google Drive.")
                nowMs
            } finally {
                if (!backupCompleted) {
                    notificationHelper.cancelProgress()
                }
                if (tempZipFile.exists()) {
                    tempZipFile.delete()
                }
            }
        }
    }

    override suspend fun backupToGoogleDriveWithSavedPassphrase(
        accessToken: String,
    ): Try<Long> {
        val savedPassphrase = withContext(dispatcherProvider.io) { passphraseStore.load() }
        if (savedPassphrase.isNullOrBlank()) {
            withContext(dispatcherProvider.io) {
                val current = preferencesDataStore.getCloudBackupConfig()
                if (current.hasSavedAutoPassphrase) {
                    preferencesDataStore.saveCloudBackupConfig(
                        current.copy(hasSavedAutoPassphrase = false),
                    )
                }
            }
            return Try.Failure(
                AppError.Security(
                    "No se encontró tu contraseña guardada en este teléfono. Crea una nueva para continuar.",
                ),
            )
        }
        return backupToGoogleDrive(accessToken, savedPassphrase)
    }

    override suspend fun restoreFromGoogleDrive(
        accessToken: String,
        passphrase: String,
    ): Try<BackupImportSummary> = withContext(dispatcherProvider.io) {
        tryCatching(errorMapper = ::mapBackupError) {
            require(passphrase.isNotBlank()) { "Debes introducir la contraseña de la copia de seguridad." }
            val encryptedBytes = googleDriveAppDataClient.downloadBackup(accessToken)
            val decryptedZipBytes = BackupCrypto.decrypt(encryptedBytes, passphrase)
            val mediaRootDir = File(context.filesDir, LocalMediaStore.MEDIA_ROOT_DIR)
            val summary = ByteArrayInputStream(decryptedZipBytes).use { stream ->
                zipBackupImporter.importFromStream(
                    inputStream = stream,
                    mediaRootDir = mediaRootDir,
                )
            }
            runCatching { passphraseStore.save(passphrase) }
            val currentConfig = preferencesDataStore.getCloudBackupConfig()
            val updatedConfig = currentConfig.copy(
                connected = true,
                hasSavedAutoPassphrase = passphraseStore.hasSaved(),
            )
            preferencesDataStore.saveCloudBackupConfig(updatedConfig)
            if (featureFlags.cloudBackupEnabled) {
                cloudBackupScheduler.syncSchedule(updatedConfig)
            }
            if (summary.importedCount > 0 || summary.updatedCount > 0) {
                runCatching { widgetSyncNotifier.notifyEntriesChanged() }
            }
            summary
        }
    }

    override suspend fun deleteFromGoogleDrive(
        accessToken: String,
    ): Try<Boolean> = withContext(dispatcherProvider.io) {
        tryCatching(errorMapper = ::mapBackupError) {
            val deletedRemote = googleDriveAppDataClient.deleteBackup(accessToken)
            passphraseStore.clear()
            cloudBackupScheduler.cancel()
            preferencesDataStore.saveCloudBackupConfig(CloudBackupConfig())
            deletedRemote
        }
    }

    private fun mapBackupError(throwable: Throwable): AppError = when (throwable) {
        is DriveHttpException -> throwable.appError
        is BackupCryptoException -> AppError.Security(
            throwable.message ?: "No se pudo descifrar la copia de seguridad.",
        )

        is SecurityException -> AppError.Security(
            throwable.message ?: "Archivo de respaldo no seguro.",
        )

        is IllegalArgumentException -> AppError.Validation(
            throwable.message ?: "Datos inválidos para la copia de seguridad.",
        )

        else -> AppError.Export(
            throwable.message ?: "No se pudo completar la operación de respaldo.",
        )
    }
}
