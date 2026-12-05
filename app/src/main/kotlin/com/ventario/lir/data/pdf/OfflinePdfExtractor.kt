package com.ventario.lir.data.pdf

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import com.ventario.lir.data.ocr.OfflineOcrEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Result of offline PDF rendering and page-by-page OCR extraction.
 */
data class PdfExtractionResult(
    val pageCount: Int,
    val extractedText: String,
    val pageTexts: List<String>,
    val thumbnails: List<Bitmap> = emptyList(),
)

/**
 * Pure-Kotlin page dimension scaling plan for PDF rendering.
 */
data class PdfRenderDimensions(
    val widthPx: Int,
    val heightPx: Int,
)

/**
 * 100% offline PDF extractor powered by Android's built-in [PdfRenderer] and [OfflineOcrEngine].
 * Renders both digital PDFs (such as Air Canada `OFFLOAD INSTRUCTIONS`) and scanned PDFs onto
 * white-background high-resolution bitmaps (~2000px width) and feeds each page through bundled OCR.
 */
class OfflinePdfExtractor(
    private val ocrEngine: OfflineOcrEngine,
) {

    suspend fun extractFromUri(
        context: Context,
        uri: Uri,
        includeThumbnails: Boolean = false,
        targetWidthPx: Int = DEFAULT_RENDER_WIDTH_PX,
        thumbnailWidthPx: Int = DEFAULT_THUMBNAIL_WIDTH_PX,
    ): PdfExtractionResult {
        val pageTexts = mutableListOf<String>()
        val thumbnails = mutableListOf<Bitmap>()

        withContext(Dispatchers.IO) {
            var tempFile: File? = null
            val pfd = try {
                context.contentResolver.openFileDescriptor(uri, "r")
            } catch (_: Exception) {
                null
            } ?: run {
                tempFile = copyUriToTempFile(context, uri)
                ParcelFileDescriptor.open(tempFile, ParcelFileDescriptor.MODE_READ_ONLY)
            }

            try {
                pfd.use { descriptor ->
                    PdfRenderer(descriptor).use { renderer ->
                        val count = renderer.pageCount
                        for (pageIndex in 0 until count) {
                            renderer.openPage(pageIndex).use { page ->
                                val dims = calculateRenderDimensions(
                                    pageWidthPoints = page.width,
                                    pageHeightPoints = page.height,
                                    targetWidthPx = targetWidthPx,
                                )

                                val pageBitmap = Bitmap.createBitmap(
                                    dims.widthPx,
                                    dims.heightPx,
                                    Bitmap.Config.ARGB_8888,
                                )
                                try {
                                    // PdfRenderer leaves background transparent unless painted white first.
                                    Canvas(pageBitmap).drawColor(Color.WHITE)
                                    page.render(
                                        pageBitmap,
                                        null,
                                        null,
                                        PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY,
                                    )

                                    if (includeThumbnails) {
                                        thumbnails.add(
                                            createThumbnail(pageBitmap, thumbnailWidthPx),
                                        )
                                    }

                                    val ocrResult = ocrEngine.recognizeBitmap(pageBitmap)
                                    pageTexts.add(ocrResult.text)
                                } finally {
                                    if (!pageBitmap.isRecycled) {
                                        pageBitmap.recycle()
                                    }
                                }
                            }
                        }
                    }
                }
            } finally {
                tempFile?.delete()
            }
        }

        return PdfExtractionResult(
            pageCount = pageTexts.size,
            extractedText = joinPdfPages(pageTexts),
            pageTexts = pageTexts,
            thumbnails = thumbnails,
        )
    }

    private fun copyUriToTempFile(context: Context, uri: Uri): File {
        val cacheDir = File(context.cacheDir, "pdf_tmp").apply { mkdirs() }
        val tempFile = File.createTempFile("lir_input_", ".pdf", cacheDir)
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(tempFile).use { output ->
                input.copyTo(output)
            }
        } ?: run {
            tempFile.delete()
            throw IllegalArgumentException("No se pudo abrir el archivo PDF seleccionado.")
        }
        return tempFile
    }

    private fun createThumbnail(source: Bitmap, targetWidthPx: Int): Bitmap {
        val dims = calculateRenderDimensions(
            pageWidthPoints = source.width,
            pageHeightPoints = source.height,
            targetWidthPx = targetWidthPx,
            maxDimensionPx = targetWidthPx * 2,
        )
        return Bitmap.createScaledBitmap(source, dims.widthPx, dims.heightPx, true)
    }

    companion object {
        const val DEFAULT_RENDER_WIDTH_PX = 2000
        const val DEFAULT_MAX_RENDER_DIMENSION_PX = 3200
        const val DEFAULT_THUMBNAIL_WIDTH_PX = 360

        /**
         * Computes output bitmap pixel dimensions targeting [targetWidthPx] while respecting
         * [maxDimensionPx] to guard against OOM on unusually tall PDF pages.
         */
        fun calculateRenderDimensions(
            pageWidthPoints: Int,
            pageHeightPoints: Int,
            targetWidthPx: Int = DEFAULT_RENDER_WIDTH_PX,
            maxDimensionPx: Int = DEFAULT_MAX_RENDER_DIMENSION_PX,
        ): PdfRenderDimensions {
            val safeW = pageWidthPoints.coerceAtLeast(1)
            val safeH = pageHeightPoints.coerceAtLeast(1)
            val baseScale = targetWidthPx.toFloat() / safeW.toFloat()
            val projectedW = safeW * baseScale
            val projectedH = safeH * baseScale
            val longest = max(projectedW, projectedH)
            val clampedScale = if (longest > maxDimensionPx) {
                baseScale * (maxDimensionPx.toFloat() / longest)
            } else {
                baseScale
            }
            return PdfRenderDimensions(
                widthPx = max(1, (safeW * clampedScale).roundToInt()),
                heightPx = max(1, (safeH * clampedScale).roundToInt()),
            )
        }

        /**
         * Joins OCR text from all rendered PDF pages using explicit `--- PAGE N ---` headers
         * for multi-page documents (or clean trimmed text for single-page documents).
         */
        fun joinPdfPages(pageTexts: List<String>): String {
            if (pageTexts.isEmpty()) return ""
            if (pageTexts.size == 1) return pageTexts[0].trim()

            return pageTexts.mapIndexedNotNull { index, pageText ->
                val trimmed = pageText.trim()
                if (trimmed.isEmpty()) {
                    "--- PAGE ${index + 1} ---"
                } else {
                    "--- PAGE ${index + 1} ---\n$trimmed"
                }
            }.joinToString(separator = "\n\n")
        }
    }
}
