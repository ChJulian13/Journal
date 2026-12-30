package com.chjulian.journal.data.ai

import com.chjulian.journal.core.result.Try
import com.chjulian.journal.domain.model.AiGenerationState
import com.chjulian.journal.domain.model.AutoFormatStyle
import com.chjulian.journal.domain.model.LocalAiModelOption
import com.chjulian.journal.domain.model.LocalAiModelStatus
import com.chjulian.journal.domain.repository.LocalAiRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LocalAiRepositoryImpl @Inject constructor(
    private val modelDownloader: LocalAiModelDownloader,
    private val engineManager: LiteRtLmEngineManager,
) : LocalAiRepository {

    override fun observeModelStatus(): Flow<LocalAiModelStatus> = modelDownloader.status

    override suspend fun downloadModel(option: LocalAiModelOption): Try<Unit> =
        modelDownloader.downloadModel(option)

    override fun cancelDownload() {
        modelDownloader.cancelDownload()
    }

    override suspend fun importLocalModel(sourceUriString: String): Try<Unit> =
        modelDownloader.importLocalModel(sourceUriString)

    override suspend fun deleteModel(): Try<Unit> {
        engineManager.releaseEngine()
        return modelDownloader.deleteModel()
    }

    override fun streamReflection(entryText: String): Flow<AiGenerationState> = flow {
        val modelPath = modelDownloader.getReadyModelPath()
        if (modelPath == null) {
            emit(
                AiGenerationState.Error(
                    "No hay ningún modelo de IA local instalado. Descárgalo o impórtalo desde Ajustes.",
                ),
            )
            return@flow
        }
        val prompt = entryText.trim()
        if (prompt.isBlank()) {
            emit(AiGenerationState.Error("Escribe primero un poco en tu entrada para reflexionar."))
            return@flow
        }
        emitAll(
            engineManager.streamCompletion(
                modelPath = modelPath,
                systemPrompt = REFLECTION_SYSTEM_PROMPT,
                userPrompt = prompt,
                temperature = REFLECTION_TEMPERATURE,
            ),
        )
    }

    override fun streamAutoFormat(
        entryText: String,
        style: AutoFormatStyle,
    ): Flow<AiGenerationState> = flow {
        val modelPath = modelDownloader.getReadyModelPath()
        if (modelPath == null) {
            emit(
                AiGenerationState.Error(
                    "No hay ningún modelo de IA local instalado. Descárgalo o impórtalo desde Ajustes.",
                ),
            )
            return@flow
        }
        val prompt = entryText.trim()
        if (prompt.isBlank()) {
            emit(AiGenerationState.Error("Escribe primero texto en la entrada para auto-formatearlo."))
            return@flow
        }
        val systemPrompt = when (style) {
            AutoFormatStyle.SIMPLE -> AUTO_FORMAT_SIMPLE_PROMPT
            AutoFormatStyle.EXPRESSIVE -> AUTO_FORMAT_EXPRESSIVE_PROMPT
        }
        emitAll(
            engineManager.streamCompletion(
                modelPath = modelPath,
                systemPrompt = systemPrompt,
                userPrompt = prompt,
                temperature = AUTO_FORMAT_TEMPERATURE,
            ),
        )
    }

    override fun cancelGeneration() {
        engineManager.cancelGeneration()
    }

    override fun releaseEngine() {
        engineManager.releaseEngine()
    }

    companion object {
        private const val REFLECTION_TEMPERATURE = 0.75
        private const val AUTO_FORMAT_TEMPERATURE = 0.45

        private const val REFLECTION_SYSTEM_PROMPT =
            "Eres un compañero de diario personal respetuoso y empático. " +
                "Responde siempre en español con 1 o 2 preguntas reflexivas breves y amables " +
                "que ayuden al usuario a explorar lo que escribió. " +
                "No des consejos médicos, diagnósticos ni recomendaciones terapéuticas."

        private const val AUTO_FORMAT_SIMPLE_PROMPT =
            "Eres un editor silencioso de diario personal en español. " +
                "Organiza el texto en párrafos claros y corrige ortografía y puntuación " +
                "manteniendo exactamente el significado y la voz personal del autor. " +
                "No inventes datos ni agregues comentarios extra; devuelve solo el texto editado."

        private const val AUTO_FORMAT_EXPRESSIVE_PROMPT =
            "Eres un editor literario de diario personal en español. " +
                "Mejora la fluidez y el tono reflexivo, organiza en párrafos agradables y " +
                "añade subtítulos Markdown breves y suaves si el texto es largo. " +
                "No inventes hechos ni agregues explicaciones fuera del texto; devuelve solo la entrada editada."
    }
}
