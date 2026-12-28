package io.github.nuadyr.spallai

import androidx.compose.ui.test.ComposeUiTestConfig
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.TestFailurePolicy
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import org.junit.Test

@OptIn(ExperimentalTestApi::class)
class StartTest {
    private val config =
        ComposeUiTestConfig(
            failurePolicy =
                TestFailurePolicy(
                    screenshotCaptureMode = TestFailurePolicy.CaptureMode.Enabled,
                    uiHierarchyCaptureMode = TestFailurePolicy.CaptureMode.Enabled,
                ),
        )

    @Test
    fun startIsShown() =
        runComposeUiTest(config = config) {
            setContent { SpallaiTheme { App() } }
            onNodeWithText("Start").assertIsDisplayed()
        }
}
