package by.jadjer.etcu.features.device.ui.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import by.jadjer.etcu.domain.model.control.OperatingMode
import by.jadjer.etcu.features.device.DeviceViewModel

/*
 * Колбэки сгруппированы по вкладкам, а не свалены в один объект на весь экран:
 * каждая секция получает только те действия, которые ей нужны, и не знает
 * о чужих настройках. Все классы `@Immutable` — Compose пропускает секции,
 * параметры которых не изменились.
 */

/** Вкладка «Акселератор». */
@Immutable
class AcceleratorCallbacks(
    val onRangeChange: (Int, Int) -> Unit,
)

/** Вкладка «Серво». */
@Immutable
class ServoCallbacks(
    val onModeChange: (OperatingMode) -> Unit,
    val onRangeChange: (Int, Int) -> Unit,
)

/** Вкладка «Круиз». */
@Immutable
class CruiseCallbacks(
    val onPidChange: (Float, Float, Float) -> Unit,
    val onRpmChange: (Int, Int) -> Unit,
    val onSpeedChange: (Int, Int) -> Unit,
    val onLimiterUpChange: (Float) -> Unit,
    val onLimiterDownChange: (Float) -> Unit,
    val onAutoTuneClick: () -> Unit,
)

/** Вкладка «Устройство»: действия с подключённым контроллером. */
@Immutable
class DeviceCallbacks(
    val onCalibrateClick: () -> Unit,
    val onForgetClick: () -> Unit,
    val onOtaClick: () -> Unit,
)

/** Контейнер колбэков экрана настроек. */
@Stable
class SettingsCallbacks(
    val accelerator: AcceleratorCallbacks,
    val servo: ServoCallbacks,
    val cruise: CruiseCallbacks,
    val device: DeviceCallbacks,
)

/**
 * Собирает [SettingsCallbacks] один раз на `ViewModel`.
 *
 * Навигационные колбэки приходят сверху и могут быть новыми лямбдами на каждую
 * рекомпозицию, поэтому они обёрнуты в [rememberUpdatedState]: объекты колбэков
 * остаются теми же, а вызов идёт в актуальный обработчик.
 */
@Composable
internal fun rememberSettingsCallbacks(
    viewModel: DeviceViewModel,
    onOtaClick: () -> Unit,
    onCalibrateClick: () -> Unit,
    onPidTuningClick: () -> Unit,
): SettingsCallbacks {
    val currentOtaClick by rememberUpdatedState(onOtaClick)
    val currentCalibrateClick by rememberUpdatedState(onCalibrateClick)
    val currentPidTuningClick by rememberUpdatedState(onPidTuningClick)

    return remember(viewModel) {
        SettingsCallbacks(
            accelerator = AcceleratorCallbacks(onRangeChange = viewModel::updateAccRange),
            servo = ServoCallbacks(
                onModeChange = viewModel::updateOperatingMode,
                onRangeChange = viewModel::updateServoRange,
            ),
            cruise = CruiseCallbacks(
                onPidChange = viewModel::updateCruisePID,
                onRpmChange = viewModel::updateCruiseRPMRange,
                onSpeedChange = viewModel::updateCruiseSpeedRange,
                onLimiterUpChange = { value -> viewModel.updateCruiseLimiterUp(value.toInt()) },
                onLimiterDownChange = { value -> viewModel.updateCruiseLimiterDown(value.toInt()) },
                onAutoTuneClick = { currentPidTuningClick() },
            ),
            device = DeviceCallbacks(
                onCalibrateClick = { currentCalibrateClick() },
                onForgetClick = viewModel::forgetDevice,
                onOtaClick = { currentOtaClick() },
            ),
        )
    }
}

/** Заглушки для превью. */
internal val PreviewSettingsCallbacks = SettingsCallbacks(
    accelerator = AcceleratorCallbacks(onRangeChange = { _, _ -> }),
    servo = ServoCallbacks(onModeChange = {}, onRangeChange = { _, _ -> }),
    cruise = CruiseCallbacks(
        onPidChange = { _, _, _ -> },
        onRpmChange = { _, _ -> },
        onSpeedChange = { _, _ -> },
        onLimiterUpChange = {},
        onLimiterDownChange = {},
        onAutoTuneClick = {},
    ),
    device = DeviceCallbacks(onCalibrateClick = {}, onForgetClick = {}, onOtaClick = {}),
)
