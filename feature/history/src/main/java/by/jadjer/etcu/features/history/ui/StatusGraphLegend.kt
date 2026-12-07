package by.jadjer.etcu.features.history.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import by.jadjer.etcu.core.resources.R
import by.jadjer.etcu.ui.theme.ETCUTheme
import by.jadjer.etcu.ui.theme.LightDarkPreview
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Название показателя и время начала сессии — шапка диалога истории. */
@Composable
internal fun StatusGraphHeader(title: String, startTime: Long) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
    )

    // Время сессии нужно не всегда: в превью и в тестах истории ещё нет.
    val sessionStart = rememberSessionStart(startTime)
    if (sessionStart != null) {
        Text(
            text = stringResource(R.string.telemetry_session_started, sessionStart),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/**
 * Легенда графика: минимум, текущее значение и максимум за сессию.
 *
 * Величины стоят в один ряд «край — центр — край», повторяя саму кривую: так видно,
 * где текущее значение относительно накопленного коридора. Текущее значение крупнее
 * остальных — это то, за чем пользователь открыл диалог.
 */
@Composable
internal fun StatusGraphStats(
    minValue: Float,
    value: String,
    unit: String,
    maxValue: Float,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StatColumn(
            label = stringResource(R.string.label_min),
            value = minValue.decimal(),
        )

        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
            )
            if (unit.isNotEmpty()) {
                Text(
                    text = stringResource(R.string.unit_format, unit),
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(bottom = 4.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        StatColumn(
            label = stringResource(R.string.label_max),
            value = maxValue.decimal(),
        )
    }
}

/** Подпись и значение границы коридора: приглушены, чтобы не спорить с текущим. */
@Composable
private fun StatColumn(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

/** Время начала сессии в формате `ЧЧ:ММ:СС`; `null` — истории ещё нет. */
@Composable
private fun rememberSessionStart(startTime: Long): String? {
    val timeFormat = remember { SimpleDateFormat("HH:mm:ss", Locale.getDefault()) }
    return remember(startTime) {
        if (startTime > 0) timeFormat.format(Date(startTime)) else null
    }
}

/** Один знак после запятой: точности датчиков хватает, а ширина строки не скачет. */
private fun Float.decimal(): String = "%.1f".format(this)

@LightDarkPreview
@Composable
private fun StatusGraphLegendPreview() {
    ETCUTheme {
        Column {
            StatusGraphHeader(title = "Engine RPM", startTime = 0L)
            StatusGraphStats(
                minValue = 800f,
                value = "2500",
                unit = "RPM",
                maxValue = 4100f,
            )
        }
    }
}
