package by.jadjer.etcu.features.pid.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import by.jadjer.etcu.core.resources.R
import by.jadjer.etcu.features.history.ui.StatusGraph
import by.jadjer.etcu.features.pid.domain.PidSessionState
import by.jadjer.etcu.ui.component.SectionHeader

/**
 * Живые параметры контура и график ошибки.
 *
 * Эти данные обновляются всегда, даже когда подбор не запущен: пользователь видит,
 * что происходит с круизом, до нажатия кнопки — иначе непонятно, стоит ли запускать.
 */
@Composable
internal fun PidLiveSection(state: PidSessionState) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionHeader(stringResource(R.string.pid_live_title))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            MetricCell(
                label = stringResource(R.string.cruise_target_speed),
                value = state.targetSpeed.toString(),
                modifier = Modifier.weight(1f),
            )
            MetricCell(
                label = stringResource(R.string.cruise_current_speed),
                value = state.currentSpeed.toString(),
                modifier = Modifier.weight(1f),
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            MetricCell(
                label = stringResource(R.string.cruise_error),
                value = "%.2f".format(state.error),
                modifier = Modifier.weight(1f),
            )
            MetricCell(
                label = stringResource(R.string.cruise_correction),
                value = "%.2f".format(state.correction),
                modifier = Modifier.weight(1f),
            )
        }

        // Диапазон не задаём: у ошибки он зависит от условий, а фиксированная шкала
        // [-1000..1000] сделала бы кривую тонкой линией на нуле.
        StatusGraph(
            history = state.errorHistory,
            selector = { record -> record.data },
            lastUpdate = state.historyVersion,
            modifier = Modifier
                .fillMaxWidth()
                .height(160.dp),
        )
    }
}

/** Пара «подпись — значение»: одинаковая типографика во всех секциях подбора. */
@Composable
internal fun MetricCell(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
        )
    }
}
