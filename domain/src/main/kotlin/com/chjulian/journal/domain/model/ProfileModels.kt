package com.chjulian.journal.domain.model

enum class AvatarMode {
    INITIALS,
    ICON,
    PHOTO,
}

enum class ProfileAvatarIconKey(val label: String) {
    SPA("Calma"),
    AUTO_AWESOME("Destello"),
    NIGHTS_STAY("Luna"),
    WB_SUNNY("Sol"),
    AUTO_STORIES("Diario"),
    BRUSH("Arte"),
    LOCAL_CAFE("Café"),
    HEADPHONES("Música"),
    FAVORITE("Corazón"),
    PSYCHOLOGY("Mente"),
    LOCAL_FIRE_DEPARTMENT("Energía"),
    TERRAIN("Montaña"),
}

enum class ProfileAvatarShape(val label: String) {
    COOKIE_9("Galleta"),
    CLOVER_4("Trébol"),
    SUNNY("Sol"),
    FLOWER("Flor"),
    SOFT_BURST("Destello"),
    ARCH("Arco"),
    CIRCLE("Círculo"),
    HEART("Corazón"),
}

data class UserProfile(
    val displayName: String = "",
    val motto: String = "",
    val avatarMode: AvatarMode = AvatarMode.INITIALS,
    val avatarIconKey: ProfileAvatarIconKey = ProfileAvatarIconKey.SPA,
    val avatarPhotoRelativePath: String? = null,
    val avatarShape: ProfileAvatarShape = ProfileAvatarShape.COOKIE_9,
    val weeklyGoalDays: Int = 4,
)

data class WeeklyGoalRecord(
    val weekStartEpochDay: Long,
    val targetDays: Int,
    val completedDays: Int,
    val metGoal: Boolean,
)

data class StorageBreakdown(
    val imagesBytes: Long = 0L,
    val videosBytes: Long = 0L,
    val audioBytes: Long = 0L,
    val drawingsBytes: Long = 0L,
    val profileBytes: Long = 0L,
    val imagesCount: Int = 0,
    val videosCount: Int = 0,
    val audioCount: Int = 0,
    val drawingsCount: Int = 0,
) {
    val totalBytes: Long
        get() = imagesBytes + videosBytes + audioBytes + drawingsBytes + profileBytes
}

enum class MilestoneType {
    FIRST_ENTRY,
    STREAK_7,
    ENTRIES_10,
    ENTRIES_50,
    FIRST_DRAWING,
    MEDIA_10,
    WORDS_5000,
    WEEKLY_GOAL_MET,
}

data class ProfileMilestone(
    val type: MilestoneType,
    val title: String,
    val description: String,
    val unlocked: Boolean,
    val progressCurrent: Int,
    val progressTarget: Int,
)

// Not annotated @Immutable / @Stable because it holds collection properties.
data class ProfileOverview(
    val profile: UserProfile = UserProfile(),
    val selectedGoals: Set<UserGoal> = emptySet(),
    val totalEntries: Int = 0,
    val favoritesCount: Int = 0,
    val draftsCount: Int = 0,
    val trashCount: Int = 0,
    val currentStreakDays: Int = 0,
    val longestStreakDays: Int = 0,
    val mediaMemoriesCount: Int = 0,
    val totalWords: Int = 0,
    val daysWrittenThisWeek: Int = 0,
    val writtenWeekdays: Set<Int> = emptySet(),
    val memberSinceEpochMs: Long? = null,
    val weeklyHistory: List<WeeklyGoalRecord> = emptyList(),
    val milestones: List<ProfileMilestone> = emptyList(),
    val storage: StorageBreakdown = StorageBreakdown(),
)
