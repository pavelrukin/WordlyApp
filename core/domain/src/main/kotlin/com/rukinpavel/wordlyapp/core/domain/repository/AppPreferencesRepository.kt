package com.rukinpavel.wordlyapp.core.domain.repository

import com.rukinpavel.wordlyapp.core.model.Language
import com.rukinpavel.wordlyapp.core.model.NativeLanguage
import kotlinx.coroutines.flow.Flow

/**
 * Единый интерфейс для доступа к пользовательским настройкам приложения.
 * Заменяет устаревший UserPreferencesRepository (bridge).
 */
interface AppPreferencesRepository {
    val language: Flow<Language?>
    val vibrationEnabled: Flow<Boolean>
    val notificationsEnabled: Flow<Boolean>
    val tutorialCompleted: Flow<Boolean>
    val hintCount: Flow<Int>
    val wordLength: Flow<Int>
    val nativeLanguage: Flow<NativeLanguage>
    val isPremium: Flow<Boolean>

    suspend fun updateLanguage(language: Language)
    suspend fun updateVibrationEnabled(enabled: Boolean)
    suspend fun updateNotificationsEnabled(enabled: Boolean)
    suspend fun updateTutorialCompleted(completed: Boolean)
    suspend fun updateHintCount(count: Int)
    suspend fun updateWordLength(length: Int)
    suspend fun updateNativeLanguage(nativeLanguage: NativeLanguage)
    suspend fun updatePremiumStatus(isPremium: Boolean)
}
