package by.jadjer.etcu.features.calibration.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import by.jadjer.etcu.core.resources.R
import by.jadjer.etcu.domain.model.calibration.CalibrationData
import by.jadjer.etcu.domain.model.calibration.CalibrationRange
import by.jadjer.etcu.features.calibration.CalibrationUiState
import by.jadjer.etcu.features.calibration.CalibrationViewModel
import by.jadjer.etcu.ui.component.AppScreen
import by.jadjer.etcu.ui.component.ScreenPadding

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

        CalibrationGroup(
            title = stringResource(R.string.cal_hall_a),
            currentValue = uiState.hallA,
            detectedRange = uiState.detectedHallA,
            editingRange = uiState.editingCalibration.hallA,
            onRangeChange = onHallAChange,
        )

        CalibrationGroup(
            title = stringResource(R.string.cal_hall_b),
            currentValue = uiState.hallB,
            detectedRange = uiState.detectedHallB,
            editingRange = uiState.editingCalibration.hallB,
            onRangeChange = onHallBChange,
        )

        CalibrationGroup(
            title = stringResource(R.string.cal_servo),
            currentValue = uiState.servoPosition,
            detectedRange = null,
            editingRange = uiState.editingCalibration.servo,
            onRangeChange = onServoChange,
        )

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedButton(
                onClick = onResetClick,
                modifier = Modifier.weight(1f),
            ) {
                Text(stringResource(R.string.cal_btn_reset))
            }

            Button(
                onClick = onSaveClick,
                modifier = Modifier.weight(1f),
            ) {
                Text(stringResource(R.string.cal_btn_save))
            }
        }
    }
    }
}

@Composable
private fun CalibrationGroup(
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
        Text(title, style = MaterialTheme.typography.titleMedium)

        Text(
            text = stringResource(
                R.string.cal_value_format,
                stringResource(R.string.servo_position),
                currentValue,
            ),
            style = MaterialTheme.typography.bodyLarge,
        )

        detectedRange?.let { [min, max] ->
            Text(
                text = stringResource(
                    R.string.cal_range_format,
                    stringResource(R.string.cal_detected),
                    stringResource(R.string.cal_hall_format, min, max),
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedTextField(
                value = editingRange.min.toString(),
                onValueChange = { newValue ->
                    newValue.toIntOrNull()?.let { onRangeChange(it, editingRange.max) }
                },
                label = { Text(stringResource(R.string.cal_min)) },
                modifier = Modifier.weight(1f),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
            )
            OutlinedTextField(
                value = editingRange.max.toString(),
                onValueChange = { newValue ->
                    newValue.toIntOrNull()?.let { onRangeChange(editingRange.min, it) }
                },
                label = { Text(stringResource(R.string.cal_max)) },
                modifier = Modifier.weight(1f),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
            )
        }
        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
    }
}

@Preview(showBackground = true)
@Composable
private fun CalibrationScreenPreview() {
    by.jadjer.etcu.ui.theme.ETCUTheme {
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
