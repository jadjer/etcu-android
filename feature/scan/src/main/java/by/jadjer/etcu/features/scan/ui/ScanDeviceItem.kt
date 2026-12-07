package by.jadjer.etcu.features.scan.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import by.jadjer.etcu.core.resources.R
import by.jadjer.etcu.domain.model.ble.DiscoveredDevice
import by.jadjer.etcu.ui.component.TelemetryRowCard
import by.jadjer.etcu.ui.theme.ETCUTheme
import by.jadjer.etcu.ui.theme.LightDarkPreview
import by.jadjer.etcu.ui.theme.signalColor

/** Диаметр точки уровня сигнала: мельче — не читается на бегу. */
private val SIGNAL_DOT_SIZE = 12.dp

/**
 * Найденный контроллер в списке: имя, MAC-адрес и сила сигнала.
 *
 * Строка — обычная карточка списка ([TelemetryRowCard]), поэтому в списке устройств
 * ритм и нажатие такие же, как в списках показателей приложения.
 */
@Composable
internal fun ScanDeviceItem(device: DiscoveredDevice, onClick: () -> Unit) {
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

        // RSSI == 0 — устройство ещё не отдало уровень сигнала, показывать нечего.
        if (device.rssi != 0) {
            Column(
                horizontalAlignment = Alignment.End,
                modifier = Modifier.padding(start = 8.dp),
            ) {
                SignalDot(rssi = device.rssi)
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

/** Точка-индикатор силы сигнала; цвет берётся из общей шкалы [signalColor]. */
@Composable
private fun SignalDot(rssi: Int) {
    Box(
        modifier = Modifier
            .size(SIGNAL_DOT_SIZE)
            .background(signalColor(rssi), shape = CircleShape),
    )
}

@LightDarkPreview
@Composable
private fun ScanDeviceItemPreview() {
    ETCUTheme {
        Column {
            ScanDeviceItem(
                device = DiscoveredDevice(
                    isPaired = false,
                    name = "ETCU-New-Device",
                    macAddress = "11:22:33:44:55:66",
                    rssi = -55,
                ),
                onClick = {},
            )
            ScanDeviceItem(
                device = DiscoveredDevice(
                    isPaired = false,
                    name = "",
                    macAddress = "77:88:99:00:11:22",
                    rssi = -85,
                ),
                onClick = {},
            )
        }
    }
}
