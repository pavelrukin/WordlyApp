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
}
