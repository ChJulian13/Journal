package com.chjulian.journal.feature.ink

import android.graphics.Bitmap
import android.graphics.BlendMode
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import androidx.ink.brush.StockBrushes
import androidx.ink.brush.TextureBitmapStore
import androidx.ink.rendering.android.canvas.CanvasStrokeRenderer
import androidx.ink.strokes.Stroke
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class InkBitmapExporter(
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val textureStore: TextureBitmapStore = TextureBitmapStore { null },
) {
    suspend fun exportToPng(
        strokes: List<Stroke>,
        outputFile: File,
        canvasWidth: Float,
        canvasHeight: Float,
        maxDimensionPx: Int = DEFAULT_MAX_DIMENSION_PX,
        backgroundColor: Int = InkPalette.PAPER_BACKGROUND_ARGB,
    ): File = withContext(ioDispatcher) {
        outputFile.parentFile?.let { parent ->
            if (!parent.exists()) parent.mkdirs()
        }

        val sourceWidth = if (canvasWidth > 1f) canvasWidth else maxDimensionPx.toFloat()
        val sourceHeight = if (canvasHeight > 1f) canvasHeight else maxDimensionPx.toFloat()
        val maxSourceSide = max(sourceWidth, sourceHeight)
        val scale = (maxDimensionPx.toFloat() / maxSourceSide).coerceAtMost(1f)

        val targetWidth = (sourceWidth * scale).roundToInt().coerceAtLeast(1)
        val targetHeight = (sourceHeight * scale).roundToInt().coerceAtLeast(1)

        val exportBitmap = Bitmap.createBitmap(targetWidth, targetHeight, Bitmap.Config.ARGB_8888)
        val tempFile = File(outputFile.parentFile, "${outputFile.name}.tmp")
        try {
            val canvas = Canvas(exportBitmap)
            canvas.drawColor(backgroundColor)

            val transform = Matrix().apply {
                setScale(
                    targetWidth.toFloat() / sourceWidth,
                    targetHeight.toFloat() / sourceHeight,
                )
            }
            val renderer = CanvasStrokeRenderer.create(textureStore)
            val highlighterPaint = Paint().apply {
                blendMode = BlendMode.MULTIPLY
            }
            val highlighterFamily = StockBrushes.highlighter()

            strokes.forEach { stroke ->
                drawStrokeWithTransform(
                    canvas = canvas,
                    transform = transform,
                    targetWidth = targetWidth.toFloat(),
                    targetHeight = targetHeight.toFloat(),
                    isHighlighter = stroke.brush.family == highlighterFamily,
                    highlighterPaint = highlighterPaint,
                ) { targetCanvas, strokeToScreenTransform ->
                    renderer.draw(
                        canvas = targetCanvas,
                        stroke = stroke,
                        strokeToScreenTransform = strokeToScreenTransform,
                    )
                }
            }

            FileOutputStream(tempFile).use { output ->
                exportBitmap.compress(Bitmap.CompressFormat.PNG, 100, output)
                output.flush()
            }
            if (!tempFile.renameTo(outputFile)) {
                tempFile.copyTo(outputFile, overwrite = true)
                tempFile.delete()
            }
        } catch (t: Throwable) {
            if (tempFile.exists()) tempFile.delete()
            throw t
        } finally {
            exportBitmap.recycle()
        }
        outputFile
    }

    companion object {
        const val DEFAULT_MAX_DIMENSION_PX: Int = 1600
    }
}

internal fun drawStrokeWithTransform(
    canvas: Canvas,
    transform: Matrix,
    targetWidth: Float,
    targetHeight: Float,
    isHighlighter: Boolean,
    highlighterPaint: Paint,
    draw: (Canvas, Matrix) -> Unit,
) {
    val saveCount = if (isHighlighter) {
        canvas.saveLayer(0f, 0f, targetWidth, targetHeight, highlighterPaint)
    } else {
        canvas.save()
    }
    try {
        canvas.concat(transform)
        draw(canvas, transform)
    } finally {
        canvas.restoreToCount(saveCount)
    }
}
