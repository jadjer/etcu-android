package by.jadjer.etcu.features.calibration.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import by.jadjer.etcu.core.resources.R
import by.jadjer.etcu.ui.component.PrimaryButton
import by.jadjer.etcu.ui.component.SecondaryButton
import by.jadjer.etcu.ui.theme.ETCUTheme
import by.jadjer.etcu.ui.theme.LightDarkPreview

/**
 * Нижние действия калибровки: сброс автоопределения и сохранение.
 *
 * Кнопки делят строку пополам (`weight`), а не растягиваются каждая на всю ширину:
 * действия равновесные, и вертикальная стопка из двух полноширинных кнопок читалась
 * бы как «два независимых главных действия». Вес действия при этом сохранён —
 * сброс второстепенный ([SecondaryButton]), сохранение главное ([PrimaryButton]).
 */
@Composable
internal fun CalibrationActionsSection(
    onResetClick: () -> Unit,
    onSaveClick: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        SecondaryButton(
            text = stringResource(R.string.cal_btn_reset),
            onClick = onResetClick,
            modifier = Modifier.weight(1f),
        )
        PrimaryButton(
            text = stringResource(R.string.cal_btn_save),
            onClick = onSaveClick,
            modifier = Modifier.weight(1f),
        )
    }
}

@LightDarkPreview
@Composable
private fun CalibrationActionsSectionPreview() {
    ETCUTheme {
        CalibrationActionsSection(onResetClick = {}, onSaveClick = {})
    }
}
