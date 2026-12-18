package com.rukinpavel.wordlyapp.core.ui

import com.rukinpavel.wordlyapp.core.model.LetterState
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LetterTileFlipRuleTest {

    @Test
    fun `flips when reveal requested and state leaves INITIAL`() {
        listOf(LetterState.CORRECT, LetterState.WRONG_POSITION, LetterState.NOT_IN_WORD).forEach {
            assertTrue(shouldFlip(0, LetterState.INITIAL, it))
            assertTrue(shouldFlip(500, LetterState.INITIAL, it))
        }
    }

    @Test
    fun `does not flip without reveal delay (hint tiles, current row)`() {
        assertFalse(shouldFlip(null, LetterState.INITIAL, LetterState.CORRECT))
    }

    @Test
    fun `does not flip a tile first shown already revealed (restore, recreation)`() {
        assertFalse(shouldFlip(0, LetterState.CORRECT, LetterState.CORRECT))
        assertFalse(shouldFlip(250, LetterState.NOT_IN_WORD, LetterState.NOT_IN_WORD))
    }

    @Test
    fun `does not flip when state stays INITIAL`() {
        assertFalse(shouldFlip(0, LetterState.INITIAL, LetterState.INITIAL))
    }

    @Test
    fun `does not flip back when state resets to INITIAL`() {
        assertFalse(shouldFlip(0, LetterState.CORRECT, LetterState.INITIAL))
    }
}
