package by.jadjer.etcu.features.device.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.runtime.Composable
import by.jadjer.etcu.core.resources.R
import by.jadjer.etcu.domain.model.telemetry.ECUTelemetry
import by.jadjer.etcu.domain.model.telemetry.TelemetryConstants
import by.jadjer.etcu.features.device.DeviceViewModel
import by.jadjer.etcu.ui.theme.ETCUTheme
import by.jadjer.etcu.ui.theme.LightDarkPreview

private val ECU_PAGE = TelemetryPage(
    metrics = listOf(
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
    ),
    topFlags = listOf(
        FlagMetric(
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
    ),
    bottomFlags = listOf(
        FlagMetric(
            labelRes = R.string.ecu_neutral_status,
            activeTextRes = R.string.ecu_neutral_on,
            inactiveTextRes = R.string.ecu_neutral_off,
            value = { it.isNeutral },
        ),
    ),
)

@Composable
fun EcuScreen(viewModel: DeviceViewModel) = TelemetryPageScreen(
    viewModel = viewModel,
    page = ECU_PAGE,
    data = { it.ecu },
    history = { it.ecu },
)

@LightDarkPreview
@Composable
fun EcuScreenPreview() {
    ETCUTheme {
        PagePreview(ECU_PAGE, DevicePreviewData.ECU)
    }
}
