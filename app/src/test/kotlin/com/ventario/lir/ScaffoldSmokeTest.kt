package com.ventario.lir

import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.runTest
import org.junit.Test
import kotlin.test.assertEquals

class ScaffoldSmokeTest {
    @Test
    fun toolchain_junitTruthKotlinTestAndCoroutinesWork() = runTest {
        val appName = "Ventario PEA"
        assertThat(appName).contains("Ventario")
        assertEquals("Ventario PEA", appName)
    }
}
