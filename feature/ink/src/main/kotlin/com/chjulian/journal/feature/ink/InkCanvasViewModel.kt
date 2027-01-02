package com.chjulian.journal.feature.ink

import androidx.annotation.StringRes
import androidx.ink.brush.Brush
import androidx.ink.geometry.AffineTransform
import androidx.ink.geometry.ImmutableVec
import androidx.ink.geometry.Intersection.intersects
import androidx.ink.geometry.MutableBox
import androidx.ink.strokes.Stroke
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.chjulian.journal.core.coroutines.DispatcherProvider
import com.chjulian.journal.core.time.Clock
import com.chjulian.journal.core.time.IdGenerator
import com.chjulian.journal.domain.model.InkDrawing
import com.chjulian.journal.resources.R as StringsR
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.File
import javax.inject.Inject
import kotlin.math.max
import kotlin.math.min
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class InkCanvasUiState(
    val drawingId: String = "",
    val strokes: List<Stroke> = emptyList(),
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val activeTool: InkTool = InkTool.PRESSURE_PEN,
    val selectedColorLong: Long = InkPalette.defaultColorLong,
    val brushSize: Float = InkPalette.defaultBrushSize,
    val isSaving: Boolean = false,
    @param:StringRes val errorMessageRes: Int? = null,
)

@HiltViewModel
class InkCanvasViewModel @Inject constructor(
    private val idGenerator: IdGenerator,
    private val clock: Clock,
    private val dispatchers: DispatcherProvider,
) : ViewModel() {

    private val strokeSerializer = InkStrokeSerializer(dispatchers.io)
    private val bitmapExporter = InkBitmapExporter(dispatchers.io)

    private val _uiState = MutableStateFlow(
        InkCanvasUiState(drawingId = idGenerator.newId()),
    )
    val uiState: StateFlow<InkCanvasUiState> = _uiState.asStateFlow()

    private val history = mutableListOf<List<Stroke>>(emptyList())
    private var historyIndex = 0
    private var previousErasePoint: Pair<Float, Float>? = null
    private var canvasWidthPx: Float = DEFAULT_EXPORT_SIZE_PX
    private var canvasHeightPx: Float = DEFAULT_EXPORT_SIZE_PX
    private var existingCreatedAtEpochMs: Long? = null

    fun getCurrentBrush(): Brush {
        val state = _uiState.value
        val brushTool = if (state.activeTool == InkTool.ERASER) {
            InkTool.PRESSURE_PEN
        } else {
            state.activeTool
        }
        return InkPalette.buildBrush(
            tool = brushTool,
            colorLong = state.selectedColorLong,
            size = state.brushSize,
        )
    }

    fun selectTool(tool: InkTool) {
        _uiState.update { it.copy(activeTool = tool, errorMessageRes = null) }
    }

    fun selectColor(colorLong: Long) {
        _uiState.update { state ->
            val nextTool = if (state.activeTool == InkTool.ERASER) {
                InkTool.PRESSURE_PEN
            } else {
                state.activeTool
            }
            state.copy(
                selectedColorLong = colorLong,
                activeTool = nextTool,
                errorMessageRes = null,
            )
        }
    }

    fun selectBrushSize(size: Float) {
        val safeSize = size.coerceAtLeast(1f)
        _uiState.update { it.copy(brushSize = safeSize, errorMessageRes = null) }
    }

    fun updateCanvasSize(width: Float, height: Float) {
        if (width > 1f && height > 1f) {
            canvasWidthPx = width
            canvasHeightPx = height
        }
    }

    fun loadExisting(drawing: InkDrawing?, filesDirPath: String) {
        if (drawing == null) {
            existingCreatedAtEpochMs = null
            seedHistory(emptyList())
            _uiState.update {
                it.copy(
                    drawingId = idGenerator.newId(),
                    strokes = emptyList(),
                    canUndo = false,
                    canRedo = false,
                    isSaving = false,
                    errorMessageRes = null,
                )
            }
            return
        }

        existingCreatedAtEpochMs = drawing.createdAtEpochMs
        viewModelScope.launch {
            val jsonFile = File(filesDirPath, "$MEDIA_ROOT_DIR/${drawing.strokesJsonPath}")
            val loadedStrokes = strokeSerializer.loadFromFile(jsonFile)
            seedHistory(loadedStrokes)
            _uiState.update {
                it.copy(
                    drawingId = drawing.id,
                    strokes = loadedStrokes,
                    canUndo = false,
                    canRedo = false,
                    isSaving = false,
                    errorMessageRes = null,
                )
            }
        }
    }

    fun onStrokesFinished(newStrokes: List<Stroke>) {
        if (newStrokes.isEmpty()) return
        val current = history.getOrElse(historyIndex) { emptyList() }
        commitHistory(current + newStrokes)
    }

    fun undo() {
        if (historyIndex <= 0) return
        historyIndex--
        publishHistoryState()
    }

    fun redo() {
        if (historyIndex >= history.lastIndex) return
        historyIndex++
        publishHistoryState()
    }

    fun clearAll() {
        val current = history.getOrElse(historyIndex) { emptyList() }
        if (current.isEmpty()) return
        commitHistory(emptyList())
    }

    fun startErase() {
        previousErasePoint = null
    }

    fun endErase() {
        previousErasePoint = null
    }

    fun erase(x: Float, y: Float) {
        val prev = previousErasePoint
        previousErasePoint = x to y

        val minX = min(prev?.first ?: x, x) - ERASER_PADDING_PX
        val minY = min(prev?.second ?: y, y) - ERASER_PADDING_PX
        val maxX = max(prev?.first ?: x, x) + ERASER_PADDING_PX
        val maxY = max(prev?.second ?: y, y) + ERASER_PADDING_PX

        val eraserBox = MutableBox().populateFromTwoPoints(
            ImmutableVec(minX, minY),
            ImmutableVec(maxX, maxY),
        )

        val current = history.getOrElse(historyIndex) { emptyList() }
        val remaining = current.filterNot { stroke ->
            stroke.shape.intersects(eraserBox, AffineTransform.IDENTITY)
        }
        if (remaining.size != current.size) {
            commitHistory(remaining)
        }
    }

    fun saveDrawing(
        entryId: String,
        filesDirPath: String,
        onSaved: (InkDrawing) -> Unit,
    ) {
        val currentState = _uiState.value
        if (currentState.isSaving) return
        if (currentState.strokes.isEmpty()) {
            _uiState.update {
                it.copy(errorMessageRes = StringsR.string.ink_error_empty_canvas)
            }
            return
        }

        val drawingId = currentState.drawingId.ifBlank { idGenerator.newId() }
        val strokesSnapshot = currentState.strokes
        val jsonRelativePath = "$DRAWINGS_DIR/$drawingId.json"
        val previewRelativePath = "$DRAWINGS_DIR/$drawingId.png"
        val jsonFile = File(filesDirPath, "$MEDIA_ROOT_DIR/$jsonRelativePath")
        val previewFile = File(filesDirPath, "$MEDIA_ROOT_DIR/$previewRelativePath")

        _uiState.update { it.copy(drawingId = drawingId, isSaving = true, errorMessageRes = null) }

        viewModelScope.launch {
            try {
                strokeSerializer.saveToFile(jsonFile, strokesSnapshot)
                bitmapExporter.exportToPng(
                    strokes = strokesSnapshot,
                    outputFile = previewFile,
                    canvasWidth = canvasWidthPx,
                    canvasHeight = canvasHeightPx,
                )
                val savedDrawing = InkDrawing(
                    id = drawingId,
                    entryId = entryId,
                    strokesJsonPath = jsonRelativePath,
                    previewPath = previewRelativePath,
                    strokeCount = strokesSnapshot.size,
                    createdAtEpochMs = existingCreatedAtEpochMs ?: clock.nowEpochMillis(),
                )
                _uiState.update { it.copy(isSaving = false, errorMessageRes = null) }
                onSaved(savedDrawing)
            } catch (_: Throwable) {
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        errorMessageRes = StringsR.string.ink_error_save_failed,
                    )
                }
            }
        }
    }

    fun dismissError() {
        _uiState.update { it.copy(errorMessageRes = null) }
    }

    private fun seedHistory(initialStrokes: List<Stroke>) {
        history.clear()
        history.add(initialStrokes)
        historyIndex = 0
    }

    private fun commitHistory(newStrokes: List<Stroke>) {
        if (historyIndex < history.lastIndex) {
            history.subList(historyIndex + 1, history.size).clear()
        }
        history.add(newStrokes)
        historyIndex++

        while (history.size > MAX_HISTORY_SIZE) {
            history.removeAt(0)
            historyIndex--
        }
        publishHistoryState()
    }

    private fun publishHistoryState() {
        _uiState.update {
            it.copy(
                strokes = history[historyIndex],
                canUndo = historyIndex > 0,
                canRedo = historyIndex < history.lastIndex,
                errorMessageRes = null,
            )
        }
    }

    companion object {
        const val MEDIA_ROOT_DIR = "media"
        const val DRAWINGS_DIR = "drawings"
        private const val MAX_HISTORY_SIZE = 50
        private const val ERASER_PADDING_PX = 28f
        private const val DEFAULT_EXPORT_SIZE_PX = 1024f
    }
}
