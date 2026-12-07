package by.jadjer.etcu.ui.features.device.screens

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.DeviceThermostat
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.LocationSearching
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import by.jadjer.etcu.R
import by.jadjer.etcu.domain.model.system.SystemState
import by.jadjer.etcu.domain.model.telemetry.ServoTelemetry
import by.jadjer.etcu.domain.model.telemetry.TelemetryConstants
import by.jadjer.etcu.ui.component.DECIMAL_FORMAT
import by.jadjer.etcu.ui.component.FlagMetric
import by.jadjer.etcu.ui.component.Metric
import by.jadjer.etcu.ui.component.TelemetryScreen
import by.jadjer.etcu.ui.features.device.DeviceViewModel
import by.jadjer.etcu.ui.theme.ETCUTheme

private val TOP_FLAGS = listOf(
    FlagMetric<ServoTelemetry>(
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
)

private val BOTTOM_FLAGS = listOf(
    FlagMetric<ServoTelemetry>(
        labelRes = R.string.servo_motion_status,
        activeTextRes = R.string.servo_moving,
        inactiveTextRes = R.string.servo_static,
        value = { it.isMoved },
    ),
)

private val METRICS = listOf(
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
)

@Composable
fun ServoScreen(viewModel: DeviceViewModel) {
    val telemetry by viewModel.telemetry.collectAsStateWithLifecycle()
    val history by viewModel.telemetryHistory.collectAsStateWithLifecycle()

    TelemetryScreen(
        data = telemetry.servo,
        history = history.servo,
        lastUpdate = history.lastUpdate,
        isLoading = telemetry.status.systemState == SystemState.UNKNOWN,
        metrics = METRICS,
        primaryMetric = METRICS.first(),
        topFlags = TOP_FLAGS,
        bottomFlags = BOTTOM_FLAGS,
    )
}

@Preview(showBackground = true)
@Composable
fun ServoScreenPreview() {
    ETCUTheme {
        TelemetryScreen(
            data = ServoTelemetry(
                isConnected = true,
                position = 512,
                current = 450,
                voltage = 12.2f,
                temperature = 38,
                isMoved = true,
            ),
            history = emptyList(),
            lastUpdate = 0L,
            isLoading = false,
            metrics = METRICS,
        primaryMetric = METRICS.first(),
            topFlags = TOP_FLAGS,
            bottomFlags = BOTTOM_FLAGS,
        )
    }
}
