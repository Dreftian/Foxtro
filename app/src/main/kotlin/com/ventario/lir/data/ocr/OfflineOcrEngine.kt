package com.ventario.lir.data.ocr

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.media.ExifInterface
import android.net.Uri
import android.os.ParcelFileDescriptor
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.Text
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.TextRecognizer
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.Closeable
import java.io.File
import java.io.InputStream
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Pure-Kotlin representation of an OCR line bounding box used for spatial row/column reconstruction
 * and unit-testable layout sorting without Android framework dependencies.
 */
data class OcrBox(
    val text: String,
    val left: Int,
    val top: Int,
    val right: Int,
    val bottom: Int,
) {
    val width: Int get() = (right - left).coerceAtLeast(0)
    val height: Int get() = (bottom - top).coerceAtLeast(0)
    val centerX: Float get() = (left + right) / 2f
    val centerY: Float get() = (top + bottom) / 2f
}

/**
 * Result of running offline OCR on an image or rendered PDF page.
 */
data class OcrExtractionResult(
    val text: String,
    val rawBlockText: String,
    val lineCount: Int,
    val rowCount: Int,
    val usedRawFallback: Boolean,
    val sourceWidth: Int,
    val sourceHeight: Int,
)

/**
 * Pure-Kotlin scaling plan ensuring OCR bitmaps stay within [minDimension, maxDimension]
 * while bounding decoded memory via power-of-two `inSampleSize`.
 */
data class ImageScalingPlan(
    val sampleSize: Int,
    val sampledWidth: Int,
    val sampledHeight: Int,
    val scaleFactor: Float,
    val targetWidth: Int,
    val targetHeight: Int,
)

/**
 * 100% offline OCR engine backed by ML Kit's statically bundled Latin text recognition model
 * (`com.google.mlkit:text-recognition`). Requires zero network access and reconstructs
 * multi-column ramp tables (Air Canada FWD/AFT, Delta CARGO BRD, KLM/AF CPM) into aligned rows.
 */
class OfflineOcrEngine : Closeable {

    private val recognizer: TextRecognizer by lazy {
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    }

    /**
     * Decodes [uri] with EXIF orientation correction and memory-safe scaling to ~1800-2400px max
     * dimension, then runs bundled ML Kit OCR and spatial line reconstruction.
     */
    suspend fun recognizeUri(context: Context, uri: Uri): OcrExtractionResult {
        val preparedBitmap = withContext(Dispatchers.IO) {
            decodeAndPrepareBitmap(context, uri)
        }
        return try {
            recognizeBestEffort(preparedBitmap)
        } finally {
            preparedBitmap.recycle()
        }
    }

    /**
     * Runs the normal pass first. If the text looks partial or blurry, tries contrast, upscale
     * and sharpen variants and keeps the result with the strongest LIR signal.
     */
    private suspend fun recognizeBestEffort(bitmap: Bitmap): OcrExtractionResult {
        val first = recognizePreparedBitmap(bitmap)
        if (!OcrQuality.isWeak(first.text, first.lineCount)) return first

        var best = first
        var bestScore = OcrQuality.score(first.text, first.lineCount)
        val variants = listOf<() -> Bitmap>(
            { enhanceContrast(bitmap, contrast = 1.45f) },
            { upscaleForOcr(bitmap) },
            { sharpenForOcr(bitmap) },
        )

        for (createVariant in variants) {
            val variant = createVariant()
            if (variant === bitmap) continue
            try {
                val result = withContext(Dispatchers.Default) {
                    recognizePreparedBitmap(variant)
                }
                val score = OcrQuality.score(result.text, result.lineCount)
                if (score > bestScore) {
                    best = result
                    bestScore = score
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Throwable) {
                // Keep the best pass that already succeeded; enhancement is best-effort.
            } finally {
                if (variant !== bitmap && !variant.isRecycled) {
                    variant.recycle()
                }
            }
        }
        return best
    }

    /**
     * Runs bundled ML Kit OCR and spatial line reconstruction on an existing [bitmap].
     * Never recycles the caller's [bitmap].
     */
    suspend fun recognizeBitmap(bitmap: Bitmap): OcrExtractionResult {
        require(!bitmap.isRecycled) { "No se puede ejecutar OCR sobre un Bitmap reciclado." }

        val plan = calculateScalingPlan(
            rawWidth = bitmap.width,
            rawHeight = bitmap.height,
        )
        val scaledBitmap = if (abs(plan.scaleFactor - 1f) > 0.02f) {
            withContext(Dispatchers.Default) {
                Bitmap.createScaledBitmap(
                    bitmap,
                    plan.targetWidth.coerceAtLeast(1),
                    plan.targetHeight.coerceAtLeast(1),
                    true,
                )
            }
        } else {
            bitmap
        }

        return try {
            recognizePreparedBitmap(scaledBitmap)
        } finally {
            if (scaledBitmap !== bitmap && !scaledBitmap.isRecycled) {
                scaledBitmap.recycle()
            }
        }
    }

    private suspend fun recognizePreparedBitmap(bitmap: Bitmap): OcrExtractionResult {
        val inputImage = InputImage.fromBitmap(bitmap, 0)
        val visionText = recognizer.process(inputImage).await()
        return buildExtractionResult(
            visionText = visionText,
            sourceWidth = bitmap.width,
            sourceHeight = bitmap.height,
        )
    }

    override fun close() {
        recognizer.close()
    }

    private fun decodeAndPrepareBitmap(context: Context, uri: Uri): Bitmap {
        val source = materializeImage(context, uri)
        try {
            return decodeFile(source.file)
        } finally {
            if (source.temporary) {
                source.file.delete()
            }
        }
    }

    /**
     * Copies a picker URI to app cache once, so OCR never depends on a provider that only allows a
     * single stream open, revokes its grant, or serves a cloud-backed photo lazily. Local `file://`
     * URIs are used in place.
     */
    private fun materializeImage(context: Context, uri: Uri): MaterializedImage {
        if (uri.scheme.equals("file", ignoreCase = true)) {
            val file = uri.path?.let(::File)
            if (file != null && file.isFile && file.length() > 0L) {
                return MaterializedImage(file, temporary = false)
            }
        }

        val cacheDir = File(context.cacheDir, "ocr_input").apply { mkdirs() }
        val tempFile = File.createTempFile("lir_ocr_", ".img", cacheDir)
        try {
            val input = openImageStream(context, uri)
            input.use { stream ->
                tempFile.outputStream().use { output ->
                    stream.copyTo(output, DEFAULT_BUFFER_SIZE * 4)
                }
            }
            if (tempFile.length() == 0L) {
                throw IllegalArgumentException(
                    "La imagen seleccionada está vacía o no se pudo leer. " +
                        "Vuelve a elegirla desde Galería o guárdala en el teléfono.",
                )
            }
            return MaterializedImage(tempFile, temporary = true)
        } catch (error: Throwable) {
            tempFile.delete()
            throw if (error is IllegalArgumentException) {
                error
            } else {
                IllegalArgumentException(
                    "No se pudo leer la imagen seleccionada. " +
                        "Vuelve a elegirla desde Galería o guárdala en el teléfono.",
                    error,
                )
            }
        }
    }

    private fun openImageStream(context: Context, uri: Uri): InputStream {
        val resolver = context.contentResolver
        var lastError: Throwable? = null

        runCatching { resolver.openInputStream(uri) }
            .onSuccess { stream -> if (stream != null) return stream }
            .onFailure { lastError = it }

        runCatching { resolver.openFileDescriptor(uri, "r") }
            .onSuccess { descriptor ->
                if (descriptor != null) {
                    return ParcelFileDescriptor.AutoCloseInputStream(descriptor)
                }
            }
            .onFailure { lastError = it }

        runCatching { resolver.openTypedAssetFileDescriptor(uri, "image/*", null) }
            .onSuccess { descriptor ->
                if (descriptor != null) {
                    return descriptor.createInputStream()
                }
            }
            .onFailure { lastError = it }

        throw IllegalArgumentException(
            "No se pudo abrir el flujo de imagen para OCR.",
            lastError,
        )
    }

    private fun decodeFile(file: File): Bitmap {
        val orientation = runCatching {
            ExifInterface(file.absolutePath).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL,
            )
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

        val bounds = BitmapFactory.Options().apply {
            inJustDecodeBounds = true
        }
        BitmapFactory.decodeFile(file.absolutePath, bounds)

        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            throw IllegalArgumentException("El archivo seleccionado no contiene una imagen válida.")
        }

        val plan = calculateScalingPlan(
            rawWidth = bounds.outWidth,
            rawHeight = bounds.outHeight,
        )

        val decodeOptions = BitmapFactory.Options().apply {
            inSampleSize = plan.sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = BitmapFactory.decodeFile(file.absolutePath, decodeOptions)
            ?: throw IllegalArgumentException("No se pudo decodificar la imagen para OCR.")

        val matrix = buildTransformMatrix(
            orientation = orientation,
            decodedWidth = decoded.width,
            decodedHeight = decoded.height,
        )
        if (matrix.isIdentity) {
            return decoded
        }

        val transformed = Bitmap.createBitmap(
            decoded,
            0,
            0,
            decoded.width,
            decoded.height,
            matrix,
            true,
        )
        if (transformed !== decoded) {
            decoded.recycle()
        }
        return transformed
    }

    private fun enhanceContrast(source: Bitmap, contrast: Float): Bitmap {
        if (source.isRecycled) return source
        val output = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        val saturation = ColorMatrix().apply { setSaturation(0f) }
        val translate = (1f - contrast) * 127.5f
        val contrastMatrix = ColorMatrix(
            floatArrayOf(
                contrast, 0f, 0f, 0f, translate,
                0f, contrast, 0f, 0f, translate,
                0f, 0f, contrast, 0f, translate,
                0f, 0f, 0f, 1f, 0f,
            ),
        )
        saturation.postConcat(contrastMatrix)
        paint.colorFilter = ColorMatrixColorFilter(saturation)
        canvas.drawBitmap(source, 0f, 0f, paint)
        return output
    }

    private fun upscaleForOcr(source: Bitmap): Bitmap {
        if (source.isRecycled) return source
        val maxDimension = max(source.width, source.height)
        if (maxDimension >= 2600) return source
        val scale = min(1.35f, 3000f / maxDimension.toFloat())
        if (scale <= 1.05f) return source
        return Bitmap.createScaledBitmap(
            source,
            (source.width * scale).roundToInt().coerceAtLeast(1),
            (source.height * scale).roundToInt().coerceAtLeast(1),
            true,
        )
    }

    /**
     * Lightweight unsharp mask for soft phone photos. It only runs as a fallback and works on a
     * bounded copy so a 48 MP photo cannot blow the transient memory budget.
     */
    private fun sharpenForOcr(source: Bitmap): Bitmap {
        if (source.isRecycled) return source
        val maxDimension = max(source.width, source.height)
        val scale = min(1f, 1600f / maxDimension.toFloat())
        val base = if (scale < 0.99f) {
            Bitmap.createScaledBitmap(
                source,
                (source.width * scale).roundToInt().coerceAtLeast(1),
                (source.height * scale).roundToInt().coerceAtLeast(1),
                true,
            )
        } else {
            source
        }

        if (base.width < 3 || base.height < 3) {
            if (base !== source) base.recycle()
            return source
        }

        val width = base.width
        val height = base.height
        val pixels = IntArray(width * height)
        base.getPixels(pixels, 0, width, 0, 0, width, height)
        val output = IntArray(pixels.size)

        fun channel(pixel: Int, shift: Int): Int = (pixel shr shift) and 0xFF
        fun clamp(value: Int): Int = value.coerceIn(0, 255)

        for (y in 0 until height) {
            for (x in 0 until width) {
                val index = y * width + x
                if (x == 0 || y == 0 || x == width - 1 || y == height - 1) {
                    output[index] = pixels[index]
                    continue
                }
                val center = pixels[index]
                val left = pixels[index - 1]
                val right = pixels[index + 1]
                val top = pixels[index - width]
                val bottom = pixels[index + width]

                val alpha = channel(center, 24)
                val red = clamp(5 * channel(center, 16) - channel(left, 16) - channel(right, 16) - channel(top, 16) - channel(bottom, 16))
                val green = clamp(5 * channel(center, 8) - channel(left, 8) - channel(right, 8) - channel(top, 8) - channel(bottom, 8))
                val blue = clamp(5 * channel(center, 0) - channel(left, 0) - channel(right, 0) - channel(top, 0) - channel(bottom, 0))
                output[index] = (alpha shl 24) or (red shl 16) or (green shl 8) or blue
            }
        }

        val sharpened = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        sharpened.setPixels(output, 0, width, 0, 0, width, height)
        if (base !== source && !base.isRecycled) base.recycle()
        return sharpened
    }

    private data class MaterializedImage(
        val file: File,
        val temporary: Boolean,
    )

    private fun buildTransformMatrix(
        orientation: Int,
        decodedWidth: Int,
        decodedHeight: Int,
    ): Matrix {
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.postRotate(90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.postRotate(270f)
                matrix.postScale(-1f, 1f)
            }
        }

        val postScalePlan = calculateScalingPlan(
            rawWidth = decodedWidth,
            rawHeight = decodedHeight,
            allowSubsampling = false,
        )
        if (abs(postScalePlan.scaleFactor - 1f) > 0.02f) {
            matrix.postScale(postScalePlan.scaleFactor, postScalePlan.scaleFactor)
        }
        return matrix
    }

    companion object {
        const val MIN_TARGET_DIMENSION = 1800
        const val TARGET_DIMENSION = 2200
        const val HARD_MAX_DIMENSION = 2400
        private const val MAX_UPSCALE_FACTOR = 4.0f

        /**
         * Computes a memory-safe power-of-two `inSampleSize` and post-decode scale factor so the
         * largest image edge lands comfortably in the ~1800-2400px OCR sweet spot.
         */
        fun calculateScalingPlan(
            rawWidth: Int,
            rawHeight: Int,
            minDimension: Int = MIN_TARGET_DIMENSION,
            targetDimension: Int = TARGET_DIMENSION,
            hardMaxDimension: Int = HARD_MAX_DIMENSION,
            allowSubsampling: Boolean = true,
        ): ImageScalingPlan {
            require(rawWidth > 0 && rawHeight > 0) {
                "Las dimensiones de imagen deben ser positivas ($rawWidth x $rawHeight)."
            }

            var sampleSize = 1
            val rawMax = max(rawWidth, rawHeight)
            if (allowSubsampling) {
                while ((rawMax / (sampleSize * 2)) >= minDimension) {
                    sampleSize *= 2
                }
            }

            val sampledWidth = max(1, rawWidth / sampleSize)
            val sampledHeight = max(1, rawHeight / sampleSize)
            val sampledMax = max(sampledWidth, sampledHeight)

            val scaleFactor = when {
                sampledMax > hardMaxDimension -> targetDimension.toFloat() / sampledMax.toFloat()
                sampledMax < minDimension -> min(
                    targetDimension.toFloat() / sampledMax.toFloat(),
                    MAX_UPSCALE_FACTOR,
                )
                else -> 1.0f
            }

            return ImageScalingPlan(
                sampleSize = sampleSize,
                sampledWidth = sampledWidth,
                sampledHeight = sampledHeight,
                scaleFactor = scaleFactor,
                targetWidth = max(1, (sampledWidth * scaleFactor).roundToInt()),
                targetHeight = max(1, (sampledHeight * scaleFactor).roundToInt()),
            )
        }

        internal fun buildExtractionResult(
            visionText: Text,
            sourceWidth: Int,
            sourceHeight: Int,
        ): OcrExtractionResult {
            val rawBlockText = visionText.text.trim()
            val boxes = visionText.textBlocks
                .flatMap { block -> block.lines }
                .mapNotNull { line ->
                    val lineText = line.text.trim()
                    if (lineText.isEmpty()) return@mapNotNull null
                    val box = line.boundingBox
                    if (box == null) {
                        OcrBox(text = lineText, left = 0, top = 0, right = 0, bottom = 0)
                    } else {
                        OcrBox(
                            text = lineText,
                            left = box.left,
                            top = box.top,
                            right = box.right,
                            bottom = box.bottom,
                        )
                    }
                }

            val positionedBoxes = boxes.filter { it.width > 0 || it.height > 0 }
            if (positionedBoxes.isEmpty()) {
                return OcrExtractionResult(
                    text = rawBlockText,
                    rawBlockText = rawBlockText,
                    lineCount = boxes.size,
                    rowCount = if (rawBlockText.isEmpty()) 0 else rawBlockText.lines().size,
                    usedRawFallback = rawBlockText.isNotEmpty(),
                    sourceWidth = sourceWidth,
                    sourceHeight = sourceHeight,
                )
            }

            val rows = clusterLinesIntoRows(positionedBoxes)
            val reconstructed = formatRows(rows)
            val useFallback = reconstructed.isBlank() && rawBlockText.isNotBlank()

            return OcrExtractionResult(
                text = if (useFallback) rawBlockText else reconstructed,
                rawBlockText = rawBlockText,
                lineCount = positionedBoxes.size,
                rowCount = rows.size,
                usedRawFallback = useFallback,
                sourceWidth = sourceWidth,
                sourceHeight = sourceHeight,
            )
        }

        /**
         * Pure-Kotlin spatial line clustering:
         * Groups OCR line boxes into logical horizontal rows within an adaptive Y-tolerance
         * (guarded against merging stacked lines in the same column) and sorts each row left-to-right.
         */
        fun clusterLinesIntoRows(boxes: List<OcrBox>): List<List<OcrBox>> {
            val nonBlank = boxes.filter { it.text.isNotBlank() }
            if (nonBlank.isEmpty()) return emptyList()

            val positiveHeights = nonBlank.map { it.height }.filter { it > 0 }.sorted()
            val medianHeight = if (positiveHeights.isEmpty()) {
                24f
            } else {
                positiveHeights[positiveHeights.size / 2].toFloat()
            }

            val sortedByY = nonBlank.sortedWith(
                compareBy<OcrBox> { it.centerY }.thenBy { it.left },
            )

            data class MutableRow(
                val items: MutableList<OcrBox>,
                var meanY: Float,
            )

            val rows = mutableListOf<MutableRow>()

            for (box in sortedByY) {
                val targetRow = rows.lastOrNull()?.takeIf { row ->
                    val baseTolerance = max(medianHeight * 0.55f, 8f)
                    val boxNormalizedHeight = if (box.height > medianHeight * 2.5f) {
                        medianHeight
                    } else {
                        box.height.toFloat().coerceAtLeast(medianHeight * 0.5f)
                    }
                    val tolerance = max(baseTolerance, min(medianHeight, boxNormalizedHeight) * 0.55f)
                    val withinY = abs(box.centerY - row.meanY) <= tolerance
                    if (!withinY) return@takeIf false

                    val sameColumnStacked = row.items.any { existing ->
                        val minW = min(box.width, existing.width)
                        val minH = min(box.height, existing.height)
                        if (minW <= 0 || minH <= 0) return@any false
                        val overlapX = min(box.right, existing.right) - max(box.left, existing.left)
                        val significantXOverlap = overlapX > minW * 0.4f
                        val verticalOffset = abs(box.centerY - existing.centerY) > minH * 0.35f
                        significantXOverlap && verticalOffset
                    }
                    !sameColumnStacked
                }

                if (targetRow != null) {
                    targetRow.items.add(box)
                    targetRow.meanY = targetRow.items.map { it.centerY }.average().toFloat()
                } else {
                    rows.add(
                        MutableRow(
                            items = mutableListOf(box),
                            meanY = box.centerY,
                        ),
                    )
                }
            }

            return rows
                .sortedBy { it.meanY }
                .map { row ->
                    row.items.sortedWith(compareBy<OcrBox> { it.left }.thenBy { it.top })
                }
        }

        /**
         * Reconstructs aligned multi-column text lines from raw [OcrBox] items.
         * Wide horizontal gaps insert `" | "` so 2-column Air Canada diagrams (`31L | 31R`)
         * and Delta `A/C POSITION | ULD CONTAINER` tables stay aligned.
         */
        fun reconstructSpatialText(boxes: List<OcrBox>): String {
            val rows = clusterLinesIntoRows(boxes)
            return formatRows(rows)
        }

        private fun formatRows(rows: List<List<OcrBox>>): String {
            if (rows.isEmpty()) return ""

            val allHeights = rows.flatten().map { it.height }.filter { it > 0 }.sorted()
            val globalMedianHeight = if (allHeights.isEmpty()) {
                24f
            } else {
                allHeights[allHeights.size / 2].toFloat()
            }

            return rows.joinToString(separator = "\n") { row ->
                if (row.size == 1) {
                    row[0].text.trim()
                } else {
                    val rowHeights = row.map { it.height }.filter { it > 0 }
                    val rowHeight = if (rowHeights.isEmpty()) {
                        globalMedianHeight
                    } else {
                        min(rowHeights.average().toFloat(), globalMedianHeight * 1.6f)
                    }

                    buildString {
                        append(row[0].text.trim())
                        for (index in 1 until row.size) {
                            val prev = row[index - 1]
                            val curr = row[index]
                            val prevText = prev.text.trim()
                            val currText = curr.text.trim()
                            if (currText.isEmpty()) continue

                            val gap = (curr.left - prev.right).toFloat()
                            val avgCharWidth = estimateCharWidth(prev, curr, rowHeight)
                            val columnThreshold = max(rowHeight * 2.2f, avgCharWidth * 3.5f)

                            when {
                                gap >= columnThreshold -> append(" | ")
                                gap <= avgCharWidth * 0.25f && shouldJoinWithoutSpace(prevText, currText) -> Unit
                                uldContinuationRegex.containsMatchIn(currText) && gap <= avgCharWidth * 1.25f -> Unit
                                else -> append(' ')
                            }
                            append(currText)
                        }
                    }
                }
            }
        }

        private fun estimateCharWidth(prev: OcrBox, curr: OcrBox, fallbackHeight: Float): Float {
            val prevChars = prev.text.trim().length
            val currChars = curr.text.trim().length
            val totalChars = prevChars + currChars
            val totalWidth = prev.width + curr.width
            return if (totalChars > 0 && totalWidth > 0) {
                (totalWidth.toFloat() / totalChars.toFloat()).coerceIn(4f, fallbackHeight * 1.2f)
            } else {
                (fallbackHeight * 0.5f).coerceAtLeast(4f)
            }
        }

        /** Matches CPM row continuations such as `-34R/AKE97302KL/...` split across OCR columns. */
        private val uldContinuationRegex = Regex("""^-\d{1,2}[A-Z]?[/.]""")

        private fun shouldJoinWithoutSpace(prevText: String, currText: String): Boolean {
            val lastChar = prevText.lastOrNull() ?: return false
            val firstChar = currText.firstOrNull() ?: return false
            return lastChar == '/' || firstChar == '/' || lastChar == '-'
        }
    }
}
