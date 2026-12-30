package com.chjulian.journal.data.assistant

import com.chjulian.journal.domain.model.PromptCategory
import com.chjulian.journal.domain.model.ReflectionContext
import com.chjulian.journal.domain.model.UserGoal
import com.chjulian.journal.domain.model.WritingPrompt
import com.chjulian.journal.domain.repository.ReflectionAssistant
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LocalReflectionAssistant @Inject constructor() : ReflectionAssistant {

    private data class PromptEntry(
        val prompt: WritingPrompt,
        val gentle: Boolean = false,
        val morningBoost: Boolean = false,
        val afternoonBoost: Boolean = false,
        val eveningBoost: Boolean = false,
    )

    private val promptCatalog: List<PromptEntry> = listOf(
        // GRATITUDE (4)
        PromptEntry(
            prompt = WritingPrompt(
                id = "grat_1",
                category = PromptCategory.GRATITUDE,
                title = "Tres pequeñas luces",
                text = "¿Qué tres cosas sencillas agradeces hoy aunque el día haya sido normal?",
            ),
            gentle = true,
            eveningBoost = true,
        ),
        PromptEntry(
            prompt = WritingPrompt(
                id = "grat_2",
                category = PromptCategory.GRATITUDE,
                title = "Alguien que sumó",
                text = "¿Quién tuvo un gesto amable contigo recientemente y cómo te hizo sentir?",
            ),
            gentle = true,
            afternoonBoost = true,
            eveningBoost = true,
        ),
        PromptEntry(
            prompt = WritingPrompt(
                id = "grat_3",
                category = PromptCategory.GRATITUDE,
                title = "Agradecimiento corporal",
                text = "¿Qué ha hecho hoy tu cuerpo por ti que merece un momento de gratitud?",
            ),
            gentle = true,
            morningBoost = true,
        ),
        PromptEntry(
            prompt = WritingPrompt(
                id = "grat_4",
                category = PromptCategory.GRATITUDE,
                title = "Lo que das por hecho",
                text = "Elige una comodidad cotidiana y escribe por qué valoras tenerla en tu vida.",
            ),
            morningBoost = true,
            eveningBoost = true,
        ),
        // MINDFULNESS (4)
        PromptEntry(
            prompt = WritingPrompt(
                id = "mind_1",
                category = PromptCategory.MINDFULNESS,
                title = "Pausa suave",
                text = "Si pudieras quitarte un peso hoy sin dar explicaciones, ¿cuál sería?",
            ),
            gentle = true,
            afternoonBoost = true,
            eveningBoost = true,
        ),
        PromptEntry(
            prompt = WritingPrompt(
                id = "mind_2",
                category = PromptCategory.MINDFULNESS,
                title = "Mapa de sensaciones",
                text = "Describe en pocas líneas dónde sientes calma o tensión en tu cuerpo ahora mismo.",
            ),
            gentle = true,
            afternoonBoost = true,
        ),
        PromptEntry(
            prompt = WritingPrompt(
                id = "mind_3",
                category = PromptCategory.MINDFULNESS,
                title = "Amabilidad contigo",
                text = "¿Qué le dirías a alguien que quieres si estuviera pasando por tu mismo día?",
            ),
            gentle = true,
            eveningBoost = true,
        ),
        PromptEntry(
            prompt = WritingPrompt(
                id = "mind_4",
                category = PromptCategory.MINDFULNESS,
                title = "Un instante presente",
                text = "Anota un sonido, un aroma y una imagen que estés percibiendo en este momento.",
            ),
            gentle = true,
            morningBoost = true,
            afternoonBoost = true,
        ),
        // REFLECTION (4)
        PromptEntry(
            prompt = WritingPrompt(
                id = "refl_1",
                category = PromptCategory.REFLECTION,
                title = "Lo que te sorprendió",
                text = "¿Qué momento de hoy no salió como esperabas y qué te enseñó sobre ti?",
            ),
            eveningBoost = true,
        ),
        PromptEntry(
            prompt = WritingPrompt(
                id = "refl_2",
                category = PromptCategory.REFLECTION,
                title = "Una emoción con nombre",
                text = "¿Cuál ha sido la emoción protagonista de hoy y qué crees que intenta pedirte?",
            ),
            gentle = true,
            eveningBoost = true,
        ),
        PromptEntry(
            prompt = WritingPrompt(
                id = "refl_3",
                category = PromptCategory.REFLECTION,
                title = "Conversación interna",
                text = "¿Qué pensamiento se ha repetido en tu mente hoy? ¿Es útil o puedes soltarlo?",
            ),
            afternoonBoost = true,
            eveningBoost = true,
        ),
        PromptEntry(
            prompt = WritingPrompt(
                id = "refl_4",
                category = PromptCategory.REFLECTION,
                title = "Si cerraras el capítulo",
                text = "Si el día de hoy fuera una escena de película, ¿qué título le pondrías y por qué?",
            ),
            eveningBoost = true,
        ),
        // GOALS (4)
        PromptEntry(
            prompt = WritingPrompt(
                id = "goal_1",
                category = PromptCategory.GOALS,
                title = "La prioridad del día",
                text = "¿Cuál es la única cosa que, si la avanzas hoy, hará que sientas el día cumplido?",
            ),
            morningBoost = true,
        ),
        PromptEntry(
            prompt = WritingPrompt(
                id = "goal_2",
                category = PromptCategory.GOALS,
                title = "Paso mínimo viable",
                text = "Elige una meta que vienes posponiendo. ¿Cuál sería un paso de solo 10 minutos?",
            ),
            morningBoost = true,
            afternoonBoost = true,
        ),
        PromptEntry(
            prompt = WritingPrompt(
                id = "goal_3",
                category = PromptCategory.GOALS,
                title = "Obstáculo previsto",
                text = "¿Qué distracción o dificultad podría frenarte hoy y cómo vas a responder a ella?",
            ),
            morningBoost = true,
        ),
        PromptEntry(
            prompt = WritingPrompt(
                id = "goal_4",
                category = PromptCategory.GOALS,
                title = "Hábito en construcción",
                text = "¿Qué hábito estás cuidando ahora y qué pequeña señal te recuerda sostenerlo?",
            ),
            afternoonBoost = true,
            eveningBoost = true,
        ),
        // MEMORIES (4)
        PromptEntry(
            prompt = WritingPrompt(
                id = "mem_1",
                category = PromptCategory.MEMORIES,
                title = "Una escena para guardar",
                text = "Describe un instante de los últimos días que te gustaría recordar dentro de un año.",
            ),
            eveningBoost = true,
        ),
        PromptEntry(
            prompt = WritingPrompt(
                id = "mem_2",
                category = PromptCategory.MEMORIES,
                title = "Un lugar con historia",
                text = "¿Qué rincón visitaste recientemente y qué detalles lo hacen especial para ti?",
            ),
            afternoonBoost = true,
            eveningBoost = true,
        ),
        PromptEntry(
            prompt = WritingPrompt(
                id = "mem_3",
                category = PromptCategory.MEMORIES,
                title = "Una risa compartida",
                text = "Cuenta una anécdota ligera o divertida que te sacó una sonrisa esta semana.",
            ),
            gentle = true,
            eveningBoost = true,
        ),
        PromptEntry(
            prompt = WritingPrompt(
                id = "mem_4",
                category = PromptCategory.MEMORIES,
                title = "Banda sonora de hoy",
                text = "Si pudieras asociar una canción o sonido a esta etapa de tu vida, ¿cuál elegirías?",
            ),
            afternoonBoost = true,
            eveningBoost = true,
        ),
        // ENERGY (4)
        PromptEntry(
            prompt = WritingPrompt(
                id = "ener_1",
                category = PromptCategory.ENERGY,
                title = "Fuente de impulso",
                text = "¿Qué actividad o persona te recargó la energía hoy? ¿Cómo podrías repetirla?",
            ),
            morningBoost = true,
            afternoonBoost = true,
        ),
        PromptEntry(
            prompt = WritingPrompt(
                id = "ener_2",
                category = PromptCategory.ENERGY,
                title = "Fuga silenciosa",
                text = "¿Qué te quitó más energía de la esperada hoy y qué límite sano te ayudaría?",
            ),
            afternoonBoost = true,
        ),
        PromptEntry(
            prompt = WritingPrompt(
                id = "ener_3",
                category = PromptCategory.ENERGY,
                title = "Intención de ritmo",
                text = "¿A qué ritmo necesitas vivir las próximas horas: foco, descanso o movimiento?",
            ),
            morningBoost = true,
        ),
        PromptEntry(
            prompt = WritingPrompt(
                id = "ener_4",
                category = PromptCategory.ENERGY,
                title = "Descanso real",
                text = "¿Qué forma de descanso te nutre de verdad cuando notas la mente saturada?",
            ),
            gentle = true,
            afternoonBoost = true,
            eveningBoost = true,
        ),
    )

    private val templateCatalog: List<WritingPrompt> = listOf(
        WritingPrompt(
            id = "tpl_morning",
            category = PromptCategory.TEMPLATE,
            title = "Mañana intencional",
            text = """
                ## Cómo llego a hoy
                - 

                ## Tres agradecimientos
                1. 
                2. 
                3. 

                ## Mi prioridad principal
                - 

                ## Cómo quiero sentirme hoy
                - 
            """.trimIndent(),
            isTemplate = true,
        ),
        WritingPrompt(
            id = "tpl_evening",
            category = PromptCategory.TEMPLATE,
            title = "Cierre nocturno",
            text = """
                ## Lo mejor de hoy
                - 

                ## Un aprendizaje o reto
                - 

                ## Lo que suelto antes de dormir
                - 

                ## Una intención para mañana
                - 
            """.trimIndent(),
            isTemplate = true,
        ),
        WritingPrompt(
            id = "tpl_gratitude",
            category = PromptCategory.TEMPLATE,
            title = "Gratitud rápida",
            text = """
                ## Algo pequeño que me hizo bien
                - 

                ## Alguien a quien agradezco hoy
                - 

                ## Algo que valoro de mí hoy
                - 
            """.trimIndent(),
            isTemplate = true,
        ),
        WritingPrompt(
            id = "tpl_weekly",
            category = PromptCategory.TEMPLATE,
            title = "Revisión semanal",
            text = """
                ## Logros y momentos clave
                - 

                ## ¿Qué me dio energía?
                - 

                ## ¿Qué me drenó energía?
                - 

                ## Enfoque para la próxima semana
                - 
            """.trimIndent(),
            isTemplate = true,
        ),
    )

    override fun suggestPrompts(context: ReflectionContext): List<WritingPrompt> {
        if (context.categoryFilter == PromptCategory.TEMPLATE) {
            return getTemplates()
        }

        val candidates = promptCatalog.filter { entry ->
            context.categoryFilter == null || entry.prompt.category == context.categoryFilter
        }
        if (candidates.isEmpty()) return emptyList()

        val sorted = candidates.sortedWith(
            compareByDescending<PromptEntry> { score(it, context) }
                .thenBy { it.prompt.id },
        )

        val offset = context.seedOffset.mod(sorted.size)
        val rotated = if (offset == 0) {
            sorted
        } else {
            sorted.drop(offset) + sorted.take(offset)
        }

        val limit = if (context.categoryFilter == null) DEFAULT_SUGGESTION_LIMIT else rotated.size
        return rotated.take(limit).map { it.prompt }
    }

    override fun getTemplates(): List<WritingPrompt> = templateCatalog

    private fun score(entry: PromptEntry, context: ReflectionContext): Int {
        var score = 0
        val hour = context.hourOfDay.coerceIn(0, 23)
        when (hour) {
            in 5..11 -> {
                if (entry.morningBoost) score += 3
                if (entry.prompt.category == PromptCategory.GOALS ||
                    entry.prompt.category == PromptCategory.ENERGY
                ) {
                    score += 1
                }
            }
            in 12..17 -> if (entry.afternoonBoost) score += 3
            else -> {
                if (entry.eveningBoost) score += 3
                if (entry.prompt.category == PromptCategory.REFLECTION ||
                    entry.prompt.category == PromptCategory.GRATITUDE
                ) {
                    score += 1
                }
            }
        }

        val goalCategories = context.selectedGoals.mapTo(mutableSetOf()) { it.toPromptCategory() }
        if (entry.prompt.category in goalCategories) {
            score += 4
        }

        val recentMood = context.recentAverageMood
        if (recentMood != null && recentMood < LOW_MOOD_THRESHOLD) {
            if (entry.gentle) score += 6
            if (entry.prompt.category == PromptCategory.MINDFULNESS ||
                entry.prompt.category == PromptCategory.GRATITUDE
            ) {
                score += 3
            }
            if (entry.prompt.category == PromptCategory.GOALS) {
                score -= 2
            }
        }

        if (context.currentStreakDays >= 7 &&
            (entry.prompt.category == PromptCategory.MEMORIES ||
                entry.prompt.category == PromptCategory.REFLECTION)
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
