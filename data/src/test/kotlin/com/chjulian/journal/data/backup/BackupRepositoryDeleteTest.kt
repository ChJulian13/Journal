package com.chjulian.journal.data.backup

import android.content.Context
import com.chjulian.journal.core.config.JournalFeatureFlags
import com.chjulian.journal.core.coroutines.DispatcherProvider
import com.chjulian.journal.core.result.AppError
import com.chjulian.journal.core.result.Try
import com.chjulian.journal.core.time.Clock
import com.chjulian.journal.data.export.ZipExportGenerator
import com.chjulian.journal.data.local.CollectionDao
import com.chjulian.journal.data.local.HabitDao
import com.chjulian.journal.data.local.JournalDao
import com.chjulian.journal.data.local.ProfileDao
import com.chjulian.journal.data.local.TimeCapsuleDao
import com.chjulian.journal.data.media.LocalMediaStore
import com.chjulian.journal.data.preferences.PreferencesDataStore
import com.chjulian.journal.data.security.CloudBackupPassphraseStore
import com.chjulian.journal.domain.model.CloudBackupConfig
import com.chjulian.journal.domain.model.CloudBackupFrequency
import com.chjulian.journal.domain.repository.WidgetSyncNotifier
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class BackupRepositoryDeleteTest {

    private val testDispatcher = StandardTestDispatcher()
    private val context: Context = mockk(relaxed = true)
    private val journalDao: JournalDao = mockk(relaxed = true)
    private val profileDao: ProfileDao = mockk(relaxed = true)
    private val collectionDao: CollectionDao = mockk(relaxed = true)
    private val timeCapsuleDao: TimeCapsuleDao = mockk(relaxed = true)
    private val habitDao: HabitDao = mockk(relaxed = true)
    private val localMediaStore: LocalMediaStore = mockk(relaxed = true)
    private val zipExportGenerator: ZipExportGenerator = mockk(relaxed = true)
    private val zipBackupImporter: ZipBackupImporter = mockk(relaxed = true)
    private val googleDriveAppDataClient: GoogleDriveAppDataClient = mockk()
    private val preferencesDataStore: PreferencesDataStore = mockk(relaxed = true)
    private val passphraseStore: CloudBackupPassphraseStore = mockk(relaxed = true)
    private val cloudBackupScheduler: CloudBackupScheduler = mockk(relaxed = true)
    private val notificationHelper: BackupNotificationHelper = mockk(relaxed = true)
    private val widgetSyncNotifier: WidgetSyncNotifier = mockk(relaxed = true)
    private val clock: Clock = mockk(relaxed = true)

    private val dispatchers = object : DispatcherProvider {
        override val main: CoroutineDispatcher = testDispatcher
        override val io: CoroutineDispatcher = testDispatcher
        override val default: CoroutineDispatcher = testDispatcher
    }

    private fun createRepository(cloudBackupEnabled: Boolean = true): BackupRepositoryImpl = BackupRepositoryImpl(
        context = context,
        journalDao = journalDao,
        profileDao = profileDao,
        collectionDao = collectionDao,
        timeCapsuleDao = timeCapsuleDao,
        habitDao = habitDao,
        localMediaStore = localMediaStore,
        zipExportGenerator = zipExportGenerator,
        zipBackupImporter = zipBackupImporter,
        googleDriveAppDataClient = googleDriveAppDataClient,
        preferencesDataStore = preferencesDataStore,
        passphraseStore = passphraseStore,
        cloudBackupScheduler = cloudBackupScheduler,
        notificationHelper = notificationHelper,
        featureFlags = JournalFeatureFlags(cloudBackupEnabled = cloudBackupEnabled),
        widgetSyncNotifier = widgetSyncNotifier,
        clock = clock,
        dispatcherProvider = dispatchers,
    )

    @Test
    fun `deleteFromGoogleDrive clears config passphrase schedule and returns true when remote deleted`() =
        runTest(testDispatcher) {
            every { googleDriveAppDataClient.deleteBackup("token-123") } returns true
            val repository = createRepository()

            val result = repository.deleteFromGoogleDrive("token-123")

            assertEquals(Try.Success(true), result)
            verify(exactly = 1) { passphraseStore.clear() }
            verify(exactly = 1) { cloudBackupScheduler.cancel() }
            coVerify(exactly = 1) { preferencesDataStore.saveCloudBackupConfig(CloudBackupConfig()) }
        }

    @Test
    fun `deleteFromGoogleDrive clears config passphrase schedule and returns false when no remote file exists`() =
        runTest(testDispatcher) {
            every { googleDriveAppDataClient.deleteBackup("token-123") } returns false
            val repository = createRepository()

            val result = repository.deleteFromGoogleDrive("token-123")

            assertEquals(Try.Success(false), result)
            verify(exactly = 1) { passphraseStore.clear() }
            verify(exactly = 1) { cloudBackupScheduler.cancel() }
            coVerify(exactly = 1) { preferencesDataStore.saveCloudBackupConfig(CloudBackupConfig()) }
        }

    @Test
    fun `deleteFromGoogleDrive preserves config passphrase and schedule on Drive HTTP error`() =
        runTest(testDispatcher) {
            val securityError = AppError.Security("La sesión de Google Drive expiró.")
            every { googleDriveAppDataClient.deleteBackup("token-123") } throws DriveHttpException(securityError)
            val repository = createRepository()

            val result = repository.deleteFromGoogleDrive("token-123")

            assertTrue(result is Try.Failure)
            assertEquals(securityError, (result as Try.Failure).error)
            verify(exactly = 0) { passphraseStore.clear() }
            verify(exactly = 0) { cloudBackupScheduler.cancel() }
            coVerify(exactly = 0) { preferencesDataStore.saveCloudBackupConfig(any()) }
        }

    @Test
    fun `updateCloudBackupConfig syncs schedule for automatic frequency`() = runTest(testDispatcher) {
        every { passphraseStore.hasSaved() } returns true
        val repository = createRepository()
        val config = CloudBackupConfig(
            connected = true,
            frequency = CloudBackupFrequency.WEEKLY,
            wifiOnly = true,
        )

        val result = repository.updateCloudBackupConfig(config)

        assertEquals(Try.Success(Unit), result)
        val expected = config.copy(hasSavedAutoPassphrase = true)
        coVerify(exactly = 1) { preferencesDataStore.saveCloudBackupConfig(expected) }
        verify(exactly = 1) { cloudBackupScheduler.syncSchedule(expected) }
    }

    @Test
    fun `updateCloudBackupConfig clears passphrase and cancels schedule when disabled`() = runTest(testDispatcher) {
        val repository = createRepository()
        val config = CloudBackupConfig(
            connected = true,
            frequency = CloudBackupFrequency.DISABLED,
            wifiOnly = true,
            hasSavedAutoPassphrase = true,
        )

        val result = repository.updateCloudBackupConfig(config)

        assertEquals(Try.Success(Unit), result)
        verify(exactly = 1) { passphraseStore.clear() }
        verify(exactly = 1) { cloudBackupScheduler.cancel() }
        coVerify(exactly = 1) {
            preferencesDataStore.saveCloudBackupConfig(config.copy(hasSavedAutoPassphrase = false))
        }
    }

    @Test
    fun `backupToGoogleDriveWithSavedPassphrase returns Security error and clears stale flag when passphrase missing`() =
        runTest(testDispatcher) {
            every { passphraseStore.load() } returns null
            val staleConfig = CloudBackupConfig(
                connected = true,
                frequency = CloudBackupFrequency.DAILY,
                wifiOnly = true,
                hasSavedAutoPassphrase = true,
            )
            coEvery { preferencesDataStore.getCloudBackupConfig() } returns staleConfig
            val repository = createRepository()

            val result = repository.backupToGoogleDriveWithSavedPassphrase("token-123")

            assertTrue(result is Try.Failure)
            assertTrue((result as Try.Failure).error is AppError.Security)
            coVerify(exactly = 1) {
                preferencesDataStore.saveCloudBackupConfig(staleConfig.copy(hasSavedAutoPassphrase = false))
            }
        }
}
