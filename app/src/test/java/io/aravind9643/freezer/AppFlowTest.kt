package io.aravind9643.freezer

import android.content.Intent
import android.content.pm.ServiceInfo
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import io.aravind9643.freezer.service.AutoFreezeService
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** Walks the real activity from first launch to the settings. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xhdpi")
class AppFlowTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @OptIn(ExperimentalTestApi::class)
    private fun waitFor(text: String) = compose.waitUntilAtLeastOneExists(hasText(text), 10_000)

    @Test fun `first launch leads home, to access and through settings`() {
        waitFor("Put apps on ice")
        compose.onNodeWithText("Skip").performClick()
        waitFor("Nothing in Freezer yet")
        compose.onNodeWithText("Set up access").performClick()
        waitFor("Get Shizuku")
        compose.onNodeWithContentDescription("Back").performClick()
        waitFor("Nothing in Freezer yet")
        compose.onNodeWithContentDescription("Settings").performClick()

        listOf(
            "Auto-freeze" to "Freeze when the screen turns off",
            "Home screen shortcuts" to "Defrost all",
            "Help" to "What does freezing do?",
        ).forEach { (row, landmark) ->
            waitFor("Save app list")
            compose.onNodeWithText(row).performScrollTo().performClick()
            waitFor(landmark)
            compose.onNodeWithContentDescription("Back").performClick()
        }
        waitFor("Save app list")
        compose.onNodeWithText("Reduce motion").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("App lock").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Updates").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Show the tour again").performScrollTo().performClick()
        waitFor("Put apps on ice")
        compose.onNodeWithText("Skip").performClick()
        waitFor("Save app list")
        compose.onNodeWithText("Uninstall Freezer").performScrollTo().performClick()
        compose.onNodeWithText("Uninstall Freezer?").assertIsDisplayed()
    }

    @Test fun `the service starts in the foreground with the type Android 14 requires`() {
        val service = Robolectric.buildService(AutoFreezeService::class.java, Intent()).create().startCommand(0, 1).get()
        assertEquals(1, shadowOf(service).lastForegroundNotificationId)
        assertEquals(ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE, service.foregroundServiceType)
    }
}
