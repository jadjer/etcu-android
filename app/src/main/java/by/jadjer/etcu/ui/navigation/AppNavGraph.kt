package by.jadjer.etcu.ui.navigation

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import by.jadjer.etcu.ETCUApplication
import by.jadjer.etcu.di.ViewModelFactory
import by.jadjer.etcu.ui.features.main.MainScreen
import by.jadjer.etcu.ui.features.permission.PermissionsScreen

@Composable
fun AppNavGraph() {
    val appContext = LocalContext.current.applicationContext
    val app = appContext as ETCUApplication
    val navController = rememberNavController()
    val lifecycleOwner = LocalLifecycleOwner.current

    val bluetoothPermissions = remember {
        arrayOf(
            Manifest.permission.BLUETOOTH_SCAN,
            Manifest.permission.BLUETOOTH_CONNECT,
            Manifest.permission.POST_NOTIFICATIONS,
        )
    }

    var hasPermissions by remember {
        mutableStateOf(checkPermissions(appContext, bluetoothPermissions))
    }

    // Пользователь может выдать разрешения в системных настройках и вернуться —
    // без перепроверки на ON_RESUME экран разрешений оставался «залипшим»
    // до полного перезапуска приложения.
    DisposableEffect(lifecycleOwner, appContext) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val granted = checkPermissions(appContext, bluetoothPermissions)
                if (granted != hasPermissions) hasPermissions = granted
            }
        }

        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(hasPermissions) {
        if (hasPermissions) {
            app.container.bleRepository.autoConnect()
        }
    }

    val startRoute = when {
        hasPermissions -> NavScreen.Main.route
        else -> NavScreen.Permissions.route
    }

    NavHost(
        navController = navController,
        startDestination = startRoute,
    ) {
        composable(NavScreen.Permissions.route) {
            PermissionsScreen { hasPermissions = true }
        }

        composable(NavScreen.Main.route) {
            MainScreen(viewModel = viewModel(factory = ViewModelFactory))
        }
    }
}

private fun checkPermissions(context: Context, permissions: Array<String>): Boolean {
    return permissions.all {
        ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
    }
}
