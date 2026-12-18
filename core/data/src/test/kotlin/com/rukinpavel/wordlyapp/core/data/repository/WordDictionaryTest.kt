package com.rukinpavel.wordlyapp.core.data.repository

import com.rukinpavel.wordlyapp.core.model.Language
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WordDictionaryTest {

    private fun dictionaryFile(language: Language): File =
        File("src/main/assets/words/${language.code}.json")

    private fun dictionary(language: Language): WordDictionaryDto {
        val file = dictionaryFile(language)
        assertTrue("Missing dictionary file ${file.path}", file.exists())
        return parseWordDictionaryDto(file.readText(Charsets.UTF_8))
    }

    @Test
    fun `every language has a dictionary file declaring the same language`() {
        Language.entries.forEach { language ->
            val dictionary = dictionary(language)
            assertEquals(1, dictionary.version)
            assertEquals(language.code, dictionary.language)
            assertTrue("${language.code} dictionary is empty", dictionary.words.isNotEmpty())
        }
    }

    @Test
    fun `all words are upper case with exactly five letters`() {
        Language.entries.forEach { language ->
            dictionary(language).words.forEach { entry ->
                assertEquals("${language.code}: ${entry.word} is not upper case", entry.word.uppercase(), entry.word)
                assertEquals("${language.code}: ${entry.word} must have 5 letters", 5, entry.word.length)
            }
        }
    }

    @Test
    fun `words are unique within a language`() {
        Language.entries.forEach { language ->
            val words = dictionary(language).words.map { it.word }
            assertEquals("${language.code} has duplicate words", words.size, words.toSet().size)
        }
    }

    @Test
    fun `every letter of every word is on the language keyboard`() {
        Language.entries.forEach { language ->
            val keyboardLetters = language.keyboardRows.joinToString("").toSet()
            dictionary(language).words.forEach { entry ->
                val missing = entry.word.filter { it !in keyboardLetters }
                assertTrue("${language.code}: ${entry.word} has letters not on keyboard: $missing", missing.isEmpty())
            }
        }
    }

    @Test
    fun `every word has a non blank hint`() {
        Language.entries.forEach { language ->
            dictionary(language).words.forEach { entry ->
                assertTrue("${language.code}: ${entry.word} has a blank hint", entry.hint.isNotBlank())
            }
        }
    }

    @Test
    fun `migrated dictionaries keep the entry counts of the former Kotlin lists`() {
        assertEquals(100, dictionary(Language.EN).words.size)
        assertEquals(100, dictionary(Language.RU).words.size)
        assertEquals(100, dictionary(Language.UK).words.size)
    }

    @Test
    fun `parser maps entries and ignores unknown fields`() {
        val json =
            """{ "version": 1, "language": "de", "extra": 1, "words": [ { "word": "WORTE", "hint": "h", "translations": {} } ] }"""

        assertEquals(listOf(WordEntry("WORTE", "h")), parseWordDictionary(json))
    }
}
