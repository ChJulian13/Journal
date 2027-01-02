package com.chjulian.journal.feature.ai

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.chjulian.journal.domain.model.AiGenerationState
import com.chjulian.journal.domain.model.AutoFormatStyle
import com.chjulian.journal.domain.model.LocalAiModelStatus
import com.chjulian.journal.domain.usecase.CancelLocalAiUseCase
import com.chjulian.journal.domain.usecase.GenerateAutoFormatUseCase
import com.chjulian.journal.domain.usecase.GenerateOfflineReflectionUseCase
import com.chjulian.journal.domain.usecase.ObserveLocalAiStatusUseCase
import com.chjulian.journal.resources.R as StringsR
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class AiAction(
    @StringRes val labelRes: Int,
    @StringRes val descriptionRes: Int,
) {
    REFLECT(
        labelRes = StringsR.string.ai_action_reflect_label,
        descriptionRes = StringsR.string.ai_action_reflect_description,
    ),
    FORMAT_SIMPLE(
        labelRes = StringsR.string.ai_action_format_simple_label,
        descriptionRes = StringsR.string.ai_action_format_simple_description,
    ),
    FORMAT_EXPRESSIVE(
        labelRes = StringsR.string.ai_action_format_expressive_label,
        descriptionRes = StringsR.string.ai_action_format_expressive_description,
    ),
}

data class AiAssistantUiState(
    val modelStatus: LocalAiModelStatus = LocalAiModelStatus.NotInstalled,
    val selectedAction: AiAction = AiAction.REFLECT,
    val generationState: AiGenerationState = AiGenerationState.Idle,
) {
    val isGenerating: Boolean
        get() = generationState is AiGenerationState.LoadingModel ||
            generationState is AiGenerationState.Streaming
}

@HiltViewModel
class AiAssistantViewModel @Inject constructor(
    private val observeLocalAiStatusUseCase: ObserveLocalAiStatusUseCase,
    private val generateOfflineReflectionUseCase: GenerateOfflineReflectionUseCase,
    private val generateAutoFormatUseCase: GenerateAutoFormatUseCase,
    private val cancelLocalAiUseCase: CancelLocalAiUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(AiAssistantUiState())
    val uiState: StateFlow<AiAssistantUiState> = _uiState.asStateFlow()

    private var generationJob: Job? = null

    init {
        viewModelScope.launch {
            observeLocalAiStatusUseCase().collect { status ->
                _uiState.update { it.copy(modelStatus = status) }
            }
        }
    }

    fun selectAction(action: AiAction) {
        val current = _uiState.value
        if (current.selectedAction == action) return
        if (current.isGenerating) {
            generationJob?.cancel()
            generationJob = null
            cancelLocalAiUseCase()
        }
        _uiState.update {
            it.copy(
                selectedAction = action,
                generationState = AiGenerationState.Idle,
            )
        }
    }

    fun generate(entryText: String) {
        generationJob?.cancel()
        val action = _uiState.value.selectedAction
        val streamFlow = when (action) {
            AiAction.REFLECT -> generateOfflineReflectionUseCase(entryText)
            AiAction.FORMAT_SIMPLE -> generateAutoFormatUseCase(entryText, AutoFormatStyle.SIMPLE)
            AiAction.FORMAT_EXPRESSIVE -> generateAutoFormatUseCase(entryText, AutoFormatStyle.EXPRESSIVE)
        }
        generationJob = viewModelScope.launch {
            streamFlow.collect { nextState ->
                _uiState.update { it.copy(generationState = nextState) }
            }
        }
    }

    fun cancel() {
        generationJob?.cancel()
        generationJob = null
        cancelLocalAiUseCase()
        _uiState.update { it.copy(generationState = AiGenerationState.Idle) }
    }

    fun reset() {
        generationJob?.cancel()
        generationJob = null
        _uiState.update { it.copy(generationState = AiGenerationState.Idle) }
    }

    override fun onCleared() {
        generationJob?.cancel()
        cancelLocalAiUseCase()
        super.onCleared()
    }
}
