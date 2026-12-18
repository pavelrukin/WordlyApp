package com.rukinpavel.wordlyapp.feature.game.domain.usecase

import javax.inject.Inject

class ValidateWordUseCase
@Inject
constructor() {
    operator fun invoke(word: String, length: Int): Boolean = word.length == length
}
