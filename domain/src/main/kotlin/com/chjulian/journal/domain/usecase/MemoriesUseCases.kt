package com.chjulian.journal.domain.usecase

import com.chjulian.journal.core.result.AppError
import com.chjulian.journal.core.result.Try
import com.chjulian.journal.core.time.Clock
import com.chjulian.journal.core.time.IdGenerator
import com.chjulian.journal.domain.model.GalleryMemoryItem
import com.chjulian.journal.domain.model.JournalCollection
import com.chjulian.journal.domain.model.JournalEntry
import com.chjulian.journal.domain.model.MapMemoryPin
import com.chjulian.journal.domain.model.MediaType
import com.chjulian.journal.domain.model.MemoriesOverview
import com.chjulian.journal.domain.model.TimeCapsule
import com.chjulian.journal.domain.repository.CollectionRepository
import com.chjulian.journal.domain.repository.JournalRepository
import com.chjulian.journal.domain.repository.TimeCapsuleRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import javax.inject.Inject

class ObserveMemoriesOverviewUseCase @Inject constructor(
    private val journalRepository: JournalRepository,
    private val collectionRepository: CollectionRepository,
    private val timeCapsuleRepository: TimeCapsuleRepository,
) {
    operator fun invoke(): Flow<MemoriesOverview> = combine(
        journalRepository.observeActiveEntries(),
        collectionRepository.observeCollections(),
        timeCapsuleRepository.observeCapsules(),
    ) { entries, collections, capsules ->
        val published = entries.filter { !it.isDraft && it.deletedAtEpochMs == null }
        val galleryItems = published
            .sortedByDescending { it.createdAtEpochMs }
            .flatMap { entry ->
                val mediaItems = entry.attachments
                    .filter { it.type != MediaType.AUDIO }
                    .map { attachment ->
                        GalleryMemoryItem(
                            id = "att_${attachment.id}",
                            entryId = entry.id,
                            entryTitle = entry.title,
                            createdAtEpochMs = entry.createdAtEpochMs,
                            path = attachment.relativePath,
                            thumbnailPath = attachment.thumbnailPath,
                            isVideo = attachment.type == MediaType.VIDEO,
                            isDrawing = false,
                        )
                    }
                val drawingItems = entry.drawings.map { drawing ->
                    GalleryMemoryItem(
                        id = "ink_${drawing.id}",
                        entryId = entry.id,
                        entryTitle = entry.title,
                        createdAtEpochMs = entry.createdAtEpochMs,
                        path = drawing.previewPath,
                        thumbnailPath = drawing.previewPath,
                        isVideo = false,
                        isDrawing = true,
                    )
                }
                mediaItems + drawingItems
            }

        val mapPins = published
            .sortedByDescending { it.createdAtEpochMs }
            .mapNotNull { entry ->
                val loc = entry.location ?: return@mapNotNull null
                val cover = entry.attachments
                    .firstOrNull { it.type != MediaType.AUDIO }
                    ?.let { it.thumbnailPath ?: it.relativePath }
                    ?: entry.drawings.firstOrNull()?.previewPath
                MapMemoryPin(
                    entryId = entry.id,
                    entryTitle = entry.title,
                    placeName = loc.placeName,
                    latitude = loc.latitude,
                    longitude = loc.longitude,
                    createdAtEpochMs = entry.createdAtEpochMs,
                    mood = entry.mood,
                    thumbnailPath = cover,
                )
            }

        MemoriesOverview(
            galleryItems = galleryItems,
            mapPins = mapPins,
            collections = collections,
            capsules = capsules.sortedBy { it.unlockAtEpochMs },
        )
    }
}

class ObserveCollectionsUseCase @Inject constructor(
    private val collectionRepository: CollectionRepository,
) {
    operator fun invoke(): Flow<List<JournalCollection>> =
        collectionRepository.observeCollections()
}

class ObserveEntryCollectionIdsUseCase @Inject constructor(
    private val collectionRepository: CollectionRepository,
) {
    operator fun invoke(entryId: String): Flow<Set<String>> =
        collectionRepository.observeCollectionIdsForEntry(entryId)
}

class ObserveEntriesInCollectionUseCase @Inject constructor(
    private val collectionRepository: CollectionRepository,
) {
    operator fun invoke(collectionId: String): Flow<List<JournalEntry>> =
        collectionRepository.observeEntriesInCollection(collectionId)
}

class SaveCollectionUseCase @Inject constructor(
    private val collectionRepository: CollectionRepository,
    private val clock: Clock,
) {
    suspend operator fun invoke(collection: JournalCollection): Try<Unit> {
        val cleanName = collection.name.trim().take(MAX_NAME_LENGTH)
        if (cleanName.isBlank()) {
            return Try.Failure(AppError.Validation("El nombre de la colección es obligatorio."))
        }
        val now = clock.nowEpochMillis()
        val normalized = collection.copy(
            name = cleanName,
            description = collection.description.trim().take(MAX_DESCRIPTION_LENGTH),
            createdAtEpochMs = if (collection.createdAtEpochMs <= 0L) now else collection.createdAtEpochMs,
            updatedAtEpochMs = now,
        )
        return collectionRepository.saveCollection(normalized)
    }

    companion object {
        const val MAX_NAME_LENGTH = 40
        const val MAX_DESCRIPTION_LENGTH = 120
    }
}

class DeleteCollectionUseCase @Inject constructor(
    private val collectionRepository: CollectionRepository,
) {
    suspend operator fun invoke(collectionId: String): Try<Unit> =
        collectionRepository.deleteCollection(collectionId)
}

class ToggleEntryCollectionUseCase @Inject constructor(
    private val collectionRepository: CollectionRepository,
) {
    suspend operator fun invoke(entryId: String, collectionId: String): Try<Boolean> =
        collectionRepository.toggleEntryInCollection(entryId, collectionId)
}

class SealTimeCapsuleUseCase @Inject constructor(
    private val timeCapsuleRepository: TimeCapsuleRepository,
    private val clock: Clock,
) {
    suspend operator fun invoke(capsule: TimeCapsule): Try<Unit> {
        val now = clock.nowEpochMillis()
        val cleanTitle = capsule.title.trim().take(MAX_TITLE_LENGTH)
        val cleanBody = capsule.bodyMarkdown.trim()
        if (cleanTitle.isBlank()) {
            return Try.Failure(AppError.Validation("Agrega un título para tu cápsula."))
        }
        if (cleanBody.isBlank()) {
            return Try.Failure(AppError.Validation("Escribe el mensaje que quieras sellar."))
        }
        if (capsule.unlockAtEpochMs <= now) {
            return Try.Failure(AppError.Validation("Elige una fecha futura para abrir la cápsula."))
        }
        val sealed = capsule.copy(
            title = cleanTitle,
            bodyMarkdown = cleanBody,
            createdAtEpochMs = if (capsule.createdAtEpochMs <= 0L) now else capsule.createdAtEpochMs,
            openedAtEpochMs = null,
            convertedEntryId = null,
        )
        return timeCapsuleRepository.sealCapsule(sealed)
    }

    companion object {
        const val MAX_TITLE_LENGTH = 80
    }
}

class OpenTimeCapsuleUseCase @Inject constructor(
    private val timeCapsuleRepository: TimeCapsuleRepository,
    private val clock: Clock,
) {
    suspend operator fun invoke(capsuleId: String): Try<TimeCapsule> {
        val now = clock.nowEpochMillis()
        return when (val result = timeCapsuleRepository.getCapsuleById(capsuleId)) {
            is Try.Failure -> result
            is Try.Success -> {
                val capsule = result.value
                if (!capsule.isUnlocked(now)) {
                    return Try.Failure(
                        AppError.Validation("Esta cápsula sigue sellada hasta su fecha de apertura."),
                    )
                }
                if (capsule.openedAtEpochMs == null) {
                    timeCapsuleRepository.markCapsuleOpened(capsule.id, now)
                    Try.Success(capsule.copy(openedAtEpochMs = now))
                } else {
                    Try.Success(capsule)
                }
            }
        }
    }
}

class ConvertCapsuleToEntryUseCase @Inject constructor(
    private val timeCapsuleRepository: TimeCapsuleRepository,
    private val journalRepository: JournalRepository,
    private val clock: Clock,
    private val idGenerator: IdGenerator,
) {
    suspend operator fun invoke(capsuleId: String): Try<String> {
        val now = clock.nowEpochMillis()
        val fetched = timeCapsuleRepository.getCapsuleById(capsuleId)
        val capsule = when (fetched) {
            is Try.Failure -> return fetched
            is Try.Success -> fetched.value
        }
        if (!capsule.isUnlocked(now)) {
            return Try.Failure(
                AppError.Validation("No puedes convertir una cápsula que aún está sellada."),
            )
        }
        val existingEntryId = capsule.convertedEntryId
        if (!existingEntryId.isNullOrBlank()) {
            return Try.Success(existingEntryId)
        }
        val newEntryId = idGenerator.newId()
        val entry = JournalEntry(
            id = newEntryId,
            title = capsule.title,
            bodyMarkdown = capsule.bodyMarkdown,
            mood = capsule.mood,
            tags = emptyList(),
            attachments = emptyList(),
            isFavorite = false,
            isDraft = false,
            createdAtEpochMs = now,
            updatedAtEpochMs = now,
        )
        return when (val saveResult = journalRepository.saveEntry(entry)) {
            is Try.Failure -> saveResult
            is Try.Success -> {
                if (capsule.openedAtEpochMs == null) {
                    timeCapsuleRepository.markCapsuleOpened(capsule.id, now)
                }
                timeCapsuleRepository.markCapsuleConverted(capsule.id, newEntryId)
                Try.Success(newEntryId)
            }
        }
    }
}

class DeleteTimeCapsuleUseCase @Inject constructor(
    private val timeCapsuleRepository: TimeCapsuleRepository,
) {
    suspend operator fun invoke(capsuleId: String): Try<Unit> =
        timeCapsuleRepository.deleteCapsule(capsuleId)
}
