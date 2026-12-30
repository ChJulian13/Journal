package com.chjulian.journal.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert

@Dao
interface MediaAttachmentDao {

    @Query("SELECT * FROM media_attachments WHERE entryId = :entryId ORDER BY displayOrder ASC")
    suspend fun getAttachmentsForEntry(entryId: String): List<MediaAttachmentEntity>

    @Query("SELECT relativePath FROM media_attachments")
    suspend fun getAllRelativePaths(): List<String>

    @Query("SELECT thumbnailPath FROM media_attachments WHERE thumbnailPath IS NOT NULL")
    suspend fun getAllThumbnailPaths(): List<String>

    @Upsert
    suspend fun upsertAttachments(attachments: List<MediaAttachmentEntity>)

    @Query("DELETE FROM media_attachments WHERE entryId = :entryId")
    suspend fun deleteAttachmentsForEntry(entryId: String)

    @Transaction
    suspend fun replaceAttachmentsForEntry(
        entryId: String,
        attachments: List<MediaAttachmentEntity>,
    ) {
        deleteAttachmentsForEntry(entryId)
        if (attachments.isNotEmpty()) {
            upsertAttachments(attachments)
        }
    }
}
