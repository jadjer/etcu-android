package by.jadjer.etcu.features.ota.ui

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import by.jadjer.etcu.core.resources.R
import by.jadjer.etcu.ui.component.PrimaryButton
import by.jadjer.etcu.ui.component.SecondaryButton

/**
 * Выбранная версия: текущая прошивка, номер новой, описание и установка.
 *
 * Версия приходит из двух мест — автопроверки последнего релиза и тапа по элементу
 * списка, — поэтому экран один и тот же: выбранную вручную старую версию видно
 * с тем же описанием и той же кнопкой.
 */
@Composable
internal fun OtaUpdateSection(
    state: OTAState.UpdateAvailable,
    onShowAllReleases: () -> Unit,
    onStartUpdate: (String, Long, String) -> Unit,
) {
    Text(
        text = stringResource(R.string.ota_current_version, state.currentVersion),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Text(
        text = stringResource(R.string.ota_update_available, state.latestVersion),
        style = MaterialTheme.typography.headlineSmall,
        color = MaterialTheme.colorScheme.primary,
        textAlign = TextAlign.Center,
        modifier = Modifier.padding(top = 8.dp),
    )

    if (!state.description.isNullOrBlank()) {
        Spacer(modifier = Modifier.height(16.dp))
        OtaReleaseNotesSection(description = state.description)
    }

    Spacer(modifier = Modifier.height(24.dp))
    OtaActions {
        PrimaryButton(
            text = stringResource(R.string.btn_download_install),
            onClick = { onStartUpdate(state.downloadUrl, state.size, state.sha256) },
        )
        SecondaryButton(
            text = stringResource(R.string.btn_all_versions),
            onClick = onShowAllReleases,
        )
    }
}
