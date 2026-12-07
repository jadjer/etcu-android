package by.jadjer.etcu.features.device.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import by.jadjer.etcu.core.resources.R
import by.jadjer.etcu.ui.component.DangerButton
import by.jadjer.etcu.ui.component.PrimaryButton
import by.jadjer.etcu.ui.component.ScreenTitle
import by.jadjer.etcu.ui.component.SecondaryButton
import by.jadjer.etcu.ui.theme.ETCUTheme
import by.jadjer.etcu.ui.theme.LightDarkPreview

/**
 * Действия с устройством. Порядок и вид кнопок отражает вес действия:
 * калибровка — главное, забыть устройство — необратимое, обновление — второстепенное.
 */
@Composable
internal fun DeviceActionsSection(callbacks: DeviceCallbacks) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ScreenTitle(stringResource(R.string.settings_device_settings))

        PrimaryButton(
            text = stringResource(R.string.btn_calibrate),
            onClick = callbacks.onCalibrateClick,
        )

        DangerButton(
            text = stringResource(R.string.btn_forget),
            onClick = callbacks.onForgetClick,
        )

        SecondaryButton(
            text = stringResource(R.string.btn_check_updates),
            onClick = callbacks.onOtaClick,
        )
    }
}

@LightDarkPreview
@Composable
private fun DeviceActionsSectionPreview() {
    ETCUTheme {
        DeviceActionsSection(callbacks = PreviewSettingsCallbacks.device)
    }
}
