package by.jadjer.etcu.features.pid.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import by.jadjer.etcu.core.resources.R
import by.jadjer.etcu.features.pid.domain.AdaptationReason
import by.jadjer.etcu.features.pid.domain.FreezeReason
import by.jadjer.etcu.features.pid.domain.PidSessionPhase
import by.jadjer.etcu.features.pid.domain.PidSessionState
import by.jadjer.etcu.ui.component.SectionHeader

/**
 * Фаза подбора, причина паузы и качество последнего окна.
 *
 * Причина паузы показывается отдельной строкой и только когда она есть: в норме
 * пользователь видит просто текущий шаг цикла, а не список всех предохранителей.
 */
@Composable
internal fun PidStatusSection(state: PidSessionState) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionHeader(stringResource(R.string.pid_status_title))

        Text(
            text = stringResource(state.phase.labelRes()),
            style = MaterialTheme.typography.titleMedium,
        )

        state.freezeReason?.let { reason ->
            Text(
                text = stringResource(reason.labelRes()),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
            )
        }

        state.lastReason?.let { reason ->
            Text(
                text = stringResource(reason.labelRes()),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            MetricCell(
                label = stringResource(R.string.pid_metric_steady),
                value = "%.2f".format(state.metrics.steadyStateError),
                modifier = Modifier.weight(1f),
            )
            MetricCell(
                label = stringResource(R.string.pid_metric_overshoot),
                value = "%.0f%%".format(state.metrics.overshootPercent),
                modifier = Modifier.weight(1f),
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            MetricCell(
                label = stringResource(R.string.pid_metric_oscillation),
                value = "%.2f".format(state.metrics.oscillationAmplitude),
                modifier = Modifier.weight(1f),
            )
            MetricCell(
                label = stringResource(R.string.pid_metric_iterations),
                value = state.iteration.toString(),
                modifier = Modifier.weight(1f),
            )
        }

        Text(
            text = stringResource(R.string.pid_disclaimer),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private fun PidSessionPhase.labelRes(): Int = when (this) {
    PidSessionPhase.IDLE -> R.string.pid_phase_idle
    PidSessionPhase.SENDING -> R.string.pid_phase_sending
    PidSessionPhase.AWAITING_ECHO -> R.string.pid_phase_awaiting_echo
    PidSessionPhase.COLLECTING -> R.string.pid_phase_collecting
    PidSessionPhase.TUNING -> R.string.pid_phase_tuning
    PidSessionPhase.PAUSED -> R.string.pid_phase_paused
    PidSessionPhase.SAVING -> R.string.pid_phase_saving
    PidSessionPhase.CONVERGED -> R.string.pid_phase_converged
}

private fun FreezeReason.labelRes(): Int = when (this) {
    FreezeReason.NOT_READY -> R.string.pid_freeze_not_ready
    FreezeReason.CRUISE_INACTIVE -> R.string.pid_freeze_cruise_inactive
    FreezeReason.GUARD_ACTIVE -> R.string.pid_freeze_guard
    FreezeReason.BRAKE_ENABLED -> R.string.pid_freeze_brake
    FreezeReason.ACTIVE_ERRORS -> R.string.pid_freeze_errors
    FreezeReason.SATURATED -> R.string.pid_freeze_saturated
    FreezeReason.NO_ECHO -> R.string.pid_freeze_no_echo
    FreezeReason.MANUAL_OVERRIDE -> R.string.pid_freeze_manual_override
}

private fun AdaptationReason.labelRes(): Int = when (this) {
    AdaptationReason.DAMP_OSCILLATION -> R.string.pid_reason_damp
    AdaptationReason.REDUCE_OVERSHOOT -> R.string.pid_reason_overshoot
    AdaptationReason.INTEGRAL -> R.string.pid_reason_integral
    AdaptationReason.SPEED_UP -> R.string.pid_reason_speed_up
}
