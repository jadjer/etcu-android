package by.jadjer.etcu.features.device.ui.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import by.jadjer.etcu.core.resources.R
import by.jadjer.etcu.domain.model.control.OperatingMode
import by.jadjer.etcu.features.device.DeviceViewModel
import by.jadjer.etcu.features.device.ui.DevicePreviewData
import by.jadjer.etcu.ui.component.AppList
import by.jadjer.etcu.ui.theme.ETCUTheme
import by.jadjer.etcu.ui.theme.LightDarkPreview

/** Вкладки настроек: одна группа настроек — одна вкладка. */
private enum class SettingsTab(@StringRes val labelRes: Int) {
    DEVICE(R.string.settings_tab_device),
    ACCELERATOR(R.string.settings_tab_accel),
    SERVO(R.string.settings_tab_servo),
    CRUISE(R.string.settings_tab_cruise),
}

/**
 * Настройки устройства, разложенные по вкладкам.
 *
 * Вкладки вместо одного длинного списка: до нужной группы один тап вместо прокрутки
 * через весь экран, а каждая вкладка — короткий список из одной-двух секций.
 */
@Composable
fun SettingsScreen(
    viewModel: DeviceViewModel,
    onOtaClick: () -> Unit,
    onCalibrateClick: () -> Unit,
    onPidTuningClick: () -> Unit,
) {
    SettingsScreenContent(
        values = rememberSettingsValues(viewModel),
        callbacks = rememberSettingsCallbacks(
            viewModel = viewModel,
            onOtaClick = onOtaClick,
            onCalibrateClick = onCalibrateClick,
            onPidTuningClick = onPidTuningClick,
        ),
    )
}

@Composable
fun SettingsScreenContent(
    values: SettingsValues,
    callbacks: SettingsCallbacks,
) {
    var selectedTab by rememberSaveable { mutableStateOf(SettingsTab.DEVICE) }

    // Свой LazyListState на каждую вкладку: при переключении туда-обратно
    // позиция прокрутки не сбрасывается.
    val listStates = remember { SettingsTab.entries.associateWith { LazyListState() } }

    Column(modifier = Modifier.fillMaxSize()) {
        // Прокручиваемая полоса вкладок: подписи берут ширину по тексту и не обрезаются
        // даже на узких экранах ("Акселератор" на 360 dp не влезал в фиксированные вкладки).
        PrimaryScrollableTabRow(
            selectedTabIndex = selectedTab.ordinal,
            edgePadding = 0.dp,
        ) {
            SettingsTab.entries.forEach { tab ->
                Tab(
                    selected = tab == selectedTab,
                    onClick = { selectedTab = tab },
                    text = {
                        Text(
                            text = stringResource(tab.labelRes),
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                        )
                    },
                )
            }
        }

        SettingsTabContent(
            tab = selectedTab,
            listState = listStates.getValue(selectedTab),
            values = values,
            callbacks = callbacks,
        )
    }
}

@Composable
private fun SettingsTabContent(
    tab: SettingsTab,
    listState: LazyListState,
    values: SettingsValues,
    callbacks: SettingsCallbacks,
) {
    AppList(spacing = 16.dp, state = listState) {
        when (tab) {
            SettingsTab.DEVICE -> {
                item(key = "device_info", contentType = CONTENT_DEVICE_INFO) {
                    val (buildDate, boardVersion, firmwareVersion) = values.systemInfo.value
                    Spacer(Modifier.height(16.dp))
                    DeviceInfoSection(
                        boardVersion = boardVersion,
                        buildDate = buildDate,
                        firmwareVersion = firmwareVersion,
                    )
                }
                item(key = "device_actions", contentType = CONTENT_ACTIONS) {
                    DeviceActionsSection(callbacks = callbacks.device)
                }
            }

            SettingsTab.ACCELERATOR -> item(key = "accel_settings") {
                val controlData = values.controlData.value
                AcceleratorSettingsSection(
                    acceleratorMin = controlData.acceleratorMin,
                    acceleratorMax = controlData.acceleratorMax,
                    callbacks = callbacks.accelerator,
                )
            }

            SettingsTab.SERVO -> item(key = "servo_settings") {
                val controlData = values.controlData.value
                ServoSettingsSection(
                    servoMin = controlData.servoMin,
                    servoMax = controlData.servoMax,
                    operatingMode = values.operatingMode.value,
                    callbacks = callbacks.servo,
                )
            }

            SettingsTab.CRUISE -> item(key = "cruise_settings") {
                CruiseSettingsSection(
                    cruise = values.controlData.value.cruise.toUi(),
                    callbacks = callbacks.cruise,
                )
            }
        }

        item(key = "bottom_padding") { Spacer(Modifier.height(16.dp)) }
    }
}

private const val CONTENT_DEVICE_INFO = "device_info"
private const val CONTENT_ACTIONS = "actions"

@LightDarkPreview
@Composable
fun SettingsScreenPreview() {
    ETCUTheme {
        SettingsScreenContent(
            values = SettingsValues(
                controlData = remember { mutableStateOf(DevicePreviewData.CONTROL) },
                systemInfo = remember { mutableStateOf(DevicePreviewData.SYSTEM_INFO) },
                operatingMode = remember { mutableStateOf(OperatingMode.NORMAL) },
            ),
            callbacks = PreviewSettingsCallbacks,
        )
    }
}
