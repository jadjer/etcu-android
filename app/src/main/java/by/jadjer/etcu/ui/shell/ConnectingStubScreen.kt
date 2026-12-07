package by.jadjer.etcu.ui.shell

import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BluetoothDisabled
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import by.jadjer.etcu.core.resources.R
import by.jadjer.etcu.domain.model.ble.ConnectionState
import by.jadjer.etcu.ui.component.DangerButton
import by.jadjer.etcu.ui.component.PrimaryButton
import by.jadjer.etcu.ui.component.StatusIcon
import by.jadjer.etcu.ui.component.StatusScreen
import by.jadjer.etcu.ui.theme.ETCUTheme
import by.jadjer.etcu.ui.theme.LightDarkPreview

@Composable
fun ConnectingStubScreen(
    connectionStatus: String,
    connectionState: ConnectionState,
    onRetryClick: () -> Unit,
    onResetClick: () -> Unit,
    onDemoClick: () -> Unit,
) {
    StatusScreen(
        title = connectionStatus,
        description = stringResource(R.string.connecting_stub_message),
        isError = connectionState.isFailed,
        leading = { ConnectionIndicator(connectionState) },
        actions = {
            PrimaryButton(
                text = stringResource(R.string.btn_retry),
                onClick = onRetryClick,
            )

            DangerButton(
                text = stringResource(R.string.btn_reset_device),
                onClick = onResetClick,
            )

            TextButton(onClick = onDemoClick) {
                Text(stringResource(R.string.demo_mode_enter))
            }
        },
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ConnectionIndicator(state: ConnectionState) {
    when {
        state.isBusy -> LoadingIndicator(modifier = Modifier.size(56.dp))
        state.isFailed -> StatusIcon(Icons.Default.ErrorOutline, isError = true)
        else -> StatusIcon(Icons.Default.BluetoothDisabled)
    }
}

@LightDarkPreview
@Composable
fun ConnectingStubScreenPreview() {
    ETCUTheme {
        ConnectingStubScreen(
            connectionStatus = stringResource(R.string.ble_state_connecting),
            connectionState = ConnectionState.Connecting,
            onRetryClick = {},
            onResetClick = {},
        ) {}
    }
}
