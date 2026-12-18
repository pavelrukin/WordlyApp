package com.rukinpavel.wordlyapp.core.domain.repository

import com.rukinpavel.wordlyapp.core.model.Language

interface WordRepository {
    suspend fun getRandomWord(language: Language, length: Int): String
    suspend fun getHint(word: String, language: Language): String? = null
    suspend fun getHintTranslation(word: String, language: Language, target: Language): String? = null
}
