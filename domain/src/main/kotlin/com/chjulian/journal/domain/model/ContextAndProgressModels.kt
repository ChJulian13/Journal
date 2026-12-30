package com.chjulian.journal.domain.model

data class LocationSnapshot(
    val latitude: Double,
    val longitude: Double,
    val placeName: String,
)

enum class HealthSource {
    HEALTH_CONNECT,
    MANUAL,
}

data class HealthSnapshot(
    val stepsCount: Int = 0,
    val sleepMinutes: Int = 0,
    val activeMinutes: Int = 0,
    val source: HealthSource = HealthSource.MANUAL,
) {
    val hasData: Boolean
        get() = stepsCount > 0 || sleepMinutes > 0 || activeMinutes > 0
}

enum class HealthConnectAvailability {
    AVAILABLE,
    UPDATE_REQUIRED,
    NOT_SUPPORTED,
}

enum class ProgressPeriod(val label: String) {
    WEEK("Semana"),
    MONTH("Mes"),
    YEAR("Año"),
}

enum class ActivityHourBucket(val label: String) {
    MORNING("Mañana"),
    AFTERNOON("Tarde"),
    EVENING("Noche"),
    NIGHT("Madrugada"),
}

data class DayMoodSummary(
    val epochDay: Long,
    val entryCount: Int,
    val dominantMood: Mood?,
    val averageMoodLevel: Float?,
)

data class MoodTrendPoint(
    val label: String,
    val epochDay: Long,
    val averageMood: Float,
    val entryCount: Int,
)

data class FrequentTopic(
    val word: String,
    val count: Int,
)

data class TagMoodCorrelation(
    val tagName: String,
    val averageMood: Float,
    val entryCount: Int,
)

data class ProgressSnapshot(
    val period: ProgressPeriod,
    val totalEntries: Int = 0,
    val periodEntries: Int = 0,
    val totalWords: Int = 0,
    val averageWordsPerEntry: Int = 0,
    val currentStreakDays: Int = 0,
    val longestStreakDays: Int = 0,
    val mostActiveBucket: ActivityHourBucket? = null,
    val averageMoodLevel: Float? = null,
    val calendarDays: List<DayMoodSummary> = emptyList(),
    val moodTrend: List<MoodTrendPoint> = emptyList(),
    val moodDistribution: Map<Mood, Int> = emptyMap(),
    val frequentTopics: List<FrequentTopic> = emptyList(),
    val tagMoodCorrelations: List<TagMoodCorrelation> = emptyList(),
    val averageSteps: Int? = null,
    val averageSleepMinutes: Int? = null,
    val averageActiveMinutes: Int? = null,
)

enum class PromptCategory(val label: String, val emoji: String) {
    GRATITUDE("Gratitud", "🙏"),
    MINDFULNESS("Calma", "🌿"),
    REFLECTION("Reflexión", "💭"),
    GOALS("Metas", "🎯"),
    MEMORIES("Recuerdos", "📸"),
    ENERGY("Energía", "⚡"),
    TEMPLATE("Plantilla", "📝"),
}

data class WritingPrompt(
    val id: String,
    val category: PromptCategory,
    val title: String,
    val text: String,
    val isTemplate: Boolean = false,
)

data class ReflectionContext(
    val hourOfDay: Int,
    val selectedGoals: Set<UserGoal> = emptySet(),
    val recentAverageMood: Float? = null,
    val currentStreakDays: Int = 0,
    val categoryFilter: PromptCategory? = null,
    val seedOffset: Int = 0,
)

data class OnThisDayMemory(
    val entry: JournalEntry,
    val label: String,
)

data class ReminderSlot(
    val id: String,
    val label: String,
    val hour: Int,
    val minute: Int,
    val enabled: Boolean = false,
    val daysOfWeek: Set<Int> = setOf(1, 2, 3, 4, 5, 6, 7),
)

data class ReminderConfig(
    val slots: List<ReminderSlot> = defaultSlots(),
    val skipIfWrittenToday: Boolean = true,
) {
    companion object {
        const val SLOT_MORNING = "morning"
        const val SLOT_AFTERNOON = "afternoon"
        const val SLOT_EVENING = "evening"

        fun defaultSlots(): List<ReminderSlot> = listOf(
            ReminderSlot(
                id = SLOT_MORNING,
                label = "Mañana",
                hour = 7,
                minute = 30,
                enabled = false,
            ),
            ReminderSlot(
                id = SLOT_AFTERNOON,
                label = "Tarde",
                hour = 14,
                minute = 0,
                enabled = false,
            ),
            ReminderSlot(
                id = SLOT_EVENING,
                label = "Noche",
                hour = 21,
                minute = 0,
                enabled = false,
            ),
        )
    }
}
