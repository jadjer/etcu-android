package by.jadjer.etcu.features.ota.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import by.jadjer.etcu.core.resources.R
import by.jadjer.etcu.ui.component.PrimaryButton
import by.jadjer.etcu.ui.component.SecondaryButton
import by.jadjer.etcu.ui.component.StatusIcon

/**
 * Состояния обновления в одном макете: колонка сверху вниз, выравнивание по центру.
 *
 * «Актуально», «успех» и ошибка собраны в [OtaStatusMessage] — это одно оформление
 * (иконка, сообщение, действия), поэтому состояния читаются одинаково. Прогресс
 * и описание версии вынесены в отдельные секции.
 */
@Composable
internal fun OtaStatusContent(
    state: OTAState,
    modifier: Modifier = Modifier,
    onCheckUpdates: () -> Unit,
    onShowAllReleases: () -> Unit,
    onStartUpdate: (String, Long, String) -> Unit,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Top,
    ) {
        Spacer(modifier = Modifier.height(24.dp))

        when (state) {
            OTAState.Idle -> OtaActions {
                PrimaryButton(
                    text = stringResource(R.string.btn_check_updates),
                    onClick = onCheckUpdates,
                )
                SecondaryButton(
                    text = stringResource(R.string.btn_all_versions),
                    onClick = onShowAllReleases,
                )
            }

            OTAState.CheckingUpdates -> OtaProgressMessage(R.string.ota_searching)
            OTAState.LoadingReleases -> OtaProgressMessage(R.string.ota_loading_releases)

            is OTAState.UpdateAvailable -> OtaUpdateSection(
                state = state,
                onShowAllReleases = onShowAllReleases,
                onStartUpdate = onStartUpdate,
            )

            is OTAState.Downloading -> OtaDownloadProgress(progress = state.progress)
            is OTAState.Uploading -> OtaUploadProgress(upload = state)

            OTAState.UpToDate -> OtaStatusMessage(
                icon = Icons.Default.CheckCircle,
                title = stringResource(R.string.ota_up_to_date),
            ) {
                PrimaryButton(
                    text = stringResource(R.string.btn_retry),
                    onClick = onCheckUpdates,
                )
                SecondaryButton(
                    text = stringResource(R.string.btn_all_versions),
                    onClick = onShowAllReleases,
                )
            }

            OTAState.Success -> OtaStatusMessage(
                icon = Icons.Default.CheckCircle,
                title = stringResource(R.string.ota_success),
            ) {
                PrimaryButton(
                    text = stringResource(R.string.btn_done),
                    onClick = onCheckUpdates,
                )
            }

            is OTAState.Error -> OtaStatusMessage(
                icon = Icons.Default.ErrorOutline,
                title = stringResource(state.message.resId, *state.message.args.toTypedArray()),
                isError = true,
            ) {
                PrimaryButton(
                    text = stringResource(R.string.btn_try_again),
                    onClick = onCheckUpdates,
                )
                SecondaryButton(
                    text = stringResource(R.string.btn_all_versions),
                    onClick = onShowAllReleases,
                )
            }

            // Список версий рисуется отдельной веткой в [OtaScreenContent].
            is OTAState.BrowsingReleases -> Unit
        }
    }
}

/** Иконка, сообщение и действия: одно оформление на все «итоговые» состояния. */
@Composable
private fun OtaStatusMessage(
    icon: ImageVector,
    title: String,
    isError: Boolean = false,
    actions: @Composable ColumnScope.() -> Unit,
) {
    StatusIcon(icon = icon, isError = isError)
    Spacer(modifier = Modifier.height(16.dp))
    Text(
        text = title,
        style = MaterialTheme.typography.headlineSmall,
        color = if (isError) {
            MaterialTheme.colorScheme.error
        } else {
            MaterialTheme.colorScheme.onSurface
        },
        textAlign = TextAlign.Center,
    )
    Spacer(modifier = Modifier.height(24.dp))
    OtaActions(content = actions)
}

/** Действия экрана: главное сверху, второстепенные — ниже, с одинаковым шагом. */
@Composable
internal fun OtaActions(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        content = content,
    )
}

/** Ожидание ответа: спиннер и одна строка пояснения. */
@Composable
private fun OtaProgressMessage(@StringRes textRes: Int) {
    Spacer(modifier = Modifier.height(24.dp))
    CircularProgressIndicator()
    Spacer(modifier = Modifier.height(16.dp))
    Text(
        text = stringResource(textRes),
        style = MaterialTheme.typography.bodyLarge,
        textAlign = TextAlign.Center,
    )
}
