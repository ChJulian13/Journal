package com.chjulian.journal.data.local

import androidx.room.ColumnInfo
import androidx.room.Embedded
import com.chjulian.journal.domain.model.HabitReminderTime
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Fts4
import androidx.room.Index
import androidx.room.Junction
import androidx.room.PrimaryKey
import androidx.room.Relation

@Entity(
    tableName = "journal_entries",
    indices = [
        Index(value = ["createdAtEpochMs"]),
        Index(value = ["deletedAtEpochMs"]),
        Index(value = ["moodLevel"]),
        Index(value = ["isDraft"]),
    ],
)
data class JournalEntryEntity(
    @PrimaryKey val id: String,
    val title: String,
    val bodyMarkdown: String,
    val moodLevel: Int?,
    val moodEmoji: String?,
    val isFavorite: Boolean,
    val isDraft: Boolean,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long,
    val deletedAtEpochMs: Long?,
    @ColumnInfo(defaultValue = "'SANS'")
    val fontStyle: String = "SANS",
    @ColumnInfo(defaultValue = "'DEFAULT'")
    val colorTheme: String = "DEFAULT",
    @ColumnInfo(defaultValue = "'STANDARD'")
    val layoutStyle: String = "STANDARD",
    @ColumnInfo(defaultValue = "'NONE'")
    val backgroundStyle: String = "NONE",
)

@Fts4(contentEntity = JournalEntryEntity::class)
@Entity(tableName = "journal_entries_fts")
data class JournalEntryFtsEntity(
    val title: String,
    val bodyMarkdown: String,
)

@Entity(
    tableName = "media_attachments",
    foreignKeys = [
        ForeignKey(
            entity = JournalEntryEntity::class,
            parentColumns = ["id"],
            childColumns = ["entryId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["entryId"]),
    ],
)
data class MediaAttachmentEntity(
    @PrimaryKey val id: String,
    val entryId: String,
    val type: String,
    val relativePath: String,
    val thumbnailPath: String?,
    val mimeType: String,
    val sizeBytes: Long,
    val durationMs: Long,
    val displayOrder: Int,
)

@Entity(
    tableName = "tags",
    indices = [
        Index(value = ["name"], unique = true),
    ],
)
data class TagEntity(
    @PrimaryKey val id: String,
    val name: String,
    val colorHex: String?,
)

@Entity(
    tableName = "entry_tag_cross_ref",
    primaryKeys = ["entryId", "tagId"],
    foreignKeys = [
        ForeignKey(
            entity = JournalEntryEntity::class,
            parentColumns = ["id"],
            childColumns = ["entryId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = TagEntity::class,
            parentColumns = ["id"],
            childColumns = ["tagId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["entryId"]),
        Index(value = ["tagId"]),
    ],
)
data class EntryTagCrossRef(
    val entryId: String,
    val tagId: String,
)

@Entity(
    tableName = "location_snapshots",
    foreignKeys = [
        ForeignKey(
            entity = JournalEntryEntity::class,
            parentColumns = ["id"],
            childColumns = ["entryId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class LocationSnapshotEntity(
    @PrimaryKey val entryId: String,
    val latitude: Double,
    val longitude: Double,
    val placeName: String,
)

@Entity(
    tableName = "health_snapshots",
    foreignKeys = [
        ForeignKey(
            entity = JournalEntryEntity::class,
            parentColumns = ["id"],
            childColumns = ["entryId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class HealthSnapshotEntity(
    @PrimaryKey val entryId: String,
    val stepsCount: Int,
    val sleepMinutes: Int,
    val activeMinutes: Int,
    val source: String,
)

@Entity(
    tableName = "ink_drawings",
    foreignKeys = [
        ForeignKey(
            entity = JournalEntryEntity::class,
            parentColumns = ["id"],
            childColumns = ["entryId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["entryId"]),
    ],
)
data class InkDrawingEntity(
    @PrimaryKey val id: String,
    val entryId: String,
    val strokesJsonPath: String,
    val previewPath: String,
    val strokeCount: Int,
    val createdAtEpochMs: Long,
)

@Entity(tableName = "user_profile")
data class UserProfileEntity(
    @PrimaryKey val id: String = DEFAULT_ID,
    val displayName: String = "",
    val motto: String = "",
    val avatarMode: String = "INITIALS",
    val avatarIconKey: String = "SPA",
    val avatarPhotoRelativePath: String? = null,
    val avatarShape: String = "COOKIE_9",
    val weeklyGoalDays: Int = 4,
    val updatedAtEpochMs: Long = 0L,
) {
    companion object {
        const val DEFAULT_ID = "default"
    }
}

@Entity(tableName = "weekly_goal_history")
data class WeeklyGoalHistoryEntity(
    @PrimaryKey val weekStartEpochDay: Long,
    val targetDays: Int,
    val completedDays: Int,
    val metGoal: Boolean,
    val updatedAtEpochMs: Long,
)

@Entity(tableName = "journal_collections")
data class JournalCollectionEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String,
    val shapeToken: String,
    val colorSeedArgb: Long,
    val iconKey: String,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long,
)

@Entity(
    tableName = "entry_collection_cross_ref",
    primaryKeys = ["entryId", "collectionId"],
    foreignKeys = [
        ForeignKey(
            entity = JournalEntryEntity::class,
            parentColumns = ["id"],
            childColumns = ["entryId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = JournalCollectionEntity::class,
            parentColumns = ["id"],
            childColumns = ["collectionId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["entryId"]),
        Index(value = ["collectionId"]),
    ],
)
data class EntryCollectionCrossRef(
    val entryId: String,
    val collectionId: String,
    val addedAtEpochMs: Long,
)

@Entity(
    tableName = "time_capsules",
    indices = [
        Index(value = ["unlockAtEpochMs"]),
    ],
)
data class TimeCapsuleEntity(
    @PrimaryKey val id: String,
    val title: String,
    val bodyMarkdown: String,
    val moodLevel: Int?,
    val createdAtEpochMs: Long,
    val unlockAtEpochMs: Long,
    val openedAtEpochMs: Long?,
    val convertedEntryId: String?,
)

@Entity(
    tableName = "habits",
    indices = [
        Index(value = ["isArchived"]),
        Index(value = ["sortOrder"]),
    ],
)
data class HabitEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String,
    @ColumnInfo(defaultValue = "'BUILD'")
    val direction: String = "BUILD",
    val type: String,
    val targetCount: Int,
    val unit: String,
    val scheduledDaysCsv: String,
    @ColumnInfo(defaultValue = "''")
    val scheduleHistory: String = "",
    @ColumnInfo(defaultValue = "0")
    val reminderEnabled: Boolean = false,
    @ColumnInfo(defaultValue = "540")
    val reminderDefaultMinutes: Int = HabitReminderTime.DEFAULT_MINUTES_OF_DAY,
    @ColumnInfo(defaultValue = "''")
    val reminderPerDayConfig: String = "",
    val shapeToken: String,
    val colorSeedArgb: Long,
    val iconKey: String,
    val isArchived: Boolean,
    val sortOrder: Int,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long,
)

@Entity(
    tableName = "habit_action_plans",
    foreignKeys = [
        ForeignKey(
            entity = HabitEntity::class,
            parentColumns = ["id"],
            childColumns = ["habitId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class HabitActionPlanEntity(
    @PrimaryKey val habitId: String,
    val identityStatement: String,
    val cuePlan: String,
    val motivationPlan: String,
    val frictionPlan: String,
    val rewardPlan: String,
    val updatedAtEpochMs: Long,
)

data class HabitWithActionPlan(
    @Embedded val habit: HabitEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "habitId",
    )
    val actionPlan: HabitActionPlanEntity? = null,
)

@Entity(
    tableName = "habit_logs",
    primaryKeys = ["habitId", "epochDay"],
    foreignKeys = [
        ForeignKey(
            entity = HabitEntity::class,
            parentColumns = ["id"],
            childColumns = ["habitId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["habitId"]),
        Index(value = ["epochDay"]),
    ],
)
data class HabitLogEntity(
    val habitId: String,
    val epochDay: Long,
    val completedValue: Int,
    val isCompleted: Boolean,
    val updatedAtEpochMs: Long,
)

@Entity(
    tableName = "entry_songs",
    foreignKeys = [
        ForeignKey(
            entity = JournalEntryEntity::class,
            parentColumns = ["id"],
            childColumns = ["entryId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["entryId"]),
    ],
)
data class EntrySongEntity(
    @PrimaryKey val id: String,
    val entryId: String,
    val title: String,
    val artist: String,
    val album: String,
    val provider: String,
    val externalUrl: String,
    val artworkRelativePath: String?,
    val durationSeconds: Int,
    val displayOrder: Int,
    val createdAtEpochMs: Long,
)

data class JournalEntryWithRelations(
    @Embedded val entry: JournalEntryEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "id",
        associateBy = Junction(
            value = EntryTagCrossRef::class,
            parentColumn = "entryId",
            entityColumn = "tagId",
        ),
    )
    val tags: List<TagEntity>,
    @Relation(
        parentColumn = "id",
        entityColumn = "entryId",
    )
    val attachments: List<MediaAttachmentEntity>,
    @Relation(
        parentColumn = "id",
        entityColumn = "entryId",
    )
    val location: LocationSnapshotEntity? = null,
    @Relation(
        parentColumn = "id",
        entityColumn = "entryId",
    )
    val health: HealthSnapshotEntity? = null,
    @Relation(
        parentColumn = "id",
        entityColumn = "entryId",
    )
    val drawings: List<InkDrawingEntity> = emptyList(),
    @Relation(
        parentColumn = "id",
        entityColumn = "entryId",
    )
    val songs: List<EntrySongEntity> = emptyList(),
)
