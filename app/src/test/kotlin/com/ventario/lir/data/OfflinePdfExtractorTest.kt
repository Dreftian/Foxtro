package com.ventario.lir.data.pdf

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class OfflinePdfExtractorTest {

    @Test
    fun calculateRenderDimensions_letterPortrait_scalesTo2000pxWidth() {
        val dims = OfflinePdfExtractor.calculateRenderDimensions(
            pageWidthPoints = 612,
            pageHeightPoints = 792,
        )

        assertThat(dims.widthPx).isEqualTo(2000)
        assertThat(dims.heightPx).isEqualTo(2588)
    }

    @Test
    fun calculateRenderDimensions_landscape_scalesTo2000pxWidth() {
        val dims = OfflinePdfExtractor.calculateRenderDimensions(
            pageWidthPoints = 792,
            pageHeightPoints = 612,
        )

        assertThat(dims.widthPx).isEqualTo(2000)
        assertThat(dims.heightPx).isEqualTo(1545)
    }

    @Test
    fun calculateRenderDimensions_extremelyTallPage_clampsLongestEdgeToGuardMemory() {
        val dims = OfflinePdfExtractor.calculateRenderDimensions(
            pageWidthPoints = 200,
            pageHeightPoints = 1000,
            targetWidthPx = 2000,
            maxDimensionPx = 3200,
        )

        assertThat(dims.heightPx).isEqualTo(3200)
        assertThat(dims.widthPx).isEqualTo(640)
    }

    @Test
    fun joinPdfPages_multiPageOffloadInstructions_addsClearPageMarkers() {
        val joined = OfflinePdfExtractor.joinPdfPages(
            listOf(
                "AC0088\nOFFLOAD INSTRUCTIONS EDNO 01 PAGE 1 OF 2\n21 PLA53065R7 LIM",
                "OFFLOAD INSTRUCTIONS EDNO 01 PAGE 2 OF 2\n51\n- BLK 0AC LIM GB 2/18kg",
            ),
        )

        assertThat(joined).contains("--- PAGE 1 ---\nAC0088")
        assertThat(joined).contains("--- PAGE 2 ---\nOFFLOAD INSTRUCTIONS EDNO 01 PAGE 2 OF 2")
    }

    @Test
    fun joinPdfPages_singlePage_returnsTrimmedContentWithoutPageHeaderNoise() {
        val joined = OfflinePdfExtractor.joinPdfPages(listOf("  KL743/02.PHBVP  "))
        assertThat(joined).isEqualTo("KL743/02.PHBVP")
    }
}
