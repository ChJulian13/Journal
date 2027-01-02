package com.chjulian.journal.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        JournalEntryEntity::class,
        JournalEntryFtsEntity::class,
        MediaAttachmentEntity::class,
        TagEntity::class,
        EntryTagCrossRef::class,
        LocationSnapshotEntity::class,
        HealthSnapshotEntity::class,
        InkDrawingEntity::class,
        UserProfileEntity::class,
        WeeklyGoalHistoryEntity::class,
        JournalCollectionEntity::class,
        EntryCollectionCrossRef::class,
        TimeCapsuleEntity::class,
        HabitEntity::class,
        HabitActionPlanEntity::class,
        HabitLogEntity::class,
        EntrySongEntity::class,
    ],
    version = 12,
    exportSchema = true,
)
abstract class JournalDatabase : RoomDatabase() {
    abstract fun journalDao(): JournalDao
    abstract fun mediaAttachmentDao(): MediaAttachmentDao
    abstract fun tagDao(): TagDao
    abstract fun contextSnapshotDao(): ContextSnapshotDao
    abstract fun inkDrawingDao(): InkDrawingDao
    abstract fun entrySongDao(): EntrySongDao
    abstract fun profileDao(): ProfileDao
    abstract fun collectionDao(): CollectionDao
    abstract fun timeCapsuleDao(): TimeCapsuleDao
    abstract fun habitDao(): HabitDao

    companion object {
        const val DATABASE_NAME = "journal.db"

        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `location_snapshots` (" +
                        "`entryId` TEXT NOT NULL, " +
                        "`latitude` REAL NOT NULL, " +
                        "`longitude` REAL NOT NULL, " +
                        "`placeName` TEXT NOT NULL, " +
                        "PRIMARY KEY(`entryId`), " +
                        "FOREIGN KEY(`entryId`) REFERENCES `journal_entries`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE " +
                        ")",
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `health_snapshots` (" +
                        "`entryId` TEXT NOT NULL, " +
                        "`stepsCount` INTEGER NOT NULL, " +
                        "`sleepMinutes` INTEGER NOT NULL, " +
                        "`activeMinutes` INTEGER NOT NULL, " +
                        "`source` TEXT NOT NULL, " +
                        "PRIMARY KEY(`entryId`), " +
                        "FOREIGN KEY(`entryId`) REFERENCES `journal_entries`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE " +
                        ")",
                )
            }
        }

        val MIGRATION_2_3: Migration = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `ink_drawings` (" +
                        "`id` TEXT NOT NULL, " +
                        "`entryId` TEXT NOT NULL, " +
                        "`strokesJsonPath` TEXT NOT NULL, " +
                        "`previewPath` TEXT NOT NULL, " +
                        "`strokeCount` INTEGER NOT NULL, " +
                        "`createdAtEpochMs` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`id`), " +
                        "FOREIGN KEY(`entryId`) REFERENCES `journal_entries`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE " +
                        ")",
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_ink_drawings_entryId` ON `ink_drawings` (`entryId`)",
                )
            }
        }

        val MIGRATION_3_4: Migration = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE `journal_entries` ADD COLUMN `fontStyle` TEXT NOT NULL DEFAULT 'SANS'",
                )
                db.execSQL(
                    "ALTER TABLE `journal_entries` ADD COLUMN `colorTheme` TEXT NOT NULL DEFAULT 'DEFAULT'",
                )
                db.execSQL(
                    "ALTER TABLE `journal_entries` ADD COLUMN `layoutStyle` TEXT NOT NULL DEFAULT 'STANDARD'",
                )
            }
        }

        val MIGRATION_4_5: Migration = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `user_profile` (" +
                        "`id` TEXT NOT NULL, " +
                        "`displayName` TEXT NOT NULL, " +
                        "`motto` TEXT NOT NULL, " +
                        "`avatarMode` TEXT NOT NULL, " +
                        "`avatarEmoji` TEXT NOT NULL, " +
                        "`avatarPhotoRelativePath` TEXT, " +
                        "`avatarShape` TEXT NOT NULL, " +
                        "`weeklyGoalDays` INTEGER NOT NULL, " +
                        "`updatedAtEpochMs` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`id`)" +
                        ")",
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `weekly_goal_history` (" +
                        "`weekStartEpochDay` INTEGER NOT NULL, " +
                        "`targetDays` INTEGER NOT NULL, " +
                        "`completedDays` INTEGER NOT NULL, " +
                        "`metGoal` INTEGER NOT NULL, " +
                        "`updatedAtEpochMs` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`weekStartEpochDay`)" +
                        ")",
                )
            }
        }

        val MIGRATION_5_6: Migration = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `journal_collections` (" +
                        "`id` TEXT NOT NULL, " +
                        "`name` TEXT NOT NULL, " +
                        "`description` TEXT NOT NULL, " +
                        "`shapeToken` TEXT NOT NULL, " +
                        "`colorSeedArgb` INTEGER NOT NULL, " +
                        "`iconKey` TEXT NOT NULL, " +
                        "`createdAtEpochMs` INTEGER NOT NULL, " +
                        "`updatedAtEpochMs` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`id`)" +
                        ")",
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `entry_collection_cross_ref` (" +
                        "`entryId` TEXT NOT NULL, " +
                        "`collectionId` TEXT NOT NULL, " +
                        "`addedAtEpochMs` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`entryId`, `collectionId`), " +
                        "FOREIGN KEY(`entryId`) REFERENCES `journal_entries`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE, " +
                        "FOREIGN KEY(`collectionId`) REFERENCES `journal_collections`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE" +
                        ")",
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_entry_collection_cross_ref_entryId` " +
                        "ON `entry_collection_cross_ref` (`entryId`)",
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_entry_collection_cross_ref_collectionId` " +
                        "ON `entry_collection_cross_ref` (`collectionId`)",
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `time_capsules` (" +
                        "`id` TEXT NOT NULL, " +
                        "`title` TEXT NOT NULL, " +
                        "`bodyMarkdown` TEXT NOT NULL, " +
                        "`moodLevel` INTEGER, " +
                        "`createdAtEpochMs` INTEGER NOT NULL, " +
                        "`unlockAtEpochMs` INTEGER NOT NULL, " +
                        "`openedAtEpochMs` INTEGER, " +
                        "`convertedEntryId` TEXT, " +
                        "PRIMARY KEY(`id`)" +
                        ")",
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_time_capsules_unlockAtEpochMs` " +
                        "ON `time_capsules` (`unlockAtEpochMs`)",
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `habits` (" +
                        "`id` TEXT NOT NULL, " +
                        "`name` TEXT NOT NULL, " +
                        "`description` TEXT NOT NULL, " +
                        "`type` TEXT NOT NULL, " +
                        "`targetCount` INTEGER NOT NULL, " +
                        "`unit` TEXT NOT NULL, " +
                        "`scheduledDaysCsv` TEXT NOT NULL, " +
                        "`shapeToken` TEXT NOT NULL, " +
                        "`colorSeedArgb` INTEGER NOT NULL, " +
                        "`iconKey` TEXT NOT NULL, " +
                        "`isArchived` INTEGER NOT NULL, " +
                        "`sortOrder` INTEGER NOT NULL, " +
                        "`createdAtEpochMs` INTEGER NOT NULL, " +
                        "`updatedAtEpochMs` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`id`)" +
                        ")",
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_habits_isArchived` " +
                        "ON `habits` (`isArchived`)",
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_habits_sortOrder` " +
                        "ON `habits` (`sortOrder`)",
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `habit_logs` (" +
                        "`habitId` TEXT NOT NULL, " +
                        "`epochDay` INTEGER NOT NULL, " +
                        "`completedValue` INTEGER NOT NULL, " +
                        "`isCompleted` INTEGER NOT NULL, " +
                        "`updatedAtEpochMs` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`habitId`, `epochDay`), " +
                        "FOREIGN KEY(`habitId`) REFERENCES `habits`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE" +
                        ")",
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_habit_logs_habitId` " +
                        "ON `habit_logs` (`habitId`)",
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_habit_logs_epochDay` " +
                        "ON `habit_logs` (`epochDay`)",
                )
            }
        }

        val MIGRATION_6_7: Migration = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `entry_songs` (" +
                        "`id` TEXT NOT NULL, " +
                        "`entryId` TEXT NOT NULL, " +
                        "`title` TEXT NOT NULL, " +
                        "`artist` TEXT NOT NULL, " +
                        "`album` TEXT NOT NULL, " +
                        "`provider` TEXT NOT NULL, " +
                        "`externalUrl` TEXT NOT NULL, " +
                        "`artworkRelativePath` TEXT, " +
                        "`durationSeconds` INTEGER NOT NULL, " +
                        "`displayOrder` INTEGER NOT NULL, " +
                        "`createdAtEpochMs` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`id`), " +
                        "FOREIGN KEY(`entryId`) REFERENCES `journal_entries`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE" +
                        ")",
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_entry_songs_entryId` " +
                        "ON `entry_songs` (`entryId`)",
                )
            }
        }

        val MIGRATION_7_8: Migration = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE `habits` ADD COLUMN `direction` TEXT NOT NULL DEFAULT 'BUILD'",
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `habit_action_plans` (" +
                        "`habitId` TEXT NOT NULL, " +
                        "`identityStatement` TEXT NOT NULL, " +
                        "`cuePlan` TEXT NOT NULL, " +
                        "`motivationPlan` TEXT NOT NULL, " +
                        "`frictionPlan` TEXT NOT NULL, " +
                        "`rewardPlan` TEXT NOT NULL, " +
                        "`updatedAtEpochMs` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`habitId`), " +
                        "FOREIGN KEY(`habitId`) REFERENCES `habits`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE" +
                        ")",
                )
            }
        }

        val MIGRATION_8_9: Migration = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE `journal_entries` ADD COLUMN `backgroundStyle` TEXT NOT NULL DEFAULT 'NONE'",
                )
            }
        }

        val MIGRATION_9_10: Migration = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("UPDATE `journal_entries` SET `moodEmoji` = NULL")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `user_profile_new` (" +
                        "`id` TEXT NOT NULL, " +
                        "`displayName` TEXT NOT NULL, " +
                        "`motto` TEXT NOT NULL, " +
                        "`avatarMode` TEXT NOT NULL, " +
                        "`avatarIconKey` TEXT NOT NULL, " +
                        "`avatarPhotoRelativePath` TEXT, " +
                        "`avatarShape` TEXT NOT NULL, " +
                        "`weeklyGoalDays` INTEGER NOT NULL, " +
                        "`updatedAtEpochMs` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`id`)" +
                        ")",
                )
                db.execSQL(
                    "INSERT INTO `user_profile_new` (" +
                        "`id`, `displayName`, `motto`, `avatarMode`, `avatarIconKey`, " +
                        "`avatarPhotoRelativePath`, `avatarShape`, `weeklyGoalDays`, `updatedAtEpochMs`" +
                        ") SELECT " +
                        "`id`, `displayName`, `motto`, " +
                        "CASE WHEN `avatarMode` = 'EMOJI' THEN 'ICON' ELSE `avatarMode` END, " +
                        "'SPA', `avatarPhotoRelativePath`, `avatarShape`, `weeklyGoalDays`, `updatedAtEpochMs` " +
                        "FROM `user_profile`",
                )
                db.execSQL("DROP TABLE `user_profile`")
                db.execSQL("ALTER TABLE `user_profile_new` RENAME TO `user_profile`")
            }
        }

        val MIGRATION_10_11: Migration = object : Migration(10, 11) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE `habits` ADD COLUMN `scheduleHistory` TEXT NOT NULL DEFAULT ''",
                )
            }
        }

        val MIGRATION_11_12: Migration = object : Migration(11, 12) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE `habits` ADD COLUMN `reminderEnabled` INTEGER NOT NULL DEFAULT 0",
                )
                db.execSQL(
                    "ALTER TABLE `habits` ADD COLUMN `reminderDefaultMinutes` INTEGER NOT NULL DEFAULT 540",
                )
                db.execSQL(
                    "ALTER TABLE `habits` ADD COLUMN `reminderPerDayConfig` TEXT NOT NULL DEFAULT ''",
                )
            }
        }
    }
}
