package com.chjulian.journal.feature.ink.ui

import android.graphics.Matrix
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.toRect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.withSaveLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.util.fastForEach
import androidx.core.graphics.withSave
import androidx.ink.authoring.compose.InProgressStrokes
import androidx.ink.brush.Brush
import androidx.ink.brush.StockBrushes
import androidx.ink.brush.TextureBitmapStore
import androidx.ink.rendering.android.canvas.CanvasStrokeRenderer
import androidx.ink.strokes.Stroke

@Composable
fun InkDrawingSurface(
    strokes: List<Stroke>,
    currentBrush: Brush,
    onGetNextBrush: () -> Brush,
    onStrokesFinished: (List<Stroke>) -> Unit,
    isEraserMode: Boolean,
    modifier: Modifier = Modifier,
    textureStore: TextureBitmapStore = remember { TextureBitmapStore { null } },
    onEraseStart: () -> Unit = {},
    onErase: (Float, Float) -> Unit = { _, _ -> },
    onEraseEnd: () -> Unit = {},
    onSizeChanged: (width: Float, height: Float) -> Unit = { _, _ -> },
) {
    val canvasStrokeRenderer = remember(textureStore) {
        CanvasStrokeRenderer.create(textureStore)
    }

    // Synchronous Snapshot State handoff prevents 1-frame wet-to-dry flicker when
    // InProgressStrokes clears wet ink before StateFlow delivers the updated list.
    var pendingStrokes by remember { mutableStateOf<List<Stroke>>(emptyList()) }

    SideEffect {
        if (pendingStrokes.isNotEmpty()) {
            pendingStrokes = if (strokes.isEmpty()) {
                emptyList()
            } else {
                pendingStrokes.filter { pending -> strokes.none { it === pending } }
            }
        }
    }

    val strokesToDraw = remember(strokes, pendingStrokes) {
        if (pendingStrokes.isEmpty()) {
            strokes
        } else {
            strokes + pendingStrokes.filter { pending -> strokes.none { it === pending } }
        }
    }

    val identityMatrix = remember { Matrix() }
    val multiplyPaint = remember { Paint().apply { blendMode = BlendMode.Multiply } }
    val highlighterFamily = remember { StockBrushes.highlighter() }

    val currentOnEraseStart by rememberUpdatedState(onEraseStart)
    val currentOnErase by rememberUpdatedState(onErase)
    val currentOnEraseEnd by rememberUpdatedState(onEraseEnd)
    val currentOnStrokesFinished by rememberUpdatedState(onStrokesFinished)

    Box(
        modifier = modifier.onSizeChanged { size ->
            onSizeChanged(size.width.toFloat(), size.height.toFloat())
        },
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val nativeCanvas = drawContext.canvas.nativeCanvas
            val bounds = drawContext.size.toRect()
            strokesToDraw.fastForEach { stroke ->
                if (stroke.brush.family == highlighterFamily) {
                    drawContext.canvas.withSaveLayer(bounds, multiplyPaint) {
                        nativeCanvas.withSave {
                            canvasStrokeRenderer.draw(
                                canvas = this,
                                stroke = stroke,
                                strokeToScreenTransform = identityMatrix,
                            )
                        }
                    }
                } else {
                    nativeCanvas.withSave {
                        canvasStrokeRenderer.draw(
                            canvas = this,
                            stroke = stroke,
                            strokeToScreenTransform = identityMatrix,
                        )
                    }
                }
            }
        }

        if (isEraserMode) {
            EraserTouchLayer(
                onEraseStart = { currentOnEraseStart() },
                onErase = { x, y -> currentOnErase(x, y) },
                onEraseEnd = { currentOnEraseEnd() },
            )
        } else {
            InProgressStrokes(
                defaultBrush = currentBrush,
                nextBrush = onGetNextBrush,
                onStrokesFinished = { finished ->
                    pendingStrokes = pendingStrokes + finished
                    currentOnStrokesFinished(finished)
                },
                textureBitmapStore = textureStore,
            )
        }
    }
}

@Composable
private fun EraserTouchLayer(
    onEraseStart: () -> Unit,
    onErase: (Float, Float) -> Unit,
    onEraseEnd: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    onEraseStart()
                    onErase(offset.x, offset.y)
                    onEraseEnd()
                }
            }
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { offset ->
                        onEraseStart()
                        onErase(offset.x, offset.y)
                    },
                    onDragEnd = { onEraseEnd() },
                    onDragCancel = { onEraseEnd() },
                    onDrag = { change, _ ->
                        onErase(change.position.x, change.position.y)
                        change.consume()
                    },
                )
            },
    )
}
