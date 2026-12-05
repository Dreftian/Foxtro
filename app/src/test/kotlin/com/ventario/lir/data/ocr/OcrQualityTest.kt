package com.ventario.lir.data.ocr

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class OcrQualityTest {

    @Test
    fun completeLirScoresAboveWeaknessThreshold() {
        val text = """
            CARGO BRD FLT 0151/16SEP26 ATL > LIM
            12L FR/492 | 12L/AKE31079DL - CARGA
            21R LM/150 | 21R/AKY15045DL - POSTALES
            34L LB/33 LD/5 LG/6 | 34L/AKE29031DL - LCL
            MAIL: 1LD3
            CARGO: 05PMC+2LD3
            BAGS: 08LD3
        """.trimIndent()

        assertThat(OcrQuality.isWeak(text, lineCount = 7)).isFalse()
    }

    @Test
    fun blurryFragmentIsWeakAndTriggersEnhancedPasses() {
        val text = "AKE ... 31L ... LIM"

        assertThat(OcrQuality.isWeak(text, lineCount = 2)).isTrue()
    }

    @Test
    fun emptyOcrIsWeak() {
        assertThat(OcrQuality.isWeak("", lineCount = 0)).isTrue()
    }
}
