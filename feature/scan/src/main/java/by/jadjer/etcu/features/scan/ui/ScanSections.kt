package by.jadjer.etcu.features.scan.ui

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import by.jadjer.etcu.core.resources.R
import by.jadjer.etcu.ui.component.PrimaryButton

/**
 * Пустой список: скелетон поиска или «ничего не нашлось».
 *
 * Высота блока фиксирована, чтобы при смене «идёт поиск → ничего не найдено»
 * список не прыгал.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun ScanEmptyState(isScanning: Boolean) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 96.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (isScanning) {
            LoadingIndicator(modifier = Modifier.size(28.dp))
        } else {
            Text(
                text = stringResource(R.string.scan_not_found),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/**
 * Хвост списка устройств: вход в демо-режим и переход в системные настройки Bluetooth.
 *
 * Демо-режим оставлен текстовой кнопкой — это редкий сценарий для разработчика,
 * он не должен конкурировать с главным действием экрана.
 */
internal fun LazyListScope.scanFooterItems(onDemoClick: () -> Unit) {
    item(key = "demo_mode") {
        TextButton(
            onClick = onDemoClick,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(stringResource(R.string.demo_mode_enter))
        }
    }

    item(key = "bluetooth_settings") {
        val context = LocalContext.current
        PrimaryButton(
            text = stringResource(R.string.btn_bluetooth_settings),
            onClick = {
                context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
            },
        )
    }

    item(key = "bottom_padding") { Spacer(Modifier.height(16.dp)) }
}
