package com.chjulian.journal.data.repository

import android.content.Context
import com.chjulian.journal.core.coroutines.DispatcherProvider
import com.chjulian.journal.core.result.AppError
import com.chjulian.journal.core.result.Try
import com.chjulian.journal.core.result.tryCatching
import com.chjulian.journal.data.i18n.LocalizedContextHelper
import com.chjulian.journal.data.media.LocalMediaStore
import com.chjulian.journal.domain.model.MediaAttachment
import com.chjulian.journal.domain.repository.MediaRepository
import com.chjulian.journal.resources.R as StringsR
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MediaRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val localMediaStore: LocalMediaStore,
    private val dispatcherProvider: DispatcherProvider,
) : MediaRepository {

    private fun localized(): Context = LocalizedContextHelper.wrap(context)

    override suspend fun importMedia(
        entryId: String,
        sourceUriString: String,
        displayOrder: Int,
    ): Try<MediaAttachment> = withContext(dispatcherProvider.io) {
        tryCatching(
            errorMapper = { AppError.Storage(localized().getString(StringsR.string.data_media_err_import)) },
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
            errorMapper = { AppError.Storage(localized().getString(StringsR.string.data_media_err_audio)) },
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
            errorMapper = { AppError.Storage(localized().getString(StringsR.string.data_media_err_photo)) },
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
                errorMapper = { AppError.Storage(localized().getString(StringsR.string.data_media_err_delete)) },
            ) {
                localMediaStore.deleteMediaFiles(relativePaths)
            }
        }
}
