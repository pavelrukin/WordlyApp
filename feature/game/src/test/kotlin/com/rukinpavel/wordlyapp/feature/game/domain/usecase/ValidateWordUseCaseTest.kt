package com.rukinpavel.wordlyapp.feature.game.domain.usecase

import com.rukinpavel.wordlyapp.core.model.WordLength
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ValidateWordUseCaseTest {
    private val validateWord = ValidateWordUseCase()

    @Test
    fun `accepts a guess whose length equals the requested length for every supported length`() {
        WordLength.SUPPORTED.forEach { length ->
            assertTrue("length $length", validateWord("A".repeat(length), length))
        }
    }

    @Test
    fun `rejects a guess shorter or longer than the requested length`() {
        WordLength.SUPPORTED.forEach { length ->
            assertFalse("shorter than $length", validateWord("A".repeat(length - 1), length))
            assertFalse("longer than $length", validateWord("A".repeat(length + 1), length))
        }
    }

    @Test
    fun `a five letter guess is not valid for a seven letter game`() {
        assertFalse(validateWord("CRANE", 7))
    }

    @Test
    fun `an empty guess is rejected`() {
        assertFalse(validateWord("", WordLength.DEFAULT))
    }
}
