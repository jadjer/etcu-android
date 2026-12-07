package by.jadjer.etcu.ui.features.device.screens

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.filled.LocationSearching
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.filled.Tune
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import by.jadjer.etcu.R
import by.jadjer.etcu.domain.model.system.SystemState
import by.jadjer.etcu.domain.model.telemetry.CruiseTelemetry
import by.jadjer.etcu.domain.model.telemetry.TelemetryConstants
import by.jadjer.etcu.ui.component.DECIMAL2_FORMAT
import by.jadjer.etcu.ui.component.FlagMetric
import by.jadjer.etcu.ui.component.Metric
import by.jadjer.etcu.ui.component.TelemetryScreen
import by.jadjer.etcu.ui.features.device.DeviceViewModel
import by.jadjer.etcu.ui.theme.ETCUTheme

private val TOP_FLAGS = listOf(
    FlagMetric<CruiseTelemetry>(
        labelRes = R.string.cruise_status_title,
        activeTextRes = R.string.cruise_enabled,
        inactiveTextRes = R.string.cruise_disabled,
        value = { it.isEnabled },
    ),
    FlagMetric(
        labelRes = R.string.cruise_activated,
        activeTextRes = R.string.cruise_activated,
        inactiveTextRes = R.string.cruise_inactive,
        value = { it.isActivated },
    ),
)

private val METRICS = listOf(
    Metric<CruiseTelemetry>(
        R.string.cruise_target_speed, Icons.Default.Speed, { it.targetSpeed.toFloat() },
        unitRes = R.string.unit_kmh, range = TelemetryConstants.SPEED_RANGE,
    ),
    Metric(
        R.string.cruise_current_speed, Icons.Default.Speed, { it.currentSpeed.toFloat() },
        unitRes = R.string.unit_kmh, range = TelemetryConstants.SPEED_RANGE,
    ),
    Metric(
        R.string.cruise_error, Icons.Default.Tune, { it.error },
        range = TelemetryConstants.CRUISE_ERROR_RANGE, format = DECIMAL2_FORMAT,
    ),
    Metric(
        R.string.cruise_correction, Icons.AutoMirrored.Filled.ShowChart, { it.correction },
        range = TelemetryConstants.CRUISE_ERROR_RANGE, format = DECIMAL2_FORMAT,
    ),
    Metric(
        R.string.cruise_base_pos, Icons.Default.LocationSearching, { it.basePosition.toFloat() },
        unitRes = R.string.unit_raw_1000, range = TelemetryConstants.POSITION_RANGE,
    ),
    Metric(
        R.string.cruise_current_pos, Icons.Default.Timeline, { it.currentPosition.toFloat() },
        unitRes = R.string.unit_raw_1000, range = TelemetryConstants.POSITION_RANGE,
    ),
)

@Composable
fun CruiseScreen(viewModel: DeviceViewModel) {
    val telemetry by viewModel.telemetry.collectAsStateWithLifecycle()
    val history by viewModel.telemetryHistory.collectAsStateWithLifecycle()

    TelemetryScreen(
        data = telemetry.cruise,
        history = history.cruise,
        lastUpdate = history.lastUpdate,
        isLoading = telemetry.status.systemState == SystemState.UNKNOWN,
        metrics = METRICS,
        primaryMetric = METRICS.first(),
        topFlags = TOP_FLAGS,
    )
}

@Preview(showBackground = true)
@Composable
fun CruiseScreenPreview() {
    ETCUTheme {
        TelemetryScreen(
            data = CruiseTelemetry(
                isEnabled = true,
                isActivated = true,
                error = 1.5f,
                correction = 10.0f,
                targetSpeed = 60,
                currentSpeed = 58,
                basePosition = 285,
                currentPosition = 310,
            ),
            history = emptyList(),
            lastUpdate = 0L,
            isLoading = false,
            metrics = METRICS,
        primaryMetric = METRICS.first(),
            topFlags = TOP_FLAGS,
        )
    }
}
