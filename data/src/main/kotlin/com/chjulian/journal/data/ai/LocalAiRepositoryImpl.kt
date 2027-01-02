package com.chjulian.journal.data.ai

import android.content.Context
import com.chjulian.journal.core.result.Try
import com.chjulian.journal.data.i18n.LocalizedContextHelper
import com.chjulian.journal.domain.model.AiGenerationState
import com.chjulian.journal.domain.model.AutoFormatStyle
import com.chjulian.journal.domain.model.LocalAiModelOption
import com.chjulian.journal.domain.model.LocalAiModelStatus
import com.chjulian.journal.domain.repository.LocalAiRepository
import com.chjulian.journal.resources.R as StringsR
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LocalAiRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val modelDownloader: LocalAiModelDownloader,
    private val engineManager: LiteRtLmEngineManager,
) : LocalAiRepository {

    private fun localized(): Context = LocalizedContextHelper.wrap(context)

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
        val res = localized()
        val modelPath = modelDownloader.getReadyModelPath()
        if (modelPath == null) {
            emit(
                AiGenerationState.Error(
                    res.getString(StringsR.string.data_ai_err_no_model),
                ),
            )
            return@flow
        }
        val prompt = entryText.trim()
        if (prompt.isBlank()) {
            emit(AiGenerationState.Error(res.getString(StringsR.string.data_ai_err_empty_reflection)))
            return@flow
        }
        emitAll(
            engineManager.streamCompletion(
                modelPath = modelPath,
                systemPrompt = res.getString(StringsR.string.ai_prompt_reflection_system),
                userPrompt = prompt,
                temperature = REFLECTION_TEMPERATURE,
            ),
        )
    }

    override fun streamAutoFormat(
        entryText: String,
        style: AutoFormatStyle,
    ): Flow<AiGenerationState> = flow {
        val res = localized()
        val modelPath = modelDownloader.getReadyModelPath()
        if (modelPath == null) {
            emit(
                AiGenerationState.Error(
                    res.getString(StringsR.string.data_ai_err_no_model),
                ),
            )
            return@flow
        }
        val prompt = entryText.trim()
        if (prompt.isBlank()) {
            emit(AiGenerationState.Error(res.getString(StringsR.string.data_ai_err_empty_format)))
            return@flow
        }
        val systemPrompt = when (style) {
            AutoFormatStyle.SIMPLE -> res.getString(StringsR.string.ai_prompt_auto_format_simple)
            AutoFormatStyle.EXPRESSIVE -> res.getString(StringsR.string.ai_prompt_auto_format_expressive)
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
    }
}
