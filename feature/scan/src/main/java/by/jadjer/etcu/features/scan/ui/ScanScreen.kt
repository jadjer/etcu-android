package by.jadjer.etcu.features.scan.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import by.jadjer.etcu.core.resources.R
import by.jadjer.etcu.domain.model.ble.DiscoveredDevice
import by.jadjer.etcu.features.scan.ScanViewModel
import by.jadjer.etcu.ui.component.AppList
import by.jadjer.etcu.ui.component.AppScreen
import by.jadjer.etcu.ui.component.SectionHeader
import by.jadjer.etcu.ui.theme.ETCUTheme
import by.jadjer.etcu.ui.theme.LightDarkPreview
import by.jadjer.etcu.ui.util.statusText

/** Экран поиска контроллеров: точка входа для навигации. */
@Composable
fun ScanScreen(viewModel: ScanViewModel, onDemoClick: () -> Unit) {
    val discoveredDevices by viewModel.discoveredDevices.collectAsStateWithLifecycle()
    val connectionState by viewModel.connectionState.collectAsStateWithLifecycle()
    val isScanning by viewModel.isScanning.collectAsStateWithLifecycle()

    val connectionStatus = connectionState.statusText()

    val snackbarHostState = remember { SnackbarHostState() }

    // Сканирование живёт ровно столько, сколько экран на переднем плане: иначе
    // Bluetooth продолжает жужжать на других вкладках.
    DisposableEffect(Unit) {
        viewModel.startScanning()
        onDispose {
            viewModel.stopScanning()
        }
    }

    // О неудачном подключении сообщаем снекбаром: список остаётся на месте,
    // пользователю не нужно возвращаться на экран заново.
    LaunchedEffect(connectionState) {
        if (connectionState.isFailed) {
            snackbarHostState.showSnackbar(
                message = connectionStatus,
                duration = SnackbarDuration.Short,
            )
        }
    }

    ScanScreenContent(
        discoveredDevices = discoveredDevices,
        isScanning = isScanning,
        snackbarHostState = snackbarHostState,
        onRefreshClick = { viewModel.startScanning() },
        onDeviceClick = { device -> viewModel.connect(device) },
        onDemoClick = onDemoClick,
    )
}

/**
 * Содержимое экрана поиска: список найденных контроллеров и хвост с системными действиями.
 *
 * Строка устройства вынесена в [ScanDeviceItem], пустое состояние и хвост списка —
 * в `ScanSections.kt`: сам экран отвечает только за порядок секций.
 */
@Composable
fun ScanScreenContent(
    discoveredDevices: List<DiscoveredDevice>,
    isScanning: Boolean,
    snackbarHostState: SnackbarHostState,
    onRefreshClick: () -> Unit,
    onDeviceClick: (DiscoveredDevice) -> Unit,
    onDemoClick: () -> Unit,
) {
    AppScreen(
        title = stringResource(R.string.scan_title),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        actions = {
            IconButton(onClick = onRefreshClick) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = stringResource(R.string.common_refresh),
                )
            }
        },
    ) { padding ->
        AppList(modifier = Modifier.padding(padding)) {
            item(key = "header") {
                SectionHeader(stringResource(R.string.scan_controllers_detected))
            }

            if (discoveredDevices.isEmpty()) {
                item(key = "empty") { ScanEmptyState(isScanning = isScanning) }
            } else {
                items(items = discoveredDevices, key = { device -> device.macAddress }) { device ->
                    ScanDeviceItem(device) { onDeviceClick(device) }
                }
            }

            scanFooterItems(onDemoClick = onDemoClick)
        }
    }
}

@LightDarkPreview
@Composable
fun ScanScreenPreview() {
    ETCUTheme {
        ScanScreenContent(
            discoveredDevices = listOf(
                DiscoveredDevice(
                    isPaired = false,
                    name = "ETCU-New-Device",
                    macAddress = "11:22:33:44:55:66",
                    rssi = -55,
                ),
                DiscoveredDevice(
                    isPaired = false,
                    name = stringResource(R.string.unknown),
                    macAddress = "77:88:99:00:11:22",
                    rssi = -85,
                ),
            ),
            isScanning = false,
            snackbarHostState = remember { SnackbarHostState() },
            onRefreshClick = {},
            onDeviceClick = {},
        ) {}
    }
}
