package by.jadjer.etcu.features.device.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.DeviceThermostat
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.LocationSearching
import androidx.compose.runtime.Composable
import by.jadjer.etcu.core.resources.R
import by.jadjer.etcu.domain.model.telemetry.ServoTelemetry
import by.jadjer.etcu.domain.model.telemetry.TelemetryConstants
import by.jadjer.etcu.features.device.DeviceViewModel
import by.jadjer.etcu.ui.theme.ETCUTheme
import by.jadjer.etcu.ui.theme.LightDarkPreview

private val SERVO_PAGE = TelemetryPage(
    metrics = listOf(
        Metric<ServoTelemetry>(
            R.string.servo_position, Icons.Default.LocationSearching, { it.position.toFloat() },
            unitRes = R.string.unit_raw_4095, range = TelemetryConstants.SERVO_POSITION_RANGE,
        ),
        Metric(
            R.string.servo_current, Icons.Default.Bolt, { it.current.toFloat() },
            unitRes = R.string.unit_ma, range = TelemetryConstants.SERVO_CURRENT_RANGE,
        ),
        Metric(
            R.string.servo_voltage, Icons.Default.FlashOn, { it.voltage },
            unitRes = R.string.unit_v, range = TelemetryConstants.VOLTAGE_RANGE,
            format = DECIMAL_FORMAT,
        ),
        Metric(
            R.string.servo_temp, Icons.Default.DeviceThermostat, { it.temperature.toFloat() },
            unitRes = R.string.unit_celsius, range = TelemetryConstants.TEMPERATURE_RANGE,
        ),
    ),
    topFlags = listOf(
        FlagMetric(
            labelRes = R.string.servo_conn_status,
            activeTextRes = R.string.servo_connected,
            inactiveTextRes = R.string.servo_disconnected,
            value = { it.isConnected },
        ),
        FlagMetric(
            labelRes = R.string.servo_enable_status,
            activeTextRes = R.string.servo_enabled,
            inactiveTextRes = R.string.servo_disabled,
            value = { it.isEnabled },
        ),
    ),
    bottomFlags = listOf(
        FlagMetric(
            labelRes = R.string.servo_motion_status,
            activeTextRes = R.string.servo_moving,
            inactiveTextRes = R.string.servo_static,
            value = { it.isMoved },
        ),
    ),
)

@Composable
fun ServoScreen(viewModel: DeviceViewModel) = TelemetryPageScreen(
    viewModel = viewModel,
    page = SERVO_PAGE,
    data = { it.servo },
    history = { it.servo },
)

@LightDarkPreview
@Composable
fun ServoScreenPreview() {
    ETCUTheme {
        PagePreview(SERVO_PAGE, DevicePreviewData.SERVO)
    }
}
