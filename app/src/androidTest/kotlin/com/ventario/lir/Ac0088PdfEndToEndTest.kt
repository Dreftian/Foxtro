package com.ventario.lir

import android.content.Context
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.ventario.lir.data.ocr.OfflineOcrEngine
import com.ventario.lir.data.pdf.OfflinePdfExtractor
import com.ventario.lir.domain.Airline
import com.ventario.lir.domain.LirParser
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * End-to-end validation of the real Air Canada AC0088 offload PDF:
 * PdfRenderer -> bundled ML Kit OCR -> spatial reconstruction -> LirParser -> GSE totals.
 */
@RunWith(AndroidJUnit4::class)
class Ac0088PdfEndToEndTest {

    @Test
    fun realPdf_extractsAndParsesToVerifiedGseTotals() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val testContext = InstrumentationRegistry.getInstrumentation().context
        val pdfFile = File(context.cacheDir, "ac0088_e2e.pdf")
        testContext.assets.open("ac0088.pdf").use { input ->
            pdfFile.outputStream().use { output -> input.copyTo(output) }
        }

        val engine = OfflineOcrEngine()
        try {
            val extraction = OfflinePdfExtractor(engine).extractFromUri(
                context = context,
                uri = Uri.fromFile(pdfFile),
            )
            println("AC0088 page count: ${extraction.pageCount}")
            extraction.pageTexts.forEachIndexed { index, text ->
                println("===== AC0088 OCR PAGE ${index + 1} =====\n$text")
            }

            assertEquals(2, extraction.pageCount)

            val result = LirParser.parse(extraction.extractedText)
            println("AC0088 parsed: airline=${result.airline} format=${result.format} " +
                "flight=${result.flightNumber} gse=${result.gseReport.summaryLine}")
            println("AC0088 items: " + result.items.joinToString { "${it.position}:${it.uldType}:${it.category}" })

            assertEquals(Airline.AIR_CANADA, result.airline)
            assertEquals("AC0088", result.flightNumber)
            assertEquals(1, result.gseReport.palletDolliesStandardRequired)
            assertEquals(2, result.gseReport.palletDolliesFullLocksRequired)
            assertEquals(3, result.gseReport.totalPalletDollies)
            assertEquals(7, result.gseReport.containerDolliesRequired)
            assertEquals(1, result.gseReport.bulkCartsRequired)
            assertTrue(result.gseReport.hasOddAkeCargo.not())
        } finally {
            engine.close()
            pdfFile.delete()
        }
    }
}
