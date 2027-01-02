package com.chjulian.journal.data.assistant

import com.chjulian.journal.domain.model.PromptCategory
import com.chjulian.journal.domain.model.ReflectionContext
import com.chjulian.journal.domain.model.UserGoal
import com.chjulian.journal.resources.R as StringsR
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalReflectionAssistantTest {

    private val templateTitles = mapOf(
        StringsR.string.data_template_morning_title to "Mañana intencional",
        StringsR.string.data_template_evening_title to "Cierre nocturno",
        StringsR.string.data_template_gratitude_title to "Gratitud rápida",
        StringsR.string.data_template_weekly_title to "Revisión semanal",
    )

    private val assistant = LocalReflectionAssistant { resId ->
        templateTitles[resId] ?: "## Prompt $resId\n- "
    }

    @Test
    fun `getTemplates returns 4 non-empty structured markdown templates`() {
        val templates = assistant.getTemplates()

        assertEquals(4, templates.size)
        assertTrue(templates.all { it.isTemplate })
        assertTrue(templates.all { it.category == PromptCategory.TEMPLATE })
        assertTrue(templates.all { it.title.isNotBlank() && it.text.contains("## ") })

        val titles = templates.map { it.title }
        assertTrue("Mañana intencional" in titles)
        assertTrue("Cierre nocturno" in titles)
        assertTrue("Gratitud rápida" in titles)
        assertTrue("Revisión semanal" in titles)
    }

    @Test
    fun `suggestPrompts prioritizes gentle mindfulness and gratitude when mood is low`() {
        val context = ReflectionContext(
            hourOfDay = 8,
            selectedGoals = emptySet(),
            recentAverageMood = 1.8f,
        )

        val suggestions = assistant.suggestPrompts(context)
        assertTrue(suggestions.isNotEmpty())
        assertTrue(suggestions.none { it.isTemplate })

        val topCategories = suggestions.take(3).map { it.category }
        assertTrue(
            topCategories.all {
                it == PromptCategory.MINDFULNESS || it == PromptCategory.GRATITUDE
            },
        )
    }

    @Test
    fun `suggestPrompts prioritizes selected goal categories`() {
        val context = ReflectionContext(
            hourOfDay = 15,
            selectedGoals = setOf(UserGoal.MEMORIES),
            recentAverageMood = 4.0f,
        )

        val suggestions = assistant.suggestPrompts(context)
        assertEquals(PromptCategory.MEMORIES, suggestions.first().category)
    }

    @Test
    fun `suggestPrompts prioritizes morning goals over evening reflection in morning`() {
        val morningContext = ReflectionContext(hourOfDay = 8)
        val eveningContext = ReflectionContext(hourOfDay = 21)

        val morningFirst = assistant.suggestPrompts(morningContext).first()
        val eveningFirst = assistant.suggestPrompts(eveningContext).first()

        assertNotEquals(morningFirst.id, eveningFirst.id)
        assertTrue(
            morningFirst.category == PromptCategory.GOALS ||
                morningFirst.category == PromptCategory.ENERGY ||
                morningFirst.category == PromptCategory.GRATITUDE,
        )
        assertTrue(
            eveningFirst.category == PromptCategory.REFLECTION ||
                eveningFirst.category == PromptCategory.GRATITUDE ||
                eveningFirst.category == PromptCategory.MEMORIES,
        )
    }

    @Test
    fun `suggestPrompts respects category filter`() {
        val context = ReflectionContext(
            hourOfDay = 10,
            categoryFilter = PromptCategory.ENERGY,
        )

        val suggestions = assistant.suggestPrompts(context)
        assertEquals(4, suggestions.size)
        assertTrue(suggestions.all { it.category == PromptCategory.ENERGY })
        assertFalse(suggestions.any { it.isTemplate })
    }

    @Test
    fun `suggestPrompts returns templates when category filter is TEMPLATE`() {
        val context = ReflectionContext(
            hourOfDay = 10,
            categoryFilter = PromptCategory.TEMPLATE,
        )

        assertEquals(assistant.getTemplates(), assistant.suggestPrompts(context))
    }

    @Test
    fun `suggestPrompts rotates deterministically with seedOffset`() {
        val base = ReflectionContext(hourOfDay = 20, seedOffset = 0)
        val refreshed = ReflectionContext(hourOfDay = 20, seedOffset = 1)

        val firstRun = assistant.suggestPrompts(base)
        val secondRun = assistant.suggestPrompts(base)
        val offsetRun = assistant.suggestPrompts(refreshed)

        assertEquals(firstRun, secondRun)
        assertNotEquals(firstRun.first().id, offsetRun.first().id)
        assertEquals(firstRun[1].id, offsetRun[0].id)
    }
}
