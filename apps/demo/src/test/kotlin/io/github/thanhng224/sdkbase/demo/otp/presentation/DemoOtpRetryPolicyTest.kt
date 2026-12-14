package io.github.thanhng224.sdkbase.demo.otp.presentation

import io.github.thanhng224.sdkbase.core.error.SdkErrors
import io.github.thanhng224.sdkbase.otp.OtpErrors
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

internal class DemoOtpRetryPolicyTest {
    @Test
    fun expiredOrRetryableFailureCanStartANewSession() {
        assertTrue(canRestartOtp(OtpErrors.otpExpired()))
        assertTrue(canRestartOtp(SdkErrors.networkUnavailable()))
    }

    @Test
    fun exhaustedAttemptsAndCancellationDoNotOfferRestart() {
        assertFalse(canRestartOtp(OtpErrors.otpAttemptsExceeded()))
        assertFalse(canRestartOtp(SdkErrors.cancelledByUser()))
        assertFalse(canRestartOtp(null))
    }
}
