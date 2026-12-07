package by.jadjer.etcu.features.calibration.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import by.jadjer.etcu.core.resources.R
import by.jadjer.etcu.domain.model.calibration.CalibrationRange
import by.jadjer.etcu.ui.component.SectionHeader
import by.jadjer.etcu.ui.theme.ETCUTheme
import by.jadjer.etcu.ui.theme.LightDarkPreview

/**
 * Одна настраиваемая группа калибровки: заголовок, текущее значение, найденный
 * автокалибровкой диапазон и поля ручного ввода границ.
 *
 * Группа собрана в один компонент, потому что Hall A, Hall B и серво отличаются только
 * подписями и наличием авто-диапазона: правки макета не нужно повторять трижды.
 */
@Composable
internal fun CalibrationGroupSection(
    title: String,
    currentValue: Int,
    detectedRange: CalibrationRange?,
    editingRange: CalibrationRange,
    onRangeChange: (Int, Int) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        SectionHeader(title)

        Text(
            text = stringResource(
                R.string.cal_value_format,
                stringResource(R.string.servo_position),
                currentValue,
            ),
            style = MaterialTheme.typography.bodyLarge,
        )

        // Диапазон показывается, только если автокалибровка реально что-то нашла.
        detectedRange?.let { detected ->
            Text(
                text = stringResource(
                    R.string.cal_range_format,
                    stringResource(R.string.cal_detected),
                    stringResource(R.string.cal_hall_format, detected.min, detected.max),
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            CalibrationValueField(
                value = editingRange.min,
                label = stringResource(R.string.cal_min),
                modifier = Modifier.weight(1f),
                onValueChange = { onRangeChange(it, editingRange.max) },
            )
            CalibrationValueField(
                value = editingRange.max,
                label = stringResource(R.string.cal_max),
                modifier = Modifier.weight(1f),
                onValueChange = { onRangeChange(editingRange.min, it) },
            )
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
    }
}

/**
 * Числовое поле границы.
 *
 * Нечисловой ввод не применяется вовсе: прошивка не примет мусор, а пользователь
 * не увидит внезапного «0» вместо введённого значения.
 */
@Composable
private fun CalibrationValueField(
    value: Int,
    label: String,
    modifier: Modifier = Modifier,
    onValueChange: (Int) -> Unit,
) {
    OutlinedTextField(
        value = value.toString(),
        onValueChange = { newValue -> newValue.toIntOrNull()?.let(onValueChange) },
        label = { Text(label) },
        modifier = modifier,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
    )
}

@LightDarkPreview
@Composable
private fun CalibrationGroupSectionPreview() {
    ETCUTheme {
        CalibrationGroupSection(
            title = "Hall A",
            currentValue = 500,
            detectedRange = CalibrationRange(145, 855),
            editingRange = CalibrationRange(150, 850),
            onRangeChange = { _, _ -> },
        )
    }
}
