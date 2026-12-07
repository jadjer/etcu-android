package by.jadjer.etcu.ui.features.scan

import android.content.Intent
import android.content.res.Configuration
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import by.jadjer.etcu.R
import by.jadjer.etcu.domain.model.ble.DiscoveredDevice
import by.jadjer.etcu.ui.component.AppList
import by.jadjer.etcu.ui.component.AppScreen
import by.jadjer.etcu.ui.component.PrimaryButton
import by.jadjer.etcu.ui.component.SectionHeader
import by.jadjer.etcu.ui.component.TelemetryRowCard
import by.jadjer.etcu.ui.features.main.statusText
import by.jadjer.etcu.ui.theme.ETCUTheme

@Composable
fun ScanScreen(viewModel: ScanViewModel, onDemoClick: () -> Unit) {
    val discoveredDevices by viewModel.discoveredDevices.collectAsStateWithLifecycle()
    val connectionState by viewModel.connectionState.collectAsStateWithLifecycle()
    val isScanning by viewModel.isScanning.collectAsStateWithLifecycle()

    val connectionStatus = connectionState.statusText()

    val snackbarHostState = remember { SnackbarHostState() }

    DisposableEffect(Unit) {
        viewModel.startScanning()
        onDispose {
            viewModel.stopScanning()
        }
    }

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

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ScanScreenContent(
    discoveredDevices: List<DiscoveredDevice>,
    isScanning: Boolean,
    snackbarHostState: SnackbarHostState,
    onRefreshClick: () -> Unit,
    onDeviceClick: (DiscoveredDevice) -> Unit,
    onDemoClick: () -> Unit,
) {
    val context = LocalContext.current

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
                item(key = "empty") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 96.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (isScanning) {
                            LoadingIndicator(modifier = Modifier.size(28.dp))
                        } else {
                            Text(
                                text = stringResource(R.string.scan_not_found),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            } else {
                items(items = discoveredDevices, key = { device -> device.macAddress }) { device ->
                    DeviceItem(device) { onDeviceClick(device) }
                }
            }

            item(key = "demo_mode") {
                TextButton(
                    onClick = onDemoClick,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(stringResource(R.string.demo_mode_enter))
                }
            }

            item(key = "bluetooth_settings") {
                PrimaryButton(
                    text = stringResource(R.string.btn_bluetooth_settings),
                    onClick = {
                        context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
                    },
                )
            }

            item(key = "bottom_padding") { Spacer(Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun DeviceItem(device: DiscoveredDevice, onClick: () -> Unit) {
    val deviceName = device.name.ifEmpty { stringResource(R.string.unknown) }

    TelemetryRowCard(onClick = onClick) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f),
        ) {
            Icon(
                imageVector = Icons.Default.Bluetooth,
                contentDescription = null,
                modifier = Modifier.size(22.dp),
                tint = MaterialTheme.colorScheme.primary,
            )

            Spacer(Modifier.width(12.dp))

            Column {
                Text(
                    text = deviceName,
                    style = MaterialTheme.typography.bodyLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = device.macAddress,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        if (device.rssi != 0) {
            Column(
                horizontalAlignment = Alignment.End,
                modifier = Modifier.padding(start = 8.dp),
            ) {
                SignalIcon(rssi = device.rssi)
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.scan_signal_info, device.rssi),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun SignalIcon(rssi: Int) {
    val color = when {
        rssi > -60 -> Color(0xFF4CAF50) // Green
        rssi > -70 -> Color(0xFF8BC34A) // Light Green
        rssi > -80 -> Color(0xFFFFC107) // Yellow
        else -> Color(0xFFF44336) // Red
    }

    Box(
        modifier = Modifier
            .size(12.dp)
            .background(color, shape = CircleShape),
    )
}

@Preview(name = "Light", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_NO)
@Preview(name = "Dark", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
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
