package com.chjulian.journal.feature.ink

import androidx.annotation.StringRes
import androidx.ink.brush.Brush
import androidx.ink.brush.BrushFamily
import androidx.ink.brush.StockBrushes
import com.chjulian.journal.resources.R as StringsR
import kotlin.math.roundToInt

enum class InkTool(@param:StringRes val labelRes: Int) {
    PRESSURE_PEN(StringsR.string.ink_tool_pressure_pen),
    MARKER(StringsR.string.ink_tool_marker),
    HIGHLIGHTER(StringsR.string.ink_tool_highlighter),
    DASHED_LINE(StringsR.string.ink_tool_dashed_line),
    ERASER(StringsR.string.ink_tool_eraser),
}

data class InkColorOption(
    @param:StringRes val labelRes: Int,
    val argb: Int,
) {
    val colorLong: Long
        get() = InkPalette.argbToColorLong(argb)
}

object InkPalette {
    val colors: List<InkColorOption> = listOf(
        InkColorOption(labelRes = StringsR.string.ink_color_ink, argb = 0xFF1F1B18.toInt()),
        InkColorOption(labelRes = StringsR.string.ink_color_sage, argb = 0xFF4F6D5A.toInt()),
        InkColorOption(labelRes = StringsR.string.ink_color_terracotta, argb = 0xFFB45B43.toInt()),
        InkColorOption(labelRes = StringsR.string.ink_color_ocean, argb = 0xFF2B547E.toInt()),
        InkColorOption(labelRes = StringsR.string.ink_color_plum, argb = 0xFF6B3E5E.toInt()),
        InkColorOption(labelRes = StringsR.string.ink_color_ochre, argb = 0xFFA8782B.toInt()),
    )

    val brushSizes: List<Float> = listOf(4f, 8f, 14f)
    val sizeLabelRes: List<Int> = listOf(
        StringsR.string.ink_size_fine,
        StringsR.string.ink_size_medium,
        StringsR.string.ink_size_thick,
    )

    val defaultColorArgb: Int = colors.first().argb
    val defaultColorLong: Long = argbToColorLong(defaultColorArgb)
    val defaultBrushSize: Float = brushSizes[1]

    const val MARKER_ALPHA: Float = 0.78f
    const val HIGHLIGHTER_ALPHA: Float = 0.35f
    const val DEFAULT_EPSILON: Float = 0.1f
    const val PAPER_BACKGROUND_ARGB: Int = 0xFFFBF8F3.toInt()

    /**
     * Scales the user-selected size per tool so each brush reads unmistakably
     * different even on finger-touch screens without stylus pressure.
     */
    fun effectiveSizeFor(tool: InkTool, baseSize: Float): Float = when (tool) {
        InkTool.PRESSURE_PEN -> (baseSize * 0.65f).coerceAtLeast(2f)
        InkTool.MARKER -> (baseSize * 2.15f).coerceAtLeast(6f)
        InkTool.HIGHLIGHTER -> (baseSize * 3.0f).coerceAtLeast(10f)
        InkTool.DASHED_LINE -> (baseSize * 0.9f).coerceAtLeast(2.5f)
        InkTool.ERASER -> baseSize.coerceAtLeast(1f)
    }

    /**
     * Packs an sRGB ARGB integer into Android's `@ColorLong` format
     * (identical to `android.graphics.Color.pack(argb)` for sRGB id 0).
     */
    fun argbToColorLong(argb: Int): Long = (argb.toLong() and 0xFFFF_FFFFL) shl 32

    /**
     * Unpacks the sRGB ARGB integer from an Android `@ColorLong`.
     */
    fun colorLongToArgb(colorLong: Long): Int = (colorLong ushr 32).toInt()

    fun withAlpha(colorLong: Long, alphaFraction: Float): Long {
        val argb = colorLongToArgb(colorLong)
        val alpha = (alphaFraction.coerceIn(0f, 1f) * 255f).roundToInt() and 0xFF
        val updatedArgb = (alpha shl 24) or (argb and 0x00FF_FFFF)
        return argbToColorLong(updatedArgb)
    }

    fun toBrushFamily(tool: InkTool): BrushFamily? = when (tool) {
        InkTool.PRESSURE_PEN -> StockBrushes.pressurePen()
        InkTool.MARKER -> StockBrushes.marker()
        InkTool.HIGHLIGHTER -> StockBrushes.highlighter()
        InkTool.DASHED_LINE -> StockBrushes.dashedLine()
        InkTool.ERASER -> null
    }

    fun buildBrush(
        tool: InkTool,
        colorLong: Long,
        size: Float,
    ): Brush {
        val family = toBrushFamily(tool) ?: StockBrushes.pressurePen()
        val safeSize = effectiveSizeFor(tool, size)
        val targetEpsilon = if (tool == InkTool.PRESSURE_PEN) 0.05f else DEFAULT_EPSILON
        val safeEpsilon = targetEpsilon.coerceAtMost(safeSize)
        val adjustedColorLong = when (tool) {
            InkTool.HIGHLIGHTER -> withAlpha(colorLong, HIGHLIGHTER_ALPHA)
            InkTool.MARKER -> withAlpha(colorLong, MARKER_ALPHA)
            else -> withAlpha(colorLong, 1f)
        }
        return Brush.createWithColorLong(
            family = family,
            colorLong = adjustedColorLong,
            size = safeSize,
            epsilon = safeEpsilon,
        )
    }
}
