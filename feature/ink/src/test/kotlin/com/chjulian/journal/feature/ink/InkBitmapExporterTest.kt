package com.chjulian.journal.feature.ink

import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import io.mockk.verifyOrder
import org.junit.Assert.assertEquals
import org.junit.Test

class InkBitmapExporterTest {

    @Test
    fun drawStrokeWithTransform_regularStroke_concatsTransformBeforeDrawAndRestores() {
        val canvas = mockk<Canvas>(relaxed = true)
        val transform = mockk<Matrix>(relaxed = true)
        val highlighterPaint = mockk<Paint>(relaxed = true)
        val drawCallback = mockk<(Canvas, Matrix) -> Unit>(relaxed = true)
        every { canvas.save() } returns 7

        drawStrokeWithTransform(
            canvas = canvas,
            transform = transform,
            targetWidth = 800f,
            targetHeight = 1600f,
            isHighlighter = false,
            highlighterPaint = highlighterPaint,
            draw = drawCallback,
        )

        verifyOrder {
            canvas.save()
            canvas.concat(transform)
            drawCallback.invoke(canvas, transform)
            canvas.restoreToCount(7)
        }
        verify(exactly = 0) {
            canvas.saveLayer(any(), any(), any(), any(), any())
        }
    }

    @Test
    fun drawStrokeWithTransform_highlighterStroke_savesLayerInTargetCoordsBeforeConcat() {
        val canvas = mockk<Canvas>(relaxed = true)
        val transform = mockk<Matrix>(relaxed = true)
        val highlighterPaint = mockk<Paint>(relaxed = true)
        val drawCallback = mockk<(Canvas, Matrix) -> Unit>(relaxed = true)
        every { canvas.saveLayer(0f, 0f, 800f, 1600f, highlighterPaint) } returns 11

        drawStrokeWithTransform(
            canvas = canvas,
            transform = transform,
            targetWidth = 800f,
            targetHeight = 1600f,
            isHighlighter = true,
            highlighterPaint = highlighterPaint,
            draw = drawCallback,
        )

        verifyOrder {
            canvas.saveLayer(0f, 0f, 800f, 1600f, highlighterPaint)
            canvas.concat(transform)
            drawCallback.invoke(canvas, transform)
            canvas.restoreToCount(11)
        }
        verify(exactly = 0) {
            canvas.save()
        }
    }

    @Test
    fun drawStrokeWithTransform_whenDrawThrows_stillRestoresCanvas() {
        val canvas = mockk<Canvas>(relaxed = true)
        val transform = mockk<Matrix>(relaxed = true)
        val highlighterPaint = mockk<Paint>(relaxed = true)
        val drawCallback = mockk<(Canvas, Matrix) -> Unit>(relaxed = true)
        val failure = IllegalStateException("render failed")
        every { canvas.save() } returns 5
        every { drawCallback.invoke(canvas, transform) } throws failure

        var caught: Throwable? = null
        try {
            drawStrokeWithTransform(
                canvas = canvas,
                transform = transform,
                targetWidth = 800f,
                targetHeight = 1600f,
                isHighlighter = false,
                highlighterPaint = highlighterPaint,
                draw = drawCallback,
            )
        } catch (t: Throwable) {
            caught = t
        }

        assertEquals(failure, caught)
        verify(exactly = 1) { canvas.restoreToCount(5) }
    }
}
