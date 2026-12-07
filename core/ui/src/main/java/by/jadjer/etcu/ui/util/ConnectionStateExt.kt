package by.jadjer.etcu.ui.util

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import by.jadjer.etcu.core.resources.R
import by.jadjer.etcu.domain.model.ble.ConnectionState
import by.jadjer.etcu.domain.model.ble.ConnectionState.Handshake.Step

/** Эмоциональный тон состояния: им подсвечивается индикатор связи. */
enum class ConnectionTone { READY, BUSY, FAILED }

fun ConnectionState.tone(): ConnectionTone = when {
    isReady -> ConnectionTone.READY
    isFailed -> ConnectionTone.FAILED
    else -> ConnectionTone.BUSY
}

/** Человекочитаемое описание состояния связи для верхней панели и снекбаров. */
@Composable
fun ConnectionState.statusText(): String = when (this) {
    ConnectionState.Initializing -> ""
    ConnectionState.Connecting -> stringResource(R.string.ble_state_connecting)
    ConnectionState.Ready -> stringResource(R.string.ble_state_ready)
    ConnectionState.Disconnected -> stringResource(R.string.ble_state_disconnected)
    ConnectionState.BluetoothOff -> stringResource(R.string.ble_state_bluetooth_off)

    is ConnectionState.Handshake -> when (step) {
        Step.DiscoveringServices -> stringResource(R.string.ble_state_connected_discovering)
        Step.ServicesDiscovered -> stringResource(R.string.ble_state_services_discovered)
        Step.OtaSetup -> stringResource(R.string.ble_state_ota_setup)
        Step.ReadingInfo -> stringResource(R.string.ble_state_subscribed_reading_info)
        Step.ReadingSettings -> stringResource(R.string.ble_state_reading_settings)
    }

    is ConnectionState.Failed -> stringResource(message.resId, *message.args.toTypedArray())
}
