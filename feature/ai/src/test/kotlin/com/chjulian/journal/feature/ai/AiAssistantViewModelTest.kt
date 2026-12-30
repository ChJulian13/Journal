package com.chjulian.journal.feature.ai

import app.cash.turbine.test
import com.chjulian.journal.domain.model.AiGenerationState
import com.chjulian.journal.domain.model.AutoFormatStyle
import com.chjulian.journal.domain.model.LocalAiModelOption
import com.chjulian.journal.domain.model.LocalAiModelStatus
import com.chjulian.journal.domain.usecase.CancelLocalAiUseCase
import com.chjulian.journal.domain.usecase.GenerateAutoFormatUseCase
import com.chjulian.journal.domain.usecase.GenerateOfflineReflectionUseCase
import com.chjulian.journal.domain.usecase.ObserveLocalAiStatusUseCase
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AiAssistantViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private val observeLocalAiStatusUseCase: ObserveLocalAiStatusUseCase = mockk()
    private val generateOfflineReflectionUseCase: GenerateOfflineReflectionUseCase = mockk()
    private val generateAutoFormatUseCase: GenerateAutoFormatUseCase = mockk()
    private val cancelLocalAiUseCase: CancelLocalAiUseCase = mockk()

    private val modelStatusFlow = MutableStateFlow<LocalAiModelStatus>(
        LocalAiModelStatus.Ready(
            modelPath = "/models/qwen.litertlm",
            modelLabel = "Qwen3 0.6B",
            option = LocalAiModelOption.QWEN_0_6B,
            fileSizeBytes = 600_000_000L,
        ),
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        every { observeLocalAiStatusUseCase() } returns modelStatusFlow
        every { cancelLocalAiUseCase() } just runs
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel(): AiAssistantViewModel = AiAssistantViewModel(
        observeLocalAiStatusUseCase = observeLocalAiStatusUseCase,
        generateOfflineReflectionUseCase = generateOfflineReflectionUseCase,
        generateAutoFormatUseCase = generateAutoFormatUseCase,
        cancelLocalAiUseCase = cancelLocalAiUseCase,
    )

    @Test
    fun `reflection streaming transitions through loading streaming and completed`() = runTest(testDispatcher) {
        val stream = MutableSharedFlow<AiGenerationState>()
        val sampleText = "Hoy tuve una conversación muy tranquila con mi familia y aprendí a escuchar mejor."
        every { generateOfflineReflectionUseCase(sampleText) } returns stream

        val viewModel = createViewModel()
        runCurrent()

        viewModel.uiState.test {
            val initial = awaitItem()
            assertEquals(AiGenerationState.Idle, initial.generationState)
            assertEquals(AiAction.REFLECT, initial.selectedAction)

            viewModel.generate(sampleText)
            runCurrent()

            stream.emit(AiGenerationState.LoadingModel())
            assertEquals(AiGenerationState.LoadingModel(), awaitItem().generationState)

            stream.emit(AiGenerationState.Streaming("Parece que "))
            assertEquals(AiGenerationState.Streaming("Parece que "), awaitItem().generationState)

            val finalText = "Parece que valoraste el silencio y la escucha activa."
            stream.emit(AiGenerationState.Completed(finalText))
            assertEquals(AiGenerationState.Completed(finalText), awaitItem().generationState)
        }
    }

    @Test
    fun `selectAction switches format style and resets previous output`() = runTest(testDispatcher) {
        val sampleText = "Hoy caminé mucho por la ciudad y escribí varias ideas importantes para el proyecto."
        every {
            generateAutoFormatUseCase(sampleText, AutoFormatStyle.SIMPLE)
        } returns flowOf(AiGenerationState.Completed("Versión simple"))
        every {
            generateAutoFormatUseCase(sampleText, AutoFormatStyle.EXPRESSIVE)
        } returns flowOf(AiGenerationState.Completed("Versión expresiva"))

        val viewModel = createViewModel()
        runCurrent()

        viewModel.selectAction(AiAction.FORMAT_SIMPLE)
        viewModel.generate(sampleText)
        runCurrent()
        assertEquals(
            AiGenerationState.Completed("Versión simple"),
            viewModel.uiState.value.generationState,
        )

        viewModel.selectAction(AiAction.FORMAT_EXPRESSIVE)
        assertEquals(AiAction.FORMAT_EXPRESSIVE, viewModel.uiState.value.selectedAction)
        assertEquals(AiGenerationState.Idle, viewModel.uiState.value.generationState)

        viewModel.generate(sampleText)
        runCurrent()
        assertEquals(
            AiGenerationState.Completed("Versión expresiva"),
            viewModel.uiState.value.generationState,
        )

        verify(exactly = 1) { generateAutoFormatUseCase(sampleText, AutoFormatStyle.SIMPLE) }
        verify(exactly = 1) { generateAutoFormatUseCase(sampleText, AutoFormatStyle.EXPRESSIVE) }
    }

    @Test
    fun `cancel invokes cancelLocalAiUseCase and resets generationState to Idle`() = runTest(testDispatcher) {
        val stream = MutableSharedFlow<AiGenerationState>()
        val sampleText = "Escribo un texto suficientemente largo para probar la cancelación del flujo local."
        every { generateOfflineReflectionUseCase(sampleText) } returns stream

        val viewModel = createViewModel()
        runCurrent()

        viewModel.generate(sampleText)
        runCurrent()
        stream.emit(AiGenerationState.Streaming("Generando..."))
        runCurrent()
        assertEquals(AiGenerationState.Streaming("Generando..."), viewModel.uiState.value.generationState)

        viewModel.cancel()
        assertEquals(AiGenerationState.Idle, viewModel.uiState.value.generationState)
        verify(exactly = 1) { cancelLocalAiUseCase() }
    }
}
