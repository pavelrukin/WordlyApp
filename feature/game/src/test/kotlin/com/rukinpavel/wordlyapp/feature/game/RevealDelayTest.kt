package com.rukinpavel.wordlyapp.feature.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RevealDelayTest {

    @Test
    fun `submitted rows get a left to right stagger`() {
        assertEquals(0, revealDelayFor(rowIndex = 0, colIndex = 0, submittedRowCount = 2))
        assertEquals(250, revealDelayFor(rowIndex = 0, colIndex = 1, submittedRowCount = 2))
        assertEquals(1000, revealDelayFor(rowIndex = 1, colIndex = 4, submittedRowCount = 2))
    }

    @Test
    fun `current row (hint tiles) is never revealed`() {
        assertNull(revealDelayFor(rowIndex = 2, colIndex = 0, submittedRowCount = 2))
    }

    @Test
    fun `rows after the current row are never revealed`() {
        assertNull(revealDelayFor(rowIndex = 5, colIndex = 3, submittedRowCount = 2))
    }

    @Test
    fun `no submitted rows means no reveal anywhere`() {
        assertNull(revealDelayFor(rowIndex = 0, colIndex = 0, submittedRowCount = 0))
    }
}
