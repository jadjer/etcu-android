package by.jadjer.etcu.ui.component

import android.content.res.Configuration
import androidx.compose.foundation.layout.Spacer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import by.jadjer.etcu.ui.features.main.MainNavRoutes
import by.jadjer.etcu.ui.navigation.ScreenItem
import by.jadjer.etcu.ui.theme.ETCUTheme

/** Нижняя панель навигации — компактные экраны. */
@Composable
fun MainNavigationBar(
    selectedRoute: String?,
    onScreenSelected: (ScreenItem) -> Unit,
    navItems: List<ScreenItem> = ScreenItem.mainItems,
) {
    NavigationBar {
        navItems.forEach { screen ->
            val title = stringResource(screen.titleResId)
            NavigationBarItem(
                icon = { Icon(screen.icon, title) },
                label = { Text(title) },
                selected = screen.route == selectedRoute,
                onClick = { onScreenSelected(screen) },
            )
        }
    }
}

/**
 * Боковая панель навигации — планшеты, складные в развёрнутом виде, ландшафт.
 * Те же пункты, что и в нижней панели: перечень не дублируется.
 */
@Composable
fun MainNavigationRail(
    selectedRoute: String?,
    onScreenSelected: (ScreenItem) -> Unit,
    navItems: List<ScreenItem> = ScreenItem.mainItems,
) {
    NavigationRail(
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Spacer(Modifier.weight(1f))

        navItems.forEach { screen ->
            val title = stringResource(screen.titleResId)
            NavigationRailItem(
                icon = { Icon(screen.icon, title) },
                label = { Text(title) },
                selected = screen.route == selectedRoute,
                onClick = { onScreenSelected(screen) },
            )
        }

        Spacer(Modifier.weight(1f))
    }
}

@Preview(name = "Bar", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun MainNavigationBarPreview() {
    ETCUTheme {
        MainNavigationBar(
            selectedRoute = MainNavRoutes.Tabs.ECU,
            onScreenSelected = {},
        )
    }
}

@Preview(name = "Rail", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun MainNavigationRailPreview() {
    ETCUTheme {
        MainNavigationRail(
            selectedRoute = MainNavRoutes.Tabs.ECU,
            onScreenSelected = {},
        )
    }
}
