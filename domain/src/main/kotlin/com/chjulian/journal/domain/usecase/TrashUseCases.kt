package com.chjulian.journal.domain.usecase

import com.chjulian.journal.core.result.Try
import com.chjulian.journal.core.time.Clock
import com.chjulian.journal.domain.model.JournalEntry
import com.chjulian.journal.domain.repository.JournalRepository
import com.chjulian.journal.domain.repository.MediaRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class MoveToTrashUseCase @Inject constructor(
    private val repository: JournalRepository,
    private val clock: Clock,
) {
    suspend operator fun invoke(entryId: String): Try<Unit> =
        repository.moveToTrash(entryId, clock.nowEpochMillis())
}

class ObserveTrashEntriesUseCase @Inject constructor(
    private val repository: JournalRepository,
) {
    operator fun invoke(): Flow<List<JournalEntry>> = repository.observeTrashEntries()
}

class RestoreEntryUseCase @Inject constructor(
    private val repository: JournalRepository,
) {
    suspend operator fun invoke(entryId: String): Try<Unit> = repository.restoreFromTrash(entryId)
}

class DeleteEntryPermanentlyUseCase @Inject constructor(
    private val repository: JournalRepository,
    private val mediaRepository: MediaRepository,
) {
    suspend operator fun invoke(entryId: String): Try<Unit> {
        return when (val deleted = repository.deletePermanently(entryId)) {
            is Try.Success -> {
                if (deleted.value.isNotEmpty()) {
                    mediaRepository.deleteMediaFiles(deleted.value)
                } else {
                    Try.Success(Unit)
                }
            }

            is Try.Failure -> deleted
        }
    }
}

class PurgeExpiredTrashUseCase @Inject constructor(
    private val repository: JournalRepository,
    private val clock: Clock,
) {
    suspend operator fun invoke(retentionDays: Int = DEFAULT_RETENTION_DAYS): Try<Int> {
        val cutoff = clock.nowEpochMillis() - retentionDays * MILLIS_PER_DAY
        return repository.purgeExpiredTrash(cutoff)
    }

    companion object {
        const val DEFAULT_RETENTION_DAYS = 30
        const val MILLIS_PER_DAY = 86_400_000L
    }
}
