package com.rukinpavel.wordlyapp.feature.game

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import com.rukinpavel.wordlyapp.core.domain.game.GameEngine
import com.rukinpavel.wordlyapp.core.domain.repository.AdManager
import com.rukinpavel.wordlyapp.core.domain.repository.AppPreferencesRepository
import com.rukinpavel.wordlyapp.core.domain.repository.WordRepository
import com.rukinpavel.wordlyapp.core.model.Language
import com.rukinpavel.wordlyapp.core.model.LetterState
import com.rukinpavel.wordlyapp.core.model.NativeLanguage
import com.rukinpavel.wordlyapp.core.model.WordLength
import com.rukinpavel.wordlyapp.core.ui.R as CoreUiR
import com.rukinpavel.wordlyapp.feature.game.domain.usecase.ValidateWordUseCase
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class GameViewModelTest {
    private val savedStateHandle = SavedStateHandle()
    private val gameEngine: GameEngine = mockk()
    private val validateWordUseCase: ValidateWordUseCase = mockk()
    private val wordRepository: WordRepository = mockk()
    private val appPreferencesRepository: AppPreferencesRepository = mockk()
    private val adManager: AdManager = mockk()

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)

        every { appPreferencesRepository.language } returns flowOf(Language.EN)
        every { appPreferencesRepository.vibrationEnabled } returns flowOf(true)
        every { appPreferencesRepository.wordLength } returns flowOf(5)
        every { appPreferencesRepository.nativeLanguage } returns flowOf(NativeLanguage.Off)
        every { appPreferencesRepository.hintCount } returns flowOf(5)
        every { appPreferencesRepository.isPremium } returns flowOf(false)
        coEvery { wordRepository.getRandomWord(any(), any()) } returns "APPLE"
        coEvery { wordRepository.getHint(any(), any()) } returns "A sweet red fruit"
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `initial state has correct defaults and loads word`() =
        runTest {
            val viewModel =
                GameViewModel(
                    savedStateHandle,
                    gameEngine,
                    validateWordUseCase,
                    wordRepository,
                    appPreferencesRepository,
                    adManager,
                )

            viewModel.uiState.test {
                testDispatcher.scheduler.advanceUntilIdle()

                val state = expectMostRecentItem()
                assertEquals(Language.EN, state.language)
                assertEquals(5, state.hintCount)
                assertEquals("APPLE", state.targetWord)
                assertEquals("A sweet red fruit", state.wordHint)
                assertEquals(false, state.isLoading)
            }
        }

    @Test
    fun `restores state from SavedStateHandle after process death`() =
        runTest {
            val restoredHandle = SavedStateHandle(
                mapOf(
                    "target_word" to "CRANE",
                    "language" to "EN",
                    "current_row" to 2,
                    "current_guess" to "AB",
                    "game_status" to "PLAYING",
                ),
            )

            val viewModel = GameViewModel(
                restoredHandle,
                gameEngine,
                validateWordUseCase,
                wordRepository,
                appPreferencesRepository,
                adManager,
            )

            viewModel.uiState.test {
                testDispatcher.scheduler.advanceUntilIdle()

                val state = expectMostRecentItem()
                assertEquals("CRANE", state.targetWord)
                assertEquals(Language.EN, state.language)
                assertEquals(2, state.currentRow)
                assertEquals("AB", state.currentGuess)
                assertEquals(GameStatus.PLAYING, state.gameStatus)
            }
        }

    @Test
    fun `resets game and loads new word when language changes`() =
        runTest {
            val languageFlow = MutableStateFlow<Language?>(Language.EN)
            every { appPreferencesRepository.language } returns languageFlow
            coEvery { wordRepository.getRandomWord(Language.EN, 5) } returns "APPLE"
            coEvery { wordRepository.getRandomWord(Language.RU, 5) } returns "КНИГА"

            val viewModel = GameViewModel(
                savedStateHandle,
                gameEngine,
                validateWordUseCase,
                wordRepository,
                appPreferencesRepository,
                adManager,
            )

            viewModel.uiState.test {
                testDispatcher.scheduler.advanceUntilIdle()
                val initialState = expectMostRecentItem()
                assertEquals(Language.EN, initialState.language)
                assertEquals("APPLE", initialState.targetWord)

                // Change language to RU
                languageFlow.value = Language.RU
                testDispatcher.scheduler.advanceUntilIdle()

                val updatedState = expectMostRecentItem()
                assertEquals(Language.RU, updatedState.language)
                assertEquals("КНИГА", updatedState.targetWord)
            }
        }

    @Test
    fun `resets game and loads german word when language changes from EN to DE`() =
        runTest {
            val languageFlow = MutableStateFlow<Language?>(Language.EN)
            every { appPreferencesRepository.language } returns languageFlow
            coEvery { wordRepository.getRandomWord(Language.EN, 5) } returns "APPLE"
            coEvery { wordRepository.getRandomWord(Language.DE, 5) } returns "WORTE"

            val viewModel = GameViewModel(
                savedStateHandle,
                gameEngine,
                validateWordUseCase,
                wordRepository,
                appPreferencesRepository,
                adManager,
            )

            viewModel.uiState.test {
                testDispatcher.scheduler.advanceUntilIdle()
                val initialState = expectMostRecentItem()
                assertEquals(Language.EN, initialState.language)
                assertEquals("APPLE", initialState.targetWord)

                languageFlow.value = Language.DE
                testDispatcher.scheduler.advanceUntilIdle()

                val updatedState = expectMostRecentItem()
                assertEquals(Language.DE, updatedState.language)
                assertEquals("WORTE", updatedState.targetWord)
            }
        }

    @Test
    fun `startup with stored length 7 loads exactly one seven letter word`() =
        runTest {
            every { appPreferencesRepository.wordLength } returns flowOf(7)
            coEvery { wordRepository.getRandomWord(Language.EN, 7) } returns SEVEN_LETTER_WORD

            val viewModel = createRealViewModel()
            testDispatcher.scheduler.advanceUntilIdle()

            val state = viewModel.uiState.value
            assertEquals(7, state.wordLength)
            assertEquals(SEVEN_LETTER_WORD, state.targetWord)
            assertEquals(WordLength.MAX_ATTEMPTS, state.board.size)
            assertTrue(state.board.all { it.size == 7 })
            coVerify(exactly = 1) { wordRepository.getRandomWord(any(), any()) }
            coVerify(exactly = 1) { wordRepository.getRandomWord(Language.EN, 7) }
        }

    @Test
    fun `length 7 limits typing to seven letters and rejects a short guess`() =
        runTest {
            val viewModel = createSevenLetterViewModel()

            typeLetters(viewModel, "BALANCEX")
            assertEquals("BALANCE", viewModel.uiState.value.currentGuess)

            val shortGuessViewModel = createSevenLetterViewModel()
            typeLetters(shortGuessViewModel, "BAL")

            shortGuessViewModel.sideEffect.test {
                shortGuessViewModel.onEvent(GameUiEvent.OnEnterClick)
                testDispatcher.scheduler.advanceUntilIdle()

                assertEquals(GameSideEffect.ShowError(CoreUiR.string.not_enough_letters), awaitItem())
            }
            assertEquals(0, shortGuessViewModel.uiState.value.currentRow)
        }

    @Test
    fun `length 7 premium hints reveal every position and then report all revealed`() =
        runTest {
            every { appPreferencesRepository.isPremium } returns flowOf(true)
            val viewModel = createSevenLetterViewModel()

            repeat(7) { viewModel.onEvent(GameUiEvent.OnHintClick) }
            testDispatcher.scheduler.advanceUntilIdle()

            assertEquals((0..6).toSet(), viewModel.uiState.value.revealedHints.keys)

            viewModel.sideEffect.test {
                viewModel.onEvent(GameUiEvent.OnHintClick)
                testDispatcher.scheduler.advanceUntilIdle()

                assertEquals(GameSideEffect.ShowError(CoreUiR.string.all_hints_revealed), awaitItem())
            }
        }

    @Test
    fun `length 7 with six hints revealed accepts only one typed letter`() =
        runTest {
            every { appPreferencesRepository.isPremium } returns flowOf(true)
            val viewModel = createSevenLetterViewModel()

            repeat(6) { viewModel.onEvent(GameUiEvent.OnHintClick) }
            typeLetters(viewModel, "ZZ")

            assertEquals(6, viewModel.uiState.value.revealedHints.size)
            assertEquals("Z", viewModel.uiState.value.currentGuess)
        }

    @Test
    fun `length 7 six wrong guesses lose the game`() =
        runTest {
            val viewModel = createSevenLetterViewModel()

            repeat(WordLength.MAX_ATTEMPTS - 1) {
                typeLetters(viewModel, WRONG_SEVEN_LETTER_GUESS)
                viewModel.onEvent(GameUiEvent.OnEnterClick)
            }
            assertEquals(GameStatus.PLAYING, viewModel.uiState.value.gameStatus)

            typeLetters(viewModel, WRONG_SEVEN_LETTER_GUESS)
            viewModel.sideEffect.test {
                viewModel.onEvent(GameUiEvent.OnEnterClick)
                testDispatcher.scheduler.advanceUntilIdle()

                assertEquals(GameSideEffect.GameFinished, awaitItem())
            }
            assertEquals(GameStatus.LOST, viewModel.uiState.value.gameStatus)
        }

    @Test
    fun `length 7 correct guess wins the game`() =
        runTest {
            val viewModel = createSevenLetterViewModel()

            typeLetters(viewModel, SEVEN_LETTER_WORD)
            viewModel.sideEffect.test {
                viewModel.onEvent(GameUiEvent.OnEnterClick)
                testDispatcher.scheduler.advanceUntilIdle()

                assertEquals(GameSideEffect.GameFinished, awaitItem())
            }
            assertEquals(GameStatus.WON, viewModel.uiState.value.gameStatus)
        }

    @Test
    fun `length 7 game is saved and restored with all seven columns`() =
        runTest {
            val handle = SavedStateHandle()
            val first = createSevenLetterViewModel(handle)
            typeLetters(first, "ZZZZZZB")
            first.onEvent(GameUiEvent.OnEnterClick)
            testDispatcher.scheduler.advanceUntilIdle()

            val restored = createRealViewModel(handle)
            testDispatcher.scheduler.advanceUntilIdle()

            val state = restored.uiState.value
            assertEquals(7, state.wordLength)
            assertEquals(1, state.currentRow)
            assertEquals(SEVEN_LETTER_WORD, state.targetWord)
            assertEquals(7, state.board[0].size)
            assertEquals(BoardLetter('B', LetterState.WRONG_POSITION), state.board[0][6])
            assertEquals(LetterState.NOT_IN_WORD, state.keyboardLetterStates['Z'])
            assertEquals(LetterState.WRONG_POSITION, state.keyboardLetterStates['B'])
        }

    @Test
    fun `bundle saved by the five letter game restores unchanged`() =
        runTest {
            val boardChars = CharArray(30) { ' ' }
            val boardStates = IntArray(30)
            "CRANE".forEachIndexed { index, char ->
                boardChars[index] = char
                boardStates[index] = LetterState.CORRECT.ordinal
            }
            boardChars[9] = 'X'
            boardStates[9] = LetterState.NOT_IN_WORD.ordinal
            val handle = SavedStateHandle(
                mapOf(
                    "target_word" to "CRANE",
                    "language" to "EN",
                    "current_row" to 2,
                    "board_chars" to boardChars,
                    "board_states" to boardStates,
                ),
            )

            val viewModel = createRealViewModel(handle)
            testDispatcher.scheduler.advanceUntilIdle()

            val state = viewModel.uiState.value
            assertEquals(5, state.wordLength)
            assertEquals(WordLength.MAX_ATTEMPTS, state.board.size)
            assertTrue(state.board.all { it.size == 5 })
            assertEquals("CRANE", state.board[0].joinToString("") { it.char.toString() })
            assertEquals(BoardLetter('X', LetterState.NOT_IN_WORD), state.board[1][4])
            assertEquals("CRANE", state.targetWord)
        }

    @Test
    fun `changing the stored length starts a new game of that length`() =
        runTest {
            every { appPreferencesRepository.isPremium } returns flowOf(true)
            val lengthFlow = MutableStateFlow(5)
            every { appPreferencesRepository.wordLength } returns lengthFlow
            coEvery { wordRepository.getRandomWord(Language.EN, 5) } returns "APPLE"
            coEvery { wordRepository.getRandomWord(Language.EN, 6) } returns "BANANA"

            val viewModel = createRealViewModel()
            testDispatcher.scheduler.advanceUntilIdle()
            viewModel.onEvent(GameUiEvent.OnHintClick)
            typeLetters(viewModel, "Z")
            assertEquals(1, viewModel.uiState.value.revealedHints.size)

            lengthFlow.value = 6
            testDispatcher.scheduler.advanceUntilIdle()

            val state = viewModel.uiState.value
            assertEquals(6, state.wordLength)
            assertEquals("BANANA", state.targetWord)
            assertEquals(WordLength.MAX_ATTEMPTS, state.board.size)
            assertTrue(state.board.all { it.size == 6 })
            assertEquals(0, state.currentRow)
            assertEquals("", state.currentGuess)
            assertTrue(state.revealedHints.isEmpty())
        }

    @Test
    fun `re-emitting the same language and length does not reset the game`() =
        runTest {
            val languageFlow = MutableSharedFlow<Language?>(replay = 1)
            val lengthFlow = MutableSharedFlow<Int>(replay = 1)
            languageFlow.tryEmit(Language.EN)
            lengthFlow.tryEmit(5)
            every { appPreferencesRepository.language } returns languageFlow
            every { appPreferencesRepository.wordLength } returns lengthFlow

            val viewModel = createRealViewModel()
            testDispatcher.scheduler.advanceUntilIdle()
            typeLetters(viewModel, "ZZ")

            lengthFlow.tryEmit(5)
            languageFlow.tryEmit(Language.EN)
            testDispatcher.scheduler.advanceUntilIdle()

            assertEquals("ZZ", viewModel.uiState.value.currentGuess)
            coVerify(exactly = 1) { wordRepository.getRandomWord(any(), any()) }
        }

    @Test
    fun `restored five letter game is reset when the stored length is six`() =
        runTest {
            every { appPreferencesRepository.wordLength } returns flowOf(6)
            coEvery { wordRepository.getRandomWord(Language.EN, 6) } returns "BANANA"
            val handle = SavedStateHandle(
                mapOf(
                    "target_word" to "CRANE",
                    "language" to "EN",
                    "current_row" to 2,
                ),
            )

            val viewModel = createRealViewModel(handle)
            testDispatcher.scheduler.advanceUntilIdle()

            val state = viewModel.uiState.value
            assertEquals(6, state.wordLength)
            assertEquals("BANANA", state.targetWord)
            assertEquals(0, state.currentRow)
            assertTrue(state.board.all { it.size == 6 })
        }

    @Test
    fun `bundle with an unsupported target length is discarded`() =
        runTest {
            val handle = SavedStateHandle(
                mapOf(
                    "target_word" to "ABCDEFGHI",
                    "language" to "EN",
                    "current_row" to 3,
                ),
            )

            val viewModel = createRealViewModel(handle)
            testDispatcher.scheduler.advanceUntilIdle()

            val state = viewModel.uiState.value
            assertEquals(5, state.wordLength)
            assertEquals("APPLE", state.targetWord)
            assertEquals(0, state.currentRow)
            coVerify(exactly = 1) { wordRepository.getRandomWord(Language.EN, 5) }
        }

    @Test
    fun `language change in a six letter game keeps the length and draws a six letter word`() =
        runTest {
            val languageFlow = MutableStateFlow<Language?>(Language.EN)
            every { appPreferencesRepository.language } returns languageFlow
            every { appPreferencesRepository.wordLength } returns flowOf(6)
            coEvery { wordRepository.getRandomWord(Language.EN, 6) } returns "BANANA"
            coEvery { wordRepository.getRandomWord(Language.DE, 6) } returns "SCHULE"

            val viewModel = createRealViewModel()
            testDispatcher.scheduler.advanceUntilIdle()
            typeLetters(viewModel, "ZZ")

            languageFlow.value = Language.DE
            testDispatcher.scheduler.advanceUntilIdle()

            val state = viewModel.uiState.value
            assertEquals(Language.DE, state.language)
            assertEquals(6, state.wordLength)
            assertEquals("SCHULE", state.targetWord)
            assertEquals("", state.currentGuess)
            assertTrue(state.board.all { it.size == 6 })
            coVerify(exactly = 1) { wordRepository.getRandomWord(Language.DE, 6) }
        }

    @Test
    fun `changing the length after a finished game starts a fresh playing game`() =
        runTest {
            val lengthFlow = MutableStateFlow(5)
            every { appPreferencesRepository.wordLength } returns lengthFlow
            coEvery { wordRepository.getRandomWord(Language.EN, 5) } returns "APPLE"
            coEvery { wordRepository.getRandomWord(Language.EN, 7) } returns SEVEN_LETTER_WORD
            val viewModel = createRealViewModel()
            testDispatcher.scheduler.advanceUntilIdle()
            typeLetters(viewModel, "APPLE")
            viewModel.onEvent(GameUiEvent.OnEnterClick)
            testDispatcher.scheduler.advanceUntilIdle()
            assertEquals(GameStatus.WON, viewModel.uiState.value.gameStatus)

            lengthFlow.value = 7
            testDispatcher.scheduler.advanceUntilIdle()

            val state = viewModel.uiState.value
            assertEquals(GameStatus.PLAYING, state.gameStatus)
            assertEquals(7, state.wordLength)
            assertEquals(SEVEN_LETTER_WORD, state.targetWord)
            assertEquals(0, state.currentRow)
            assertTrue(state.keyboardLetterStates.isEmpty())
            assertTrue(state.board.all { it.size == 7 })
        }

    @Test
    fun `shrinking the length from seven to five rebuilds a five column board`() =
        runTest {
            val lengthFlow = MutableStateFlow(7)
            every { appPreferencesRepository.wordLength } returns lengthFlow
            coEvery { wordRepository.getRandomWord(Language.EN, 7) } returns SEVEN_LETTER_WORD
            coEvery { wordRepository.getRandomWord(Language.EN, 5) } returns "APPLE"
            val viewModel = createRealViewModel()
            testDispatcher.scheduler.advanceUntilIdle()
            typeLetters(viewModel, WRONG_SEVEN_LETTER_GUESS)
            viewModel.onEvent(GameUiEvent.OnEnterClick)

            lengthFlow.value = 5
            testDispatcher.scheduler.advanceUntilIdle()

            val state = viewModel.uiState.value
            assertEquals(5, state.wordLength)
            assertEquals("APPLE", state.targetWord)
            assertEquals(0, state.currentRow)
            assertTrue(state.board.all { row -> row.size == 5 && row.all { it == BoardLetter() } })
        }

    @Test
    fun `restored seven letter game is kept when the stored length is also seven`() =
        runTest {
            val handle = SavedStateHandle()
            val first = createSevenLetterViewModel(handle)
            typeLetters(first, "ZZZ")
            testDispatcher.scheduler.advanceUntilIdle()

            val restored = createRealViewModel(handle)
            testDispatcher.scheduler.advanceUntilIdle()

            assertEquals("ZZZ", restored.uiState.value.currentGuess)
            assertEquals(SEVEN_LETTER_WORD, restored.uiState.value.targetWord)
            // Only the first view model loaded a word; the restored one reused the saved target.
            coVerify(exactly = 1) { wordRepository.getRandomWord(Language.EN, 7) }
        }

    @Test
    fun `bundle with an empty target word is discarded and a new word is loaded`() =
        runTest {
            val handle = SavedStateHandle(mapOf("target_word" to "", "language" to "EN", "current_row" to 3))

            val viewModel = createRealViewModel(handle)
            testDispatcher.scheduler.advanceUntilIdle()

            assertEquals("APPLE", viewModel.uiState.value.targetWord)
            assertEquals(0, viewModel.uiState.value.currentRow)
        }

    @Test
    fun `restored six letter bundle with missing board arrays yields an empty six column board`() =
        runTest {
            every { appPreferencesRepository.wordLength } returns flowOf(6)
            val handle = SavedStateHandle(mapOf("target_word" to "BANANA", "language" to "EN", "current_row" to 1))

            val viewModel = createRealViewModel(handle)
            testDispatcher.scheduler.advanceUntilIdle()

            val state = viewModel.uiState.value
            assertEquals(6, state.wordLength)
            assertEquals("BANANA", state.targetWord)
            assertEquals(1, state.currentRow)
            assertTrue(state.board.all { row -> row.size == 6 && row.all { it == BoardLetter() } })
        }

    @Test
    fun `events are ignored without throwing while the word is still loading`() =
        runTest {
            val viewModel = createRealViewModel()

            typeLetters(viewModel, "ABC")
            viewModel.onEvent(GameUiEvent.OnDeleteClick)
            viewModel.onEvent(GameUiEvent.OnEnterClick)
            viewModel.onEvent(GameUiEvent.OnHintClick)

            val state = viewModel.uiState.value
            assertEquals("", state.currentGuess)
            assertTrue(state.revealedHints.isEmpty())
        }

    @Test
    fun `events are ignored without throwing when the dictionary failed to load`() =
        runTest {
            coEvery { wordRepository.getRandomWord(any(), any()) } throws IllegalStateException("no dictionary")
            val viewModel = createRealViewModel()
            testDispatcher.scheduler.advanceUntilIdle()

            typeLetters(viewModel, "ABCDE")
            viewModel.onEvent(GameUiEvent.OnEnterClick)
            viewModel.onEvent(GameUiEvent.OnHintClick)
            viewModel.onEvent(GameUiEvent.OnDeleteClick)

            val state = viewModel.uiState.value
            assertEquals("", state.targetWord)
            assertEquals("", state.currentGuess)
            assertTrue(state.revealedHints.isEmpty())
            assertEquals(0, state.currentRow)
        }

    @Test
    fun `normal play still works once the word is loaded`() =
        runTest {
            every { appPreferencesRepository.isPremium } returns flowOf(true)
            val viewModel = createRealViewModel()
            testDispatcher.scheduler.advanceUntilIdle()

            typeLetters(viewModel, "ZZ")
            assertEquals("ZZ", viewModel.uiState.value.currentGuess)
            viewModel.onEvent(GameUiEvent.OnDeleteClick)
            assertEquals("Z", viewModel.uiState.value.currentGuess)
            viewModel.onEvent(GameUiEvent.OnHintClick)
            assertEquals(1, viewModel.uiState.value.revealedHints.size)
        }

    @Test
    fun `hint translation is loaded for a selected native language and starts hidden`() =
        runTest {
            stubGerman(NativeLanguage.Selected(Language.RU))

            val viewModel = createRealViewModel()
            testDispatcher.scheduler.advanceUntilIdle()

            val state = viewModel.uiState.value
            assertEquals("Подсказка", state.hintTranslation)
            assertTrue(state.canTranslate)
            assertFalse(state.showTranslation)
            assertEquals("Hinweis", state.displayedHint)
        }

    @Test
    fun `translation is not requested when native language is off or equals the dictionary`() =
        runTest {
            val offViewModel = createRealViewModel(SavedStateHandle())
            testDispatcher.scheduler.advanceUntilIdle()
            offViewModel.onEvent(GameUiEvent.OnHintCardClick)

            every { appPreferencesRepository.nativeLanguage } returns flowOf(NativeLanguage.Selected(Language.EN))
            val sameViewModel = createRealViewModel(SavedStateHandle())
            testDispatcher.scheduler.advanceUntilIdle()
            sameViewModel.onEvent(GameUiEvent.OnHintCardClick)

            coVerify(exactly = 0) { wordRepository.getHintTranslation(any(), any(), any()) }
            assertFalse(offViewModel.uiState.value.showTranslation)
            assertFalse(sameViewModel.uiState.value.showTranslation)
            assertFalse(sameViewModel.uiState.value.canTranslate)
        }

    @Test
    fun `tapping the hint card toggles the translation without spending a hint`() =
        runTest {
            stubGerman(NativeLanguage.Selected(Language.RU))
            val viewModel = createRealViewModel()
            testDispatcher.scheduler.advanceUntilIdle()
            val hintsBefore = viewModel.uiState.value.revealedHints

            viewModel.onEvent(GameUiEvent.OnHintCardClick)
            assertTrue(viewModel.uiState.value.showTranslation)
            assertEquals("Подсказка", viewModel.uiState.value.displayedHint)

            viewModel.onEvent(GameUiEvent.OnHintCardClick)
            assertFalse(viewModel.uiState.value.showTranslation)
            assertEquals("Hinweis", viewModel.uiState.value.displayedHint)

            assertEquals(hintsBefore, viewModel.uiState.value.revealedHints)
            assertFalse(viewModel.uiState.value.showAdDialog)
            coVerify(exactly = 0) { appPreferencesRepository.updateHintCount(any()) }
        }

    @Test
    fun `a new game shows the original hint again with the translation of the new word`() =
        runTest {
            stubGerman(NativeLanguage.Selected(Language.RU))
            coEvery { wordRepository.getRandomWord(Language.DE, 5) } returnsMany listOf("WORTE", "BLUME")
            coEvery { wordRepository.getHint("BLUME", Language.DE) } returns "Blume-Hinweis"
            coEvery { wordRepository.getHintTranslation("BLUME", Language.DE, Language.RU) } returns "Цветок"
            val viewModel = createRealViewModel()
            testDispatcher.scheduler.advanceUntilIdle()
            viewModel.onEvent(GameUiEvent.OnHintCardClick)
            assertTrue(viewModel.uiState.value.showTranslation)

            viewModel.onEvent(GameUiEvent.OnPlayAgainClick)
            testDispatcher.scheduler.advanceUntilIdle()

            val state = viewModel.uiState.value
            assertEquals("BLUME", state.targetWord)
            assertFalse(state.showTranslation)
            assertEquals("Цветок", state.hintTranslation)
            assertEquals("Blume-Hinweis", state.displayedHint)
        }

    @Test
    fun `changing the native language mid game re-reads the translation without restarting`() =
        runTest {
            val nativeFlow = MutableStateFlow<NativeLanguage>(NativeLanguage.Selected(Language.RU))
            stubGerman(NativeLanguage.Off)
            every { appPreferencesRepository.nativeLanguage } returns nativeFlow
            coEvery { wordRepository.getHintTranslation("WORTE", Language.DE, Language.EN) } returns "Hint"
            coEvery { wordRepository.getHintTranslation("WORTE", Language.DE, Language.PL) } returns null
            val viewModel = createRealViewModel()
            testDispatcher.scheduler.advanceUntilIdle()
            viewModel.onEvent(GameUiEvent.OnHintCardClick)
            assertTrue(viewModel.uiState.value.showTranslation)

            nativeFlow.value = NativeLanguage.Selected(Language.EN)
            testDispatcher.scheduler.advanceUntilIdle()

            assertEquals("Hint", viewModel.uiState.value.hintTranslation)
            assertTrue(viewModel.uiState.value.showTranslation)

            nativeFlow.value = NativeLanguage.Selected(Language.PL)
            testDispatcher.scheduler.advanceUntilIdle()

            assertNull(viewModel.uiState.value.hintTranslation)
            assertFalse(viewModel.uiState.value.showTranslation)
            assertEquals("Hinweis", viewModel.uiState.value.displayedHint)
            coVerify(exactly = 1) { wordRepository.getRandomWord(any(), any()) }
        }

    @Test
    fun `switching the native language off hides the card affordance and keeps the game`() =
        runTest {
            val nativeFlow = MutableStateFlow<NativeLanguage>(NativeLanguage.Selected(Language.RU))
            stubGerman(NativeLanguage.Off)
            every { appPreferencesRepository.nativeLanguage } returns nativeFlow
            val viewModel = createRealViewModel()
            testDispatcher.scheduler.advanceUntilIdle()
            viewModel.onEvent(GameUiEvent.OnHintCardClick)

            nativeFlow.value = NativeLanguage.Off
            testDispatcher.scheduler.advanceUntilIdle()

            val state = viewModel.uiState.value
            assertFalse(state.canTranslate)
            assertFalse(state.showTranslation)
            assertEquals("WORTE", state.targetWord)
            coVerify(exactly = 1) { wordRepository.getRandomWord(any(), any()) }
        }

    @Test
    fun `restored game reloads its word hint`() =
        runTest {
            coEvery { wordRepository.getHint("CRANE", Language.EN) } returns "A tall bird"
            val handle = SavedStateHandle(mapOf("target_word" to "CRANE", "language" to "EN"))

            val viewModel = createRealViewModel(handle)
            testDispatcher.scheduler.advanceUntilIdle()

            assertEquals("A tall bird", viewModel.uiState.value.wordHint)
            coVerify(exactly = 1) { wordRepository.getHint("CRANE", Language.EN) }
        }

    @Test
    fun `restored game keeps the shown translation when the native language still has one`() =
        runTest {
            stubGerman(NativeLanguage.Selected(Language.RU))
            val handle = SavedStateHandle(
                mapOf("target_word" to "WORTE", "language" to "DE", "show_translation" to true),
            )

            val viewModel = createRealViewModel(handle)
            testDispatcher.scheduler.advanceUntilIdle()

            assertTrue(viewModel.uiState.value.showTranslation)
            assertEquals("Подсказка", viewModel.uiState.value.displayedHint)
        }

    @Test
    fun `restored game drops the shown translation when the native language is off`() =
        runTest {
            stubGerman(NativeLanguage.Off)
            val handle = SavedStateHandle(
                mapOf("target_word" to "WORTE", "language" to "DE", "show_translation" to true),
            )

            val viewModel = createRealViewModel(handle)
            testDispatcher.scheduler.advanceUntilIdle()

            assertFalse(viewModel.uiState.value.showTranslation)
            assertEquals("Hinweis", viewModel.uiState.value.displayedHint)
        }

    @Test
    fun `restored game without the saved flag shows the original`() =
        runTest {
            stubGerman(NativeLanguage.Selected(Language.RU))
            val handle = SavedStateHandle(mapOf("target_word" to "WORTE", "language" to "DE"))

            val viewModel = createRealViewModel(handle)
            testDispatcher.scheduler.advanceUntilIdle()

            assertFalse(viewModel.uiState.value.showTranslation)
            assertEquals("Подсказка", viewModel.uiState.value.hintTranslation)
        }

    @Test
    fun `a slow translation of an old native language does not overwrite the latest one`() =
        runTest {
            val nativeFlow = MutableStateFlow<NativeLanguage>(NativeLanguage.Selected(Language.RU))
            stubGerman(NativeLanguage.Off)
            every { appPreferencesRepository.nativeLanguage } returns nativeFlow
            coEvery { wordRepository.getHintTranslation("WORTE", Language.DE, Language.RU) } coAnswers {
                delay(1_000)
                "slow ru"
            }
            coEvery { wordRepository.getHintTranslation("WORTE", Language.DE, Language.UK) } returns "fast uk"
            val viewModel = createRealViewModel()
            testDispatcher.scheduler.runCurrent()

            nativeFlow.value = NativeLanguage.Selected(Language.UK)
            testDispatcher.scheduler.advanceUntilIdle()

            assertEquals("fast uk", viewModel.uiState.value.hintTranslation)
        }

    @Test
    fun `a late hint of a restored game does not overwrite the hint of the reset game`() =
        runTest {
            every { appPreferencesRepository.wordLength } returns flowOf(6)
            coEvery { wordRepository.getRandomWord(Language.EN, 6) } returns "BANANA"
            coEvery { wordRepository.getHint("CRANE", Language.EN) } coAnswers {
                delay(500)
                "old hint"
            }
            coEvery { wordRepository.getHint("BANANA", Language.EN) } returns "new hint"
            val handle = SavedStateHandle(mapOf("target_word" to "CRANE", "language" to "EN"))

            val viewModel = createRealViewModel(handle)
            testDispatcher.scheduler.advanceUntilIdle()

            assertEquals("BANANA", viewModel.uiState.value.targetWord)
            assertEquals("new hint", viewModel.uiState.value.wordHint)
        }

    @Test
    fun `a late hint of a restored game is not applied after the dictionary language changed`() =
        runTest {
            val languageFlow = MutableStateFlow<Language?>(Language.EN)
            every { appPreferencesRepository.language } returns languageFlow
            coEvery { wordRepository.getHint("CRANE", Language.EN) } coAnswers {
                delay(500)
                "english hint"
            }
            coEvery { wordRepository.getRandomWord(Language.FR, 5) } returns "CRANE"
            coEvery { wordRepository.getHint("CRANE", Language.FR) } returns "indice francais"
            val handle = SavedStateHandle(mapOf("target_word" to "CRANE", "language" to "EN"))

            val viewModel = createRealViewModel(handle)
            testDispatcher.scheduler.runCurrent()
            languageFlow.value = Language.FR
            testDispatcher.scheduler.advanceUntilIdle()

            assertEquals(Language.FR, viewModel.uiState.value.language)
            assertEquals("CRANE", viewModel.uiState.value.targetWord)
            assertEquals("indice francais", viewModel.uiState.value.wordHint)
        }

    @Test
    fun `changing the dictionary language while the translation is shown starts with the original`() =
        runTest {
            val languageFlow = MutableStateFlow<Language?>(Language.DE)
            stubGerman(NativeLanguage.Selected(Language.RU))
            every { appPreferencesRepository.language } returns languageFlow
            coEvery { wordRepository.getRandomWord(Language.FR, 5) } returns "LIVRE"
            coEvery { wordRepository.getHint("LIVRE", Language.FR) } returns "Un objet à lire"
            coEvery { wordRepository.getHintTranslation("LIVRE", Language.FR, Language.RU) } returns "Книга"
            val viewModel = createRealViewModel()
            testDispatcher.scheduler.advanceUntilIdle()
            viewModel.onEvent(GameUiEvent.OnHintCardClick)
            assertTrue(viewModel.uiState.value.showTranslation)

            languageFlow.value = Language.FR
            testDispatcher.scheduler.advanceUntilIdle()

            val state = viewModel.uiState.value
            assertEquals("LIVRE", state.targetWord)
            assertFalse(state.showTranslation)
            assertEquals("Un objet à lire", state.displayedHint)
        }

    @Test
    fun `changing the word length while the translation is shown starts with the original`() =
        runTest {
            val lengthFlow = MutableStateFlow(5)
            stubGerman(NativeLanguage.Selected(Language.RU))
            every { appPreferencesRepository.wordLength } returns lengthFlow
            coEvery { wordRepository.getRandomWord(Language.DE, 6) } returns "SCHULE"
            coEvery { wordRepository.getHint("SCHULE", Language.DE) } returns "Lernort"
            coEvery { wordRepository.getHintTranslation("SCHULE", Language.DE, Language.RU) } returns "Школа"
            val viewModel = createRealViewModel()
            testDispatcher.scheduler.advanceUntilIdle()
            viewModel.onEvent(GameUiEvent.OnHintCardClick)
            assertTrue(viewModel.uiState.value.showTranslation)

            lengthFlow.value = 6
            testDispatcher.scheduler.advanceUntilIdle()

            val state = viewModel.uiState.value
            assertEquals("SCHULE", state.targetWord)
            assertFalse(state.showTranslation)
            assertEquals("Lernort", state.displayedHint)
            assertEquals("Школа", state.hintTranslation)
        }

    @Test
    fun `a shown translation is saved and survives process death`() =
        runTest {
            stubGerman(NativeLanguage.Selected(Language.RU))
            val handle = SavedStateHandle()
            val first = createRealViewModel(handle)
            testDispatcher.scheduler.advanceUntilIdle()
            first.onEvent(GameUiEvent.OnHintCardClick)

            val restored = createRealViewModel(handle)
            testDispatcher.scheduler.advanceUntilIdle()

            assertEquals("WORTE", restored.uiState.value.targetWord)
            assertTrue(restored.uiState.value.showTranslation)
            assertEquals("Подсказка", restored.uiState.value.displayedHint)
            coVerify(exactly = 1) { wordRepository.getRandomWord(any(), any()) }
        }

    @Test
    fun `a hidden translation stays hidden after process death`() =
        runTest {
            stubGerman(NativeLanguage.Selected(Language.RU))
            val handle = SavedStateHandle()
            val first = createRealViewModel(handle)
            testDispatcher.scheduler.advanceUntilIdle()
            first.onEvent(GameUiEvent.OnHintCardClick)
            first.onEvent(GameUiEvent.OnHintCardClick)

            val restored = createRealViewModel(handle)
            testDispatcher.scheduler.advanceUntilIdle()

            assertFalse(restored.uiState.value.showTranslation)
            assertEquals("Hinweis", restored.uiState.value.displayedHint)
        }

    @Test
    fun `tapping the card does nothing when the pair has no translation and raises no error`() =
        runTest {
            stubGerman(NativeLanguage.Selected(Language.PL))
            coEvery { wordRepository.getHintTranslation("WORTE", Language.DE, Language.PL) } returns null
            val viewModel = createRealViewModel()

            viewModel.sideEffect.test {
                testDispatcher.scheduler.advanceUntilIdle()
                viewModel.onEvent(GameUiEvent.OnHintCardClick)
                testDispatcher.scheduler.advanceUntilIdle()

                expectNoEvents()
            }
            val state = viewModel.uiState.value
            assertNull(state.hintTranslation)
            assertFalse(state.canTranslate)
            assertFalse(state.showTranslation)
            assertEquals("Hinweis", state.displayedHint)
        }

    @Test
    fun `a blank translation never makes the card tappable`() =
        runTest {
            stubGerman(NativeLanguage.Selected(Language.RU))
            coEvery { wordRepository.getHintTranslation("WORTE", Language.DE, Language.RU) } returns "  "
            val viewModel = createRealViewModel()
            testDispatcher.scheduler.advanceUntilIdle()

            viewModel.onEvent(GameUiEvent.OnHintCardClick)

            assertFalse(viewModel.uiState.value.canTranslate)
            assertFalse(viewModel.uiState.value.showTranslation)
            assertEquals("Hinweis", viewModel.uiState.value.displayedHint)
        }

    @Test
    fun `a translation without an original hint does not make the card tappable`() =
        runTest {
            stubGerman(NativeLanguage.Selected(Language.RU))
            coEvery { wordRepository.getHint("WORTE", Language.DE) } returns null
            val viewModel = createRealViewModel()
            testDispatcher.scheduler.advanceUntilIdle()

            viewModel.onEvent(GameUiEvent.OnHintCardClick)

            assertFalse(viewModel.uiState.value.canTranslate)
            assertFalse(viewModel.uiState.value.showTranslation)
            assertNull(viewModel.uiState.value.displayedHint)
        }

    @Test
    fun `restored game drops the shown flag when the stored translation no longer exists`() =
        runTest {
            stubGerman(NativeLanguage.Selected(Language.PL))
            coEvery { wordRepository.getHintTranslation("WORTE", Language.DE, Language.PL) } returns null
            val handle = SavedStateHandle(
                mapOf("target_word" to "WORTE", "language" to "DE", "show_translation" to true),
            )

            val viewModel = createRealViewModel(handle)
            testDispatcher.scheduler.advanceUntilIdle()

            assertFalse(viewModel.uiState.value.showTranslation)
            assertEquals("Hinweis", viewModel.uiState.value.displayedHint)
        }

    @Test
    fun `a slow translation of the previous word does not leak into the next word`() =
        runTest {
            stubGerman(NativeLanguage.Selected(Language.RU))
            coEvery { wordRepository.getRandomWord(Language.DE, 5) } returnsMany listOf("WORTE", "BLUME")
            coEvery { wordRepository.getHint("BLUME", Language.DE) } returns "Blume-Hinweis"
            coEvery { wordRepository.getHintTranslation("WORTE", Language.DE, Language.RU) } coAnswers {
                delay(1_000)
                "old word translation"
            }
            coEvery { wordRepository.getHintTranslation("BLUME", Language.DE, Language.RU) } returns "Цветок"
            val viewModel = createRealViewModel()
            testDispatcher.scheduler.runCurrent()

            viewModel.onEvent(GameUiEvent.OnPlayAgainClick)
            testDispatcher.scheduler.advanceUntilIdle()

            val state = viewModel.uiState.value
            assertEquals("BLUME", state.targetWord)
            assertEquals("Цветок", state.hintTranslation)
            assertFalse(state.showTranslation)
        }

    @Test
    fun `changing the native language keeps the typed guess and the revealed hints`() =
        runTest {
            val nativeFlow = MutableStateFlow<NativeLanguage>(NativeLanguage.Off)
            stubGerman(NativeLanguage.Off)
            every { appPreferencesRepository.nativeLanguage } returns nativeFlow
            coEvery { appPreferencesRepository.updateHintCount(any()) } returns Unit
            val viewModel = createRealViewModel()
            testDispatcher.scheduler.advanceUntilIdle()
            typeLetters(viewModel, "ZZ")
            viewModel.onEvent(GameUiEvent.OnHintClick)
            val before = viewModel.uiState.value

            nativeFlow.value = NativeLanguage.Selected(Language.RU)
            testDispatcher.scheduler.advanceUntilIdle()

            val after = viewModel.uiState.value
            assertEquals(before.currentGuess, after.currentGuess)
            assertEquals(before.revealedHints, after.revealedHints)
            assertEquals(before.board, after.board)
            assertTrue(after.canTranslate)
            assertFalse(after.showTranslation)
        }

    @Test
    fun `the card can still be toggled after the game is won`() =
        runTest {
            stubGerman(NativeLanguage.Selected(Language.RU))
            val viewModel = createRealViewModel()
            testDispatcher.scheduler.advanceUntilIdle()
            typeLetters(viewModel, "WORTE")
            viewModel.onEvent(GameUiEvent.OnEnterClick)
            testDispatcher.scheduler.advanceUntilIdle()
            assertEquals(GameStatus.WON, viewModel.uiState.value.gameStatus)

            viewModel.onEvent(GameUiEvent.OnHintCardClick)

            assertTrue(viewModel.uiState.value.showTranslation)
        }

    private fun stubGerman(native: NativeLanguage) {
        every { appPreferencesRepository.language } returns flowOf(Language.DE)
        every { appPreferencesRepository.nativeLanguage } returns flowOf(native)
        coEvery { wordRepository.getRandomWord(Language.DE, 5) } returns "WORTE"
        coEvery { wordRepository.getHint("WORTE", Language.DE) } returns "Hinweis"
        coEvery { wordRepository.getHintTranslation("WORTE", Language.DE, Language.RU) } returns "Подсказка"
    }

    private fun createRealViewModel(handle: SavedStateHandle = savedStateHandle): GameViewModel =
        GameViewModel(
            handle,
            GameEngine(),
            ValidateWordUseCase(),
            wordRepository,
            appPreferencesRepository,
            adManager,
        )

    private fun createSevenLetterViewModel(handle: SavedStateHandle = SavedStateHandle()): GameViewModel {
        every { appPreferencesRepository.wordLength } returns flowOf(7)
        coEvery { wordRepository.getRandomWord(Language.EN, 7) } returns SEVEN_LETTER_WORD
        val viewModel = createRealViewModel(handle)
        testDispatcher.scheduler.advanceUntilIdle()
        return viewModel
    }

    private fun typeLetters(viewModel: GameViewModel, letters: String) {
        letters.forEach { viewModel.onEvent(GameUiEvent.OnKeyClick(it)) }
    }

    private companion object {
        const val SEVEN_LETTER_WORD = "BALANCE"
        const val WRONG_SEVEN_LETTER_GUESS = "ZZZZZZZ"
    }
}
