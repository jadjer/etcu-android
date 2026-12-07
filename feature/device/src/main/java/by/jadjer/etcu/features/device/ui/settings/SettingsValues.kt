package by.jadjer.etcu.features.device.ui.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import by.jadjer.etcu.domain.model.control.ControlData
import by.jadjer.etcu.domain.model.control.OperatingMode
import by.jadjer.etcu.domain.model.system.SystemInfo
import by.jadjer.etcu.features.device.DeviceViewModel

/**
 * Данные экрана настроек в виде состояний.
 *
 * Экран не читает значения сам, а передаёт секциям «контейнер»: каждое чтение
 * `state.value` происходит внутри конкретного элемента `LazyColumn`, поэтому при
 * очередном пакете настроек с устройства рекомпозируется только та секция, чьи
 * данные реально изменились, а не весь список.
 */
@Stable
class SettingsValues(
    val controlData: State<ControlData>,
    val systemInfo: State<SystemInfo>,
    val operatingMode: State<OperatingMode>,
)

/** Собирает [SettingsValues] один раз: подписки живут столько же, сколько экран. */
@Composable
internal fun rememberSettingsValues(viewModel: DeviceViewModel): SettingsValues {
    val controlData = viewModel.controlData.collectAsStateWithLifecycle()
    val systemInfo = viewModel.systemInfo.collectAsStateWithLifecycle()
    val operatingMode = viewModel.operatingMode.collectAsStateWithLifecycle()

    return remember(controlData, systemInfo, operatingMode) {
        SettingsValues(
            controlData = controlData,
            systemInfo = systemInfo,
            operatingMode = operatingMode,
        )
    }
}
