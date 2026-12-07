package by.jadjer.etcu.features.device.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import by.jadjer.etcu.core.resources.R
import by.jadjer.etcu.domain.model.control.ControlConstants
import by.jadjer.etcu.ui.component.ControlRangeSlider
import by.jadjer.etcu.ui.component.SectionHeader

/** Диапазон акселератора: сырые значения датчика, которые считаются «открыт» и «закрыт». */
@Composable
internal fun AcceleratorSettingsSection(
    acceleratorMin: Int,
    acceleratorMax: Int,
    callbacks: AcceleratorCallbacks,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionHeader(stringResource(R.string.settings_accel_settings))
        ControlRangeSlider(
            label = stringResource(R.string.settings_accel_range),
            currentMin = acceleratorMin,
            currentMax = acceleratorMax,
            onRangeChange = callbacks.onRangeChange,
            valueRange = ControlConstants.MIN_VALUE..ControlConstants.MAX_VALUE,
        )
    }
}
