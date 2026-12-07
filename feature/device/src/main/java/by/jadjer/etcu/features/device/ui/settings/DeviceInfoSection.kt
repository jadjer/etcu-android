package by.jadjer.etcu.features.device.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import by.jadjer.etcu.core.resources.R
import by.jadjer.etcu.ui.component.ScreenTitle
import by.jadjer.etcu.ui.component.StatusRow

/**
 * Сведения о плате: версия, дата сборки и прошивка. Только чтение.
 *
 * Строки передаются примитивами, а не моделью [by.jadjer.etcu.domain.model.system.SystemInfo]:
 * модель приходит из модуля без Compose-плагина и для Compose нестабильна, из-за чего
 * секция перерисовывалась бы на каждый пакет настроек.
 */
@Composable
internal fun DeviceInfoSection(
    boardVersion: String,
    buildDate: String,
    firmwareVersion: String,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ScreenTitle(stringResource(R.string.settings_device_info))
        StatusRow(
            label = stringResource(R.string.settings_board_version),
            value = boardVersion.ifEmpty { stringResource(R.string.unknown) },
        )
        StatusRow(
            label = stringResource(R.string.settings_build_date),
            value = buildDate.ifEmpty { stringResource(R.string.unknown) },
        )
        StatusRow(
            label = stringResource(R.string.settings_firmware_version),
            value = firmwareVersion.ifEmpty { "0.0.0" },
        )
    }
}
