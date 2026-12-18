package com.rukinpavel.wordlyapp.core.model

import java.util.Locale
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LanguageTest {

    private val originalLocale: Locale = Locale.getDefault()

    @After
    fun tearDown() {
        Locale.setDefault(originalLocale)
    }

    @Test
    fun `fromCode returns matching language for known codes`() {
        Language.entries.forEach { assertEquals(it, Language.fromCode(it.code)) }
    }

    @Test
    fun `fromCode falls back to EN for unknown and empty codes`() {
        assertEquals(Language.EN, Language.fromCode("hu"))
        assertEquals(Language.EN, Language.fromCode(""))
    }

    @Test
    fun `getSystemLanguage maps system locale to supported language`() {
        Locale.setDefault(Locale.forLanguageTag("de"))
        assertEquals(Language.DE, Language.getSystemLanguage())

        Locale.setDefault(Locale.forLanguageTag("de-CH"))
        assertEquals(Language.DE, Language.getSystemLanguage())

        Locale.setDefault(Locale.forLanguageTag("hu"))
        assertEquals(Language.EN, Language.getSystemLanguage())
    }

    @Test
    fun `language codes are unique`() {
        val codes = Language.entries.map { it.code }
        assertEquals(codes.size, codes.toSet().size)
    }

    @Test
    fun `keyboard layouts have no duplicate letters`() {
        Language.entries.forEach { language ->
            val letters = language.keyboardRows.joinToString("")
            assertEquals("Duplicate letters in ${language.code}", letters.length, letters.toSet().size)
        }
    }

    @Test
    fun `keyboard layouts are not empty and upper case`() {
        Language.entries.forEach { language ->
            assertTrue(language.keyboardRows.isNotEmpty())
            language.keyboardRows.forEach { row ->
                assertTrue(row.isNotEmpty())
                assertEquals(row.uppercase(), row)
            }
        }
    }
}
