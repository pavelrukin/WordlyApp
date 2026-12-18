package com.rukinpavel.wordlyapp.feature.game

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.platform.app.InstrumentationRegistry
import com.rukinpavel.wordlyapp.core.model.Language
import com.rukinpavel.wordlyapp.core.model.NativeLanguage
import com.rukinpavel.wordlyapp.core.ui.LocalLocalizedContext
import com.rukinpavel.wordlyapp.core.ui.R as CoreUiR
import kotlinx.coroutines.flow.MutableSharedFlow
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class GameScreenTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun gameScreen_displaysKeyboardKeys() {
        val uiState =
            GameUiState(
                isLoading = false,
                language = Language.EN,
                targetWord = "APPLE",
            )

        composeTestRule.setContent {
            CompositionLocalProvider(
                LocalLocalizedContext provides LocalContext.current,
            ) {
                GameContent(
                    uiState = uiState,
                    sideEffect = MutableSharedFlow(),
                    onEvent = {},
                    onSettingsClick = {},
                )
            }
        }

        // Check if some QWERTY keys are displayed
        composeTestRule.onNodeWithText("Q").assertIsDisplayed()
        composeTestRule.onNodeWithText("A").assertIsDisplayed()
        composeTestRule.onNodeWithText("Z").assertIsDisplayed()
    }

    @Test
    fun hintCard_withTranslation_exposesLabelledButtonAndSendsClickEvent() {
        val events = mutableListOf<GameUiEvent>()
        val expectedLabel =
            InstrumentationRegistry.getInstrumentation().targetContext.getString(CoreUiR.string.cd_show_translation)

        composeTestRule.setContent {
            val context = LocalContext.current
            CompositionLocalProvider(LocalLocalizedContext provides context) {
                GameContent(
                    uiState = translatableState(),
                    sideEffect = MutableSharedFlow(),
                    onEvent = { events += it },
                    onSettingsClick = {},
                )
            }
        }

        val card =
            SemanticsMatcher("hint card is a button labelled '$expectedLabel'") { node ->
                node.config.getOrNull(SemanticsProperties.Role) == Role.Button &&
                    node.config.getOrNull(SemanticsActions.OnClick)?.label == expectedLabel
            }
        composeTestRule.onNode(card).assertIsDisplayed().performClick()

        assertEquals(listOf<GameUiEvent>(GameUiEvent.OnHintCardClick), events)
    }

    @Test
    fun hintCard_withoutTranslation_hasNoClickAction() {
        composeTestRule.setContent {
            CompositionLocalProvider(LocalLocalizedContext provides LocalContext.current) {
                GameContent(
                    uiState = translatableState().copy(hintTranslation = null),
                    sideEffect = MutableSharedFlow(),
                    onEvent = {},
                    onSettingsClick = {},
                )
            }
        }

        composeTestRule.onNodeWithText("Ein runder Gegenstand").assertIsDisplayed().assertHasNoClickAction()
    }

    private fun translatableState() =
        GameUiState(
            isLoading = false,
            language = Language.DE,
            targetWord = "APFEL",
            wordHint = "Ein runder Gegenstand",
            hintTranslation = "Круглый предмет",
            nativeLanguage = NativeLanguage.Selected(Language.RU),
        )
}
