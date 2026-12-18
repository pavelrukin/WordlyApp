package com.rukinpavel.wordlyapp.feature.settings.impl.presentation

import android.content.Context
import com.rukinpavel.wordlyapp.core.model.Language
import com.rukinpavel.wordlyapp.core.model.NativeLanguage
import com.rukinpavel.wordlyapp.core.model.SubscriptionOption
import com.rukinpavel.wordlyapp.core.model.WordLength

data class SettingsState(
    val language: Language? = null,
    val nativeLanguage: NativeLanguage? = null,
    val wordLength: Int = WordLength.DEFAULT,
    val vibrationEnabled: Boolean = true,
    val notificationsEnabled: Boolean = true,
    val isPremium: Boolean = false,
    val subscriptionOptions: List<SubscriptionOption> = emptyList(),
)

sealed interface SettingsIntent {
    data class OnLanguageChange(val language: Language) : SettingsIntent
    data class OnNativeLanguageChange(val nativeLanguage: NativeLanguage) : SettingsIntent
    data class OnWordLengthChange(val length: Int) : SettingsIntent
    data class OnVibrationChange(val enabled: Boolean) : SettingsIntent
    data class OnNotificationsChange(val enabled: Boolean, val context: Context) : SettingsIntent
    data object OnRepeatTutorialClick : SettingsIntent
    data class OnPurchasePremiumClick(val option: SubscriptionOption) : SettingsIntent
}

sealed interface SettingsEffect {
    data object NavigateToOnboarding : SettingsEffect
}
