package io.github.thanhng224.sdkbase.demo

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.thanhng224.sdkbase.core.error.SdkError
import io.github.thanhng224.sdkbase.otp.OtpErrors
import io.github.thanhng224.sdkbase.otp.session.OtpCommand
import io.github.thanhng224.sdkbase.otp.session.OtpState
import io.github.thanhng224.sdkbase.otp.ui.OtpScreen
import io.github.thanhng224.sdkbase.otp.ui.OtpTheme
import io.github.thanhng224.sdkbase.ui.locale.ProvideSdkLocale
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
internal class DemoOtpUiContractTest {
    @get:Rule
    val rule = createComposeRule()

    @Test
    fun compactLargeTextCanEnterTenDigitsAndSubmit() {
        var code by mutableStateOf("")
        val commands = mutableListOf<OtpCommand>()
        rule.setContent {
            val density = LocalDensity.current.density
            CompositionLocalProvider(LocalDensity provides Density(density, fontScale = 2f)) {
                MaterialTheme {
                    ProvideSdkLocale(Locale.ENGLISH) {
                        Box(Modifier.width(320.dp).verticalScroll(rememberScrollState())) {
                            OtpTheme {
                                OtpScreen(
                                    state = state(OtpState.Phase.AwaitingCode, code),
                                    onCommand = { command ->
                                        commands += command
                                        when (command) {
                                            is OtpCommand.AppendDigit -> code += command.digit
                                            OtpCommand.DeleteDigit -> code = code.dropLast(1)
                                            else -> Unit
                                        }
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }

        rule.onNodeWithContentDescription("0 of 10 digits entered").assertIsDisplayed()
        rule.onNodeWithText("Verify").assertIsNotEnabled()
        rule.onNodeWithContentDescription("Delete last digit").assertIsNotEnabled()
        val digit = rule.onNode(hasText("0") and hasClickAction())
        repeat(10) {
            digit.performScrollTo().performClick()
        }
        rule.onNodeWithContentDescription("10 of 10 digits entered").performScrollTo().assertIsDisplayed()
        digit.assertIsNotEnabled()
        rule.onNodeWithContentDescription("Delete last digit").performScrollTo().performClick()
        rule.onNodeWithContentDescription("9 of 10 digits entered").performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("Verify").assertIsNotEnabled()
        digit.performScrollTo().performClick()
        rule.onNodeWithText("Verify").performScrollTo().assertIsEnabled().performClick()
        rule.runOnIdle { assertEquals(OtpCommand.Submit, commands.last()) }
    }

    @Test
    fun theTimerIsNotLiveAndTerminalOutcomesHaveNoActions() {
        var snapshot by mutableStateOf(state(OtpState.Phase.AwaitingCode))
        rule.setContent {
            MaterialTheme {
                ProvideSdkLocale(Locale.ENGLISH) {
                    OtpTheme { OtpScreen(snapshot, onCommand = {}) }
                }
            }
        }

        val polite = SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite)
        rule.onNodeWithText("Expires in 23s").assertIsDisplayed().assert(!polite)
        rule.runOnIdle { snapshot = state(OtpState.Phase.Failed, error = OtpErrors.otpExpired()) }
        rule.onNode(hasText("The code has expired.") and polite).assertIsDisplayed()
        rule.onNodeWithText("Resend code").assertDoesNotExist()
        rule.onNodeWithText("Resend in 5s").assertDoesNotExist()
        rule.onNodeWithText("Verify").assertDoesNotExist()
        rule.runOnIdle { snapshot = state(OtpState.Phase.Verified) }
        rule.onNode(hasText("Verified") and polite).assertIsDisplayed()
        rule.onNodeWithText("Expires in 23s").assertDoesNotExist()
    }

    private fun state(phase: OtpState.Phase, code: String = "", error: SdkError? = null): OtpState = OtpState(
        phase = phase,
        codeLength = 10,
        enteredCode = code,
        attemptsRemaining = 3,
        secondsUntilResend = 5,
        secondsUntilExpiry = 23,
        error = error,
    )
}
