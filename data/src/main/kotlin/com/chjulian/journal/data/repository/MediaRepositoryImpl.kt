package com.chjulian.journal.data.repository

import com.chjulian.journal.core.coroutines.DispatcherProvider
import com.chjulian.journal.core.result.AppError
import com.chjulian.journal.core.result.Try
import com.chjulian.journal.core.result.tryCatching
import com.chjulian.journal.data.media.LocalMediaStore
import com.chjulian.journal.domain.model.MediaAttachment
import com.chjulian.journal.domain.repository.MediaRepository
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MediaRepositoryImpl @Inject constructor(
    private val localMediaStore: LocalMediaStore,
    private val dispatcherProvider: DispatcherProvider,
) : MediaRepository {

    override suspend fun importMedia(
        entryId: String,
        sourceUriString: String,
        displayOrder: Int,
    ): Try<MediaAttachment> = withContext(dispatcherProvider.io) {
        tryCatching(
            errorMapper = { AppError.Storage("No se pudo importar el archivo multimedia.") },
        ) {
            localMediaStore.importMedia(
                entryId = entryId,
                sourceUriString = sourceUriString,
                displayOrder = displayOrder,
            )
        }
    }

    override suspend fun registerRecordedAudio(
        entryId: String,
        filePath: String,
        durationMs: Long,
        displayOrder: Int,
    ): Try<MediaAttachment> = withContext(dispatcherProvider.io) {
        tryCatching(
            errorMapper = { AppError.Storage("No se pudo registrar la nota de voz.") },
        ) {
            localMediaStore.registerRecordedAudio(
                entryId = entryId,
                filePath = filePath,
                durationMs = durationMs,
                displayOrder = displayOrder,
            )
        }
    }

    override suspend fun importCapturedPhoto(
        entryId: String,
        tempFilePath: String,
        displayOrder: Int,
        saveToDeviceGallery: Boolean,
    ): Try<MediaAttachment> = withContext(dispatcherProvider.io) {
        tryCatching(
            errorMapper = { AppError.Storage("No se pudo importar la foto capturada.") },
        ) {
            localMediaStore.importCapturedPhoto(
                entryId = entryId,
                tempFilePath = tempFilePath,
                displayOrder = displayOrder,
                saveToDeviceGallery = saveToDeviceGallery,
            )
        }
    }

    override suspend fun deleteMediaFiles(relativePaths: List<String>): Try<Unit> =
        withContext(dispatcherProvider.io) {
            tryCatching(
                errorMapper = { AppError.Storage("No se pudieron eliminar algunos archivos multimedia.") },
            ) {
                localMediaStore.deleteMediaFiles(relativePaths)
            }
        }
}
