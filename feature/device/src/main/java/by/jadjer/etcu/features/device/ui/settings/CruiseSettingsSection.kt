package by.jadjer.etcu.features.device.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import by.jadjer.etcu.core.resources.R
import by.jadjer.etcu.domain.model.control.Cruise
import by.jadjer.etcu.domain.model.telemetry.TelemetryConstants
import by.jadjer.etcu.ui.component.ControlRangeSlider
import by.jadjer.etcu.ui.component.SectionHeader
import by.jadjer.etcu.ui.component.SecondaryButton
import by.jadjer.etcu.ui.component.ValueField

/**
 * Плоский снимок [Cruise] для UI.
 *
 * Домен-модели живут в модуле без Compose-плагина, поэтому для Compose они нестабильны.
 * `@Immutable`-снимок с примитивами позволяет секции пропускать рекомпозицию, когда
 * с устройства пришёл тот же набор настроек.
 */
@Immutable
internal data class CruiseUi(
    val pidP: Float,
    val pidI: Float,
    val pidD: Float,
    val rpmMin: Int,
    val rpmMax: Int,
    val speedMin: Int,
    val speedMax: Int,
    val limiterUp: Int,
    val limiterDown: Int,
)

internal fun Cruise.toUi(): CruiseUi = CruiseUi(
    pidP = pid.p,
    pidI = pid.i,
    pidD = pid.d,
    rpmMin = rpmMin,
    rpmMax = rpmMax,
    speedMin = speedMin,
    speedMax = speedMax,
    limiterUp = limiterUp,
    limiterDown = limiterDown,
)

/** Круиз-контроль: коэффициенты PID, ограничители и диапазоны RPM/скорости. */
@Composable
internal fun CruiseSettingsSection(
    cruise: CruiseUi,
    callbacks: CruiseCallbacks,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionHeader(stringResource(R.string.cruise_settings_title))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ValueField(
                value = cruise.pidP,
                label = stringResource(R.string.cruise_p),
                onValueChange = { callbacks.onPidChange(it, cruise.pidI, cruise.pidD) },
                modifier = Modifier.weight(1f),
            )
            ValueField(
                value = cruise.pidI,
                label = stringResource(R.string.cruise_i),
                onValueChange = { callbacks.onPidChange(cruise.pidP, it, cruise.pidD) },
                modifier = Modifier.weight(1f),
            )
            ValueField(
                value = cruise.pidD,
                label = stringResource(R.string.cruise_d),
                onValueChange = { callbacks.onPidChange(cruise.pidP, cruise.pidI, it) },
                modifier = Modifier.weight(1f),
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ValueField(
                value = cruise.limiterDown.toFloat(),
                label = stringResource(R.string.cruise_limiter_brake),
                onValueChange = callbacks.onLimiterDownChange,
                modifier = Modifier.weight(1f),
            )
            ValueField(
                value = cruise.limiterUp.toFloat(),
                label = stringResource(R.string.cruise_limiter_accel),
                onValueChange = callbacks.onLimiterUpChange,
                modifier = Modifier.weight(1f),
            )
        }

        ControlRangeSlider(
            label = stringResource(R.string.cruise_rpm_limit),
            currentMin = cruise.rpmMin,
            currentMax = cruise.rpmMax,
            onRangeChange = callbacks.onRpmChange,
            valueRange = TelemetryConstants.RPM_RANGE,
        )
        ControlRangeSlider(
            label = stringResource(R.string.cruise_speed_range),
            currentMin = cruise.speedMin,
            currentMax = cruise.speedMax,
            onRangeChange = callbacks.onSpeedChange,
            valueRange = TelemetryConstants.SPEED_RANGE,
        )

        // Подбор живёт на отдельном экране: здесь только вход в него, чтобы случайным
        // касанием нельзя было запустить запись коэффициентов в контроллер.
        SecondaryButton(
            text = stringResource(R.string.settings_cruise_autotune),
            onClick = callbacks.onAutoTuneClick,
        )
    }
}
