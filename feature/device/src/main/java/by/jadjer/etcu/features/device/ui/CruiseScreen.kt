package by.jadjer.etcu.features.device.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.filled.LocationSearching
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.filled.Tune
import androidx.compose.runtime.Composable
import by.jadjer.etcu.core.resources.R
import by.jadjer.etcu.domain.model.telemetry.CruiseTelemetry
import by.jadjer.etcu.domain.model.telemetry.TelemetryConstants
import by.jadjer.etcu.features.device.DeviceViewModel
import by.jadjer.etcu.ui.theme.ETCUTheme
import by.jadjer.etcu.ui.theme.LightDarkPreview

private val CRUISE_PAGE = TelemetryPage(
    metrics = listOf(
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
    ),
    topFlags = listOf(
        FlagMetric(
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
    ),
)

@Composable
fun CruiseScreen(viewModel: DeviceViewModel) = TelemetryPageScreen(
    viewModel = viewModel,
    page = CRUISE_PAGE,
    data = { it.cruise },
    history = { it.cruise },
)

@LightDarkPreview
@Composable
fun CruiseScreenPreview() {
    ETCUTheme {
        PagePreview(CRUISE_PAGE, DevicePreviewData.CRUISE)
    }
}
