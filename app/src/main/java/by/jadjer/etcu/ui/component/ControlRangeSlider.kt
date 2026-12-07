package by.jadjer.etcu.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.RangeSliderState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import by.jadjer.etcu.R
import by.jadjer.etcu.ui.theme.ETCUTheme
import kotlin.math.roundToInt

@Composable
fun ControlRangeSlider(
    label: String,
    currentMin: Int,
    currentMax: Int,
    onRangeChange: (Int, Int) -> Unit,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1000f,
    steps: Int = 0,
) {
    // Состояние слайдера живёт здесь: пока пользователь тянет ползунки, внешние
    // значения с устройства не должны дёргать бегунки.
    val state = remember(steps, valueRange) {
        RangeSliderState(
            currentMin.toFloat(),
            currentMax.toFloat(),
            steps,
            valueRange,
        )
    }
    var isDragging by remember { mutableStateOf(value = false) }

    LaunchedEffect(currentMin, currentMax, isDragging) {
        if (!isDragging) {
            state.startValue = currentMin.toFloat()
            state.endValue = currentMax.toFloat()
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.padding(bottom = 8.dp),
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ValueField(
                value = currentMin.toFloat(),
                label = stringResource(R.string.label_min),
                onValueChange = { onRangeChange(it.toInt(), currentMax) },
                modifier = Modifier.weight(1f),
            )
            ValueField(
                value = currentMax.toFloat(),
                label = stringResource(R.string.label_max),
                onValueChange = { onRangeChange(currentMin, it.toInt()) },
                modifier = Modifier.weight(1f),
            )
        }

        RangeSlider(
            state = state,
            onValueChange = { range: ClosedFloatingPointRange<Float> ->
                isDragging = true
                onRangeChange(range.start.roundToInt(), range.endInclusive.roundToInt())
            },
            onValueChangeFinished = { isDragging = false },
            modifier = Modifier.padding(horizontal = 4.dp),
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun ControlRangeSliderPreview() {
    ETCUTheme {
        ControlRangeSlider(
            label = "Range",
            currentMin = 200,
            currentMax = 800,
            onRangeChange = { _, _ -> },
        )
    }
}
