package io.github.thanhng224.sdkbase.otp.ui.internal.component

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import io.github.thanhng224.sdkbase.otp.session.OtpState
import io.github.thanhng224.sdkbase.otp.ui.R
import io.github.thanhng224.sdkbase.ui.theme.SdkSpacing

/** One box per digit of the code, rendering what has been entered so far. */
@Composable
internal fun CodeCells(state: OtpState, borderColor: Color, textColor: Color) {
    if (state.codeLength <= 0) return

    val progress = pluralStringResource(
        R.plurals.sdk_otp_ui_compose_code_progress,
        state.codeLength,
        state.enteredCode.length.coerceAtMost(state.codeLength),
        state.codeLength,
    )
    BoxWithConstraints(Modifier.clearAndSetSemantics { contentDescription = progress }) {
        val gap = SdkSpacing.Half
        val maximumCellWidth = 48.dp
        val minimumCellWidth = SdkSpacing.Four
        val cellsThatFit = if (constraints.hasBoundedWidth) {
            ((maxWidth + gap) / (minimumCellWidth + gap)).toInt().coerceAtLeast(1)
        } else {
            state.codeLength
        }
        val rowCount = (state.codeLength + cellsThatFit - 1) / cellsThatFit
        val columns = (state.codeLength + rowCount - 1) / rowCount
        val cellWidth = if (constraints.hasBoundedWidth) {
            ((maxWidth - gap * (columns - 1)) / columns).coerceIn(0.dp, maximumCellWidth)
        } else {
            maximumCellWidth
        }
        val shape = RoundedCornerShape(SdkSpacing.One)
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(gap),
        ) {
            repeat(rowCount) { row ->
                val first = row * columns
                val count = (state.codeLength - first).coerceIn(0, columns)
                Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                    repeat(count) { offset ->
                        Box(
                            modifier = Modifier
                                .width(cellWidth)
                                .heightIn(min = 48.dp)
                                .clip(shape)
                                .border(1.dp, borderColor, shape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = state.enteredCode.getOrNull(first + offset)?.toString().orEmpty(),
                                color = textColor,
                            )
                        }
                    }
                }
            }
        }
    }
}
