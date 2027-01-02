package com.chjulian.journal.domain.usecase

import com.chjulian.journal.domain.model.ActivityHourBucket
import com.chjulian.journal.domain.model.DayMoodSummary
import com.chjulian.journal.domain.model.FrequentTopic
import com.chjulian.journal.domain.model.ProgressPeriod
import com.chjulian.journal.domain.model.ProgressSnapshot
import com.chjulian.journal.domain.model.JournalEntry
import com.chjulian.journal.domain.model.Mood
import com.chjulian.journal.domain.model.MoodTrendPoint
import com.chjulian.journal.domain.model.TagMoodCorrelation
import com.chjulian.journal.domain.repository.JournalRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject

class ObserveProgressUseCase @Inject constructor(
    private val journalRepository: JournalRepository,
) {
    operator fun invoke(
        period: ProgressPeriod,
        displayedMonth: YearMonth = YearMonth.now(),
        today: LocalDate = LocalDate.now(),
        zoneId: ZoneId = ZoneId.systemDefault(),
        locale: Locale = Locale.getDefault(),
    ): Flow<ProgressSnapshot> = journalRepository.observeActiveEntries().map { entries ->
        ProgressCalculator.compute(
            entries = entries,
            period = period,
            displayedMonth = displayedMonth,
            today = today,
            zoneId = zoneId,
            locale = locale,
        )
    }
}

object ProgressCalculator {

    private val wordRegex = Regex("[\\p{L}]{3,}")

    private val stopWords = setOf(
        // Spanish
        "que", "los", "las", "una", "uno", "unos", "unas", "del", "por", "para", "con",
        "sin", "sobre", "entre", "desde", "hasta", "como", "pero", "mas", "más", "muy",
        "también", "tambien", "todo", "toda", "todos", "todas", "este", "esta", "estos",
        "estas", "ese", "esa", "esos", "esas", "esto", "eso", "aqui", "aquí", "allí",
        "alli", "hoy", "ayer", "mañana", "manana", "fue", "era", "soy", "estoy", "esta",
        "está", "estan", "están", "tengo", "tiene", "tienen", "hacer", "hice", "hecho",
        "puede", "puedo", "ser", "son", "sus", "mis", "tus", "nos", "les", "hay", "habia",
        "había", "donde", "cuando", "quien", "porque", "aunque", "algo", "nada", "mucho",
        "poco", "otro", "otra", "otros", "otras", "mismo", "misma", "bien", "mal", "dia",
        "día", "dias", "días", "vez", "veces", "año", "años", "mes", "semana", "ahora",
        "despues", "después", "antes", "solo", "sólo", "siento", "sentí", "creo", "quiero",
        // English
        "the", "and", "for", "that", "this", "with", "from", "have", "has", "had", "was",
        "were", "are", "but", "not", "you", "your", "about", "into", "been", "would",
        "could", "should", "they", "them", "their", "just", "very", "more", "some", "out",
        "day", "today", "really", "like", "what", "when", "then",
    )

    fun compute(
        entries: List<JournalEntry>,
        period: ProgressPeriod,
        displayedMonth: YearMonth = YearMonth.now(),
        today: LocalDate = LocalDate.now(),
        zoneId: ZoneId = ZoneId.systemDefault(),
        locale: Locale = Locale.getDefault(),
    ): ProgressSnapshot {
        val active = entries.filter { !it.isDraft && it.deletedAtEpochMs == null }
        if (active.isEmpty()) {
            return ProgressSnapshot(period = period)
        }

        val withDate = active.map { entry ->
            val zdt = Instant.ofEpochMilli(entry.createdAtEpochMs).atZone(zoneId)
            entry to zdt
        }

        val (periodStart, periodEnd) = when (period) {
            ProgressPeriod.WEEK -> today.minusDays(6) to today
            ProgressPeriod.MONTH -> today.minusDays(29) to today
            ProgressPeriod.YEAR -> today.minusMonths(11).withDayOfMonth(1) to today
        }

        val periodPairs = withDate.filter { (_, zdt) ->
            val d = zdt.toLocalDate()
            !d.isBefore(periodStart) && !d.isAfter(periodEnd)
        }
        val periodEntries = periodPairs.map { it.first }

        val uniqueDays = withDate.map { it.second.toLocalDate() }.toSortedSet()
        val (currentStreak, longestStreak) = computeStreaks(uniqueDays, today)

        val totalWords = active.sumOf { it.wordCount }
        val avgWords = totalWords / active.size

        val mostActiveBucket = withDate
            .groupingBy { (_, zdt) -> hourToBucket(zdt.hour) }
            .eachCount()
            .maxByOrNull { it.value }
            ?.key

        val moodEntries = periodEntries.mapNotNull { it.mood }
        val avgMood = if (moodEntries.isEmpty()) null else moodEntries.map { it.level }.average().toFloat()
        val moodDistribution = moodEntries.groupingBy { it }.eachCount()

        val calendarDays = buildCalendarDays(withDate, displayedMonth)
        val trend = buildMoodTrend(periodPairs, period, periodStart, periodEnd, locale)
        val topics = extractFrequentTopics(periodEntries, limit = 10, locale = locale)
        val correlations = computeTagMoodCorrelations(periodEntries, limit = 6, locale = locale)

        val healthList = periodEntries.mapNotNull { it.health }
        val stepsList = healthList.map { it.stepsCount }.filter { it > 0 }
        val sleepList = healthList.map { it.sleepMinutes }.filter { it > 0 }
        val activeMinList = healthList.map { it.activeMinutes }.filter { it > 0 }

        return ProgressSnapshot(
            period = period,
            totalEntries = active.size,
            periodEntries = periodEntries.size,
            totalWords = totalWords,
            averageWordsPerEntry = avgWords,
            currentStreakDays = currentStreak,
            longestStreakDays = longestStreak,
            mostActiveBucket = mostActiveBucket,
            averageMoodLevel = avgMood,
            calendarDays = calendarDays,
            moodTrend = trend,
            moodDistribution = moodDistribution,
            frequentTopics = topics,
            tagMoodCorrelations = correlations,
            averageSteps = stepsList.takeIf { it.isNotEmpty() }?.average()?.toInt(),
            averageSleepMinutes = sleepList.takeIf { it.isNotEmpty() }?.average()?.toInt(),
            averageActiveMinutes = activeMinList.takeIf { it.isNotEmpty() }?.average()?.toInt(),
        )
    }

    internal fun computeStreaks(days: Set<LocalDate>, today: LocalDate): Pair<Int, Int> {
        if (days.isEmpty()) return 0 to 0
        val sorted = days.sorted()

        var longest = 1
        var run = 1
        for (i in 1 until sorted.size) {
            if (sorted[i] == sorted[i - 1].plusDays(1)) {
                run++
                if (run > longest) longest = run
            } else if (sorted[i] != sorted[i - 1]) {
                run = 1
            }
        }

        val anchor = when {
            today in days -> today
            today.minusDays(1) in days -> today.minusDays(1)
            else -> return 0 to longest
        }
        var current = 0
        var cursor = anchor
        while (cursor in days) {
            current++
            cursor = cursor.minusDays(1)
        }
        return current to longest
    }

    private fun hourToBucket(hour: Int): ActivityHourBucket = when (hour) {
        in 5..11 -> ActivityHourBucket.MORNING
        in 12..17 -> ActivityHourBucket.AFTERNOON
        in 18..22 -> ActivityHourBucket.EVENING
        else -> ActivityHourBucket.NIGHT
    }

    private fun buildCalendarDays(
        withDate: List<Pair<JournalEntry, java.time.ZonedDateTime>>,
        month: YearMonth,
    ): List<DayMoodSummary> {
        val byDay = withDate
            .filter { YearMonth.from(it.second.toLocalDate()) == month }
            .groupBy { it.second.toLocalDate().toEpochDay() }

        return byDay.entries
            .sortedBy { it.key }
            .map { (epochDay, pairs) ->
                val moods = pairs.mapNotNull { it.first.mood }
                val dominant = moods.groupingBy { it }.eachCount().maxByOrNull { it.value }?.key
                val avg = if (moods.isEmpty()) null else moods.map { it.level }.average().toFloat()
                DayMoodSummary(
                    epochDay = epochDay,
                    entryCount = pairs.size,
                    dominantMood = dominant,
                    averageMoodLevel = avg,
                )
            }
    }

    private fun buildMoodTrend(
        periodPairs: List<Pair<JournalEntry, java.time.ZonedDateTime>>,
        period: ProgressPeriod,
        start: LocalDate,
        end: LocalDate,
        locale: Locale,
    ): List<MoodTrendPoint> {
        val monthFormatter = DateTimeFormatter.ofPattern("MMM", locale)
        val dayLabelFormatter = DateTimeFormatter.ofPattern("EEE", locale)
        val monthDayFormatter = DateTimeFormatter.ofPattern("d MMM", locale)
        return when (period) {
            ProgressPeriod.YEAR -> {
                val byMonth = periodPairs.groupBy { YearMonth.from(it.second.toLocalDate()) }
                val result = mutableListOf<MoodTrendPoint>()
                var cursor = YearMonth.from(start)
                val endMonth = YearMonth.from(end)
                while (!cursor.isAfter(endMonth)) {
                    val moods = byMonth[cursor].orEmpty().mapNotNull { it.first.mood }
                    if (moods.isNotEmpty()) {
                        result.add(
                            MoodTrendPoint(
                                label = cursor.atDay(1).format(monthFormatter),
                                epochDay = cursor.atDay(1).toEpochDay(),
                                averageMood = moods.map { it.level }.average().toFloat(),
                                entryCount = moods.size,
                            ),
                        )
                    }
                    cursor = cursor.plusMonths(1)
                }
                result
            }

            ProgressPeriod.WEEK, ProgressPeriod.MONTH -> {
                val formatter = if (period == ProgressPeriod.WEEK) dayLabelFormatter else monthDayFormatter
                periodPairs
                    .groupBy { it.second.toLocalDate() }
                    .toSortedMap()
                    .mapNotNull { (date, list) ->
                        val moods = list.mapNotNull { it.first.mood }
                        if (moods.isEmpty()) {
                            null
                        } else {
                            MoodTrendPoint(
                                label = date.format(formatter),
                                epochDay = date.toEpochDay(),
                                averageMood = moods.map { it.level }.average().toFloat(),
                                entryCount = moods.size,
                            )
                        }
                    }
            }
        }
    }

    private fun extractFrequentTopics(
        entries: List<JournalEntry>,
        limit: Int,
        locale: Locale,
    ): List<FrequentTopic> {
        val counts = mutableMapOf<String, Int>()
        entries.forEach { entry ->
            val combined = "${entry.title} ${entry.bodyMarkdown}".lowercase(locale)
            wordRegex.findAll(combined)
                .map { it.value }
                .filter { it !in stopWords }
                .forEach { word -> counts[word] = (counts[word] ?: 0) + 1 }
        }
        return counts.entries
            .filter { it.value >= 2 }
            .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
            .take(limit)
            .map { FrequentTopic(word = it.key, count = it.value) }
    }

    private fun computeTagMoodCorrelations(
        entries: List<JournalEntry>,
        limit: Int,
        locale: Locale,
    ): List<TagMoodCorrelation> {
        val moodsByTag = mutableMapOf<String, MutableList<Int>>()
        entries.forEach { entry ->
            val moodLevel = entry.mood?.level ?: return@forEach
            entry.tags.forEach { tag ->
                val key = tag.name.trim().lowercase(locale)
                if (key.isNotBlank()) {
                    moodsByTag.getOrPut(key) { mutableListOf() }.add(moodLevel)
                }
            }
        }
        return moodsByTag.entries
            .map { (tag, levels) ->
                TagMoodCorrelation(
                    tagName = tag,
                    averageMood = levels.average().toFloat(),
                    entryCount = levels.size,
                )
            }
            .sortedWith(compareByDescending<TagMoodCorrelation> { it.averageMood }.thenByDescending { it.entryCount })
            .take(limit)
    }
}
