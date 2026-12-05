package com.ventario.lir.data.ai

import com.google.common.truth.Truth.assertThat
import com.ventario.lir.domain.LirParser
import com.ventario.lir.domain.SampleLirs
import org.junit.Test

class AiLirPromptBuilderTest {

    @Test
    fun promptCarriesAirlineRulesAndLocalReference() {
        val result = LirParser.parse(SampleLirs.AC0088_RAW)

        val prompt = AiLirPromptBuilder.build(result)

        assertThat(prompt).contains("Air Canada")
        assertThat(prompt).contains("Estándar: 1")
        assertThat(prompt).contains("Full-lock: 2")
        assertThat(prompt).contains("Dollys: 7")
        assertThat(prompt).contains("C, C. y C.<SHC>")
        assertThat(prompt).contains("\"pallets_standard\"")
        assertThat(prompt).contains("AC0088")
    }

    @Test
    fun assessmentTotalAddsStandardAndFullLock() {
        val assessment = AiLirAssessment(
            provider = com.ventario.lir.data.prefs.AiProvider.GEMINI,
            modelId = "gemini-test",
            standardPallets = 5,
            fullLockPallets = 1,
            dollys = 9,
            bulkCarts = 1,
            notes = emptyList(),
        )

        assertThat(assessment.totalPallets).isEqualTo(6)
    }
}
