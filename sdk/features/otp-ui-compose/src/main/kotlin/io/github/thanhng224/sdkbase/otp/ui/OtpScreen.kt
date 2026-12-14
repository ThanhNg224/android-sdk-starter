package io.github.thanhng224.sdkbase.otp.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.thanhng224.sdkbase.core.error.Disposition
import io.github.thanhng224.sdkbase.core.error.SdkErrors
import io.github.thanhng224.sdkbase.otp.session.OtpCommand
import io.github.thanhng224.sdkbase.otp.session.OtpState
import io.github.thanhng224.sdkbase.otp.ui.internal.component.CodeCells
import io.github.thanhng224.sdkbase.otp.ui.internal.component.Keypad
import io.github.thanhng224.sdkbase.otp.ui.internal.text.errorMessageRes
import io.github.thanhng224.sdkbase.otp.ui.internal.theme.LocalOtpColors
import io.github.thanhng224.sdkbase.ui.theme.SdkDimens
import io.github.thanhng224.sdkbase.ui.theme.SdkSpacing

/**
 * Stateless by construction: it receives an [OtpState] and emits [OtpCommand]s. It holds no state
 * of its own. Navigation and the decision to start a new session after expiry stay with the host.
 */
@Composable
public fun OtpScreen(
    state: OtpState,
    onCommand: (OtpCommand) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalOtpColors.current

    val contentModifier = modifier
        .fillMaxSize()
        .background(colors.background)
        .windowInsetsPadding(WindowInsets.safeDrawing)
        .padding(horizontal = SdkSpacing.Three, vertical = SdkSpacing.Two)
    val error = state.error?.takeUnless { it.disposition == Disposition.SILENT }

    if (state.phase != OtpState.Phase.AwaitingCode && state.phase != OtpState.Phase.Verifying) {
        Column(
            modifier = contentModifier,
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            when (state.phase) {
                OtpState.Phase.Idle, OtpState.Phase.Requesting -> {
                    CircularProgressIndicator(
                        modifier = Modifier.size(SdkSpacing.Three).clearAndSetSemantics {},
                        color = colors.accent,
                    )
                    Spacer(Modifier.size(SdkSpacing.One))
                    OtpStatusText(stringResource(R.string.sdk_otp_ui_compose_requesting), colors.onBackground)
                }

                OtpState.Phase.Verified -> OtpStatusText(
                    message = stringResource(R.string.sdk_otp_ui_compose_verified),
                    color = colors.accent,
                )

                OtpState.Phase.Failed -> OtpStatusText(
                    message = when {
                        error != null -> stringResource(errorMessageRes(error))
                        state.error != null -> stringResource(R.string.sdk_otp_ui_compose_session_ended)
                        else -> stringResource(errorMessageRes(SdkErrors.unknown()))
                    },
                    color = if (error != null) colors.error else colors.onBackground,
                )

                // The entry and verification phases are rendered below.
                OtpState.Phase.AwaitingCode, OtpState.Phase.Verifying -> Unit
            }
        }
        return
    }

    Column(
        modifier = contentModifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.weight(1f))

        Text(
            text = stringResource(R.string.sdk_otp_ui_compose_enter_code, state.codeLength),
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().semantics { heading() },
            color = colors.onBackground,
        )

        Spacer(Modifier.size(SdkSpacing.Three))

        CodeCells(state = state, borderColor = colors.cellBorder, textColor = colors.onBackground)

        Spacer(Modifier.size(SdkSpacing.Two))

        when {
            state.phase == OtpState.Phase.Verifying -> {
                CircularProgressIndicator(
                    modifier = Modifier.size(SdkSpacing.Three).clearAndSetSemantics {},
                    color = colors.accent,
                )
                OtpStatusText(stringResource(R.string.sdk_otp_ui_compose_verifying), colors.onBackground)
            }

            error != null -> OtpStatusText(stringResource(errorMessageRes(error)), colors.error)
        }
        if (state.phase == OtpState.Phase.AwaitingCode && state.secondsUntilExpiry > 0) {
            // Accessible when focused, but not a live region: do not announce every clock tick.
            Text(
                text = stringResource(R.string.sdk_otp_ui_compose_expires_in, state.secondsUntilExpiry),
                color = colors.onBackground,
                textAlign = TextAlign.Center,
            )
        }

        // Primary actions live in the bottom half — thumb-zone ergonomics.
        Spacer(Modifier.weight(1f))

        Button(
            onClick = { onCommand(OtpCommand.Submit) },
            enabled = state.canSubmit,
            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
        ) {
            Text(stringResource(R.string.sdk_otp_ui_compose_verify))
        }

        Spacer(Modifier.size(SdkSpacing.One))

        TextButton(
            onClick = { onCommand(OtpCommand.Resend) },
            enabled = state.canResend,
            colors = ButtonDefaults.textButtonColors(contentColor = colors.accent),
            modifier = Modifier.fillMaxWidth().heightIn(min = SdkDimens.MinTouchTarget),
        ) {
            Text(
                if (state.secondsUntilResend > 0) {
                    stringResource(R.string.sdk_otp_ui_compose_resend_in, state.secondsUntilResend)
                } else {
                    stringResource(R.string.sdk_otp_ui_compose_resend)
                },
            )
        }

        Spacer(Modifier.size(SdkSpacing.One))

        val acceptingDigits = state.phase == OtpState.Phase.AwaitingCode
        Keypad(
            onCommand = onCommand,
            canAppend = acceptingDigits && state.enteredCode.length < state.codeLength,
            canDelete = acceptingDigits && state.enteredCode.isNotEmpty(),
            contentColor = colors.onBackground,
        )
    }
}

@Composable
private fun OtpStatusText(message: String, color: Color) {
    Text(
        text = message,
        color = color,
        textAlign = TextAlign.Center,
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
    )
}
