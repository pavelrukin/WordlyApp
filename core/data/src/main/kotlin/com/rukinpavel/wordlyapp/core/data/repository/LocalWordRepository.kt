package com.rukinpavel.wordlyapp.core.data.repository

import android.content.Context
import com.rukinpavel.wordlyapp.core.common.DispatcherProvider
import com.rukinpavel.wordlyapp.core.domain.repository.WordRepository
import com.rukinpavel.wordlyapp.core.model.Language
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException
import kotlin.random.Random
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * A playable word paired with a short hint/definition.
 * The hint is shown to the player so they understand the word's meaning
 * instead of just guessing letters blindly.
 */
data class WordEntry(val word: String, val hint: String)

class LocalWordRepository
@Inject
constructor(
    @ApplicationContext private val context: Context,
    private val dispatchers: DispatcherProvider,
) : WordRepository {

    private val cacheMutex = Mutex()
    private val cache = mutableMapOf<Language, List<WordEntry>>()

    // Unchanged signature — existing callers (ViewModel, etc.) keep working exactly as before.
    override suspend fun getRandomWord(language: Language): String {
        val words = loadWords(language).filter { it.word.length == 5 }

        if (words.isEmpty()) return ""

        return words[Random.nextInt(words.size)].word
    }

    /**
     * Additive helper — does not touch the interface or any existing caller.
     * Call it with the word returned by getRandomWord() to get its hint.
     * Returns null if that word doesn't have a hint yet.
     */
    override suspend fun getHint(word: String, language: Language): String? =
        loadWords(language).firstOrNull { it.word == word }?.hint

    /**
     * Reads `words/{code}.json` from assets on first use of a language and caches the result.
     * A missing or corrupt file yields an empty list that is not cached, so the next call retries.
     */
    private suspend fun loadWords(language: Language): List<WordEntry> =
        cacheMutex.withLock {
            cache[language] ?: readWords(language).also { words ->
                if (words.isNotEmpty()) cache[language] = words
            }
        }

    private suspend fun readWords(language: Language): List<WordEntry> =
        withContext(dispatchers.io) {
            try {
                val json =
                    context.assets
                        .open("words/${language.code}.json")
                        .bufferedReader()
                        .use { it.readText() }
                parseWordDictionary(json)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                emptyList()
            }
        }
}
