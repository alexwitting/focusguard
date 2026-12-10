package com.focusguard.feature.settings

import androidx.compose.runtime.Composable
import com.focusguard.core.ui.PinEntrySheet

/**
 * Settings' PIN prompt: picks the title and explanation for the current [PinStep] and
 * [PinAction], then shows the shared [PinEntrySheet].
 */
@Composable
internal fun PinDialog(
    state: SettingsState,
    onIntent: (SettingsIntent) -> Unit,
) {
    val (title, subtitle) =
        when (state.pinStep) {
            PinStep.VerifyOld -> Copy.Pin.ENTER to null
            PinStep.EnterNew -> Copy.Pin.NEW to Copy.Pin.NEW_HINT
            PinStep.ConfirmNew -> Copy.Pin.CONFIRM to null
            PinStep.Hidden -> "" to null
        }

    PinEntrySheet(
        title = title,
        subtitle = subtitle,
        value = state.pinInput,
        error = state.pinError,
        onDigit = { digit -> onIntent(SettingsIntent.PinInputChanged(state.pinInput + digit)) },
        onDelete = {
            if (state.pinInput.isNotEmpty()) {
                onIntent(SettingsIntent.PinInputChanged(state.pinInput.dropLast(1)))
            }
        },
        onSubmit = { onIntent(SettingsIntent.SubmitPin) },
        onDismiss = { onIntent(SettingsIntent.DismissPinDialog) },
    )
}
