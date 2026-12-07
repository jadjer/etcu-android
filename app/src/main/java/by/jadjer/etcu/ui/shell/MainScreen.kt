package by.jadjer.etcu.ui.shell

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import by.jadjer.etcu.core.resources.R
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import by.jadjer.etcu.di.ViewModelFactory
import by.jadjer.etcu.domain.model.ble.ConnectionState
import by.jadjer.etcu.ui.component.ErrorFab
import by.jadjer.etcu.ui.component.ErrorsBottomSheet
import by.jadjer.etcu.features.calibration.ui.CalibrationScreen
import by.jadjer.etcu.features.device.DeviceViewModel
import by.jadjer.etcu.features.device.ui.CruiseScreen
import by.jadjer.etcu.features.device.ui.EcuScreen
import by.jadjer.etcu.features.device.ui.ServoScreen
import by.jadjer.etcu.features.device.ui.settings.SettingsScreen
import by.jadjer.etcu.features.device.ui.SystemScreen
import by.jadjer.etcu.features.ota.ui.OtaScreen
import by.jadjer.etcu.features.pid.ui.PidScreen
import by.jadjer.etcu.features.scan.ScanViewModel
import by.jadjer.etcu.features.scan.ui.ScanScreen
import by.jadjer.etcu.ui.navigation.ScreenItem
import by.jadjer.etcu.ui.theme.ETCUTheme
import by.jadjer.etcu.ui.util.statusText

private val FULLSCREEN_ROUTES = setOf(
    MainNavRoutes.OTA,
    MainNavRoutes.CALIBRATION,
    MainNavRoutes.PID_TUNING,
)

@Composable
fun MainScreen(viewModel: MainViewModel) {
    val connectionState by viewModel.connectionState.collectAsStateWithLifecycle()
    val isBonded by viewModel.isBonded.collectAsStateWithLifecycle()
    val isDemoMode by viewModel.isDemoMode.collectAsStateWithLifecycle()

    val connectionStatus = connectionState.statusText()

    when {
        connectionState.isBusy ||
            ((connectionState is ConnectionState.Disconnected) && isBonded) -> {
            ConnectingStubScreen(
                connectionStatus = connectionStatus,
                connectionState = connectionState,
                onRetryClick = viewModel::retryConnection,
                onResetClick = viewModel::forgetDevice,
                onDemoClick = viewModel::enterDemoMode,
            )
        }

        connectionState is ConnectionState.Disconnected -> {
            val scanViewModel: ScanViewModel = viewModel(factory = ViewModelFactory)
            ScanScreen(
                viewModel = scanViewModel,
                onDemoClick = viewModel::enterDemoMode,
            )
        }

        else -> {
            val deviceViewModel: DeviceViewModel = viewModel(factory = ViewModelFactory)
            MainScreenContent(
                deviceViewModel = deviceViewModel,
                connectionState = connectionState,
                isDemoMode = isDemoMode,
                onExitDemo = viewModel::exitDemoMode,
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun DemoModeBannerPreview() {
    ETCUTheme {
        DemoModeBanner {}
    }
}

@Preview(showBackground = true)
@Composable
fun MainScreenPreview() {
    ETCUTheme {
        Box(Modifier.fillMaxSize()) {
            Text("Main Screen Preview", Modifier.padding(16.dp))
        }
    }
}

@Composable
private fun MainScreenContent(
    deviceViewModel: DeviceViewModel,
    connectionState: ConnectionState,
    isDemoMode: Boolean,
    onExitDemo: () -> Unit,
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val isFullscreenRoute = currentRoute in FULLSCREEN_ROUTES

    val errorCount by deviceViewModel.errorCount.collectAsStateWithLifecycle()
    var showErrorsSheet by remember { mutableStateOf(value = false) }

    // От 600 dp навигация уезжает в боковую панель: телефон остаётся с нижней.
    BoxWithConstraints {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            topBar = {
                MainTopAppBar(connectionState = connectionState)
            },
            bottomBar = {
                if (!isFullscreenRoute && !useRail) {
                    MainNavigationBar(
                        selectedRoute = currentRoute,
                        onScreenSelected = { screen -> navController.switchTab(screen.route) },
                    )
                }
            },
            floatingActionButton = {
                if ((errorCount > 0) && !isFullscreenRoute) {
                    ErrorFab(errorCount = errorCount) { showErrorsSheet = true }
                }
            },
        ) { innerPadding ->
            if (showErrorsSheet) {
                val telemetry by deviceViewModel.telemetry.collectAsStateWithLifecycle()
                ErrorsBottomSheet(
                    activeErrors = telemetry.status.activeErrors,
                ) { showErrorsSheet = false }
            }

            // Вложенные экраны (OTA, калибровка) строятся на собственном Scaffold + TopAppBar.
            // Без consumeWindowInsets они второй раз применяют системные инсеты — сверху
            // появляется пустая полоса высотой со статус-бар.
            Row(modifier = Modifier.padding(innerPadding).consumeWindowInsets(innerPadding)) {
                if (useRail && !isFullscreenRoute) {
                    MainNavigationRail(
                        selectedRoute = currentRoute,
                        onScreenSelected = { screen -> navController.switchTab(screen.route) },
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    if (isDemoMode) {
                        DemoModeBanner(onExit = onExitDemo)
                    }

                    NavHost(
                        navController = navController,
                        startDestination = ScreenItem.Ecu.route,
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        ScreenItem.mainItems.forEach { screen ->
                            composable(screen.route) {
                                MainTabContent(
                                    item = screen,
                                    deviceViewModel = deviceViewModel,
                                    onOtaClick = { navController.navigate(MainNavRoutes.OTA) },
                                    onPidTuningClick = {
                                        navController.navigate(MainNavRoutes.PID_TUNING)
                                    },
                                ) {
                                    navController.navigate(MainNavRoutes.CALIBRATION)
                                }
                            }
                        }

                        composable(MainNavRoutes.OTA) {
                            OtaScreen(
                                viewModel = viewModel(factory = ViewModelFactory),
                            ) { navController.popBackStack() }
                        }

                        composable(MainNavRoutes.CALIBRATION) {
                            CalibrationScreen(
                                viewModel = viewModel(factory = ViewModelFactory),
                            ) { navController.popBackStack() }
                        }

                        composable(MainNavRoutes.PID_TUNING) {
                            PidScreen(
                                viewModel = viewModel(factory = ViewModelFactory),
                            ) { navController.popBackStack() }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Полоса демо-режима: пользователь всегда видит, что данные не с контроллера,
 * и может выйти одним нажатием.
 */
@Composable
private fun DemoModeBanner(onExit: () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.tertiaryContainer,
        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(start = 16.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Default.Info,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )

            Spacer(Modifier.width(8.dp))

            Text(
                text = stringResource(R.string.demo_mode_banner),
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.weight(1f),
            )

            TextButton(onClick = onExit) {
                Text(stringResource(R.string.demo_mode_exit))
            }
        }
    }
}

@Composable
private fun MainTabContent(
    item: ScreenItem,
    deviceViewModel: DeviceViewModel,
    onOtaClick: () -> Unit,
    onPidTuningClick: () -> Unit,
    onCalibrateClick: () -> Unit,
) {
    when (item) {
        ScreenItem.Ecu -> EcuScreen(deviceViewModel)
        ScreenItem.Servo -> ServoScreen(deviceViewModel)
        ScreenItem.Cruise -> CruiseScreen(deviceViewModel)
        ScreenItem.System -> SystemScreen(deviceViewModel)
        ScreenItem.Settings ->
            SettingsScreen(deviceViewModel, onOtaClick, onCalibrateClick, onPidTuningClick)
    }
}

/**
 * Переключение вкладки: в стеке навигации всегда остаётся только текущая вкладка.
 *
 * Раньше под текущей вкладкой лежала стартовая (Ecu), поэтому системный «назад»
 * перебрасывал на первую вкладку. Теперь стек состоит из одной вкладки, и «назад»
 * закрывает приложение. Состояние каждой вкладки сохраняется и восстанавливается.
 */
private fun androidx.navigation.NavHostController.switchTab(route: String) {
    if (currentDestination?.route == route) return

    navigate(route) {
        popUpTo(graph.id) {
            inclusive = true
            saveState = true
        }
        launchSingleTop = true
        restoreState = true
    }
}
