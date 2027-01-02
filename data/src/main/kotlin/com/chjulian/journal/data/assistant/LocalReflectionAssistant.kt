package com.chjulian.journal.data.assistant

import android.content.Context
import androidx.annotation.StringRes
import com.chjulian.journal.data.i18n.LocalizedContextHelper
import com.chjulian.journal.domain.model.PromptCategory
import com.chjulian.journal.domain.model.ReflectionContext
import com.chjulian.journal.domain.model.UserGoal
import com.chjulian.journal.domain.model.WritingPrompt
import com.chjulian.journal.domain.repository.ReflectionAssistant
import com.chjulian.journal.resources.R as StringsR
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LocalReflectionAssistant internal constructor(
    private val resolveString: (Int) -> String,
) : ReflectionAssistant {

    @Inject
    constructor(
        @ApplicationContext context: Context,
    ) : this(
        resolveString = { resId ->
            LocalizedContextHelper.wrap(context).getString(resId)
        },
    )

    private data class PromptEntry(
        val id: String,
        val category: PromptCategory,
        @StringRes val titleRes: Int,
        @StringRes val textRes: Int,
        val gentle: Boolean = false,
        val morningBoost: Boolean = false,
        val afternoonBoost: Boolean = false,
        val eveningBoost: Boolean = false,
    ) {
        fun toWritingPrompt(resolve: (Int) -> String): WritingPrompt = WritingPrompt(
            id = id,
            category = category,
            title = resolve(titleRes),
            text = resolve(textRes),
        )
    }

    private data class TemplateEntry(
        val id: String,
        @StringRes val titleRes: Int,
        @StringRes val textRes: Int,
    ) {
        fun toWritingPrompt(resolve: (Int) -> String): WritingPrompt = WritingPrompt(
            id = id,
            category = PromptCategory.TEMPLATE,
            title = resolve(titleRes),
            text = resolve(textRes),
            isTemplate = true,
        )
    }

    private val promptCatalog: List<PromptEntry> = listOf(
        // GRATITUDE (4)
        PromptEntry(
            id = "grat_1",
            category = PromptCategory.GRATITUDE,
            titleRes = StringsR.string.data_prompt_grat_1_title,
            textRes = StringsR.string.data_prompt_grat_1_text,
            gentle = true,
            eveningBoost = true,
        ),
        PromptEntry(
            id = "grat_2",
            category = PromptCategory.GRATITUDE,
            titleRes = StringsR.string.data_prompt_grat_2_title,
            textRes = StringsR.string.data_prompt_grat_2_text,
            gentle = true,
            afternoonBoost = true,
            eveningBoost = true,
        ),
        PromptEntry(
            id = "grat_3",
            category = PromptCategory.GRATITUDE,
            titleRes = StringsR.string.data_prompt_grat_3_title,
            textRes = StringsR.string.data_prompt_grat_3_text,
            gentle = true,
            morningBoost = true,
        ),
        PromptEntry(
            id = "grat_4",
            category = PromptCategory.GRATITUDE,
            titleRes = StringsR.string.data_prompt_grat_4_title,
            textRes = StringsR.string.data_prompt_grat_4_text,
            morningBoost = true,
            eveningBoost = true,
        ),
        // MINDFULNESS (4)
        PromptEntry(
            id = "mind_1",
            category = PromptCategory.MINDFULNESS,
            titleRes = StringsR.string.data_prompt_mind_1_title,
            textRes = StringsR.string.data_prompt_mind_1_text,
            gentle = true,
            afternoonBoost = true,
            eveningBoost = true,
        ),
        PromptEntry(
            id = "mind_2",
            category = PromptCategory.MINDFULNESS,
            titleRes = StringsR.string.data_prompt_mind_2_title,
            textRes = StringsR.string.data_prompt_mind_2_text,
            gentle = true,
            afternoonBoost = true,
        ),
        PromptEntry(
            id = "mind_3",
            category = PromptCategory.MINDFULNESS,
            titleRes = StringsR.string.data_prompt_mind_3_title,
            textRes = StringsR.string.data_prompt_mind_3_text,
            gentle = true,
            eveningBoost = true,
        ),
        PromptEntry(
            id = "mind_4",
            category = PromptCategory.MINDFULNESS,
            titleRes = StringsR.string.data_prompt_mind_4_title,
            textRes = StringsR.string.data_prompt_mind_4_text,
            gentle = true,
            morningBoost = true,
            afternoonBoost = true,
        ),
        // REFLECTION (4)
        PromptEntry(
            id = "refl_1",
            category = PromptCategory.REFLECTION,
            titleRes = StringsR.string.data_prompt_refl_1_title,
            textRes = StringsR.string.data_prompt_refl_1_text,
            eveningBoost = true,
        ),
        PromptEntry(
            id = "refl_2",
            category = PromptCategory.REFLECTION,
            titleRes = StringsR.string.data_prompt_refl_2_title,
            textRes = StringsR.string.data_prompt_refl_2_text,
            gentle = true,
            eveningBoost = true,
        ),
        PromptEntry(
            id = "refl_3",
            category = PromptCategory.REFLECTION,
            titleRes = StringsR.string.data_prompt_refl_3_title,
            textRes = StringsR.string.data_prompt_refl_3_text,
            afternoonBoost = true,
            eveningBoost = true,
        ),
        PromptEntry(
            id = "refl_4",
            category = PromptCategory.REFLECTION,
            titleRes = StringsR.string.data_prompt_refl_4_title,
            textRes = StringsR.string.data_prompt_refl_4_text,
            eveningBoost = true,
        ),
        // GOALS (4)
        PromptEntry(
            id = "goal_1",
            category = PromptCategory.GOALS,
            titleRes = StringsR.string.data_prompt_goal_1_title,
            textRes = StringsR.string.data_prompt_goal_1_text,
            morningBoost = true,
        ),
        PromptEntry(
            id = "goal_2",
            category = PromptCategory.GOALS,
            titleRes = StringsR.string.data_prompt_goal_2_title,
            textRes = StringsR.string.data_prompt_goal_2_text,
            morningBoost = true,
            afternoonBoost = true,
        ),
        PromptEntry(
            id = "goal_3",
            category = PromptCategory.GOALS,
            titleRes = StringsR.string.data_prompt_goal_3_title,
            textRes = StringsR.string.data_prompt_goal_3_text,
            morningBoost = true,
        ),
        PromptEntry(
            id = "goal_4",
            category = PromptCategory.GOALS,
            titleRes = StringsR.string.data_prompt_goal_4_title,
            textRes = StringsR.string.data_prompt_goal_4_text,
            afternoonBoost = true,
            eveningBoost = true,
        ),
        // MEMORIES (4)
        PromptEntry(
            id = "mem_1",
            category = PromptCategory.MEMORIES,
            titleRes = StringsR.string.data_prompt_mem_1_title,
            textRes = StringsR.string.data_prompt_mem_1_text,
            eveningBoost = true,
        ),
        PromptEntry(
            id = "mem_2",
            category = PromptCategory.MEMORIES,
            titleRes = StringsR.string.data_prompt_mem_2_title,
            textRes = StringsR.string.data_prompt_mem_2_text,
            afternoonBoost = true,
            eveningBoost = true,
        ),
        PromptEntry(
            id = "mem_3",
            category = PromptCategory.MEMORIES,
            titleRes = StringsR.string.data_prompt_mem_3_title,
            textRes = StringsR.string.data_prompt_mem_3_text,
            gentle = true,
            eveningBoost = true,
        ),
        PromptEntry(
            id = "mem_4",
            category = PromptCategory.MEMORIES,
            titleRes = StringsR.string.data_prompt_mem_4_title,
            textRes = StringsR.string.data_prompt_mem_4_text,
            afternoonBoost = true,
            eveningBoost = true,
        ),
        // ENERGY (4)
        PromptEntry(
            id = "ener_1",
            category = PromptCategory.ENERGY,
            titleRes = StringsR.string.data_prompt_ener_1_title,
            textRes = StringsR.string.data_prompt_ener_1_text,
            morningBoost = true,
            afternoonBoost = true,
        ),
        PromptEntry(
            id = "ener_2",
            category = PromptCategory.ENERGY,
            titleRes = StringsR.string.data_prompt_ener_2_title,
            textRes = StringsR.string.data_prompt_ener_2_text,
            afternoonBoost = true,
        ),
        PromptEntry(
            id = "ener_3",
            category = PromptCategory.ENERGY,
            titleRes = StringsR.string.data_prompt_ener_3_title,
            textRes = StringsR.string.data_prompt_ener_3_text,
            morningBoost = true,
        ),
        PromptEntry(
            id = "ener_4",
            category = PromptCategory.ENERGY,
            titleRes = StringsR.string.data_prompt_ener_4_title,
            textRes = StringsR.string.data_prompt_ener_4_text,
            gentle = true,
            afternoonBoost = true,
            eveningBoost = true,
        ),
    )

    private val templateCatalog: List<TemplateEntry> = listOf(
        TemplateEntry(
            id = "tpl_morning",
            titleRes = StringsR.string.data_template_morning_title,
            textRes = StringsR.string.data_template_morning_text,
        ),
        TemplateEntry(
            id = "tpl_evening",
            titleRes = StringsR.string.data_template_evening_title,
            textRes = StringsR.string.data_template_evening_text,
        ),
        TemplateEntry(
            id = "tpl_gratitude",
            titleRes = StringsR.string.data_template_gratitude_title,
            textRes = StringsR.string.data_template_gratitude_text,
        ),
        TemplateEntry(
            id = "tpl_weekly",
            titleRes = StringsR.string.data_template_weekly_title,
            textRes = StringsR.string.data_template_weekly_text,
        ),
    )

    override fun suggestPrompts(context: ReflectionContext): List<WritingPrompt> {
        if (context.categoryFilter == PromptCategory.TEMPLATE) {
            return getTemplates()
        }

        val candidates = promptCatalog.filter { entry ->
            context.categoryFilter == null || entry.category == context.categoryFilter
        }
        if (candidates.isEmpty()) return emptyList()

        val sorted = candidates.sortedWith(
            compareByDescending<PromptEntry> { score(it, context) }
                .thenBy { it.id },
        )

        val offset = context.seedOffset.mod(sorted.size)
        val rotated = if (offset == 0) {
            sorted
        } else {
            sorted.drop(offset) + sorted.take(offset)
        }

        val limit = if (context.categoryFilter == null) DEFAULT_SUGGESTION_LIMIT else rotated.size
        return rotated.take(limit).map { it.toWritingPrompt(resolveString) }
    }

    override fun getTemplates(): List<WritingPrompt> =
        templateCatalog.map { it.toWritingPrompt(resolveString) }

    private fun score(entry: PromptEntry, context: ReflectionContext): Int {
        var score = 0
        val hour = context.hourOfDay.coerceIn(0, 23)
        when (hour) {
            in 5..11 -> {
                if (entry.morningBoost) score += 3
                if (entry.category == PromptCategory.GOALS ||
                    entry.category == PromptCategory.ENERGY
                ) {
                    score += 1
                }
            }
            in 12..17 -> if (entry.afternoonBoost) score += 3
            else -> {
                if (entry.eveningBoost) score += 3
                if (entry.category == PromptCategory.REFLECTION ||
                    entry.category == PromptCategory.GRATITUDE
                ) {
                    score += 1
                }
            }
        }

        val goalCategories = context.selectedGoals.mapTo(mutableSetOf()) { it.toPromptCategory() }
        if (entry.category in goalCategories) {
            score += 4
        }

        val recentMood = context.recentAverageMood
        if (recentMood != null && recentMood < LOW_MOOD_THRESHOLD) {
            if (entry.gentle) score += 6
            if (entry.category == PromptCategory.MINDFULNESS ||
                entry.category == PromptCategory.GRATITUDE
            ) {
                score += 3
            }
            if (entry.category == PromptCategory.GOALS) {
                score -= 2
            }
        }

        if (context.currentStreakDays >= 7 &&
            (entry.category == PromptCategory.MEMORIES ||
                entry.category == PromptCategory.REFLECTION)
        ) {
            score += 1
        }

        return score
    }

    private fun UserGoal.toPromptCategory(): PromptCategory = when (this) {
        UserGoal.GRATITUDE -> PromptCategory.GRATITUDE
        UserGoal.MINDFULNESS -> PromptCategory.MINDFULNESS
        UserGoal.SELF_REFLECTION -> PromptCategory.REFLECTION
        UserGoal.GOALS -> PromptCategory.GOALS
        UserGoal.MEMORIES -> PromptCategory.MEMORIES
    }

    private companion object {
        const val LOW_MOOD_THRESHOLD = 2.5f
        const val DEFAULT_SUGGESTION_LIMIT = 6
    }
}
