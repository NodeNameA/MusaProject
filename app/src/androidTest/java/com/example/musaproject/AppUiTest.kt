package com.example.musaproject

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import org.junit.Rule
import org.junit.Test

class AppUiTest {

    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    @Test
    fun bottomNavigationSwitchesScreens() {
        rule.onNodeWithText("Statystyki").performClick()
        rule.onAllNodesWithText("Statystyki").onFirst().assertIsDisplayed()
        rule.onNodeWithText("Kategorie").performClick()
        rule.onNodeWithContentDescription("Dodaj kategorię").assertIsDisplayed()
        rule.onNodeWithText("Ustawienia").performClick()
        rule.onNodeWithText("Eksportuj do CSV").assertIsDisplayed()
    }

    @Test
    fun emptyFormShowsValidationErrors() {
        rule.onNodeWithContentDescription("Dodaj transakcję").performClick()
        rule.onNodeWithText("Zapisz").performClick()
        rule.onNodeWithText("Podaj kwotę").assertIsDisplayed()
        rule.onNodeWithText("Wybierz kategorię").assertIsDisplayed()
    }

    @Test
    fun invalidAmountIsRejected() {
        rule.onNodeWithContentDescription("Dodaj transakcję").performClick()
        rule.onNodeWithText("Kwota (zł)").performTextInput("abc")
        rule.onNodeWithText("Zapisz").performClick()
        rule.onNodeWithText("Nieprawidłowy format (np. 12,50)").assertIsDisplayed()
    }
}
