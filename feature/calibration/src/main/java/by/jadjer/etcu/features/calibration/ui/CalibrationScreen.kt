package by.jadjer.etcu.features.calibration.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import by.jadjer.etcu.core.resources.R
import by.jadjer.etcu.domain.model.calibration.CalibrationData
import by.jadjer.etcu.domain.model.calibration.CalibrationRange
import by.jadjer.etcu.features.calibration.CalibrationUiState
import by.jadjer.etcu.features.calibration.CalibrationViewModel
import by.jadjer.etcu.ui.component.AppScreen
import by.jadjer.etcu.ui.component.ScreenPadding
import by.jadjer.etcu.ui.theme.ETCUTheme
import by.jadjer.etcu.ui.theme.LightDarkPreview

/** Экран калибровки: точка входа для навигации. */
@Composable
fun CalibrationScreen(
    viewModel: CalibrationViewModel,
    onBack: () -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    CalibrationScreenContent(
        uiState = uiState,
        onBack = onBack,
        onResetClick = viewModel::resetDetection,
        onSaveClick = viewModel::saveCalibration,
        onApplyDetected = viewModel::applyDetected,
        onHallAChange = viewModel::updateHallA,
        onHallBChange = viewModel::updateHallB,
        onServoChange = viewModel::updateServo,
    )
}

/**
 * Содержимое экрана: три группы калибровки одна под другой и пара кнопок внизу.
 *
 * Группы однотипны (Hall A, Hall B, серво), поэтому экран только перечисляет их,
 * а макет живёт в [CalibrationGroupSection]. Автокалибровка — действие верхней панели:
 * она не сохраняет значения, поэтому не спорит с главной кнопкой «Сохранить».
 */
@Composable
fun CalibrationScreenContent(
    uiState: CalibrationUiState,
    onBack: () -> Unit,
    onResetClick: () -> Unit,
    onSaveClick: () -> Unit,
    onApplyDetected: () -> Unit,
    onHallAChange: (Int, Int) -> Unit,
    onHallBChange: (Int, Int) -> Unit,
    onServoChange: (Int, Int) -> Unit,
) {
    AppScreen(
        title = stringResource(R.string.cal_title),
        onBack = onBack,
        actions = {
            TextButton(onClick = onApplyDetected) {
                Text(stringResource(R.string.cal_btn_apply_auto))
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = ScreenPadding, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            CalibrationGroupSection(
                title = stringResource(R.string.cal_hall_a),
                currentValue = uiState.hallA,
                detectedRange = uiState.detectedHallA,
                editingRange = uiState.editingCalibration.hallA,
                onRangeChange = onHallAChange,
            )

            CalibrationGroupSection(
                title = stringResource(R.string.cal_hall_b),
                currentValue = uiState.hallB,
                detectedRange = uiState.detectedHallB,
                editingRange = uiState.editingCalibration.hallB,
                onRangeChange = onHallBChange,
            )

            CalibrationGroupSection(
                title = stringResource(R.string.cal_servo),
                currentValue = uiState.servoPosition,
                // У серво нет автоопределения: диапазон задаётся только руками.
                detectedRange = null,
                editingRange = uiState.editingCalibration.servo,
                onRangeChange = onServoChange,
            )

            Spacer(modifier = Modifier.height(16.dp))

            CalibrationActionsSection(
                onResetClick = onResetClick,
                onSaveClick = onSaveClick,
            )
        }
    }
}

@LightDarkPreview
@Composable
private fun CalibrationScreenPreview() {
    ETCUTheme {
        CalibrationScreenContent(
            onBack = {},
            uiState = CalibrationUiState(
                currentCalibration = CalibrationData(
                    hallA = CalibrationRange(150, 850),
                    hallB = CalibrationRange(160, 840),
                    servo = CalibrationRange(0, 1000),
                ),
                editingCalibration = CalibrationData(
                    hallA = CalibrationRange(150, 850),
                    hallB = CalibrationRange(160, 840),
                    servo = CalibrationRange(0, 1000),
                ),
                detectedHallA = CalibrationRange(145, 855),
                detectedHallB = CalibrationRange(155, 845),
                hallA = 500,
                hallB = 510,
                servoPosition = 505,
            ),
            onResetClick = {},
            onSaveClick = {},
            onApplyDetected = {},
            onHallAChange = { _, _ -> },
            onHallBChange = { _, _ -> },
        ) { _, _ -> }
    }
}
