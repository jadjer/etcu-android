package by.jadjer.etcu.ui.features.device.screens

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import by.jadjer.etcu.R
import by.jadjer.etcu.domain.model.system.SystemState
import by.jadjer.etcu.domain.model.telemetry.AcceleratorTelemetry
import by.jadjer.etcu.domain.model.telemetry.SystemStatusTelemetry
import by.jadjer.etcu.domain.model.telemetry.TelemetryConstants
import by.jadjer.etcu.ui.component.FlagCard
import by.jadjer.etcu.ui.component.FlagMetric
import by.jadjer.etcu.ui.component.Metric
import by.jadjer.etcu.ui.component.AppList
import by.jadjer.etcu.ui.component.MetricCard
import by.jadjer.etcu.ui.component.ScreenTitle
import by.jadjer.etcu.ui.component.StatusRow
import by.jadjer.etcu.ui.component.StatusRowPlaceholder
import by.jadjer.etcu.ui.component.history.rememberTelemetryHistoryState
import by.jadjer.etcu.ui.features.device.DeviceViewModel
import by.jadjer.etcu.ui.theme.ETCUTheme
import by.jadjer.etcu.ui.util.labelResId

private val ACCELERATOR_METRIC = Metric<AcceleratorTelemetry>(
    R.string.system_accel, Icons.Default.TwoWheeler, { it.position.toFloat() },
    unitRes = R.string.unit_raw_1000, range = TelemetryConstants.POSITION_RANGE,
)

private val THROTTLE_METRIC = Metric<SystemStatusTelemetry>(
    R.string.system_throttle_target, Icons.Default.Timeline, { it.throttlePosition.toFloat() },
    unitRes = R.string.unit_raw_1000, range = TelemetryConstants.POSITION_RANGE,
)

private val BOTTOM_FLAGS = listOf(
    FlagMetric<SystemStatusTelemetry>(
        labelRes = R.string.system_guard,
        value = { it.isGuardActive },
        icon = Icons.Default.Lock,
    ),
    FlagMetric(
        labelRes = R.string.system_brake,
        value = { it.isBrakeEnabled },
    ),
)

@Composable
fun SystemScreen(viewModel: DeviceViewModel) {
    val telemetry by viewModel.telemetry.collectAsStateWithLifecycle()
    val history by viewModel.telemetryHistory.collectAsStateWithLifecycle()

    // Экран показывает два разных типа телеметрии, поэтому и диалога истории два.
    val acceleratorHistory = rememberTelemetryHistoryState<AcceleratorTelemetry>()
    val statusHistory = rememberTelemetryHistoryState<SystemStatusTelemetry>()

    SystemScreenContent(
        statusTelemetry = telemetry.status,
        acceleratorTelemetry = telemetry.accelerator,
        isLoading = telemetry.status.systemState == SystemState.UNKNOWN,
        onAcceleratorClick = { label, unit ->
            acceleratorHistory.onValueClick(label, unit, ACCELERATOR_METRIC.range, ACCELERATOR_METRIC.value)
        },
    ) { label, unit ->
        statusHistory.onValueClick(label, unit, THROTTLE_METRIC.range, THROTTLE_METRIC.value)
    }

    acceleratorHistory.ShowDialog(
        historyProvider = { history.accelerator },
        currentTelemetryProvider = { telemetry.accelerator },
    ) { history.lastUpdate }
    statusHistory.ShowDialog(
        historyProvider = { history.status },
        currentTelemetryProvider = { telemetry.status },
    ) { history.lastUpdate }
}

@Composable
fun SystemScreenContent(
    statusTelemetry: SystemStatusTelemetry,
    acceleratorTelemetry: AcceleratorTelemetry,
    isLoading: Boolean,
    onAcceleratorClick: (String, String) -> Unit,
    onThrottleClick: (String, String) -> Unit,
) {
    AppList(spacing = 8.dp) {
        item(key = "header") {
            Spacer(Modifier.height(16.dp))
            ScreenTitle(stringResource(R.string.system_status_title))
        }

        item(key = "system_state") {
            if (isLoading) {
                StatusRowPlaceholder()
            } else {
                StatusRow(
                    label = stringResource(R.string.system_state),
                    value = stringResource(statusTelemetry.systemState.labelResId),
                    icon = Icons.Default.Info,
                )
            }
        }

        item(key = "divider_1") { HorizontalDivider() }

        item(key = "accelerator") {
            MetricCard(ACCELERATOR_METRIC, acceleratorTelemetry, isLoading, onAcceleratorClick)
        }

        item(key = "throttle") {
            MetricCard(THROTTLE_METRIC, statusTelemetry, isLoading, onThrottleClick)
        }

        item(key = "divider_2") { HorizontalDivider() }

        items(items = BOTTOM_FLAGS, key = { it.labelRes }) { flag ->
            FlagCard(flag = flag, data = statusTelemetry, isLoading = isLoading)
        }

        item(key = "bottom_padding") { Spacer(Modifier.height(16.dp)) }
    }
}

@Preview(showBackground = true)
@Composable
fun SystemScreenPreview() {
    ETCUTheme {
        SystemScreenContent(
            statusTelemetry = SystemStatusTelemetry(
                isGuardActive = false,
                isBrakeEnabled = true,
                systemState = SystemState.NORMAL,
                throttlePosition = 280,
            ),
            acceleratorTelemetry = AcceleratorTelemetry(
                hallA = 500,
                hallB = 510,
                position = 300,
            ),
            isLoading = false,
            onAcceleratorClick = { _, _ -> },
        ) { _, _ -> }
    }
}
