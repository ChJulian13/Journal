package com.chjulian.journal.feature.ink

import androidx.ink.strokes.Stroke
import com.chjulian.journal.core.coroutines.DispatcherProvider
import com.chjulian.journal.core.time.Clock
import com.chjulian.journal.core.time.IdGenerator
import io.mockk.mockk
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class InkCanvasViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private var nextIdCounter = 0

    private val fakeIdGenerator = object : IdGenerator {
        override fun newId(): String {
            nextIdCounter++
            return "drawing-$nextIdCounter"
        }
    }

    private val fakeClock = object : Clock {
        override fun nowEpochMillis(): Long = 1_700_000_000_000L
    }

    private val fakeDispatchers = object : DispatcherProvider {
        override val main: CoroutineDispatcher = testDispatcher
        override val io: CoroutineDispatcher = testDispatcher
        override val default: CoroutineDispatcher = testDispatcher
    }

    private lateinit var viewModel: InkCanvasViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        nextIdCounter = 0
        viewModel = InkCanvasViewModel(
            idGenerator = fakeIdGenerator,
            clock = fakeClock,
            dispatchers = fakeDispatchers,
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun initialState_hasExpectedDefaults() {
        val state = viewModel.uiState.value
        assertEquals("drawing-1", state.drawingId)
        assertTrue(state.strokes.isEmpty())
        assertFalse(state.canUndo)
        assertFalse(state.canRedo)
        assertEquals(InkTool.PRESSURE_PEN, state.activeTool)
        assertEquals(InkPalette.defaultColorLong, state.selectedColorLong)
        assertEquals(InkPalette.defaultBrushSize, state.brushSize)
        assertFalse(state.isSaving)
    }

    @Test
    fun selectTool_updatesActiveTool() {
        viewModel.selectTool(InkTool.HIGHLIGHTER)
        assertEquals(InkTool.HIGHLIGHTER, viewModel.uiState.value.activeTool)

        viewModel.selectTool(InkTool.ERASER)
        assertEquals(InkTool.ERASER, viewModel.uiState.value.activeTool)

        viewModel.selectTool(InkTool.DASHED_LINE)
        assertEquals(InkTool.DASHED_LINE, viewModel.uiState.value.activeTool)
    }

    @Test
    fun selectColor_updatesColorAndLeavesEraserMode() {
        val sageColorLong = InkPalette.colors[1].colorLong
        viewModel.selectTool(InkTool.ERASER)

        viewModel.selectColor(sageColorLong)

        val state = viewModel.uiState.value
        assertEquals(sageColorLong, state.selectedColorLong)
        assertEquals(InkTool.PRESSURE_PEN, state.activeTool)
    }

    @Test
    fun selectBrushSize_updatesSizeAndClampsMinimum() {
        viewModel.selectBrushSize(14f)
        assertEquals(14f, viewModel.uiState.value.brushSize)

        viewModel.selectBrushSize(0f)
        assertEquals(1f, viewModel.uiState.value.brushSize)
    }

    @Test
    fun undoAndRedo_traverseStrokeHistory() {
        val stroke1 = mockk<Stroke>(relaxed = true)
        val stroke2 = mockk<Stroke>(relaxed = true)

        viewModel.onStrokesFinished(listOf(stroke1))
        assertEquals(1, viewModel.uiState.value.strokes.size)
        assertTrue(viewModel.uiState.value.canUndo)
        assertFalse(viewModel.uiState.value.canRedo)

        viewModel.onStrokesFinished(listOf(stroke2))
        assertEquals(2, viewModel.uiState.value.strokes.size)

        viewModel.undo()
        assertEquals(listOf(stroke1), viewModel.uiState.value.strokes)
        assertTrue(viewModel.uiState.value.canUndo)
        assertTrue(viewModel.uiState.value.canRedo)

        viewModel.undo()
        assertTrue(viewModel.uiState.value.strokes.isEmpty())
        assertFalse(viewModel.uiState.value.canUndo)
        assertTrue(viewModel.uiState.value.canRedo)

        viewModel.redo()
        assertEquals(listOf(stroke1), viewModel.uiState.value.strokes)
        assertTrue(viewModel.uiState.value.canUndo)
        assertTrue(viewModel.uiState.value.canRedo)
    }

    @Test
    fun newStrokeAfterUndo_clearsRedoStack() {
        val stroke1 = mockk<Stroke>(relaxed = true)
        val stroke2 = mockk<Stroke>(relaxed = true)
        val stroke3 = mockk<Stroke>(relaxed = true)

        viewModel.onStrokesFinished(listOf(stroke1))
        viewModel.onStrokesFinished(listOf(stroke2))
        viewModel.undo()
        assertTrue(viewModel.uiState.value.canRedo)

        viewModel.onStrokesFinished(listOf(stroke3))

        val state = viewModel.uiState.value
        assertEquals(listOf(stroke1, stroke3), state.strokes)
        assertTrue(state.canUndo)
        assertFalse(state.canRedo)
    }

    @Test
    fun clearAll_removesStrokesAndSupportsUndo() {
        val stroke1 = mockk<Stroke>(relaxed = true)
        viewModel.onStrokesFinished(listOf(stroke1))

        viewModel.clearAll()
        assertTrue(viewModel.uiState.value.strokes.isEmpty())
        assertTrue(viewModel.uiState.value.canUndo)

        viewModel.undo()
        assertEquals(listOf(stroke1), viewModel.uiState.value.strokes)
    }

    @Test
    fun saveDrawing_withNoStrokes_setsErrorMessage() {
        var callbackInvoked = false
        viewModel.saveDrawing(
            entryId = "entry-1",
            filesDirPath = "/tmp/journal-test",
            onSaved = { callbackInvoked = true },
        )

        assertFalse(callbackInvoked)
        assertNotNull(viewModel.uiState.value.errorMessageRes)
        viewModel.dismissError()
        assertEquals(null, viewModel.uiState.value.errorMessageRes)
    }

    @Test
    fun loadExisting_withNull_resetsDrawingState() {
        val stroke1 = mockk<Stroke>(relaxed = true)
        viewModel.onStrokesFinished(listOf(stroke1))

        viewModel.loadExisting(drawing = null, filesDirPath = "/tmp/journal-test")

        val state = viewModel.uiState.value
        assertEquals("drawing-2", state.drawingId)
        assertTrue(state.strokes.isEmpty())
        assertFalse(state.canUndo)
        assertFalse(state.canRedo)
    }

    @Test
    fun brushPalette_differentiatesPenMarkerAndHighlighterSizes() {
        val base = InkPalette.defaultBrushSize
        val penSize = InkPalette.effectiveSizeFor(InkTool.PRESSURE_PEN, base)
        val markerSize = InkPalette.effectiveSizeFor(InkTool.MARKER, base)
        val highlighterSize = InkPalette.effectiveSizeFor(InkTool.HIGHLIGHTER, base)

        assertTrue("Marker should be substantially wider than pen", markerSize >= penSize * 3f)
        assertTrue("Highlighter should be wider than marker", highlighterSize > markerSize)
        assertTrue("Marker alpha should be distinct from opaque pen", InkPalette.MARKER_ALPHA < 1f)
        assertTrue("Highlighter alpha should be lighter than marker", InkPalette.HIGHLIGHTER_ALPHA < InkPalette.MARKER_ALPHA)
    }
}
