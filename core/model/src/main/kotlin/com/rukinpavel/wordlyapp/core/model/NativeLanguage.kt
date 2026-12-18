package com.rukinpavel.wordlyapp.core.model

sealed interface NativeLanguage {
    data object Off : NativeLanguage

    data class Selected(val language: Language) : NativeLanguage
}
