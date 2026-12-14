package io.github.thanhng224.sdkbase.demo.otp.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.thanhng224.sdkbase.core.error.Disposition
import io.github.thanhng224.sdkbase.core.error.SdkError
import io.github.thanhng224.sdkbase.core.environment.SdkEnvironment
import io.github.thanhng224.sdkbase.core.logging.LogLevel
import io.github.thanhng224.sdkbase.core.logging.LogcatSink
import io.github.thanhng224.sdkbase.core.logging.SdkLogger
import io.github.thanhng224.sdkbase.core.result.SdkResult
import io.github.thanhng224.sdkbase.demo.otp.integration.FakeOtpGateway
import io.github.thanhng224.sdkbase.otp.OtpErrors
import io.github.thanhng224.sdkbase.otp.OtpSdk
import io.github.thanhng224.sdkbase.otp.config.OtpSdkConfig
import io.github.thanhng224.sdkbase.otp.session.OtpSession
import io.github.thanhng224.sdkbase.otp.session.OtpState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** What the demo screen renders. The session itself is never held by the Activity/Compose tree. */
internal sealed interface DemoUiState {
    data object Starting : DemoUiState
    data class Ready(val session: OtpSession) : DemoUiState
    data class Failed(val error: SdkError) : DemoUiState
}

/**
 * Owns the [OtpSession] for as long as the demo screen is alive. A `ViewModel` survives
 * configuration changes. Only an explicit user action can replace a failed, retryable session.
 * Replacements and [onCleared] close the previously owned session.
 */
internal class DemoOtpViewModel : ViewModel() {

    private val _uiState = MutableStateFlow<DemoUiState>(DemoUiState.Starting)
    val uiState: StateFlow<DemoUiState> = _uiState.asStateFlow()

    private var session: OtpSession? = null

    init {
        start()
    }

    fun retry() {
        val error = when (val current = _uiState.value) {
            is DemoUiState.Failed -> current.error

            is DemoUiState.Ready ->
                current.session.state.value
                    .takeIf { it.phase == OtpState.Phase.Failed }
                    ?.error

            DemoUiState.Starting -> null
        }
        if (!canRestartOtp(error)) return
        session?.close()
        session = null
        start()
    }

    private fun start() {
        _uiState.value = DemoUiState.Starting
        viewModelScope.launch {
            val environment = SdkEnvironment.Builder()
                .logger(
                    SdkLogger.Builder()
                        .minLevel(LogLevel.DEBUG)
                        .sink(LogcatSink("SdkDemo"))
                        .build(),
                )
                .build()
            val configResult = OtpSdkConfig.Builder(DEMO_DESTINATION, FakeOtpGateway())
                .environment(environment)
                .maxAttempts(3)
                .build()

            when (configResult) {
                is SdkResult.Failure -> _uiState.value = DemoUiState.Failed(configResult.error)

                is SdkResult.Success -> when (val start = OtpSdk.start(configResult.value)) {
                    is SdkResult.Failure -> _uiState.value = DemoUiState.Failed(start.error)

                    is SdkResult.Success -> {
                        session = start.value
                        _uiState.value = DemoUiState.Ready(start.value)
                    }
                }
            }
        }
    }

    override fun onCleared() {
        session?.close()
        session = null
    }

    private companion object {
        private const val DEMO_DESTINATION = "0900000000"
    }
}

/** This is host policy; a new session is not an SDK resend or a bypass for exhausted attempts. */
internal fun canRestartOtp(error: SdkError?): Boolean =
    error?.code == OtpErrors.OTP_EXPIRED || error?.disposition == Disposition.DIALOG_RETRY
