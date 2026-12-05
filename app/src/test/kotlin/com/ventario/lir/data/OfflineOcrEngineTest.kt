package com.ventario.lir.data.ocr

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class OfflineOcrEngineTest {

    @Test
    fun reconstructSpatialText_airCanadaTwoColumnDiagram_restoresSideBySideRowsEvenWhenBlocksAreColumnOrdered() {
        // Simulate ML Kit emitting the entire left column block first, then the right column block.
        val scrambledBoxes = listOf(
            // Left column (31L, 32L)
            OcrBox("31L AKE67758R7 LIM", left = 60, top = 400, right = 390, bottom = 428),
            OcrBox("[B] 39/735kg 100%", left = 60, top = 434, right = 350, bottom = 460),
            OcrBox("LOC 3", left = 60, top = 466, right = 160, bottom = 492),
            OcrBox("32L AKE12518R7 LIM", left = 60, top = 520, right = 390, bottom = 548),
            OcrBox("[B] 48/881kg 100%", left = 60, top = 554, right = 350, bottom = 580),
            // Right column (31R, 32R) with slight real-world Y-jitter (+/- 4px)
            OcrBox("31R AKE71597R7 LIM", left = 640, top = 404, right = 975, bottom = 431),
            OcrBox("[B] 41/769kg 100%", left = 640, top = 437, right = 930, bottom = 463),
            OcrBox("LOC 1", left = 640, top = 469, right = 740, bottom = 495),
            OcrBox("32R AKE34196R7 LIM", left = 640, top = 522, right = 975, bottom = 550),
            OcrBox("[B] 41/762kg 100%", left = 640, top = 557, right = 930, bottom = 583),
        )

        val reconstructed = OfflineOcrEngine.reconstructSpatialText(scrambledBoxes)
        val lines = reconstructed.lines()

        assertThat(lines).containsExactly(
            "31L AKE67758R7 LIM | 31R AKE71597R7 LIM",
            "[B] 39/735kg 100% | [B] 41/769kg 100%",
            "LOC 3 | LOC 1",
            "32L AKE12518R7 LIM | 32R AKE34196R7 LIM",
            "[B] 48/881kg 100% | [B] 41/762kg 100%",
        ).inOrder()
    }

    @Test
    fun reconstructSpatialText_deltaCargoBrdTable_keepsWeightTokensTogetherAndSplitsMainColumns() {
        val boxes = listOf(
            OcrBox("12L FR/492", left = 40, top = 200, right = 210, bottom = 228),
            OcrBox("12L/AKE31079DL - CARGA", left = 520, top = 202, right = 920, bottom = 230),
            // Left column has multiple space-separated counts with small gaps
            OcrBox("34L", left = 40, top = 250, right = 95, bottom = 278),
            OcrBox("LB/33", left = 110, top = 250, right = 195, bottom = 278),
            OcrBox("LD/5", left = 212, top = 250, right = 285, bottom = 278),
            OcrBox("LG/6", left = 302, top = 250, right = 372, bottom = 278),
            OcrBox("34L/AKE29031DL - LCL", left = 520, top = 252, right = 890, bottom = 280),
            // Bulk row
            OcrBox("50 LB/12 LD/1 OB/2 OD/1 PB/8", left = 40, top = 300, right = 450, bottom = 328),
            OcrBox("50 /STROLLER", left = 520, top = 301, right = 730, bottom = 329),
        )

        val reconstructed = OfflineOcrEngine.reconstructSpatialText(boxes)
        val lines = reconstructed.lines()

        assertThat(lines).containsExactly(
            "12L FR/492 | 12L/AKE31079DL - CARGA",
            "34L LB/33 LD/5 LG/6 | 34L/AKE29031DL - LCL",
            "50 LB/12 LD/1 OB/2 OD/1 PB/8 | 50 /STROLLER",
        ).inOrder()
    }

    @Test
    fun clusterLinesIntoRows_neverMergesStackedBoxesInSameColumn() {
        // Two tightly stacked boxes in the exact same X range must stay on separate rows.
        val stacked = listOf(
            OcrBox("21 PLA53065R7 LIM", left = 80, top = 100, right = 360, bottom = 124),
            OcrBox("[C] 8/940kg 100%", left = 80, top = 122, right = 330, bottom = 146),
        )

        val rows = OfflineOcrEngine.clusterLinesIntoRows(stacked)

        assertThat(rows).hasSize(2)
        assertThat(rows[0].single().text).isEqualTo("21 PLA53065R7 LIM")
        assertThat(rows[1].single().text).isEqualTo("[C] 8/940kg 100%")
    }

    @Test
    fun reconstructSpatialText_klmWrappedCpmLines_preservesOrderAndContinuations() {
        val cpmBoxes = listOf(
            OcrBox("-34L/AKE97711KL/LIM/97/BB/716/BY0", left = 30, top = 120, right = 560, bottom = 146),
            OcrBox("-34R/AKE97302KL/LIM/97/BB/680/", left = 572, top = 121, right = 1040, bottom = 147),
            OcrBox("BY0", left = 30, top = 156, right = 95, bottom = 182),
        )

        val text = OfflineOcrEngine.reconstructSpatialText(cpmBoxes)

        assertThat(text).isEqualTo(
            "-34L/AKE97711KL/LIM/97/BB/716/BY0-34R/AKE97302KL/LIM/97/BB/680/\nBY0",
        )
    }

    @Test
    fun calculateScalingPlan_keepsTargetDimensionBetween1800And2400() {
        val highResPhoto = OfflineOcrEngine.calculateScalingPlan(rawWidth = 4032, rawHeight = 3024)
        assertThat(highResPhoto.sampleSize).isEqualTo(2)
        assertThat(highResPhoto.targetWidth).isIn(1800..2400)

        val ultraHighRes = OfflineOcrEngine.calculateScalingPlan(rawWidth = 8000, rawHeight = 6000)
        assertThat(ultraHighRes.sampleSize).isEqualTo(4)
        assertThat(ultraHighRes.targetWidth).isIn(1800..2400)

        val intermediateSize = OfflineOcrEngine.calculateScalingPlan(rawWidth = 3000, rawHeight = 2000)
        assertThat(intermediateSize.sampleSize).isEqualTo(1)
        assertThat(intermediateSize.targetWidth).isEqualTo(OfflineOcrEngine.TARGET_DIMENSION)

        val smallScreenshot = OfflineOcrEngine.calculateScalingPlan(rawWidth = 1000, rawHeight = 750)
        assertThat(smallScreenshot.sampleSize).isEqualTo(1)
        assertThat(smallScreenshot.targetWidth).isEqualTo(OfflineOcrEngine.TARGET_DIMENSION)
        assertThat(smallScreenshot.targetHeight).isEqualTo(1650)

        val alreadyOptimal = OfflineOcrEngine.calculateScalingPlan(rawWidth = 2000, rawHeight = 1500)
        assertThat(alreadyOptimal.sampleSize).isEqualTo(1)
        assertThat(alreadyOptimal.scaleFactor).isEqualTo(1.0f)
        assertThat(alreadyOptimal.targetWidth).isEqualTo(2000)
    }
}
