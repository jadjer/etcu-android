package by.jadjer.etcu.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import by.jadjer.etcu.ui.theme.ETCUTheme
import by.jadjer.etcu.ui.theme.LightDarkPreview

/**
 * Главное действие экрана: акцентная кнопка на всю ширину.
 *
 * Три вида кнопок заменяют прямые вызовы `Button` в экранах, чтобы вес действия
 * (главное, второстепенное, опасное) читался одинаково во всём приложении.
 */
@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Button(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        enabled = enabled,
    ) {
        Text(text = text, style = MaterialTheme.typography.titleSmall)
    }
}

/** Второстепенное действие: тональная заливка, не спорит с главной кнопкой. */
@Composable
fun SecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    FilledTonalButton(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        enabled = enabled,
    ) {
        Text(text = text, style = MaterialTheme.typography.titleSmall)
    }
}

/**
 * Необратимое действие: «забыть устройство», сброс.
 *
 * Цвета берутся из `errorContainer`, а не из `error`: сплошная красная кнопка
 * слишком громкая для настроек, но от акцентной она всё равно отличается.
 */
@Composable
fun DangerButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Button(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        enabled = enabled,
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.errorContainer,
            contentColor = MaterialTheme.colorScheme.onErrorContainer,
            disabledContainerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.38f),
            disabledContentColor = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.38f),
        ),
    ) {
        Text(text = text, style = MaterialTheme.typography.titleSmall)
    }
}

@LightDarkPreview
@Composable
private fun ButtonsPreview() {
    ETCUTheme {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            PrimaryButton(text = "Calibrate", onClick = {})
            SecondaryButton(text = "Check updates", onClick = {})
            DangerButton(text = "Forget device", onClick = {})
        }
    }
}
