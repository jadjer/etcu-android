package by.jadjer.etcu.ui.features.permission

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.content.res.Configuration
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import by.jadjer.etcu.R
import by.jadjer.etcu.ui.component.PrimaryButton
import by.jadjer.etcu.ui.component.StatusIcon
import by.jadjer.etcu.ui.component.StatusScreen
import by.jadjer.etcu.ui.theme.ETCUTheme

@Composable
fun PermissionsScreen(onPermissionsGranted: () -> Unit) {
    val context = LocalContext.current
    val permissions = remember {
        arrayOf(
            Manifest.permission.BLUETOOTH_SCAN,
            Manifest.permission.BLUETOOTH_CONNECT,
            Manifest.permission.POST_NOTIFICATIONS,
        )
    }

    var isPermanentlyDenied by remember { mutableStateOf(value = false) }

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { result ->
        if (result.values.all { it }) {
            onPermissionsGranted()
        } else {
            isPermanentlyDenied = true
        }
    }

    StatusScreen(
        title = stringResource(R.string.perm_title),
        description = stringResource(R.string.perm_desc),
        leading = { StatusIcon(Icons.Default.Bluetooth) },
        actions = {
            PrimaryButton(
                text = if (isPermanentlyDenied) {
                    stringResource(R.string.perm_btn_settings)
                } else {
                    stringResource(R.string.perm_btn_grant)
                },
                onClick = {
                    if (isPermanentlyDenied) {
                        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                            data = Uri.fromParts("package", context.packageName, null)
                        }
                        context.startActivity(intent)
                    } else {
                        launcher.launch(permissions)
                    }
                },
            )
        },
    )
}

@Preview(name = "Light", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_NO)
@Preview(name = "Dark", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
fun PermissionsScreenPreview() {
    ETCUTheme {
        PermissionsScreen { }
    }
}
