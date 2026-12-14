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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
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
                    CircularProgressIndicator(Modifier.size(SdkSpacing.Three))
                    Spacer(Modifier.size(SdkSpacing.One))
                    Text(
                        text = stringResource(R.string.sdk_otp_ui_compose_requesting),
                        textAlign = TextAlign.Center,
                    )
                }

                OtpState.Phase.Verified -> Text(
                    text = stringResource(R.string.sdk_otp_ui_compose_verified),
                    color = colors.accent,
                    textAlign = TextAlign.Center,
                )

                OtpState.Phase.Failed -> Text(
                    text = when {
                        error != null -> stringResource(errorMessageRes(error))
                        state.error != null -> stringResource(R.string.sdk_otp_ui_compose_session_ended)
                        else -> stringResource(errorMessageRes(SdkErrors.unknown()))
                    },
                    color = if (error != null) colors.error else colors.onBackground,
                    textAlign = TextAlign.Center,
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
            modifier = Modifier.fillMaxWidth(),
        )

        Spacer(Modifier.size(SdkSpacing.Three))

        CodeCells(state = state, borderColor = colors.cellBorder, textColor = colors.onBackground)

        Spacer(Modifier.size(SdkSpacing.Two))

        when {
            state.phase == OtpState.Phase.Verifying -> {
                CircularProgressIndicator(Modifier.size(SdkSpacing.Three))
                Text(
                    text = stringResource(R.string.sdk_otp_ui_compose_verifying),
                    textAlign = TextAlign.Center,
                )
            }

            error != null ->
                Text(
                    text = stringResource(errorMessageRes(error)),
                    color = colors.error,
                    textAlign = TextAlign.Center,
                )

            state.secondsUntilExpiry > 0 ->
                Text(text = stringResource(R.string.sdk_otp_ui_compose_expires_in, state.secondsUntilExpiry))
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

        Keypad(onCommand = onCommand, enabled = state.phase == OtpState.Phase.AwaitingCode)
    }
}
