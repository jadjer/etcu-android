package by.jadjer.etcu.ui.features.device.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import by.jadjer.etcu.R
import by.jadjer.etcu.domain.model.control.ControlConstants
import by.jadjer.etcu.domain.model.control.ControlData
import by.jadjer.etcu.domain.model.control.Cruise
import by.jadjer.etcu.domain.model.control.OperatingMode
import by.jadjer.etcu.domain.model.control.PID
import by.jadjer.etcu.domain.model.system.SystemInfo
import by.jadjer.etcu.domain.model.telemetry.TelemetryConstants
import by.jadjer.etcu.ui.component.AppList
import by.jadjer.etcu.ui.component.ControlRangeSlider
import by.jadjer.etcu.ui.component.DangerButton
import by.jadjer.etcu.ui.component.PrimaryButton
import by.jadjer.etcu.ui.component.ScreenTitle
import by.jadjer.etcu.ui.component.SecondaryButton
import by.jadjer.etcu.ui.component.SectionHeader
import by.jadjer.etcu.ui.component.StatusRow
import by.jadjer.etcu.ui.component.ValueField
import by.jadjer.etcu.ui.features.device.DeviceViewModel
import by.jadjer.etcu.ui.theme.ETCUTheme
import by.jadjer.etcu.ui.util.labelResId

@Composable
fun SettingsScreen(
    viewModel: DeviceViewModel,
    onOtaClick: () -> Unit,
    onCalibrateClick: () -> Unit,
) {
    val controlData by viewModel.controlData.collectAsStateWithLifecycle()
    val systemInfo by viewModel.systemInfo.collectAsStateWithLifecycle()
    val operatingMode by viewModel.operatingMode.collectAsStateWithLifecycle()

    SettingsScreenContent(
        controlData = controlData,
        systemInfo = systemInfo,
        operatingMode = operatingMode,
        onModeChange = viewModel::updateOperatingMode,
        onAccRangeChange = viewModel::updateAccRange,
        onServoRangeChange = viewModel::updateServoRange,
        onCruisePidChange = viewModel::updateCruisePID,
        onCruiseRpmChange = viewModel::updateCruiseRPMRange,
        onCruiseSpeedChange = viewModel::updateCruiseSpeedRange,
        onCruiseLimiterUpChange = { value -> viewModel.updateCruiseLimiterUp(value.toInt()) },
        onCruiseLimiterDownChange = { value -> viewModel.updateCruiseLimiterDown(value.toInt()) },
        onForgetClick = viewModel::forgetDevice,
        onOtaClick = onOtaClick,
        onCalibrateClick = onCalibrateClick,
    )
}

@Composable
fun SettingsScreenContent(
    controlData: ControlData,
    systemInfo: SystemInfo,
    operatingMode: OperatingMode,
    onModeChange: (OperatingMode) -> Unit,
    onAccRangeChange: (Int, Int) -> Unit,
    onServoRangeChange: (Int, Int) -> Unit,
    onCruisePidChange: (Float, Float, Float) -> Unit,
    onCruiseRpmChange: (Int, Int) -> Unit,
    onCruiseSpeedChange: (Int, Int) -> Unit,
    onCruiseLimiterUpChange: (Float) -> Unit,
    onCruiseLimiterDownChange: (Float) -> Unit,
    onForgetClick: () -> Unit,
    onOtaClick: () -> Unit,
    onCalibrateClick: () -> Unit,
) {
    AppList(spacing = 16.dp) {
        item(key = "device_info", contentType = CONTENT_DEVICE_INFO) {
            Spacer(Modifier.height(16.dp))
            DeviceInfoSection(systemInfo = systemInfo)
        }

        dividedSection("header_control") {
            ScreenTitle(stringResource(R.string.settings_control))
        }

        item(key = "accel_settings", contentType = CONTENT_ACCEL) {
            AcceleratorSettingsSection(
                acceleratorMin = controlData.acceleratorMin,
                acceleratorMax = controlData.acceleratorMax,
                onRangeChange = onAccRangeChange,
            )
        }

        dividedSection("servo_settings") {
            ServoSettingsSection(
                servoMin = controlData.servoMin,
                servoMax = controlData.servoMax,
                operatingMode = operatingMode,
                onModeChange = onModeChange,
                onRangeChange = onServoRangeChange,
            )
        }

        dividedSection("cruise_settings") {
            CruiseSettingsSection(
                cruise = controlData.cruise,
                onPidChange = onCruisePidChange,
                onRpmChange = onCruiseRpmChange,
                onSpeedChange = onCruiseSpeedChange,
                onLimiterUpChange = onCruiseLimiterUpChange,
                onLimiterDownChange = onCruiseLimiterDownChange,
            )
        }

        dividedSection("device_actions") {
            DeviceActionsSection(
                onCalibrateClick = onCalibrateClick,
                onForgetClick = onForgetClick,
                onOtaClick = onOtaClick,
            )
            Spacer(Modifier.height(16.dp))
        }
    }
}

/**
 * Секция списка настроек: разделитель сверху и содержимое отдельным элементом.
 * `contentType` у разделителей общий — так Lazy-список переиспользует их слоты при прокрутке.
 */
private fun LazyListScope.dividedSection(key: String, content: @Composable () -> Unit) {
    item(key = "${key}_divider", contentType = CONTENT_DIVIDER) { HorizontalDivider() }
    item(key = key) { content() }
}

private const val CONTENT_DIVIDER = "divider"
private const val CONTENT_DEVICE_INFO = "device_info"
private const val CONTENT_ACCEL = "accel"

/** Режимы, которые пользователь выбирает вручную; CUSTOM — состояние, а не выбор. */
private val SWITCHABLE_MODES = OperatingMode.entries.filter { it != OperatingMode.CUSTOM }

@Composable
private fun DeviceInfoSection(systemInfo: SystemInfo) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ScreenTitle(stringResource(R.string.settings_device_info))
        StatusRow(
            label = stringResource(R.string.settings_board_version),
            value = systemInfo.boardVersion.ifEmpty { stringResource(R.string.unknown) },
        )
        StatusRow(
            label = stringResource(R.string.settings_build_date),
            value = systemInfo.buildDate.ifEmpty { stringResource(R.string.unknown) },
        )
        StatusRow(
            label = stringResource(R.string.settings_firmware_version),
            value = systemInfo.firmwareVersion.ifEmpty { "0.0.0" },
        )
    }
}

@Composable
private fun AcceleratorSettingsSection(
    acceleratorMin: Int, acceleratorMax: Int, onRangeChange: (Int, Int) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionHeader(stringResource(R.string.settings_accel_settings))
        ControlRangeSlider(
            label = stringResource(R.string.settings_accel_range),
            currentMin = acceleratorMin,
            currentMax = acceleratorMax,
            onRangeChange = onRangeChange,
            valueRange = ControlConstants.MIN_VALUE..ControlConstants.MAX_VALUE,
        )
    }
}

@Composable
private fun ServoSettingsSection(
    servoMin: Int,
    servoMax: Int,
    operatingMode: OperatingMode,
    onModeChange: (OperatingMode) -> Unit,
    onRangeChange: (Int, Int) -> Unit,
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
            if (operatingMode == OperatingMode.CUSTOM) {
                Text(
                    stringResource(operatingMode.labelResId),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
        FlowRow(
            modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SWITCHABLE_MODES.forEach { mode ->
                FilterChip(
                    selected = operatingMode == mode,
                    onClick = { onModeChange(mode) },
                    label = { Text(stringResource(mode.labelResId)) },
                )
            }
        }

        ControlRangeSlider(
            label = stringResource(R.string.settings_servo_range),
            currentMin = servoMin,
            currentMax = servoMax,
            onRangeChange = onRangeChange,
            valueRange = ControlConstants.MIN_VALUE..ControlConstants.MAX_VALUE,
        )
    }
}

@Composable
private fun CruiseSettingsSection(
    cruise: Cruise,
    onPidChange: (Float, Float, Float) -> Unit,
    onRpmChange: (Int, Int) -> Unit,
    onSpeedChange: (Int, Int) -> Unit,
    onLimiterUpChange: (Float) -> Unit,
    onLimiterDownChange: (Float) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionHeader(stringResource(R.string.cruise_settings_title))

        Row(
            modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ValueField(
                value = cruise.pid.p,
                label = stringResource(R.string.cruise_p),
                onValueChange = { onPidChange(it, cruise.pid.i, cruise.pid.d) },
                modifier = Modifier.weight(1f),
            )
            ValueField(
                value = cruise.pid.i,
                label = stringResource(R.string.cruise_i),
                onValueChange = { onPidChange(cruise.pid.p, it, cruise.pid.d) },
                modifier = Modifier.weight(1f),
            )
            ValueField(
                value = cruise.pid.d,
                label = stringResource(R.string.cruise_d),
                onValueChange = { onPidChange(cruise.pid.p, cruise.pid.i, it) },
                modifier = Modifier.weight(1f),
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ValueField(
                value = cruise.limiterDown.toFloat(),
                label = stringResource(R.string.cruise_limiter_brake),
                onValueChange = onLimiterDownChange,
                modifier = Modifier.weight(1f),
            )
            ValueField(
                value = cruise.limiterUp.toFloat(),
                label = stringResource(R.string.cruise_limiter_accel),
                onValueChange = onLimiterUpChange,
                modifier = Modifier.weight(1f),
            )
        }

        ControlRangeSlider(
            label = stringResource(R.string.cruise_rpm_limit),
            currentMin = cruise.rpmMin,
            currentMax = cruise.rpmMax,
            onRangeChange = onRpmChange,
            valueRange = TelemetryConstants.RPM_RANGE,
        )
        ControlRangeSlider(
            label = stringResource(R.string.cruise_speed_range),
            currentMin = cruise.speedMin,
            currentMax = cruise.speedMax,
            onRangeChange = onSpeedChange,
            valueRange = TelemetryConstants.SPEED_RANGE,
        )
    }
}

@Composable
private fun DeviceActionsSection(
    onCalibrateClick: () -> Unit, onForgetClick: () -> Unit, onOtaClick: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ScreenTitle(stringResource(R.string.settings_device_settings))

        PrimaryButton(
            text = stringResource(R.string.btn_calibrate),
            onClick = onCalibrateClick,
        )

        DangerButton(
            text = stringResource(R.string.btn_forget),
            onClick = onForgetClick,
        )

        SecondaryButton(
            text = stringResource(R.string.btn_check_updates),
            onClick = onOtaClick,
        )
    }
}

@Preview(showBackground = true)
@Composable
fun SettingsScreenPreview() {
    ETCUTheme {
        SettingsScreenContent(
            controlData = ControlData(
                cruise = Cruise(
                    pid = PID(p = 10.0f, i = 0.5f, d = 2.0f),
                    rpmMin = 2500,
                    rpmMax = 7000,
                    speedMin = 40,
                    speedMax = 160,
                    limiterUp = -250,
                    limiterDown = 250,
                ),
                servoMin = 0,
                servoMax = 600,
                acceleratorMin = 150,
                acceleratorMax = 850,
            ),
            systemInfo = SystemInfo(
                boardVersion = "v2.1", buildDate = "2023-08-20", firmwareVersion = "1.2.3",
            ),
            operatingMode = OperatingMode.NORMAL,
            onModeChange = {},
            onAccRangeChange = { _, _ -> },
            onServoRangeChange = { _, _ -> },
            onCruisePidChange = { _, _, _ -> },
            onCruiseRpmChange = { _, _ -> },
            onCruiseSpeedChange = { _, _ -> },
            onCruiseLimiterUpChange = {},
            onCruiseLimiterDownChange = {},
            onForgetClick = {},
            onOtaClick = {},
        ) {}
    }
}
