package com.chjulian.journal.data.repository

import android.content.Context
import com.chjulian.journal.core.coroutines.DispatcherProvider
import com.chjulian.journal.core.result.AppError
import com.chjulian.journal.core.result.Try
import com.chjulian.journal.core.result.tryCatching
import com.chjulian.journal.core.time.Clock
import com.chjulian.journal.data.i18n.LocalizedContextHelper
import com.chjulian.journal.data.local.ProfileDao
import com.chjulian.journal.data.local.UserProfileEntity
import com.chjulian.journal.data.mapper.toDomain
import com.chjulian.journal.data.mapper.toEntity
import com.chjulian.journal.data.media.LocalMediaStore
import com.chjulian.journal.domain.model.AvatarMode
import com.chjulian.journal.domain.model.ProfileAvatarIconKey
import com.chjulian.journal.domain.model.ProfileAvatarShape
import com.chjulian.journal.domain.model.StorageBreakdown
import com.chjulian.journal.domain.model.UserProfile
import com.chjulian.journal.domain.model.WeeklyGoalRecord
import com.chjulian.journal.domain.repository.ProfileRepository
import com.chjulian.journal.resources.R as StringsR
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ProfileRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val profileDao: ProfileDao,
    private val localMediaStore: LocalMediaStore,
    private val clock: Clock,
    private val dispatcherProvider: DispatcherProvider,
) : ProfileRepository {

    private fun localized(): Context = LocalizedContextHelper.wrap(context)

    override fun observeProfile(): Flow<UserProfile> =
        profileDao.observeProfile()
            .map { entity -> entity?.toDomain() ?: UserProfile() }
            .flowOn(dispatcherProvider.io)

    override fun observeWeeklyGoalHistory(limit: Int): Flow<List<WeeklyGoalRecord>> =
        profileDao.observeWeeklyGoalHistory(limit.coerceAtLeast(1))
            .map { list -> list.map { it.toDomain() } }
            .flowOn(dispatcherProvider.io)

    override suspend fun updateIdentity(
        displayName: String,
        motto: String,
        avatarMode: AvatarMode,
        avatarIconKey: ProfileAvatarIconKey,
        avatarShape: ProfileAvatarShape,
    ): Try<Unit> = withContext(dispatcherProvider.io) {
        tryCatching(errorMapper = { AppError.Storage(localized().getString(StringsR.string.data_profile_err_update)) }) {
            val existing = profileDao.getProfile() ?: UserProfileEntity()
            profileDao.upsertProfile(
                existing.copy(
                    id = UserProfileEntity.DEFAULT_ID,
                    displayName = displayName.trim(),
                    motto = motto.trim(),
                    avatarMode = avatarMode.name,
                    avatarIconKey = avatarIconKey.name,
                    avatarShape = avatarShape.name,
                    updatedAtEpochMs = clock.nowEpochMillis(),
                ),
            )
        }
    }

    override suspend fun importAvatarPhoto(sourceUriString: String): Try<String> =
        withContext(dispatcherProvider.io) {
            tryCatching(errorMapper = { AppError.Storage(localized().getString(StringsR.string.data_profile_err_import_photo)) }) {
                val newRelativePath = localMediaStore.importAvatarPhoto(sourceUriString)
                val existing = profileDao.getProfile() ?: UserProfileEntity()
                val previousPath = existing.avatarPhotoRelativePath
                profileDao.upsertProfile(
                    existing.copy(
                        id = UserProfileEntity.DEFAULT_ID,
                        avatarMode = AvatarMode.PHOTO.name,
                        avatarPhotoRelativePath = newRelativePath,
                        updatedAtEpochMs = clock.nowEpochMillis(),
                    ),
                )
                if (!previousPath.isNullOrBlank() && previousPath != newRelativePath) {
                    runCatching { localMediaStore.deleteMediaFiles(listOf(previousPath)) }
                }
                newRelativePath
            }
        }

    override suspend fun clearAvatarPhoto(): Try<Unit> = withContext(dispatcherProvider.io) {
        tryCatching(errorMapper = { AppError.Storage(localized().getString(StringsR.string.data_profile_err_delete_photo)) }) {
            val existing = profileDao.getProfile() ?: return@tryCatching
            val previousPath = existing.avatarPhotoRelativePath
            if (!previousPath.isNullOrBlank()) {
                runCatching { localMediaStore.deleteMediaFiles(listOf(previousPath)) }
            }
            val nextMode = if (existing.avatarMode == AvatarMode.PHOTO.name) {
                AvatarMode.INITIALS.name
            } else {
                existing.avatarMode
            }
            profileDao.upsertProfile(
                existing.copy(
                    id = UserProfileEntity.DEFAULT_ID,
                    avatarMode = nextMode,
                    avatarPhotoRelativePath = null,
                    updatedAtEpochMs = clock.nowEpochMillis(),
                ),
            )
        }
    }

    override suspend fun setWeeklyGoalDays(days: Int): Try<Unit> =
        withContext(dispatcherProvider.io) {
            tryCatching(errorMapper = { AppError.Storage(localized().getString(StringsR.string.data_profile_err_weekly_goal)) }) {
                val existing = profileDao.getProfile() ?: UserProfileEntity()
                profileDao.upsertProfile(
                    existing.copy(
                        id = UserProfileEntity.DEFAULT_ID,
                        weeklyGoalDays = days.coerceIn(1, 7),
                        updatedAtEpochMs = clock.nowEpochMillis(),
                    ),
                )
            }
        }

    override suspend fun recordWeeklyGoalSnapshots(records: List<WeeklyGoalRecord>): Try<Unit> =
        withContext(dispatcherProvider.io) {
            tryCatching(errorMapper = { AppError.Storage(localized().getString(StringsR.string.data_profile_err_goal_history)) }) {
                if (records.isEmpty()) return@tryCatching
                val nowMs = clock.nowEpochMillis()
                profileDao.upsertWeeklyGoals(records.map { it.toEntity(nowMs) })
            }
        }

    override suspend fun computeStorageBreakdown(): Try<StorageBreakdown> =
        withContext(dispatcherProvider.io) {
            tryCatching(errorMapper = { AppError.Storage(localized().getString(StringsR.string.data_profile_err_storage)) }) {
                localMediaStore.computeStorageBreakdown()
            }
        }
}
