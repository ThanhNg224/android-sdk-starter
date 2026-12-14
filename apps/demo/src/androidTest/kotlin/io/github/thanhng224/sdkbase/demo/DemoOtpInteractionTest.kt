package io.github.thanhng224.sdkbase.demo

import android.content.pm.ActivityInfo
import android.content.res.Configuration
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.lifecycle.Lifecycle
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.thanhng224.sdkbase.demo.otp.presentation.DemoActivity
import io.github.thanhng224.sdkbase.demo.otp.presentation.DemoUiState
import io.github.thanhng224.sdkbase.otp.session.OtpState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import io.github.thanhng224.sdkbase.otp.ui.R as OtpStrings

@RunWith(AndroidJUnit4::class)
internal class DemoOtpInteractionTest {
    @get:Rule
    val rule = createAndroidComposeRule<DemoActivity>()

    @Test
    fun keypadRemainsInteractiveAfterRotatingIntoAShortWindow() {
        val originalOrientation = rule.activity.requestedOrientation
        try {
            rule.runOnUiThread { rule.activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE }
            rule.waitUntil(timeoutMillis = 5_000) {
                rule.activity.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
            }
            rule.waitUntil(timeoutMillis = 5_000) {
                (rule.activity.viewModel.uiState.value as? DemoUiState.Ready)?.session?.state?.value?.phase ==
                    OtpState.Phase.AwaitingCode
            }
            rule.onNode(hasText("0") and hasClickAction()).performScrollTo().performClick()
            rule.waitUntil(timeoutMillis = 5_000) {
                (rule.activity.viewModel.uiState.value as? DemoUiState.Ready)?.session?.state?.value?.enteredCode == "0"
            }
        } finally {
            rule.runOnUiThread { rule.activity.requestedOrientation = originalOrientation }
        }
    }

    @Test
    fun validCodeShowsCompletionAndDoneExitsTheHostScreen() {
        val scenario = rule.activityRule.scenario
        rule.waitUntil(timeoutMillis = 5_000) {
            val uiState = rule.activity.viewModel.uiState.value
            (uiState as? DemoUiState.Ready)?.session?.state?.value?.phase == OtpState.Phase.AwaitingCode
        }
        for (digit in "123456") {
            rule.onNode(hasText(digit.toString()) and hasClickAction()).performScrollTo().performClick()
        }
        rule.onNodeWithText(rule.activity.getString(OtpStrings.string.sdk_otp_ui_compose_verify))
            .performScrollTo()
            .performClick()
        rule.waitUntil(timeoutMillis = 5_000) {
            val uiState = rule.activity.viewModel.uiState.value
            (uiState as? DemoUiState.Ready)?.session?.state?.value?.phase == OtpState.Phase.Verified
        }
        rule.onNodeWithText(rule.activity.getString(OtpStrings.string.sdk_otp_ui_compose_verified))
            .assertIsDisplayed()
        rule.onNodeWithText(rule.activity.getString(R.string.demo_otp_done)).performClick()
        rule.waitUntil(timeoutMillis = 5_000) { scenario.state == Lifecycle.State.DESTROYED }
    }
}
