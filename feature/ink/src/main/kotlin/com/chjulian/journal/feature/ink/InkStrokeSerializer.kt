package com.chjulian.journal.feature.ink

import androidx.ink.brush.Brush
import androidx.ink.brush.BrushFamily
import androidx.ink.brush.StockBrushes
import androidx.ink.storage.decode
import androidx.ink.storage.encode
import androidx.ink.strokes.Stroke
import androidx.ink.strokes.StrokeInputBatch
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class SerializedStroke(
    val inputs: ByteArray,
    val brush: SerializedBrush,
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is SerializedStroke) return false
        return inputs.contentEquals(other.inputs) && brush == other.brush
    }

    override fun hashCode(): Int = 31 * inputs.contentHashCode() + brush.hashCode()
}

@Serializable
data class SerializedBrush(
    val size: Float,
    val color: Long,
    val epsilon: Float,
    val stockBrush: SerializedStockBrush,
    val clientBrushFamilyId: String? = null,
)

@Serializable
enum class SerializedStockBrush {
    MarkerLatest,
    PressurePenLatest,
    HighlighterLatest,
    DashedLineLatest,
}

class InkStrokeSerializer(
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val customBrushes: Map<String, BrushFamily> = emptyMap(),
) {
    private val json = Json {
        ignoreUnknownKeys = true
    }

    private val stockBrushToEnum: Map<BrushFamily, SerializedStockBrush> by lazy {
        mapOf(
            StockBrushes.marker() to SerializedStockBrush.MarkerLatest,
            StockBrushes.pressurePen() to SerializedStockBrush.PressurePenLatest,
            StockBrushes.highlighter() to SerializedStockBrush.HighlighterLatest,
            StockBrushes.dashedLine() to SerializedStockBrush.DashedLineLatest,
        )
    }

    private val enumToStockBrush: Map<SerializedStockBrush, BrushFamily> by lazy {
        stockBrushToEnum.entries.associate { (family, enumValue) -> enumValue to family }
    }

    fun serializeStroke(stroke: Stroke): SerializedStroke {
        val encodedInputs = ByteArrayOutputStream().use { outputStream ->
            stroke.inputs.encode(outputStream)
            outputStream.toByteArray()
        }
        val customBrushId = customBrushes.entries
            .firstOrNull { it.value == stroke.brush.family }
            ?.key
        val serializedBrush = SerializedBrush(
            size = stroke.brush.size,
            color = stroke.brush.colorLong,
            epsilon = stroke.brush.epsilon,
            stockBrush = stockBrushToEnum[stroke.brush.family]
                ?: SerializedStockBrush.MarkerLatest,
            clientBrushFamilyId = customBrushId,
        )
        return SerializedStroke(
            inputs = encodedInputs,
            brush = serializedBrush,
        )
    }

    fun deserializeStroke(serialized: SerializedStroke): Stroke? {
        return try {
            val inputs = ByteArrayInputStream(serialized.inputs).use { inputStream ->
                StrokeInputBatch.decode(inputStream)
            }
            val family = serialized.brush.clientBrushFamilyId?.let { customBrushes[it] }
                ?: enumToStockBrush[serialized.brush.stockBrush]
                ?: StockBrushes.marker()
            val safeSize = serialized.brush.size.coerceAtLeast(1f)
            val safeEpsilon = serialized.brush.epsilon.coerceIn(0.01f, safeSize)
            val brush = Brush.createWithColorLong(
                family = family,
                colorLong = serialized.brush.color,
                size = safeSize,
                epsilon = safeEpsilon,
            )
            Stroke(brush = brush, inputs = inputs)
        } catch (_: Exception) {
            null
        }
    }

    suspend fun saveToFile(
        outputFile: File,
        strokes: List<Stroke>,
    ): File = withContext(ioDispatcher) {
        outputFile.parentFile?.let { parent ->
            if (!parent.exists()) parent.mkdirs()
        }
        val serializedList = strokes.map(::serializeStroke)
        val payload = json.encodeToString(serializedList)
        val tempFile = File(outputFile.parentFile, "${outputFile.name}.tmp")
        try {
            tempFile.writeText(payload, Charsets.UTF_8)
            if (!tempFile.renameTo(outputFile)) {
                tempFile.copyTo(outputFile, overwrite = true)
                tempFile.delete()
            }
        } catch (t: Throwable) {
            if (tempFile.exists()) tempFile.delete()
            throw t
        }
        outputFile
    }

    suspend fun loadFromFile(inputFile: File): List<Stroke> = withContext(ioDispatcher) {
        if (!inputFile.exists() || !inputFile.isFile) return@withContext emptyList()
        return@withContext try {
            val payload = inputFile.readText(Charsets.UTF_8)
            if (payload.isBlank()) return@withContext emptyList()
            val serializedList = json.decodeFromString<List<SerializedStroke>>(payload)
            serializedList.mapNotNull(::deserializeStroke)
        } catch (_: Exception) {
            emptyList()
        }
    }
}
