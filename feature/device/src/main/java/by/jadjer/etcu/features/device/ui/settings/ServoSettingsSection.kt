package by.jadjer.etcu.features.device.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import by.jadjer.etcu.core.resources.R
import by.jadjer.etcu.domain.model.control.ControlConstants
import by.jadjer.etcu.domain.model.control.OperatingMode
import by.jadjer.etcu.ui.component.ControlRangeSlider
import by.jadjer.etcu.ui.component.SectionHeader
import by.jadjer.etcu.ui.theme.ETCUTheme
import by.jadjer.etcu.ui.theme.LightDarkPreview
import by.jadjer.etcu.ui.util.labelResId

/** Режимы, которые пользователь выбирает вручную; CUSTOM — состояние, а не выбор. */
private val SWITCHABLE_MODES = OperatingMode.entries.filter { it != OperatingMode.CUSTOM }

/** Серво: режим езды и диапазон хода. */
@Composable
internal fun ServoSettingsSection(
    servoMin: Int,
    servoMax: Int,
    operatingMode: OperatingMode,
    callbacks: ServoCallbacks,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionHeader(stringResource(R.string.settings_servo_settings))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                stringResource(R.string.settings_operating_mode),
                style = MaterialTheme.typography.labelLarge,
            )
            // CUSTOM выставляется самой прошивкой, в чипах его нет — показываем подписью.
            if (operatingMode == OperatingMode.CUSTOM) {
                Text(
                    stringResource(operatingMode.labelResId),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SWITCHABLE_MODES.forEach { mode ->
                FilterChip(
                    selected = operatingMode == mode,
                    onClick = { callbacks.onModeChange(mode) },
                    label = { Text(stringResource(mode.labelResId)) },
                )
            }
        }

        ControlRangeSlider(
            label = stringResource(R.string.settings_servo_range),
            currentMin = servoMin,
            currentMax = servoMax,
            onRangeChange = callbacks.onRangeChange,
            valueRange = ControlConstants.MIN_VALUE..ControlConstants.MAX_VALUE,
        )
    }
}

@LightDarkPreview
@Composable
private fun ServoSettingsSectionPreview() {
    ETCUTheme {
        ServoSettingsSection(
            servoMin = 0,
            servoMax = 600,
            operatingMode = OperatingMode.NORMAL,
            callbacks = PreviewSettingsCallbacks.servo,
        )
    }
}
