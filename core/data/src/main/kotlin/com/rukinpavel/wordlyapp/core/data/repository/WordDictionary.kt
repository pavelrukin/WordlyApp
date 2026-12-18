package com.rukinpavel.wordlyapp.core.data.repository

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
internal data class WordDictionaryDto(val version: Int, val language: String, val words: List<WordEntryDto>)

@Serializable
internal data class WordEntryDto(val word: String, val hint: String)

private val dictionaryJson = Json { ignoreUnknownKeys = true }

internal fun parseWordDictionaryDto(json: String): WordDictionaryDto =
    dictionaryJson.decodeFromString(WordDictionaryDto.serializer(), json)

internal fun parseWordDictionary(json: String): List<WordEntry> =
    parseWordDictionaryDto(json).words.map { WordEntry(word = it.word, hint = it.hint) }
