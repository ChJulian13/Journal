package com.chjulian.journal.domain.usecase

import com.chjulian.journal.core.result.Try
import com.chjulian.journal.core.time.Clock
import com.chjulian.journal.domain.model.HealthConnectAvailability
import com.chjulian.journal.domain.model.HealthSnapshot
import com.chjulian.journal.domain.model.LocationSnapshot
import com.chjulian.journal.domain.model.MediaAttachment
import com.chjulian.journal.domain.model.OnThisDayMemory
import com.chjulian.journal.domain.model.ReflectionContext
import com.chjulian.journal.domain.model.ReminderConfig
import com.chjulian.journal.domain.model.WritingPrompt
import com.chjulian.journal.domain.repository.HealthRepository
import com.chjulian.journal.domain.repository.JournalRepository
import com.chjulian.journal.domain.repository.LocationRepository
import com.chjulian.journal.domain.repository.MediaRepository
import com.chjulian.journal.domain.repository.ReflectionAssistant
import com.chjulian.journal.domain.repository.ReminderRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject

class ObserveOnThisDayMemoriesUseCase @Inject constructor(
    private val journalRepository: JournalRepository,
) {
    operator fun invoke(
        today: LocalDate = LocalDate.now(),
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): Flow<List<OnThisDayMemory>> = journalRepository.observeActiveEntries().map { entries ->
        val milestones = listOf(
            today.minusMonths(1) to "Hace 1 mes",
            today.minusMonths(6) to "Hace 6 meses",
            today.minusYears(1) to "Hace 1 año",
        )
        entries
            .filter { !it.isDraft && it.deletedAtEpochMs == null }
            .mapNotNull { entry ->
                val date = Instant.ofEpochMilli(entry.createdAtEpochMs).atZone(zoneId).toLocalDate()
                val match = milestones.firstOrNull { (targetDate, _) -> targetDate == date }
                match?.let { (_, label) -> OnThisDayMemory(entry = entry, label = label) }
            }
            .take(3)
    }
}

class GetReflectionPromptsUseCase @Inject constructor(
    private val reflectionAssistant: ReflectionAssistant,
) {
    fun suggestPrompts(context: ReflectionContext): List<WritingPrompt> =
        reflectionAssistant.suggestPrompts(context)

    fun getTemplates(): List<WritingPrompt> =
        reflectionAssistant.getTemplates()
}

class GetCurrentLocationUseCase @Inject constructor(
    private val locationRepository: LocationRepository,
) {
    suspend operator fun invoke(): Try<LocationSnapshot> = locationRepository.getCurrentLocation()
}

class CheckHealthAvailabilityUseCase @Inject constructor(
    private val healthRepository: HealthRepository,
) {
    suspend operator fun invoke(): HealthConnectAvailability = healthRepository.checkAvailability()
}

class FetchDailyHealthSnapshotUseCase @Inject constructor(
    private val healthRepository: HealthRepository,
) {
    suspend operator fun invoke(
        epochMillis: Long,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): Try<HealthSnapshot?> {
        val date = Instant.ofEpochMilli(epochMillis).atZone(zoneId).toLocalDate()
        val startMs = date.atStartOfDay(zoneId).toInstant().toEpochMilli()
        val endMs = date.plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli()
        return healthRepository.readDailyHealth(startMs, endMs)
    }
}

class RegisterRecordedAudioUseCase @Inject constructor(
    private val mediaRepository: MediaRepository,
) {
    suspend operator fun invoke(
        entryId: String,
        filePath: String,
        durationMs: Long,
        displayOrder: Int,
    ): Try<MediaAttachment> = mediaRepository.registerRecordedAudio(
        entryId = entryId,
        filePath = filePath,
        durationMs = durationMs,
        displayOrder = displayOrder,
    )
}

class ImportCapturedPhotoUseCase @Inject constructor(
    private val mediaRepository: MediaRepository,
) {
    suspend operator fun invoke(
        entryId: String,
        tempFilePath: String,
        displayOrder: Int,
        saveToDeviceGallery: Boolean = false,
    ): Try<MediaAttachment> = mediaRepository.importCapturedPhoto(
        entryId = entryId,
        tempFilePath = tempFilePath,
        displayOrder = displayOrder,
        saveToDeviceGallery = saveToDeviceGallery,
    )
}

class ObserveReminderConfigUseCase @Inject constructor(
    private val reminderRepository: ReminderRepository,
) {
    operator fun invoke(): Flow<ReminderConfig> = reminderRepository.observeReminderConfig()
}

class SaveReminderConfigUseCase @Inject constructor(
    private val reminderRepository: ReminderRepository,
) {
    suspend operator fun invoke(config: ReminderConfig): Try<Unit> =
        reminderRepository.saveReminderConfig(config)
}

class ShouldSendReminderTodayUseCase @Inject constructor(
    private val journalRepository: JournalRepository,
    private val reminderRepository: ReminderRepository,
    private val clock: Clock,
) {
    suspend operator fun invoke(zoneId: ZoneId = ZoneId.systemDefault()): Boolean {
        val config = reminderRepository.observeReminderConfig().first()
        if (!config.skipIfWrittenToday) return true
        val today = Instant.ofEpochMilli(clock.nowEpochMillis()).atZone(zoneId).toLocalDate()
        val entries = journalRepository.observeActiveEntries().first()
        return entries.none { entry ->
            !entry.isDraft &&
                entry.deletedAtEpochMs == null &&
                Instant.ofEpochMilli(entry.createdAtEpochMs).atZone(zoneId).toLocalDate() == today
        }
    }
}
