package com.rukinpavel.wordlyapp.core.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FloralBackgroundPhaseTest {

    private val half = 18_000L

    @Test
    fun `trianglePhase starts at zero`() {
        assertEquals(0f, trianglePhase(0, half), EPS)
    }

    @Test
    fun `trianglePhase reaches one at half period`() {
        assertEquals(1f, trianglePhase(half, half), EPS)
    }

    @Test
    fun `trianglePhase goes back down in second half`() {
        assertEquals(0.5f, trianglePhase(half + half / 2, half), EPS)
        assertEquals(0f, trianglePhase(2 * half, half), EPS)
    }

    @Test
    fun `trianglePhase is continuous with no jump at the period boundary`() {
        val before = trianglePhase(2 * half - 1, half)
        val after = trianglePhase(2 * half + 1, half)
        assertTrue(before < 0.001f)
        assertTrue(after < 0.001f)
    }

    @Test
    fun `trianglePhase stays within zero to one over many periods`() {
        (0L..200_000L step 997L).forEach {
            val phase = trianglePhase(it, half)
            assertTrue("phase=$phase at $it", phase in 0f..1f)
        }
    }

    @Test
    fun `loopPhase wraps from almost one back to zero`() {
        assertEquals(0f, loopPhase(0, 60_000), EPS)
        assertEquals(0.5f, loopPhase(30_000, 60_000), EPS)
        assertEquals(0f, loopPhase(60_000, 60_000), EPS)
        assertTrue(loopPhase(59_999, 60_000) > 0.999f)
    }

    @Test
    fun `loopPhase is periodic`() {
        assertEquals(loopPhase(2_500, 10_000), loopPhase(32_500, 10_000), EPS)
    }

    private companion object {
        const val EPS = 1e-4f
    }
}
