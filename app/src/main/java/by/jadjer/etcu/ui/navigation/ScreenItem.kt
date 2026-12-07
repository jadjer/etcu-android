package by.jadjer.etcu.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Engineering
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.ui.graphics.vector.ImageVector
import by.jadjer.etcu.core.resources.R
import by.jadjer.etcu.ui.shell.MainNavRoutes

/** Вкладки нижней навигации. Полноэкранные маршруты (OTA, калибровка) здесь не нужны. */
sealed class ScreenItem(val titleResId: Int, val icon: ImageVector, val route: String) {

    data object Ecu :
        ScreenItem(R.string.nav_ecu, Icons.Default.TwoWheeler, MainNavRoutes.Tabs.ECU)

    data object Servo :
        ScreenItem(R.string.nav_servo, Icons.Default.Engineering, MainNavRoutes.Tabs.SERVO)

    data object Cruise :
        ScreenItem(R.string.nav_cruise, Icons.Default.Speed, MainNavRoutes.Tabs.CRUISE)

    data object System :
        ScreenItem(R.string.nav_system, Icons.Default.Dns, MainNavRoutes.Tabs.SYSTEM)

    data object Settings :
        ScreenItem(R.string.nav_settings, Icons.Default.Settings, MainNavRoutes.Tabs.SETTINGS)

    companion object {
        val mainItems = listOf(Ecu, Servo, Cruise, System, Settings)
    }
}
