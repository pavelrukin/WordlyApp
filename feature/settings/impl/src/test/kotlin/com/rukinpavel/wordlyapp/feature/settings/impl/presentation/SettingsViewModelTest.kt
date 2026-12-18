package com.rukinpavel.wordlyapp.feature.settings.impl.presentation

import app.cash.turbine.test
import com.rukinpavel.wordlyapp.core.domain.repository.AppPreferencesRepository
import com.rukinpavel.wordlyapp.core.domain.repository.BillingRepository
import com.rukinpavel.wordlyapp.core.model.Language
import com.rukinpavel.wordlyapp.core.model.NativeLanguage
import com.rukinpavel.wordlyapp.core.testing.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class SettingsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val appPreferencesRepository: AppPreferencesRepository = mockk()
    private val billingRepository: BillingRepository = mockk {
        every { subscriptionOptions } returns flowOf(emptyList())
    }

    private fun createViewModel(wordLength: Int = 5): SettingsViewModel {
        every { appPreferencesRepository.language } returns flowOf(Language.EN)
        every { appPreferencesRepository.wordLength } returns flowOf(wordLength)
        every { appPreferencesRepository.nativeLanguage } returns flowOf(NativeLanguage.Off)
        every { appPreferencesRepository.vibrationEnabled } returns flowOf(true)
        every { appPreferencesRepository.notificationsEnabled } returns flowOf(true)
        every { appPreferencesRepository.isPremium } returns flowOf(false)

        return SettingsViewModel(
            appPreferencesRepository,
            billingRepository,
        )
    }

    @Test
    fun `initial state is correctly loaded`() = runTest {
        val viewModel = createViewModel()

        viewModel.state.test {
            val state = awaitItem()
            assertEquals(Language.EN, state.language)
            assertEquals(5, state.wordLength)
            assertEquals(true, state.vibrationEnabled)
            assertEquals(true, state.notificationsEnabled)
            assertEquals(false, state.isPremium)
        }
    }

    @Test
    fun `on repeat tutorial click, side effect is emitted`() = runTest {
        val viewModel = createViewModel()
        coEvery { appPreferencesRepository.updateTutorialCompleted(false) } returns Unit

        viewModel.effect.test {
            viewModel.onIntent(SettingsIntent.OnRepeatTutorialClick)
            assertEquals(SettingsEffect.NavigateToOnboarding, awaitItem())
        }

        coVerify { appPreferencesRepository.updateTutorialCompleted(false) }
    }

    @Test
    fun `on language change, selected language is persisted`() = runTest {
        val viewModel = createViewModel()
        coEvery { appPreferencesRepository.updateLanguage(Language.PL) } returns Unit

        viewModel.onIntent(SettingsIntent.OnLanguageChange(Language.PL))

        coVerify { appPreferencesRepository.updateLanguage(Language.PL) }
    }

    @Test
    fun `on word length change, selected length is persisted`() = runTest {
        val viewModel = createViewModel()
        coEvery { appPreferencesRepository.updateWordLength(7) } returns Unit

        viewModel.onIntent(SettingsIntent.OnWordLengthChange(7))

        coVerify { appPreferencesRepository.updateWordLength(7) }
    }

    @Test
    fun `stored word length is reflected in state`() = runTest {
        val viewModel = createViewModel(wordLength = 6)

        viewModel.state.test {
            assertEquals(6, awaitItem().wordLength)
        }
    }

    @Test
    fun `stored native language is reflected in state`() = runTest {
        createViewModel()
        every { appPreferencesRepository.nativeLanguage } returns flowOf(NativeLanguage.Selected(Language.UK))
        val viewModel = SettingsViewModel(appPreferencesRepository, billingRepository)

        viewModel.state.test {
            assertEquals(NativeLanguage.Selected(Language.UK), awaitItem().nativeLanguage)
        }
    }

    @Test
    fun `native language off is reflected in state`() = runTest {
        val viewModel = createViewModel()

        viewModel.state.test {
            assertEquals(NativeLanguage.Off, awaitItem().nativeLanguage)
        }
    }

    @Test
    fun `on native language change, off is persisted`() = runTest {
        val viewModel = createViewModel()
        coEvery { appPreferencesRepository.updateNativeLanguage(NativeLanguage.Off) } returns Unit

        viewModel.onIntent(SettingsIntent.OnNativeLanguageChange(NativeLanguage.Off))

        coVerify { appPreferencesRepository.updateNativeLanguage(NativeLanguage.Off) }
    }

    @Test
    fun `on native language change, selected language is persisted`() = runTest {
        val viewModel = createViewModel()
        val selected = NativeLanguage.Selected(Language.DE)
        coEvery { appPreferencesRepository.updateNativeLanguage(selected) } returns Unit

        viewModel.onIntent(SettingsIntent.OnNativeLanguageChange(selected))

        coVerify { appPreferencesRepository.updateNativeLanguage(selected) }
    }
}
