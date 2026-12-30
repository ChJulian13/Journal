package com.chjulian.journal.domain.usecase

import com.chjulian.journal.core.result.AppError
import com.chjulian.journal.core.result.Try
import com.chjulian.journal.core.time.Clock
import com.chjulian.journal.domain.model.EntryFilter
import com.chjulian.journal.domain.model.JournalEntry
import com.chjulian.journal.domain.model.Tag
import com.chjulian.journal.domain.repository.JournalRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class ObserveEntriesUseCase @Inject constructor(
    private val repository: JournalRepository,
) {
    operator fun invoke(filter: EntryFilter = EntryFilter()): Flow<List<JournalEntry>> =
        repository.observeActiveEntries(filter)
}

class SearchEntriesUseCase @Inject constructor(
    private val repository: JournalRepository,
) {
    operator fun invoke(filter: EntryFilter): Flow<List<JournalEntry>> {
        val sanitized = filter.copy(query = FtsQuerySanitizer.sanitize(filter.query))
        return repository.observeActiveEntries(sanitized)
    }
}

object FtsQuerySanitizer {
    private val unsafeChars = Regex("[^\\p{L}\\p{N}\\s]")

    /**
     * Converts free user input into safe FTS4 prefix query terms, preventing SQL syntax crashes.
     */
    fun sanitize(raw: String): String {
        val tokens = raw
            .replace(unsafeChars, " ")
            .trim()
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }
        if (tokens.isEmpty()) return ""
        return tokens.joinToString(" ") { "$it*" }
    }
}

class ObserveEntryByIdUseCase @Inject constructor(
    private val repository: JournalRepository,
) {
    operator fun invoke(entryId: String): Flow<JournalEntry?> = repository.observeEntryById(entryId)
}

class GetEntryByIdUseCase @Inject constructor(
    private val repository: JournalRepository,
) {
    suspend operator fun invoke(entryId: String): Try<JournalEntry> = repository.getEntryById(entryId)
}

class ObserveTagsUseCase @Inject constructor(
    private val repository: JournalRepository,
) {
    operator fun invoke(): Flow<List<Tag>> = repository.observeAllTags()
}

class ObserveActiveDraftUseCase @Inject constructor(
    private val repository: JournalRepository,
) {
    operator fun invoke(): Flow<JournalEntry?> = repository.observeActiveDraft()
}

class SaveEntryUseCase @Inject constructor(
    private val repository: JournalRepository,
    private val clock: Clock,
) {
    suspend operator fun invoke(entry: JournalEntry): Try<Unit> {
        if (!entry.hasContent) {
            return Try.Failure(
                AppError.Validation("Agrega texto, un estado de ánimo o un archivo antes de guardar.")
            )
        }
        val now = clock.nowEpochMillis()
        val normalized = entry.copy(
            title = entry.title.trim(),
            bodyMarkdown = entry.bodyMarkdown.trimEnd(),
            tags = entry.tags.distinctBy { it.name.lowercase() },
            isDraft = false,
            updatedAtEpochMs = now,
            deletedAtEpochMs = null,
        )
        return repository.saveEntry(normalized)
    }
}

class SaveDraftUseCase @Inject constructor(
    private val repository: JournalRepository,
    private val clock: Clock,
) {
    suspend operator fun invoke(entry: JournalEntry): Try<Unit> {
        if (!entry.hasContent) {
            return repository.discardDraft(entry.id)
        }
        val normalized = entry.copy(
            isDraft = true,
            updatedAtEpochMs = clock.nowEpochMillis(),
            deletedAtEpochMs = null,
        )
        return repository.saveEntry(normalized)
    }
}

class DiscardDraftUseCase @Inject constructor(
    private val repository: JournalRepository,
) {
    suspend operator fun invoke(draftId: String): Try<Unit> = repository.discardDraft(draftId)
}

class ToggleFavoriteUseCase @Inject constructor(
    private val repository: JournalRepository,
) {
    suspend operator fun invoke(entryId: String, isFavorite: Boolean): Try<Unit> =
        repository.setFavorite(entryId, isFavorite)
}
