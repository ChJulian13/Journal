package com.chjulian.journal.data.repository

import android.content.Context
import com.chjulian.journal.core.coroutines.DispatcherProvider
import com.chjulian.journal.core.result.AppError
import com.chjulian.journal.core.result.Try
import com.chjulian.journal.core.result.tryCatching
import com.chjulian.journal.core.time.Clock
import com.chjulian.journal.data.capsule.TimeCapsuleScheduler
import com.chjulian.journal.data.i18n.LocalizedContextHelper
import com.chjulian.journal.data.local.TimeCapsuleDao
import com.chjulian.journal.data.mapper.toDomain
import com.chjulian.journal.data.mapper.toEntity
import com.chjulian.journal.domain.model.TimeCapsule
import com.chjulian.journal.domain.repository.TimeCapsuleRepository
import com.chjulian.journal.resources.R as StringsR
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TimeCapsuleRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val timeCapsuleDao: TimeCapsuleDao,
    private val timeCapsuleScheduler: TimeCapsuleScheduler,
    private val clock: Clock,
    private val dispatcherProvider: DispatcherProvider,
) : TimeCapsuleRepository {

    private fun localized(): Context = LocalizedContextHelper.wrap(context)

    override fun observeCapsules(): Flow<List<TimeCapsule>> =
        timeCapsuleDao.observeAllCapsules()
            .map { rows -> rows.map { it.toDomain() } }
            .flowOn(dispatcherProvider.io)

    override suspend fun getCapsuleById(id: String): Try<TimeCapsule> =
        withContext(dispatcherProvider.io) {
            val entity = timeCapsuleDao.getCapsuleById(id)
                ?: return@withContext Try.Failure(
                    AppError.NotFound(localized().getString(StringsR.string.data_capsule_err_not_found)),
                )
            Try.Success(entity.toDomain())
        }

    override suspend fun sealCapsule(capsule: TimeCapsule): Try<Unit> =
        withContext(dispatcherProvider.io) {
            tryCatching(errorMapper = { AppError.Storage(localized().getString(StringsR.string.data_capsule_err_save)) }) {
                val nowMs = clock.nowEpochMillis()
                val normalized = capsule.copy(
                    title = capsule.title.trim(),
                    createdAtEpochMs = capsule.createdAtEpochMs.takeIf { it > 0L } ?: nowMs,
                )
                timeCapsuleDao.upsertCapsule(normalized.toEntity())
                if (!normalized.isOpened) {
                    runCatching { timeCapsuleScheduler.schedule(normalized, nowMs) }
                } else {
                    runCatching { timeCapsuleScheduler.cancel(normalized.id) }
                }
                Unit
            }
        }

    override suspend fun markCapsuleOpened(id: String, openedAtEpochMs: Long): Try<Unit> =
        withContext(dispatcherProvider.io) {
            tryCatching(errorMapper = { AppError.Storage(localized().getString(StringsR.string.data_capsule_err_open)) }) {
                timeCapsuleDao.markOpened(id, openedAtEpochMs)
                runCatching { timeCapsuleScheduler.cancel(id) }
                Unit
            }
        }

    override suspend fun markCapsuleConverted(id: String, entryId: String): Try<Unit> =
        withContext(dispatcherProvider.io) {
            tryCatching(errorMapper = { AppError.Storage(localized().getString(StringsR.string.data_capsule_err_link)) }) {
                timeCapsuleDao.markConverted(id, entryId)
                Unit
            }
        }

    override suspend fun deleteCapsule(id: String): Try<Unit> =
        withContext(dispatcherProvider.io) {
            tryCatching(errorMapper = { AppError.Storage(localized().getString(StringsR.string.data_capsule_err_delete)) }) {
                timeCapsuleDao.deleteCapsuleById(id)
                runCatching { timeCapsuleScheduler.cancel(id) }
                Unit
            }
        }
}
