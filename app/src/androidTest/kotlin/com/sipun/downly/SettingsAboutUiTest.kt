package com.sipun.downly

import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.sipun.downly.data.ScreenState
import com.sipun.downly.presentation.DownlyViewModel
import com.sipun.downly.presentation.screens.AboutScreen
import com.sipun.downly.presentation.screens.SettingsScreen
import com.sipun.downly.presentation.theme.DownlyTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SettingsAboutUiTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun settingsShowsPureBlackToggleAndAccentPicker() {
        val vm = DownlyViewModel()
        var openedAbout = false
        composeRule.setContent {
            DownlyTheme(darkTheme = true, pureBlack = false) {
                SettingsScreen(
                    state = ScreenState(themeMode = "Dark", pureBlack = false, accentColorHex = "#22C55E"),
                    vm = vm,
                    modifier = Modifier,
                    onOpenAbout = { openedAbout = true }
                )
            }
        }

        composeRule.onNodeWithText("Appearance").assertIsDisplayed()
        composeRule.onNodeWithText("Theme").assertIsDisplayed()
        composeRule.onNodeWithText("Pure black").assertIsDisplayed()
        composeRule.onNodeWithText("Liquid glass").assertIsDisplayed()
        composeRule.onNodeWithText("Accent color").assertIsDisplayed()
        composeRule.onNodeWithText("#22C55E").assertIsDisplayed()

        composeRule.onNodeWithText("Downly").performClick()
        assertTrue(openedAbout)
    }

    @Test
    fun aboutShowsHeroGetInvolvedAndLicenseSheet() {
        var checkClicked = false
        composeRule.setContent {
            DownlyTheme(darkTheme = false) {
                AboutScreen(onCheckForUpdates = { checkClicked = true })
            }
        }

        composeRule.onNodeWithText("Check for updates").assertIsDisplayed()
        composeRule.onNodeWithText("Get involved").assertIsDisplayed()
        composeRule.onNodeWithText("Open source").assertIsDisplayed()
        composeRule.onNodeWithText("Contact").assertIsDisplayed()
        composeRule.onNodeWithText("Support").assertIsDisplayed()
        composeRule.onNodeWithText("License").assertIsDisplayed()

        composeRule.onNodeWithText("Check for updates").performClick()
        assertTrue(checkClicked)

        composeRule.onNodeWithText("Support").performClick()
        composeRule.onNodeWithText("UPI").assertIsDisplayed()
        composeRule.onNodeWithText("PayPal").assertIsDisplayed()
        composeRule.onNodeWithText("Ko-fi").assertIsDisplayed()
        composeRule.onNodeWithText("Close").performClick()

        composeRule.onNodeWithText("License").performClick()
        composeRule.onNodeWithText("Close").assertIsDisplayed()
    }
}
