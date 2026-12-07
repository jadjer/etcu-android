package by.jadjer.etcu.features.pid.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import by.jadjer.etcu.core.resources.R
import by.jadjer.etcu.features.pid.domain.PidSessionState
import by.jadjer.etcu.ui.component.SectionHeader
import by.jadjer.etcu.ui.component.SecondaryButton
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Сохранённые оптимальные коэффициенты и способы их вернуть.
 *
 * Автоприменения нет: настройки с диска попадают на устройство только по нажатию —
 * после перезапуска приложения никто не должен молча переписать коэффициенты машины.
 */
@Composable
internal fun PidSavedSection(state: PidSessionState, callbacks: PidCallbacks) {
    val optimal = state.optimal

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionHeader(stringResource(R.string.pid_saved_title))

        if (optimal == null) {
            Text(
                text = stringResource(R.string.pid_saved_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                MetricCell(
                    label = stringResource(R.string.cruise_p),
                    value = "%.2f".format(optimal.pid.p),
                    modifier = Modifier.weight(1f),
                )
                MetricCell(
                    label = stringResource(R.string.cruise_i),
                    value = "%.2f".format(optimal.pid.i),
                    modifier = Modifier.weight(1f),
                )
                MetricCell(
                    label = stringResource(R.string.cruise_d),
                    value = "%.2f".format(optimal.pid.d),
                    modifier = Modifier.weight(1f),
                )
            }

            val formattedAt = remember(optimal.savedAtMs) { optimal.savedAtMs.formatTime() }
            // Оценки может не быть (коэффициенты сохранены вручную) — тогда показываем
            // только время, без качества.
            val score = optimal.score?.takeIf { it.isFinite() }

            Text(
                text = if (score == null) {
                    stringResource(R.string.pid_saved_time, formattedAt)
                } else {
                    stringResource(R.string.pid_saved_details, formattedAt, score)
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        SecondaryButton(
            text = stringResource(R.string.pid_btn_apply_optimal),
            onClick = callbacks.onApplyOptimal,
            enabled = optimal != null,
        )

        SecondaryButton(
            text = stringResource(R.string.pid_btn_apply_baseline),
            onClick = callbacks.onApplyBaseline,
        )
    }
}

private fun Long.formatTime(): String =
    SimpleDateFormat("dd.MM HH:mm", Locale.getDefault()).format(Date(this))
