package com.rukinpavel.wordlyapp.core.data.repository

import com.rukinpavel.wordlyapp.core.model.Language
import com.rukinpavel.wordlyapp.core.model.WordLength
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
    fun `all words are upper case with a supported length`() {
        Language.entries.forEach { language ->
            dictionary(language).words.forEach { entry ->
                assertEquals("${language.code}: ${entry.word} is not upper case", entry.word.uppercase(), entry.word)
                assertTrue(
                    "${language.code}: ${entry.word} must have one of ${WordLength.SUPPORTED} letters",
                    entry.word.length in WordLength.SUPPORTED,
                )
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
    fun `every language has at least 100 words of each supported length`() {
        Language.entries.forEach { language ->
            val words = dictionary(language).words
            WordLength.SUPPORTED.forEach { length ->
                val count = words.count { it.word.length == length }
                assertTrue(
                    "${language.code}: only $count words with $length letters, expected at least $MIN_WORDS_PER_LENGTH",
                    count >= MIN_WORDS_PER_LENGTH,
                )
            }
        }
    }

    @Test
    fun `hint does not contain the word`() {
        Language.entries.forEach { language ->
            dictionary(language).words.forEach { entry ->
                assertFalse(
                    "${language.code}: hint of ${entry.word} contains the word",
                    entry.hint.contains(entry.word, ignoreCase = true),
                )
            }
        }
    }

    @Test
    fun `hints are at most 60 characters`() {
        Language.entries.forEach { language ->
            dictionary(language).words.forEach { entry ->
                assertTrue(
                    "${language.code}: hint of ${entry.word} has ${entry.hint.length} characters, max $MAX_HINT_LENGTH",
                    entry.hint.length <= MAX_HINT_LENGTH,
                )
            }
        }
    }

    @Test
    fun `parser maps entries and ignores unknown fields`() {
        val json =
            """{ "version": 1, "language": "de", "extra": 1, "words": [ { "word": "WORTE", "hint": "h", "translations": {} } ] }"""

        assertEquals(listOf(WordEntry("WORTE", "h")), parseWordDictionary(json))
    }

    private companion object {
        const val MIN_WORDS_PER_LENGTH = 100
        const val MAX_HINT_LENGTH = 60
    }
}
