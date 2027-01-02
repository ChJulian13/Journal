package com.chjulian.journal.domain.repository

import com.chjulian.journal.core.result.Try
import com.chjulian.journal.domain.model.AppColorScheme
import com.chjulian.journal.domain.model.AppFontFamily
import com.chjulian.journal.domain.model.AppLanguage
import com.chjulian.journal.domain.model.AppStartDestination
import com.chjulian.journal.domain.model.AppThemeMode
import com.chjulian.journal.domain.model.AutoLockTimeout
import com.chjulian.journal.domain.model.AvatarMode
import com.chjulian.journal.domain.model.CloudBackupConfig
import com.chjulian.journal.domain.model.EntriesLayoutMode
import com.chjulian.journal.domain.model.ExportOptions
import com.chjulian.journal.domain.model.ExportProgress
import com.chjulian.journal.domain.model.MediaAttachment
import com.chjulian.journal.domain.model.MediaLayoutMode
import com.chjulian.journal.domain.model.MusicProvider
import com.chjulian.journal.domain.model.ProfileAvatarIconKey
import com.chjulian.journal.domain.model.ProfileAvatarShape
import com.chjulian.journal.domain.model.SecurityConfig
import com.chjulian.journal.domain.model.StorageBreakdown
import com.chjulian.journal.domain.model.UserGoal
import com.chjulian.journal.domain.model.UserPreferences
import com.chjulian.journal.domain.model.UserProfile
import com.chjulian.journal.domain.model.WeeklyGoalRecord
import kotlinx.coroutines.flow.Flow

interface MediaRepository {
    suspend fun importMedia(entryId: String, sourceUriString: String, displayOrder: Int): Try<MediaAttachment>
    suspend fun registerRecordedAudio(
        entryId: String,
        filePath: String,
        durationMs: Long,
        displayOrder: Int,
    ): Try<MediaAttachment>
    suspend fun importCapturedPhoto(
        entryId: String,
        tempFilePath: String,
        displayOrder: Int,
        saveToDeviceGallery: Boolean = false,
    ): Try<MediaAttachment>
    suspend fun deleteMediaFiles(relativePaths: List<String>): Try<Unit>
}

interface SecurityRepository {
    fun observeSecurityConfig(): Flow<SecurityConfig>
    suspend fun getSecurityConfig(): SecurityConfig
    suspend fun savePin(pin: String): Try<Unit>
    suspend fun verifyPin(pin: String): Try<Boolean>
    suspend fun setAppLockEnabled(enabled: Boolean): Try<Unit>
    suspend fun setBiometricEnabled(enabled: Boolean): Try<Unit>
    suspend fun setAutoLockTimeout(timeout: AutoLockTimeout): Try<Unit>
    suspend fun setFlagSecureEnabled(enabled: Boolean): Try<Unit>
    suspend fun updateFailedAttempts(failedAttempts: Int, lockoutUntilEpochMs: Long): Try<Unit>
    suspend fun clearPin(): Try<Unit>
}

interface ExportRepository {
    fun exportJournal(options: ExportOptions): Flow<ExportProgress>
}

interface PreferencesRepository {
    fun observePreferences(): Flow<UserPreferences>
    suspend fun completeOnboarding(goals: Set<UserGoal>): Try<Unit>
    suspend fun updateSelectedGoals(goals: Set<UserGoal>): Try<Unit>
    suspend fun setMediaLayoutMode(mode: MediaLayoutMode): Try<Unit>
    suspend fun setEntriesLayoutMode(mode: EntriesLayoutMode): Try<Unit>
    suspend fun setThemeMode(mode: AppThemeMode): Try<Unit>
    suspend fun setColorScheme(scheme: AppColorScheme): Try<Unit>
    suspend fun setPureBlackDark(enabled: Boolean): Try<Unit>
    suspend fun setAppFontFamily(fontFamily: AppFontFamily): Try<Unit>
    suspend fun setAppLanguage(language: AppLanguage): Try<Unit>
    suspend fun setStartDestination(destination: AppStartDestination): Try<Unit>
    suspend fun setPreferredMusicProvider(provider: MusicProvider): Try<Unit>
    suspend fun setSaveCapturedPhotosToGallery(enabled: Boolean): Try<Unit>
}

interface ProfileRepository {
    fun observeProfile(): Flow<UserProfile>
    fun observeWeeklyGoalHistory(limit: Int = 12): Flow<List<WeeklyGoalRecord>>
    suspend fun updateIdentity(
        displayName: String,
        motto: String,
        avatarMode: AvatarMode,
        avatarIconKey: ProfileAvatarIconKey,
        avatarShape: ProfileAvatarShape,
    ): Try<Unit>
    suspend fun importAvatarPhoto(sourceUriString: String): Try<String>
    suspend fun clearAvatarPhoto(): Try<Unit>
    suspend fun setWeeklyGoalDays(days: Int): Try<Unit>
    suspend fun recordWeeklyGoalSnapshots(records: List<WeeklyGoalRecord>): Try<Unit>
    suspend fun computeStorageBreakdown(): Try<StorageBreakdown>
}
