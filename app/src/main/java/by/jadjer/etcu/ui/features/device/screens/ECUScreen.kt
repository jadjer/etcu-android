package by.jadjer.etcu.ui.features.device.screens

import android.content.res.Configuration
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import by.jadjer.etcu.R
import by.jadjer.etcu.domain.model.system.SystemState
import by.jadjer.etcu.domain.model.telemetry.ECUTelemetry
import by.jadjer.etcu.domain.model.telemetry.TelemetryConstants
import by.jadjer.etcu.ui.component.DECIMAL_FORMAT
import by.jadjer.etcu.ui.component.FlagMetric
import by.jadjer.etcu.ui.component.Metric
import by.jadjer.etcu.ui.component.TelemetryScreen
import by.jadjer.etcu.ui.features.device.DeviceViewModel
import by.jadjer.etcu.ui.theme.ETCUTheme

private val TOP_FLAGS = listOf(
    FlagMetric<ECUTelemetry>(
        labelRes = R.string.ecu_conn_status,
        activeTextRes = R.string.ecu_connected,
        inactiveTextRes = R.string.ecu_disconnected,
        value = { it.isConnected },
    ),
    FlagMetric(
        labelRes = R.string.ecu_engine_status,
        activeTextRes = R.string.ecu_engine_started,
        inactiveTextRes = R.string.ecu_engine_stopped,
        value = { it.isStarted },
    ),
)

private val BOTTOM_FLAGS = listOf(
    FlagMetric<ECUTelemetry>(
        labelRes = R.string.ecu_neutral_status,
        activeTextRes = R.string.ecu_neutral_on,
        inactiveTextRes = R.string.ecu_neutral_off,
        value = { it.isNeutral },
    ),
)

private val METRICS = listOf(
    Metric<ECUTelemetry>(
        R.string.ecu_rpm, Icons.Default.Timer, { it.rpm.toFloat() },
        unitRes = R.string.unit_rpm, range = TelemetryConstants.RPM_RANGE,
    ),
    Metric(
        R.string.ecu_speed, Icons.Default.Speed, { it.speed.toFloat() },
        unitRes = R.string.unit_kmh, range = TelemetryConstants.SPEED_RANGE,
    ),
    Metric(
        R.string.ecu_tps, Icons.Default.TwoWheeler, { it.tps.toFloat() },
        unitRes = R.string.unit_raw_1000, range = TelemetryConstants.TPS_RANGE,
    ),
    Metric(
        R.string.ecu_battery, Icons.Default.FlashOn, { it.battery },
        unitRes = R.string.unit_v, range = TelemetryConstants.VOLTAGE_RANGE,
        format = DECIMAL_FORMAT,
    ),
    Metric(
        R.string.ecu_map, Icons.Default.Cloud, { it.map.toFloat() },
        unitRes = R.string.unit_kpa, range = TelemetryConstants.MAP_RANGE,
    ),
    Metric(
        R.string.ecu_air_temp, Icons.Default.Thermostat, { it.airTemp.toFloat() },
        unitRes = R.string.unit_celsius, range = TelemetryConstants.TEMPERATURE_RANGE,
    ),
    Metric(
        R.string.ecu_coolant_temp, Icons.Default.Thermostat, { it.coolantTemp.toFloat() },
        unitRes = R.string.unit_celsius, range = TelemetryConstants.TEMPERATURE_RANGE,
    ),
)

@Composable
fun EcuScreen(viewModel: DeviceViewModel) {
    val telemetry by viewModel.telemetry.collectAsStateWithLifecycle()
    val history by viewModel.telemetryHistory.collectAsStateWithLifecycle()

    TelemetryScreen(
        data = telemetry.ecu,
        history = history.ecu,
        lastUpdate = history.lastUpdate,
        isLoading = telemetry.status.systemState == SystemState.UNKNOWN,
        metrics = METRICS,
        primaryMetric = METRICS.first(),
        topFlags = TOP_FLAGS,
        bottomFlags = BOTTOM_FLAGS,
    )
}

@Preview(name = "Light", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_NO)
@Preview(name = "Dark", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
fun EcuScreenPreview() {
    ETCUTheme {
        TelemetryScreen(
            data = ECUTelemetry(
                isConnected = true,
                isStarted = true,
                isNeutral = false,
                rpm = 2500,
                battery = 13.0f,
                speed = 60,
                map = 56,
                tps = 150,
                airTemp = 30,
                coolantTemp = 78,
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
