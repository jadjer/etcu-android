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
import by.jadjer.etcu.features.pid.domain.PidSessionState
import by.jadjer.etcu.ui.component.SectionHeader

/**
 * Текущие коэффициенты и исходные, от которых начался подбор.
 *
 * Поля только для чтения: правка руками идёт через настройки круиза, и подбор
 * распознаёт её как «пользователь главнее» и останавливается.
 */
@Composable
internal fun PidGainsSection(state: PidSessionState) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionHeader(stringResource(R.string.pid_gains_title))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            MetricCell(
                label = stringResource(R.string.cruise_p),
                value = "%.2f".format(state.current.p),
                modifier = Modifier.weight(1f),
            )
            MetricCell(
                label = stringResource(R.string.cruise_i),
                value = "%.2f".format(state.current.i),
                modifier = Modifier.weight(1f),
            )
            MetricCell(
                label = stringResource(R.string.cruise_d),
                value = "%.2f".format(state.current.d),
                modifier = Modifier.weight(1f),
            )
        }

        Text(
            text = stringResource(
                R.string.pid_gains_baseline,
                state.baseline.p,
                state.baseline.i,
                state.baseline.d,
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
