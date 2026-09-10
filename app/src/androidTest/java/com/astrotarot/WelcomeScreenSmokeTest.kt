package com.astrotarot

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Instrumented smoke test — runs on a device/emulator.
 *
 * Launches the real app via [MainActivity] and asserts that the Welcome screen
 * (the app's default/idle state) inflates with its stable, always-present
 * controls: the app title and the primary "draw a reading" call-to-action.
 *
 * Deliberately narrow in scope: it does NOT touch anything that depends on
 * location permissions, network access, or a completed reading (GPS draw,
 * manual-location search, spread selection, history) since those require an
 * emulator with granted permissions/network and would be flaky here. It also
 * avoids matching on the tagline copy ("The sky sets the odds." / formerly
 * "Nothing is random.") since that string is volatile — the title and the
 * draw button are stable public-facing anchors that survive unrelated
 * WelcomeScreen/MainActivity edits (e.g. added BackHandlers or scroll
 * wrappers).
 */
@RunWith(AndroidJUnit4::class)
class WelcomeScreenSmokeTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun welcomeScreen_showsTitleAndDrawButton() {
        // The app title is always rendered on the Welcome (Idle/Error) state.
        composeTestRule.onNodeWithText("ASTRO TAROT").assertIsDisplayed()

        // The primary call-to-action is always present and doesn't depend on
        // permissions, network, or a completed reading.
        composeTestRule.onNodeWithText("DRAW A READING", substring = true).assertIsDisplayed()
    }
}
