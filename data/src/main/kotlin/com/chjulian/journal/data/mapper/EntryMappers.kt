package com.chjulian.journal.data.mapper

import com.chjulian.journal.data.local.EntrySongEntity
import com.chjulian.journal.data.local.HabitActionPlanEntity
import com.chjulian.journal.data.local.HabitEntity
import com.chjulian.journal.data.local.HabitLogEntity
import com.chjulian.journal.data.local.HabitWithActionPlan
import com.chjulian.journal.data.local.HealthSnapshotEntity
import com.chjulian.journal.data.local.InkDrawingEntity
import com.chjulian.journal.data.local.JournalCollectionEntity
import com.chjulian.journal.data.local.JournalEntryEntity
import com.chjulian.journal.data.local.JournalEntryWithRelations
import com.chjulian.journal.data.local.LocationSnapshotEntity
import com.chjulian.journal.data.local.MediaAttachmentEntity
import com.chjulian.journal.data.local.TagEntity
import com.chjulian.journal.data.local.TimeCapsuleEntity
import com.chjulian.journal.data.local.UserProfileEntity
import com.chjulian.journal.data.local.WeeklyGoalHistoryEntity
import com.chjulian.journal.domain.model.AvatarMode
import com.chjulian.journal.domain.model.CollectionIconKey
import com.chjulian.journal.domain.model.EntryBackgroundStyle
import com.chjulian.journal.domain.model.EntryColorTheme
import com.chjulian.journal.domain.model.EntryFontStyle
import com.chjulian.journal.domain.model.EntryLayoutStyle
import com.chjulian.journal.domain.model.EntryStyle
import com.chjulian.journal.domain.model.Habit
import com.chjulian.journal.domain.model.HabitActionPlan
import com.chjulian.journal.domain.model.HabitDirection
import com.chjulian.journal.domain.model.HabitIconKey
import com.chjulian.journal.domain.model.HabitLog
import com.chjulian.journal.domain.model.HabitReminderSchedule
import com.chjulian.journal.domain.model.HabitReminderTime
import com.chjulian.journal.domain.model.HabitSchedulePeriod
import com.chjulian.journal.domain.model.HabitType
import com.chjulian.journal.domain.model.HealthSnapshot
import com.chjulian.journal.domain.model.HealthSource
import com.chjulian.journal.domain.model.InkDrawing
import com.chjulian.journal.domain.model.JournalCollection
import com.chjulian.journal.domain.model.JournalEntry
import com.chjulian.journal.domain.model.LocationSnapshot
import com.chjulian.journal.domain.model.MediaAttachment
import com.chjulian.journal.domain.model.MediaType
import com.chjulian.journal.domain.model.Mood
import com.chjulian.journal.domain.model.MusicProvider
import com.chjulian.journal.domain.model.ProfileAvatarIconKey
import com.chjulian.journal.domain.model.ProfileAvatarShape
import com.chjulian.journal.domain.model.SongReference
import com.chjulian.journal.domain.model.Tag
import com.chjulian.journal.domain.model.TimeCapsule
import com.chjulian.journal.domain.model.UserProfile
import com.chjulian.journal.domain.model.WeeklyGoalRecord

fun JournalEntryWithRelations.toDomain(): JournalEntry = JournalEntry(
    id = entry.id,
    title = entry.title,
    bodyMarkdown = entry.bodyMarkdown,
    mood = Mood.fromLevel(entry.moodLevel),
    tags = tags
        .sortedBy { it.name }
        .map { it.toDomain() },
    attachments = attachments
        .sortedBy { it.displayOrder }
        .map { it.toDomain() },
    isFavorite = entry.isFavorite,
    isDraft = entry.isDraft,
    createdAtEpochMs = entry.createdAtEpochMs,
    updatedAtEpochMs = entry.updatedAtEpochMs,
    deletedAtEpochMs = entry.deletedAtEpochMs,
    location = location?.toDomain(),
    health = health?.toDomain(),
    drawings = drawings
        .sortedBy { it.createdAtEpochMs }
        .map { it.toDomain() },
    songs = songs
        .sortedBy { it.displayOrder }
        .map { it.toDomain() },
    style = EntryStyle(
        fontStyle = EntryFontStyle.entries.firstOrNull { it.name == entry.fontStyle }
            ?: EntryFontStyle.SANS,
        colorTheme = EntryColorTheme.entries.firstOrNull { it.name == entry.colorTheme }
            ?: EntryColorTheme.DEFAULT,
        layoutStyle = EntryLayoutStyle.entries.firstOrNull { it.name == entry.layoutStyle }
            ?: EntryLayoutStyle.STANDARD,
        backgroundStyle = EntryBackgroundStyle.entries.firstOrNull { it.name == entry.backgroundStyle }
            ?: EntryBackgroundStyle.NONE,
    ),
)

fun JournalEntry.toEntity(): JournalEntryEntity = JournalEntryEntity(
    id = id,
    title = title,
    bodyMarkdown = bodyMarkdown,
    moodLevel = mood?.level,
    moodEmoji = null,
    isFavorite = isFavorite,
    isDraft = isDraft,
    createdAtEpochMs = createdAtEpochMs,
    updatedAtEpochMs = updatedAtEpochMs,
    deletedAtEpochMs = deletedAtEpochMs,
    fontStyle = style.fontStyle.name,
    colorTheme = style.colorTheme.name,
    layoutStyle = style.layoutStyle.name,
    backgroundStyle = style.backgroundStyle.name,
)

fun MediaAttachmentEntity.toDomain(): MediaAttachment = MediaAttachment(
    id = id,
    entryId = entryId,
    type = MediaType.entries.firstOrNull { it.name == type } ?: MediaType.IMAGE,
    relativePath = relativePath,
    thumbnailPath = thumbnailPath,
    mimeType = mimeType,
    sizeBytes = sizeBytes,
    durationMs = durationMs,
    displayOrder = displayOrder,
)

fun MediaAttachment.toEntity(): MediaAttachmentEntity = MediaAttachmentEntity(
    id = id,
    entryId = entryId,
    type = type.name,
    relativePath = relativePath,
    thumbnailPath = thumbnailPath,
    mimeType = mimeType,
    sizeBytes = sizeBytes,
    durationMs = durationMs,
    displayOrder = displayOrder,
)

fun LocationSnapshotEntity.toDomain(): LocationSnapshot = LocationSnapshot(
    latitude = latitude,
    longitude = longitude,
    placeName = placeName,
)

fun LocationSnapshot.toEntity(entryId: String): LocationSnapshotEntity = LocationSnapshotEntity(
    entryId = entryId,
    latitude = latitude,
    longitude = longitude,
    placeName = placeName,
)

fun HealthSnapshotEntity.toDomain(): HealthSnapshot = HealthSnapshot(
    stepsCount = stepsCount,
    sleepMinutes = sleepMinutes,
    activeMinutes = activeMinutes,
    source = HealthSource.entries.firstOrNull { it.name == source } ?: HealthSource.MANUAL,
)

fun HealthSnapshot.toEntity(entryId: String): HealthSnapshotEntity = HealthSnapshotEntity(
    entryId = entryId,
    stepsCount = stepsCount,
    sleepMinutes = sleepMinutes,
    activeMinutes = activeMinutes,
    source = source.name,
)

fun InkDrawingEntity.toDomain(): InkDrawing = InkDrawing(
    id = id,
    entryId = entryId,
    strokesJsonPath = strokesJsonPath,
    previewPath = previewPath,
    strokeCount = strokeCount,
    createdAtEpochMs = createdAtEpochMs,
)

fun InkDrawing.toEntity(): InkDrawingEntity = InkDrawingEntity(
    id = id,
    entryId = entryId,
    strokesJsonPath = strokesJsonPath,
    previewPath = previewPath,
    strokeCount = strokeCount,
    createdAtEpochMs = createdAtEpochMs,
)

fun EntrySongEntity.toDomain(): SongReference = SongReference(
    id = id,
    entryId = entryId,
    title = title,
    artist = artist,
    album = album,
    provider = MusicProvider.entries.firstOrNull { it.name == provider }
        ?: MusicProvider.SPOTIFY,
    externalUrl = externalUrl,
    artworkRelativePath = artworkRelativePath,
    durationSeconds = durationSeconds.coerceAtLeast(0),
    displayOrder = displayOrder,
    createdAtEpochMs = createdAtEpochMs,
)

fun SongReference.toEntity(): EntrySongEntity = EntrySongEntity(
    id = id,
    entryId = entryId,
    title = title,
    artist = artist,
    album = album,
    provider = provider.name,
    externalUrl = externalUrl,
    artworkRelativePath = artworkRelativePath,
    durationSeconds = durationSeconds.coerceAtLeast(0),
    displayOrder = displayOrder,
    createdAtEpochMs = createdAtEpochMs,
)

fun TagEntity.toDomain(): Tag = Tag(
    id = id,
    name = name,
    colorHex = colorHex,
)

fun Tag.toEntity(): TagEntity = TagEntity(
    id = id,
    name = normalizeTagName(name),
    colorHex = colorHex,
)

fun normalizeTagName(raw: String): String = raw.trim().lowercase()

fun UserProfileEntity.toDomain(): UserProfile = UserProfile(
    displayName = displayName,
    motto = motto,
    avatarMode = when (avatarMode) {
        "EMOJI" -> AvatarMode.ICON
        else -> AvatarMode.entries.firstOrNull { it.name == avatarMode } ?: AvatarMode.INITIALS
    },
    avatarIconKey = ProfileAvatarIconKey.entries.firstOrNull { it.name == avatarIconKey }
        ?: ProfileAvatarIconKey.SPA,
    avatarPhotoRelativePath = avatarPhotoRelativePath,
    avatarShape = ProfileAvatarShape.entries.firstOrNull { it.name == avatarShape }
        ?: ProfileAvatarShape.COOKIE_9,
    weeklyGoalDays = weeklyGoalDays.coerceIn(1, 7),
)

fun UserProfile.toEntity(updatedAtEpochMs: Long): UserProfileEntity = UserProfileEntity(
    id = UserProfileEntity.DEFAULT_ID,
    displayName = displayName,
    motto = motto,
    avatarMode = avatarMode.name,
    avatarIconKey = avatarIconKey.name,
    avatarPhotoRelativePath = avatarPhotoRelativePath,
    avatarShape = avatarShape.name,
    weeklyGoalDays = weeklyGoalDays.coerceIn(1, 7),
    updatedAtEpochMs = updatedAtEpochMs,
)

fun WeeklyGoalHistoryEntity.toDomain(): WeeklyGoalRecord = WeeklyGoalRecord(
    weekStartEpochDay = weekStartEpochDay,
    targetDays = targetDays,
    completedDays = completedDays,
    metGoal = metGoal,
)

fun WeeklyGoalRecord.toEntity(updatedAtEpochMs: Long): WeeklyGoalHistoryEntity =
    WeeklyGoalHistoryEntity(
        weekStartEpochDay = weekStartEpochDay,
        targetDays = targetDays,
        completedDays = completedDays,
        metGoal = metGoal,
        updatedAtEpochMs = updatedAtEpochMs,
    )

fun JournalCollectionEntity.toDomain(
    entryCount: Int = 0,
    coverMediaPath: String? = null,
): JournalCollection = JournalCollection(
    id = id,
    name = name,
    description = description,
    shapeToken = ProfileAvatarShape.entries.firstOrNull { it.name == shapeToken }
        ?: ProfileAvatarShape.COOKIE_9,
    colorSeedArgb = colorSeedArgb,
    iconKey = CollectionIconKey.entries.firstOrNull { it.name == iconKey }
        ?: CollectionIconKey.BOOK,
    entryCount = entryCount,
    coverMediaPath = coverMediaPath,
    createdAtEpochMs = createdAtEpochMs,
    updatedAtEpochMs = updatedAtEpochMs,
)

fun JournalCollection.toEntity(): JournalCollectionEntity = JournalCollectionEntity(
    id = id,
    name = name,
    description = description,
    shapeToken = shapeToken.name,
    colorSeedArgb = colorSeedArgb,
    iconKey = iconKey.name,
    createdAtEpochMs = createdAtEpochMs,
    updatedAtEpochMs = updatedAtEpochMs,
)

fun TimeCapsuleEntity.toDomain(): TimeCapsule = TimeCapsule(
    id = id,
    title = title,
    bodyMarkdown = bodyMarkdown,
    mood = Mood.fromLevel(moodLevel),
    createdAtEpochMs = createdAtEpochMs,
    unlockAtEpochMs = unlockAtEpochMs,
    openedAtEpochMs = openedAtEpochMs,
    convertedEntryId = convertedEntryId,
)

fun TimeCapsule.toEntity(): TimeCapsuleEntity = TimeCapsuleEntity(
    id = id,
    title = title,
    bodyMarkdown = bodyMarkdown,
    moodLevel = mood?.level,
    createdAtEpochMs = createdAtEpochMs,
    unlockAtEpochMs = unlockAtEpochMs,
    openedAtEpochMs = openedAtEpochMs,
    convertedEntryId = convertedEntryId,
)

fun parseScheduledDaysCsv(csv: String): Set<Int> {
    val parsed = csv.split(',')
        .mapNotNull { it.trim().toIntOrNull() }
        .filter { it in 1..7 }
        .toSet()
    return parsed.ifEmpty { Habit.ALL_WEEK_DAYS }
}

fun encodeScheduledDaysCsv(days: Set<Int>): String =
    days.filter { it in 1..7 }
        .sorted()
        .ifEmpty { Habit.ALL_WEEK_DAYS.sorted() }
        .joinToString(",")

fun parseScheduleHistory(raw: String): List<HabitSchedulePeriod> {
    if (raw.isBlank()) return emptyList()
    val byDay = linkedMapOf<Long, Set<Int>>()
    raw.split(';').forEach { segment ->
        val trimmed = segment.trim()
        if (trimmed.isEmpty()) return@forEach
        val separatorIndex = trimmed.indexOf(':')
        if (separatorIndex <= 0) return@forEach
        val epochDay = trimmed.substring(0, separatorIndex).trim().toLongOrNull() ?: return@forEach
        val days = trimmed.substring(separatorIndex + 1)
            .split(',')
            .mapNotNull { it.trim().toIntOrNull() }
            .filter { it in 1..7 }
            .toSet()
        if (days.isNotEmpty()) {
            byDay[epochDay] = days
        }
    }
    return byDay.entries
        .sortedBy { it.key }
        .map { (day, days) -> HabitSchedulePeriod(effectiveFromEpochDay = day, scheduledDays = days) }
}

fun encodeScheduleHistory(periods: List<HabitSchedulePeriod>): String {
    if (periods.isEmpty()) return ""
    val byDay = linkedMapOf<Long, Set<Int>>()
    periods.sortedBy { it.effectiveFromEpochDay }.forEach { period ->
        val validDays = period.scheduledDays.filter { it in 1..7 }.toSet()
        if (validDays.isNotEmpty()) {
            byDay[period.effectiveFromEpochDay] = validDays
        }
    }
    return byDay.entries
        .sortedBy { it.key }
        .joinToString(";") { (day, days) ->
            "$day:${days.sorted().joinToString(",")}"
        }
}

private const val REMINDER_CUSTOM_PREFIX = "custom|"
private const val REMINDER_DAY_MUTED = "off"

fun encodeHabitReminderPerDayConfig(schedule: HabitReminderSchedule): String {
    if (!schedule.perDayCustomized) return ""
    val encodedEntries = schedule.customTimesByDay.entries
        .filter { it.key in 1..7 }
        .sortedBy { it.key }
        .joinToString(";") { (day, time) ->
            if (time == null) {
                "$day=$REMINDER_DAY_MUTED"
            } else {
                "$day=${time.toMinutesOfDay()}"
            }
        }
    return "$REMINDER_CUSTOM_PREFIX$encodedEntries"
}

fun parseHabitReminderSchedule(
    enabled: Boolean,
    defaultMinutes: Int,
    perDayConfig: String,
): HabitReminderSchedule {
    val defaultTime = HabitReminderTime.fromMinutesOfDay(defaultMinutes)
    if (!perDayConfig.startsWith(REMINDER_CUSTOM_PREFIX)) {
        return HabitReminderSchedule(
            enabled = enabled,
            defaultTime = defaultTime,
            perDayCustomized = false,
            customTimesByDay = emptyMap(),
        )
    }
    val payload = perDayConfig.removePrefix(REMINDER_CUSTOM_PREFIX)
    val customTimes = linkedMapOf<Int, HabitReminderTime?>()
    if (payload.isNotBlank()) {
        payload.split(';').forEach { segment ->
            val sepIndex = segment.indexOf('=')
            if (sepIndex <= 0) return@forEach
            val day = segment.substring(0, sepIndex).trim().toIntOrNull() ?: return@forEach
            if (day !in 1..7) return@forEach
            val rawValue = segment.substring(sepIndex + 1).trim()
            if (rawValue.equals(REMINDER_DAY_MUTED, ignoreCase = true)) {
                customTimes[day] = null
            } else {
                val mins = rawValue.toIntOrNull() ?: return@forEach
                if (mins in 0..(23 * 60 + 59)) {
                    customTimes[day] = HabitReminderTime.fromMinutesOfDay(mins)
                }
            }
        }
    }
    return HabitReminderSchedule(
        enabled = enabled,
        defaultTime = defaultTime,
        perDayCustomized = true,
        customTimesByDay = customTimes,
    )
}

fun HabitActionPlanEntity.toDomain(): HabitActionPlan = HabitActionPlan(
    identityStatement = identityStatement,
    cuePlan = cuePlan,
    motivationPlan = motivationPlan,
    frictionPlan = frictionPlan,
    rewardPlan = rewardPlan,
)

fun HabitActionPlan.toEntity(
    habitId: String,
    updatedAtEpochMs: Long,
): HabitActionPlanEntity = HabitActionPlanEntity(
    habitId = habitId,
    identityStatement = identityStatement,
    cuePlan = cuePlan,
    motivationPlan = motivationPlan,
    frictionPlan = frictionPlan,
    rewardPlan = rewardPlan,
    updatedAtEpochMs = updatedAtEpochMs,
)

fun HabitWithActionPlan.toDomain(): Habit = habit.toDomain(
    actionPlan = actionPlan?.toDomain() ?: HabitActionPlan(),
)

fun HabitEntity.toDomain(actionPlan: HabitActionPlan = HabitActionPlan()): Habit = Habit(
    id = id,
    name = name,
    description = description,
    direction = HabitDirection.entries.firstOrNull { it.name == direction }
        ?: HabitDirection.BUILD,
    type = HabitType.entries.firstOrNull { it.name == type } ?: HabitType.BINARY,
    targetCount = targetCount.coerceAtLeast(1),
    unit = unit,
    scheduledDays = parseScheduledDaysCsv(scheduledDaysCsv),
    scheduleHistory = parseScheduleHistory(scheduleHistory),
    reminderSchedule = parseHabitReminderSchedule(
        enabled = reminderEnabled,
        defaultMinutes = reminderDefaultMinutes,
        perDayConfig = reminderPerDayConfig,
    ),
    shapeToken = ProfileAvatarShape.entries.firstOrNull { it.name == shapeToken }
        ?: ProfileAvatarShape.CLOVER_4,
    colorSeedArgb = colorSeedArgb,
    iconKey = HabitIconKey.entries.firstOrNull { it.name == iconKey }
        ?: HabitIconKey.CHECK_CIRCLE,
    actionPlan = actionPlan,
    isArchived = isArchived,
    sortOrder = sortOrder,
    createdAtEpochMs = createdAtEpochMs,
    updatedAtEpochMs = updatedAtEpochMs,
)

fun Habit.toEntity(): HabitEntity = HabitEntity(
    id = id,
    name = name,
    description = description,
    direction = direction.name,
    type = type.name,
    targetCount = targetCount.coerceAtLeast(1),
    unit = unit,
    scheduledDaysCsv = encodeScheduledDaysCsv(scheduledDays),
    scheduleHistory = encodeScheduleHistory(scheduleHistory),
    reminderEnabled = reminderSchedule.enabled,
    reminderDefaultMinutes = reminderSchedule.defaultTime.toMinutesOfDay(),
    reminderPerDayConfig = encodeHabitReminderPerDayConfig(reminderSchedule),
    shapeToken = shapeToken.name,
    colorSeedArgb = colorSeedArgb,
    iconKey = iconKey.name,
    isArchived = isArchived,
    sortOrder = sortOrder,
    createdAtEpochMs = createdAtEpochMs,
    updatedAtEpochMs = updatedAtEpochMs,
)

fun HabitLogEntity.toDomain(): HabitLog = HabitLog(
    habitId = habitId,
    epochDay = epochDay,
    completedValue = completedValue.coerceAtLeast(0),
    isCompleted = isCompleted,
    updatedAtEpochMs = updatedAtEpochMs,
)

fun HabitLog.toEntity(): HabitLogEntity = HabitLogEntity(
    habitId = habitId,
    epochDay = epochDay,
    completedValue = completedValue.coerceAtLeast(0),
    isCompleted = isCompleted,
    updatedAtEpochMs = updatedAtEpochMs,
)
