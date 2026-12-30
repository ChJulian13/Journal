package com.chjulian.journal.domain.usecase

import com.chjulian.journal.core.result.AppError
import com.chjulian.journal.core.result.Try
import com.chjulian.journal.domain.model.AiGenerationState
import com.chjulian.journal.domain.model.AutoFormatStyle
import com.chjulian.journal.domain.model.BackupImportSummary
import com.chjulian.journal.domain.repository.BackupRepository
import com.chjulian.journal.domain.repository.LocalAiRepository
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class Mvp3UseCasesTest {

    @Test
    fun `BackupToDriveUseCase validates token and passphrase length`() = runTest {
        val repo = mockk<BackupRepository>(relaxed = true)
        val useCase = BackupToDriveUseCase(repo)

        val missingToken = useCase("", "secret123")
        assertTrue(missingToken is Try.Failure)
        assertTrue((missingToken as Try.Failure).error is AppError.Security)

        val shortPass = useCase("tok", "1234567")
        assertTrue(shortPass is Try.Failure)
        assertTrue((shortPass as Try.Failure).error is AppError.Validation)

        val tooLongPass = useCase("tok", "a".repeat(BackupToDriveUseCase.MAX_PASSPHRASE_LENGTH + 1))
        assertTrue(tooLongPass is Try.Failure)
        assertTrue((tooLongPass as Try.Failure).error is AppError.Validation)

        coEvery { repo.backupToGoogleDrive("tok", "secret123") } returns Try.Success(42L)
        assertEquals(Try.Success(42L), useCase("tok", "secret123"))
    }

    @Test
    fun `BackupToDriveWithSavedPassphraseUseCase validates token and delegates backup`() = runTest {
        val repo = mockk<BackupRepository>()
        val useCase = BackupToDriveWithSavedPassphraseUseCase(repo)

        val missingToken = useCase(" ")
        assertTrue(missingToken is Try.Failure)
        assertTrue((missingToken as Try.Failure).error is AppError.Security)

        coEvery { repo.backupToGoogleDriveWithSavedPassphrase("tok") } returns Try.Success(99L)
        assertEquals(Try.Success(99L), useCase("tok"))
    }

    @Test
    fun `RestoreFromDriveUseCase validates token and passphrase bounds`() = runTest {
        val repo = mockk<BackupRepository>(relaxed = true)
        val useCase = RestoreFromDriveUseCase(repo)
        val summary = BackupImportSummary(importedCount = 2, updatedCount = 0, skippedCount = 0, mediaCount = 1)

        val missingToken = useCase("", "123456")
        assertTrue(missingToken is Try.Failure)
        assertTrue((missingToken as Try.Failure).error is AppError.Security)

        val shortPass = useCase("tok", "12345")
        assertTrue(shortPass is Try.Failure)
        assertTrue((shortPass as Try.Failure).error is AppError.Validation)

        val tooLongPass = useCase("tok", "a".repeat(BackupToDriveUseCase.MAX_PASSPHRASE_LENGTH + 1))
        assertTrue(tooLongPass is Try.Failure)
        assertTrue((tooLongPass as Try.Failure).error is AppError.Validation)

        coEvery { repo.restoreFromGoogleDrive("tok", "123456") } returns Try.Success(summary)
        assertEquals(Try.Success(summary), useCase("tok", "123456"))
    }

    @Test
    fun `DeleteCloudBackupUseCase validates token and delegates deletion`() = runTest {
        val repo = mockk<BackupRepository>()
        val useCase = DeleteCloudBackupUseCase(repo)

        val missingToken = useCase("  ")
        assertTrue(missingToken is Try.Failure)
        assertTrue((missingToken as Try.Failure).error is AppError.Security)

        coEvery { repo.deleteFromGoogleDrive("tok") } returns Try.Success(true)
        assertEquals(Try.Success(true), useCase("tok"))
    }

    @Test
    fun `ImportLocalZipUseCase rejects blank uri and delegates valid uri`() = runTest {
        val repo = mockk<BackupRepository>()
        val summary = BackupImportSummary(importedCount = 3, updatedCount = 1, skippedCount = 0, mediaCount = 2)
        coEvery { repo.importLocalZip("content://zip") } returns Try.Success(summary)

        val useCase = ImportLocalZipUseCase(repo)
        assertTrue(useCase("") is Try.Failure)
        assertEquals(Try.Success(summary), useCase("content://zip"))
    }

    @Test
    fun `GenerateOfflineReflectionUseCase requires at least 15 words`() = runTest {
        val repo = mockk<LocalAiRepository>(relaxed = true)
        val useCase = GenerateOfflineReflectionUseCase(repo)

        val tooShort = useCase("hola mundo esto es muy corto").first()
        assertTrue(tooShort is AiGenerationState.Error)

        val longText = (1..16).joinToString(" ") { "palabra$it" }
        every { repo.streamReflection(longText) } returns flowOf(AiGenerationState.Completed("¿Qué sentiste?"))

        val result = useCase(longText).first()
        assertEquals(AiGenerationState.Completed("¿Qué sentiste?"), result)
    }

    @Test
    fun `GenerateAutoFormatUseCase delegates when text has 15+ words`() = runTest {
        val repo = mockk<LocalAiRepository>()
        val longText = (1..15).joinToString(" ") { "texto$it" }
        every {
            repo.streamAutoFormat(longText, AutoFormatStyle.SIMPLE)
        } returns flowOf(AiGenerationState.Completed("Texto formateado."))

        val result = GenerateAutoFormatUseCase(repo)(longText, AutoFormatStyle.SIMPLE).first()
        assertEquals(AiGenerationState.Completed("Texto formateado."), result)
    }
}
