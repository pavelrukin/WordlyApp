package com.rukinpavel.wordlyapp.core.data.repository

import android.content.Context
import android.content.res.AssetManager
import com.rukinpavel.wordlyapp.core.common.DispatcherProvider
import com.rukinpavel.wordlyapp.core.model.Language
import io.mockk.every
import io.mockk.mockk
import java.io.ByteArrayInputStream
import java.io.FileNotFoundException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class LocalWordRepositoryTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private val dispatchers =
        object : DispatcherProvider {
            override val main: CoroutineDispatcher = testDispatcher
            override val io: CoroutineDispatcher = testDispatcher
            override val default: CoroutineDispatcher = testDispatcher
            override val unconfined: CoroutineDispatcher = testDispatcher
        }

    private fun repository(enJson: String?): LocalWordRepository {
        val assets = mockk<AssetManager>()
        if (enJson != null) {
            every { assets.open("words/en.json") } answers { ByteArrayInputStream(enJson.toByteArray()) }
        }
        every { assets.open("words/de.json") } throws FileNotFoundException("no de")
        val context = mockk<Context>()
        every { context.assets } returns assets
        return LocalWordRepository(context, dispatchers)
    }

    private fun json(vararg words: String): String {
        val entries = words.joinToString(",") { """{ "word": "$it", "hint": "hint $it" }""" }
        return """{ "version": 1, "language": "en", "words": [ $entries ] }"""
    }

    @Test
    fun `returns only words of the requested length`() =
        runTest {
            val repository = repository(json("APPLE", "BANANA", "BALANCE", "CRANE"))

            repeat(30) {
                assertEquals(6, repository.getRandomWord(Language.EN, 6).length)
                assertEquals(7, repository.getRandomWord(Language.EN, 7).length)
                assertEquals(5, repository.getRandomWord(Language.EN, 5).length)
            }
            assertEquals("BANANA", repository.getRandomWord(Language.EN, 6))
            assertEquals("BALANCE", repository.getRandomWord(Language.EN, 7))
        }

    @Test
    fun `returns an empty string when no word has the requested length`() =
        runTest {
            val repository = repository(json("APPLE", "CRANE"))

            assertEquals("", repository.getRandomWord(Language.EN, 7))
            assertEquals("", repository.getRandomWord(Language.EN, 6))
        }

    @Test
    fun `returns an empty string when the dictionary file is missing`() =
        runTest {
            val repository = repository(null)

            assertEquals("", repository.getRandomWord(Language.DE, 5))
        }

    @Test
    fun `returns an empty string for a corrupt dictionary file`() =
        runTest {
            val repository = repository("{ not json")

            assertEquals("", repository.getRandomWord(Language.EN, 5))
        }

    @Test
    fun `hint lookup finds the hint of a six or seven letter word`() =
        runTest {
            val repository = repository(json("APPLE", "BANANA", "BALANCE"))

            assertEquals("hint BANANA", repository.getHint("BANANA", Language.EN))
            assertEquals("hint BALANCE", repository.getHint("BALANCE", Language.EN))
            assertNull(repository.getHint("MISSING", Language.EN))
        }

    private val translatedJson =
        """{ "version": 1, "language": "en", "words": [
            { "word": "APPLE", "hint": "h", "translations": { "ru": "яблоко", "uk": "  " } },
            { "word": "CRANE", "hint": "h" }
        ] }"""

    @Test
    fun `translation lookup returns the text for the target language`() =
        runTest {
            val repository = repository(translatedJson)

            assertEquals("яблоко", repository.getHintTranslation("APPLE", Language.EN, Language.RU))
        }

    @Test
    fun `translation lookup returns null for a missing key`() =
        runTest {
            val repository = repository(translatedJson)

            assertNull(repository.getHintTranslation("APPLE", Language.EN, Language.PL))
        }

    @Test
    fun `translation lookup returns null for a blank value`() =
        runTest {
            val repository = repository(translatedJson)

            assertNull(repository.getHintTranslation("APPLE", Language.EN, Language.UK))
        }

    @Test
    fun `translation lookup returns null for an entry without translations`() =
        runTest {
            val repository = repository(translatedJson)

            assertNull(repository.getHintTranslation("CRANE", Language.EN, Language.RU))
        }

    @Test
    fun `translation lookup returns null when the target is the dictionary language`() =
        runTest {
            val repository = repository(translatedJson)

            assertNull(repository.getHintTranslation("APPLE", Language.EN, Language.EN))
        }

    @Test
    fun `translation lookup returns null without throwing when the dictionary file is missing`() =
        runTest {
            val repository = repository(null)

            assertNull(repository.getHintTranslation("APPLE", Language.DE, Language.RU))
        }

    @Test
    fun `translation lookup returns null without throwing for a corrupt dictionary file`() =
        runTest {
            val repository = repository("{ not json")

            assertNull(repository.getHintTranslation("APPLE", Language.EN, Language.RU))
        }

    @Test
    fun `translation lookup ignores a stray key for the dictionary's own language`() =
        runTest {
            val repository =
                repository(
                    """{ "version": 1, "language": "en", "words": [
                        { "word": "APPLE", "hint": "h", "translations": { "en": "stray", "ru": "яблоко" } }
                    ] }""",
                )

            assertNull(repository.getHintTranslation("APPLE", Language.EN, Language.EN))
            assertEquals("яблоко", repository.getHintTranslation("APPLE", Language.EN, Language.RU))
        }

    @Test
    fun `translation lookup returns null for an unknown word`() =
        runTest {
            val repository = repository(translatedJson)

            assertNull(repository.getHintTranslation("MISSING", Language.EN, Language.RU))
        }
}
