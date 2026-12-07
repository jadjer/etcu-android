package by.jadjer.etcu.ui.component

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import by.jadjer.etcu.R
import by.jadjer.etcu.domain.model.ble.ConnectionState
import by.jadjer.etcu.domain.util.UiMessage
import by.jadjer.etcu.ui.features.main.ConnectionTone
import by.jadjer.etcu.ui.features.main.statusText
import by.jadjer.etcu.ui.features.main.tone
import by.jadjer.etcu.ui.theme.ETCUTheme

/**
 * Верхняя панель: крупный заголовок, который сворачивается при прокрутке,
 * и «таблетка» состояния связи вместо простого текста.
 *
 * Цвет контейнера совпадает с фоном, поэтому панель не спорит с карточками,
 * а состояние видно по цветной точке и тональной подложке.
 */
@Composable
fun MainTopAppBar(
    connectionState: ConnectionState,
    scrollBehavior: TopAppBarScrollBehavior,
    title: String = stringResource(R.string.app_name),
) {
    LargeTopAppBar(
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
            )
        },
        actions = {
            ConnectionStatusPill(
                state = connectionState,
                modifier = Modifier.padding(end = 16.dp),
            )
        },
        scrollBehavior = scrollBehavior,
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.background,
            scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
        ),
    )
}

/** Индикатор состояния связи: цветная точка и подпись на тональной подложке. */
@Composable
fun ConnectionStatusPill(
    state: ConnectionState,
    modifier: Modifier = Modifier,
) {
    val tone = state.tone()

    val container = when (tone) {
        ConnectionTone.READY -> MaterialTheme.colorScheme.primaryContainer
        ConnectionTone.BUSY -> MaterialTheme.colorScheme.secondaryContainer
        ConnectionTone.FAILED -> MaterialTheme.colorScheme.errorContainer
    }
    val content = when (tone) {
        ConnectionTone.READY -> MaterialTheme.colorScheme.onPrimaryContainer
        ConnectionTone.BUSY -> MaterialTheme.colorScheme.onSecondaryContainer
        ConnectionTone.FAILED -> MaterialTheme.colorScheme.onErrorContainer
    }
    val dot = when (tone) {
        ConnectionTone.READY -> MaterialTheme.colorScheme.primary
        ConnectionTone.BUSY -> MaterialTheme.colorScheme.secondary
        ConnectionTone.FAILED -> MaterialTheme.colorScheme.error
    }

    Surface(
        color = container,
        contentColor = content,
        shape = CircleShape,
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .background(color = dot, shape = CircleShape),
            )

            Text(
                text = state.statusText(),
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}

@Preview(name = "Dark", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Preview(name = "Light", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_NO)
@Composable
private fun ConnectionStatusPillPreview() {
    ETCUTheme {
        Column {
            ConnectionStatusPill(ConnectionState.Ready, Modifier.padding(8.dp))
            ConnectionStatusPill(ConnectionState.Connecting, Modifier.padding(8.dp))
            ConnectionStatusPill(
                ConnectionState.Failed(UiMessage(R.string.ble_error_generic)),
                Modifier.padding(8.dp),
            )
        }
    }
}
