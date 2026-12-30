package com.chjulian.journal.data.media

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import android.webkit.MimeTypeMap
import com.chjulian.journal.core.time.IdGenerator
import com.chjulian.journal.domain.model.MediaAttachment
import com.chjulian.journal.domain.model.MediaType
import com.chjulian.journal.domain.model.StorageBreakdown
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.max
import kotlin.math.roundToInt

@Singleton
class LocalMediaStore @Inject constructor(
    @ApplicationContext private val context: Context,
    private val idGenerator: IdGenerator,
) {
    private val mediaRootDir: File
        get() = File(context.filesDir, MEDIA_ROOT_DIR).apply { if (!exists()) mkdirs() }

    private val imagesDir: File
        get() = File(mediaRootDir, IMAGES_DIR).apply { if (!exists()) mkdirs() }

    private val videosDir: File
        get() = File(mediaRootDir, VIDEOS_DIR).apply { if (!exists()) mkdirs() }

    private val audioDir: File
        get() = File(mediaRootDir, AUDIO_DIR).apply { if (!exists()) mkdirs() }

    private val thumbnailsDir: File
        get() = File(mediaRootDir, THUMBNAILS_DIR).apply { if (!exists()) mkdirs() }

    private val profileDir: File
        get() = File(mediaRootDir, PROFILE_DIR).apply { if (!exists()) mkdirs() }

    private val musicDir: File
        get() = File(mediaRootDir, MUSIC_DIR).apply { if (!exists()) mkdirs() }

    fun importMedia(
        entryId: String,
        sourceUriString: String,
        displayOrder: Int,
    ): MediaAttachment {
        val uri = Uri.parse(sourceUriString)
        val contentResolver = context.contentResolver
        val rawMimeType = contentResolver.getType(uri)?.lowercase()
        val isVideo = rawMimeType?.startsWith("video/") == true
        val mediaType = if (isVideo) MediaType.VIDEO else MediaType.IMAGE
        val resolvedMimeType = rawMimeType ?: if (isVideo) DEFAULT_VIDEO_MIME else DEFAULT_IMAGE_MIME
        val extension = resolveExtension(resolvedMimeType, isVideo)

        val attachmentId = idGenerator.newId()
        val targetDir = if (isVideo) videosDir else imagesDir
        val targetFolderName = if (isVideo) VIDEOS_DIR else IMAGES_DIR
        val targetFileName = "$attachmentId.$extension"
        val targetFile = File(targetDir, targetFileName)

        try {
            val inputStream = contentResolver.openInputStream(uri)
                ?: error("No se pudo abrir el archivo seleccionado.")
            inputStream.use { input ->
                FileOutputStream(targetFile).use { output ->
                    input.copyTo(output, bufferSize = COPY_BUFFER_SIZE)
                    output.flush()
                }
            }
        } catch (t: Throwable) {
            if (targetFile.exists()) targetFile.delete()
            throw t
        }

        val relativePath = "$targetFolderName/$targetFileName"
        val (thumbnailPath, durationMs) = when (mediaType) {
            MediaType.IMAGE -> generateImageThumbnail(attachmentId, targetFile) to 0L
            MediaType.VIDEO -> extractVideoThumbnailAndDuration(attachmentId, targetFile)
            MediaType.AUDIO -> null to 0L
        }

        return MediaAttachment(
            id = attachmentId,
            entryId = entryId,
            type = mediaType,
            relativePath = relativePath,
            thumbnailPath = thumbnailPath,
            mimeType = resolvedMimeType,
            sizeBytes = targetFile.length(),
            durationMs = durationMs,
            displayOrder = displayOrder,
        )
    }

    fun registerRecordedAudio(
        entryId: String,
        filePath: String,
        durationMs: Long,
        displayOrder: Int,
    ): MediaAttachment {
        require(filePath.isNotBlank()) { "La ruta del archivo de audio está vacía." }
        val sourceFile = File(filePath)
        require(sourceFile.exists() && sourceFile.isFile) { "El archivo de audio no existe." }

        val audioRootCanonical = audioDir.canonicalFile.toPath()
        val sourceCanonical = sourceFile.canonicalFile
        val attachmentId = idGenerator.newId()

        val (targetFile, relativePath) = if (sourceCanonical.toPath().startsWith(audioRootCanonical)) {
            val relInsideAudio = audioRootCanonical.relativize(sourceCanonical.toPath())
                .toString()
                .replace('\\', '/')
            sourceCanonical to "$AUDIO_DIR/$relInsideAudio"
        } else {
            val ext = sourceFile.extension.lowercase()
                .takeIf { it.isNotBlank() && it.all(Char::isLetterOrDigit) }
                ?: "m4a"
            val targetName = "$attachmentId.$ext"
            val destination = File(audioDir, targetName)
            try {
                sourceFile.inputStream().use { input ->
                    FileOutputStream(destination).use { output ->
                        input.copyTo(output, bufferSize = COPY_BUFFER_SIZE)
                        output.flush()
                    }
                }
            } catch (t: Throwable) {
                if (destination.exists()) destination.delete()
                throw t
            }
            destination to "$AUDIO_DIR/$targetName"
        }

        val resolvedDurationMs = durationMs.coerceAtLeast(0L).let { provided ->
            if (provided > 0L) provided else extractAudioDurationMs(targetFile)
        }

        return MediaAttachment(
            id = attachmentId,
            entryId = entryId,
            type = MediaType.AUDIO,
            relativePath = relativePath,
            thumbnailPath = null,
            mimeType = DEFAULT_AUDIO_MIME,
            sizeBytes = targetFile.length(),
            durationMs = resolvedDurationMs,
            displayOrder = displayOrder,
        )
    }

    fun importCapturedPhoto(
        entryId: String,
        tempFilePath: String,
        displayOrder: Int,
        saveToDeviceGallery: Boolean = false,
    ): MediaAttachment {
        require(tempFilePath.isNotBlank()) { "La ruta temporal de la foto está vacía." }
        val tempFile = File(tempFilePath)
        require(tempFile.exists() && tempFile.isFile) { "La foto capturada no existe." }

        val attachmentId = idGenerator.newId()
        val targetFileName = "$attachmentId.jpg"
        val targetFile = File(imagesDir, targetFileName)

        try {
            tempFile.inputStream().use { input ->
                FileOutputStream(targetFile).use { output ->
                    input.copyTo(output, bufferSize = COPY_BUFFER_SIZE)
                    output.flush()
                }
            }
        } catch (t: Throwable) {
            if (targetFile.exists()) targetFile.delete()
            throw t
        }

        if (saveToDeviceGallery) {
            runCatching { savePhotoCopyToDeviceGallery(targetFile, attachmentId) }
        }

        val thumbnailPath = generateImageThumbnail(attachmentId, targetFile)
        runCatching { tempFile.delete() }

        return MediaAttachment(
            id = attachmentId,
            entryId = entryId,
            type = MediaType.IMAGE,
            relativePath = "$IMAGES_DIR/$targetFileName",
            thumbnailPath = thumbnailPath,
            mimeType = DEFAULT_IMAGE_MIME,
            sizeBytes = targetFile.length(),
            durationMs = 0L,
            displayOrder = displayOrder,
        )
    }

    private fun savePhotoCopyToDeviceGallery(sourceFile: File, attachmentId: String) {
        val nowMs = System.currentTimeMillis()
        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date(nowMs))
        val idPrefix = attachmentId.take(8)
        val displayName = "Journal_${timestamp}_${idPrefix}.jpg"
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, displayName)
            put(MediaStore.Images.Media.MIME_TYPE, DEFAULT_IMAGE_MIME)
            put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Journal")
            put(MediaStore.Images.Media.DATE_TAKEN, nowMs)
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }
        val insertedUri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return
        try {
            val outputStream = resolver.openOutputStream(insertedUri)
                ?: error("No se pudo abrir la galería para guardar la foto.")
            outputStream.use { output ->
                sourceFile.inputStream().use { input ->
                    input.copyTo(output, bufferSize = COPY_BUFFER_SIZE)
                    output.flush()
                }
            }
            val completeValues = ContentValues().apply {
                put(MediaStore.Images.Media.IS_PENDING, 0)
            }
            resolver.update(insertedUri, completeValues, null, null)
        } catch (t: Throwable) {
            runCatching { resolver.delete(insertedUri, null, null) }
            throw t
        }
    }

    fun importAvatarPhoto(sourceUriString: String): String {
        require(sourceUriString.isNotBlank()) { "La URI de la foto de perfil está vacía." }
        val uri = Uri.parse(sourceUriString)
        val tempFile = File.createTempFile("avatar_import_", ".tmp", context.cacheDir)
        val targetFileName = "avatar_${idGenerator.newId()}.jpg"
        val targetFile = File(profileDir, targetFileName)

        try {
            val inputStream = context.contentResolver.openInputStream(uri)
                ?: error("No se pudo abrir la foto seleccionada.")
            inputStream.use { input ->
                FileOutputStream(tempFile).use { output ->
                    input.copyTo(output, bufferSize = COPY_BUFFER_SIZE)
                    output.flush()
                }
            }

            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(tempFile.absolutePath, bounds)
            require(bounds.outWidth > 0 && bounds.outHeight > 0) {
                "El archivo seleccionado no es una imagen válida."
            }

            val decodeOptions = BitmapFactory.Options().apply {
                inSampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, AVATAR_MAX_PX)
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val decoded = BitmapFactory.decodeFile(tempFile.absolutePath, decodeOptions)
                ?: error("No se pudo decodificar la foto seleccionada.")

            val rotated = try {
                applyExifOrientation(tempFile, decoded)
            } catch (_: Throwable) {
                decoded
            }
            val scaled = scaleDownIfNeeded(rotated, AVATAR_MAX_PX)
            try {
                FileOutputStream(targetFile).use { output ->
                    scaled.compress(Bitmap.CompressFormat.JPEG, AVATAR_JPEG_QUALITY, output)
                    output.flush()
                }
            } finally {
                if (scaled !== rotated) scaled.recycle()
                if (rotated !== decoded) rotated.recycle()
                decoded.recycle()
            }

            return "$PROFILE_DIR/$targetFileName"
        } catch (t: Throwable) {
            if (targetFile.exists()) targetFile.delete()
            throw t
        } finally {
            if (tempFile.exists()) tempFile.delete()
        }
    }

    fun importSongArtwork(songId: String, imageBytes: ByteArray): String {
        require(songId.isNotBlank()) { "El identificador de la canción está vacío." }
        require(imageBytes.isNotEmpty()) { "La carátula de la canción está vacía." }
        val safeSongId = songId.replace(Regex("[^A-Za-z0-9._-]"), "_")
        val targetFileName = "$safeSongId.jpg"
        val targetFile = File(musicDir, targetFileName)

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.size, bounds)
        require(bounds.outWidth > 0 && bounds.outHeight > 0) {
            "La carátula descargada no es una imagen válida."
        }

        val decodeOptions = BitmapFactory.Options().apply {
            inSampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, THUMBNAIL_MAX_PX)
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.size, decodeOptions)
            ?: error("No se pudo decodificar la carátula de la canción.")
        val scaled = scaleDownIfNeeded(decoded, THUMBNAIL_MAX_PX)
        try {
            FileOutputStream(targetFile).use { output ->
                scaled.compress(Bitmap.CompressFormat.JPEG, MUSIC_ARTWORK_JPEG_QUALITY, output)
                output.flush()
            }
        } catch (t: Throwable) {
            if (targetFile.exists()) targetFile.delete()
            throw t
        } finally {
            if (scaled !== decoded) scaled.recycle()
            decoded.recycle()
        }
        return "$MUSIC_DIR/$targetFileName"
    }

    fun computeStorageBreakdown(): StorageBreakdown {
        val (imagesRawBytes, imagesCount) = measureDirectory(IMAGES_DIR)
        val (thumbnailsBytes, _) = measureDirectory(THUMBNAILS_DIR)
        val (musicBytes, _) = measureDirectory(MUSIC_DIR)
        val (videosBytes, videosCount) = measureDirectory(VIDEOS_DIR)
        val (audioBytes, audioCount) = measureDirectory(AUDIO_DIR)
        val (drawingsBytes, drawingsCount) = measureDirectory(DRAWINGS_DIR)
        val (profileBytes, _) = measureDirectory(PROFILE_DIR)
        return StorageBreakdown(
            imagesBytes = imagesRawBytes + thumbnailsBytes + musicBytes,
            videosBytes = videosBytes,
            audioBytes = audioBytes,
            drawingsBytes = drawingsBytes,
            profileBytes = profileBytes,
            imagesCount = imagesCount,
            videosCount = videosCount,
            audioCount = audioCount,
            drawingsCount = drawingsCount,
        )
    }

    private fun measureDirectory(folderName: String): Pair<Long, Int> {
        val dir = File(mediaRootDir, folderName)
        if (!dir.exists() || !dir.isDirectory) return 0L to 0
        var totalBytes = 0L
        var fileCount = 0
        val files = dir.listFiles() ?: return 0L to 0
        for (file in files) {
            if (file.isFile) {
                totalBytes += file.length()
                fileCount++
            }
        }
        return totalBytes to fileCount
    }

    /**
     * Resolves a stored relative path strictly inside `filesDir/media/`.
     * Throws [SecurityException] if the path attempts directory traversal.
     */
    fun resolveMediaFile(relativePath: String): File {
        require(relativePath.isNotBlank()) { "La ruta del archivo multimedia está vacía." }
        val normalizedRelative = relativePath.replace('\\', '/').trimStart('/')
        val rootCanonical = mediaRootDir.canonicalFile.toPath()
        val candidateCanonical = File(mediaRootDir, normalizedRelative).canonicalFile
        if (!candidateCanonical.toPath().startsWith(rootCanonical)) {
            throw SecurityException("Ruta multimedia fuera del almacenamiento privado.")
        }
        return candidateCanonical
    }

    fun deleteMediaFiles(relativePaths: List<String>) {
        for (path in relativePaths) {
            if (path.isBlank()) continue
            val resolved = runCatching { resolveMediaFile(path) }.getOrNull() ?: continue
            if (resolved.exists() && resolved.isFile) {
                resolved.delete()
            }
        }
    }

    fun deleteOrphanedFiles(referencedRelativePaths: Set<String>): Int {
        val normalizedReferenced = referencedRelativePaths
            .filter { it.isNotBlank() }
            .map { it.replace('\\', '/').trimStart('/') }
            .toSet()

        val rootCanonical = mediaRootDir.canonicalFile.toPath()
        var deletedCount = 0
        for (folder in ALLOWED_MEDIA_DIRS) {
            val dir = File(mediaRootDir, folder)
            if (!dir.exists() || !dir.isDirectory) continue
            val files = dir.listFiles() ?: continue
            for (file in files) {
                if (!file.isFile) continue
                val canonicalPath = file.canonicalFile.toPath()
                if (!canonicalPath.startsWith(rootCanonical)) continue
                val relativePath = rootCanonical.relativize(canonicalPath).toString().replace('\\', '/')
                if (relativePath !in normalizedReferenced && file.delete()) {
                    deletedCount++
                }
            }
        }
        return deletedCount
    }

    private fun generateImageThumbnail(attachmentId: String, sourceFile: File): String? {
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(sourceFile.absolutePath, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null

            val decodeOptions = BitmapFactory.Options().apply {
                inSampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, THUMBNAIL_MAX_PX)
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val decoded = BitmapFactory.decodeFile(sourceFile.absolutePath, decodeOptions)
                ?: return@runCatching null

            val rotated = try {
                applyExifOrientation(sourceFile, decoded)
            } catch (_: Throwable) {
                decoded
            }
            val scaled = scaleDownIfNeeded(rotated, THUMBNAIL_MAX_PX)
            try {
                writeThumbnailJpeg(attachmentId, scaled)
            } finally {
                if (scaled !== rotated) scaled.recycle()
                if (rotated !== decoded) rotated.recycle()
                decoded.recycle()
            }
        }.getOrNull()
    }

    private fun extractVideoThumbnailAndDuration(
        attachmentId: String,
        sourceFile: File,
    ): Pair<String?, Long> {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(sourceFile.absolutePath)
            val durationMs = retriever
                .extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull()
                ?.coerceAtLeast(0L)
                ?: 0L

            val frame = retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                ?: return null to durationMs

            val scaled = scaleDownIfNeeded(frame, THUMBNAIL_MAX_PX)
            val thumbPath = try {
                writeThumbnailJpeg(attachmentId, scaled)
            } finally {
                if (scaled !== frame) scaled.recycle()
                frame.recycle()
            }
            thumbPath to durationMs
        } catch (_: Throwable) {
            null to 0L
        } finally {
            runCatching { retriever.release() }
        }
    }

    private fun writeThumbnailJpeg(attachmentId: String, bitmap: Bitmap): String {
        val fileName = "$attachmentId.jpg"
        val thumbFile = File(thumbnailsDir, fileName)
        FileOutputStream(thumbFile).use { output ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, THUMBNAIL_JPEG_QUALITY, output)
            output.flush()
        }
        return "$THUMBNAILS_DIR/$fileName"
    }

    private fun scaleDownIfNeeded(bitmap: Bitmap, maxDimensionPx: Int): Bitmap {
        val maxSide = max(bitmap.width, bitmap.height)
        if (maxSide <= maxDimensionPx) return bitmap
        val ratio = maxDimensionPx.toFloat() / maxSide.toFloat()
        val targetWidth = (bitmap.width * ratio).roundToInt().coerceAtLeast(1)
        val targetHeight = (bitmap.height * ratio).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, targetWidth, targetHeight, true)
    }

    private fun applyExifOrientation(sourceFile: File, bitmap: Bitmap): Bitmap {
        val orientation = ExifInterface(sourceFile.absolutePath).getAttributeInt(
            ExifInterface.TAG_ORIENTATION,
            ExifInterface.ORIENTATION_NORMAL,
        )
        val degrees = when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> return bitmap
        }
        val matrix = Matrix().apply { postRotate(degrees) }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    private fun calculateInSampleSize(width: Int, height: Int, maxDimensionPx: Int): Int {
        var inSampleSize = 1
        if (width > maxDimensionPx || height > maxDimensionPx) {
            val halfWidth = width / 2
            val halfHeight = height / 2
            while (
                (halfWidth / inSampleSize) >= maxDimensionPx ||
                (halfHeight / inSampleSize) >= maxDimensionPx
            ) {
                inSampleSize *= 2
            }
        }
        return inSampleSize
    }

    private fun resolveExtension(mimeType: String, isVideo: Boolean): String {
        val mapped = MimeTypeMap.getSingleton().getExtensionFromMimeType(mimeType)
        if (!mapped.isNullOrBlank() && mapped.all { it.isLetterOrDigit() }) {
            return mapped.lowercase()
        }
        return if (isVideo) "mp4" else "jpg"
    }

    private fun extractAudioDurationMs(sourceFile: File): Long {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(sourceFile.absolutePath)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull()
                ?.coerceAtLeast(0L)
                ?: 0L
        } catch (_: Throwable) {
            0L
        } finally {
            runCatching { retriever.release() }
        }
    }

    companion object {
        const val MEDIA_ROOT_DIR = "media"
        const val IMAGES_DIR = "images"
        const val VIDEOS_DIR = "videos"
        const val AUDIO_DIR = "audio"
        const val THUMBNAILS_DIR = "thumbnails"
        const val DRAWINGS_DIR = "drawings"
        const val PROFILE_DIR = "profile"
        const val MUSIC_DIR = "music"
        private val ALLOWED_MEDIA_DIRS = listOf(
            IMAGES_DIR,
            VIDEOS_DIR,
            AUDIO_DIR,
            THUMBNAILS_DIR,
            DRAWINGS_DIR,
            MUSIC_DIR,
        )
        private const val THUMBNAIL_MAX_PX = 512
        private const val THUMBNAIL_JPEG_QUALITY = 80
        private const val MUSIC_ARTWORK_JPEG_QUALITY = 85
        private const val AVATAR_MAX_PX = 512
        private const val AVATAR_JPEG_QUALITY = 88
        private const val COPY_BUFFER_SIZE = 16 * 1024
        private const val DEFAULT_IMAGE_MIME = "image/jpeg"
        private const val DEFAULT_VIDEO_MIME = "video/mp4"
        private const val DEFAULT_AUDIO_MIME = "audio/mp4"
    }
}
