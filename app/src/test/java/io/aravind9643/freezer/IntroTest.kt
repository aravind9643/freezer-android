package io.aravind9643.freezer

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import io.aravind9643.core.ui.theme.CoreTheme
import io.aravind9643.freezer.app.AppRoot
import io.aravind9643.freezer.app.FreezerViewModel
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** The tour opens Freezer the first time, and stays away once it was finished or skipped. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xhdpi")
class IntroTest {
    @get:Rule val compose = createComposeRule()

    private val app = RuntimeEnvironment.getApplication() as FreezerApplication
    private val graph = app.graph

    @OptIn(ExperimentalTestApi::class)
    private fun waitFor(text: String) = compose.waitUntilAtLeastOneExists(hasText(text), 10_000)

    private fun open() {
        // MainActivity does this on resume.
        val viewModel = FreezerViewModel(app).apply {
            checkAccess()
            refresh()
        }
        compose.setContent { CoreTheme { AppRoot(viewModel, graph.theme, graph.updater, graph.lock, graph.intro) {} } }
    }

    @Test fun `the tour shows on first launch and finishing it marks it seen`() {
        assertTrue(graph.intro.shouldShow)
        open()
        waitFor("Put apps on ice")
        repeat(3) { compose.onNodeWithText("Next").performClick() }
        waitFor("One thing to set up")
        compose.onNodeWithText("Later").performClick()
        waitFor("Nothing in Freezer yet")
        assertFalse(graph.intro.shouldShow)
    }

    @Test fun `the tour stays away once it was seen`() {
        graph.intro.markSeen()
        open()
        waitFor("Nothing in Freezer yet")
        compose.onAllNodesWithText("Put apps on ice").assertCountEquals(0)
    }
}
