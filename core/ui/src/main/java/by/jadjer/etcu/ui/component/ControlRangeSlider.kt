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
import by.jadjer.etcu.core.resources.R
import by.jadjer.etcu.ui.theme.ETCUTheme
import kotlin.math.roundToInt

/**
 * Ползунок диапазона для настроек.
 *
 * Дискретный режим Material3 (`steps > 0`) на каждый кадр рисует по точке-тику на каждый шаг:
 * при шаге в единицу это 1000+ `drawCircle` за кадр у каждого ползунка (а у RPM — 10 000),
 * из-за чего экран настроек заметно подтормаживает при прокрутке. Поэтому ползунок непрерывный,
 * а точность задаётся округлением значений до [Int].
 *
 * Значения отдаются наружу по окончании перетаскивания: иначе каждое движение пальца уходит
 * в `ViewModel`, переписывает настройки и рекомпозирует весь экран (десятки элементов) 60 раз
 * в секунду, хотя запись в устройство всё равно дебаунсится.
 */
@Composable
fun ControlRangeSlider(
    label: String,
    currentMin: Int,
    currentMax: Int,
    onRangeChange: (Int, Int) -> Unit,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1000f,
) {
    val state = remember(valueRange) {
        RangeSliderState(
            currentMin.toFloat(),
            currentMax.toFloat(),
            0,
            valueRange,
        )
    }
    var isDragging by remember { mutableStateOf(value = false) }

    // Внешние значения (эхо с устройства) подтягиваем в бегунки, только когда пользователь их
    // не тянет, и только при реальном расхождении — лишние записи в state тоже инвалидируют кадр.
    LaunchedEffect(currentMin, currentMax, isDragging) {
        if (isDragging) return@LaunchedEffect
        val start = currentMin.toFloat()
        val end = currentMax.toFloat()
        if (state.startValue != start) state.startValue = start
        if (state.endValue != end) state.endValue = end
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
                value = state.startValue.roundToInt().toFloat(),
                label = stringResource(R.string.label_min),
                onValueChange = { newMin ->
                    state.startValue = newMin
                    onRangeChange(newMin.roundToInt(), state.endValue.roundToInt())
                },
                modifier = Modifier.weight(1f),
            )
            ValueField(
                value = state.endValue.roundToInt().toFloat(),
                label = stringResource(R.string.label_max),
                onValueChange = { newMax ->
                    state.endValue = newMax
                    onRangeChange(state.startValue.roundToInt(), newMax.roundToInt())
                },
                modifier = Modifier.weight(1f),
            )
        }

        RangeSlider(
            state = state,
            onValueChange = { range: ClosedFloatingPointRange<Float> ->
                // Бегунки ведём локально: без обратного пути через ViewModel отклик
                // на палец мгновенный, а экран не рекомпозируется на каждый кадр.
                isDragging = true
                state.startValue = range.start
                state.endValue = range.endInclusive
            },
            onValueChangeFinished = {
                isDragging = false
                onRangeChange(state.startValue.roundToInt(), state.endValue.roundToInt())
            },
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
