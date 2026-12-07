package by.jadjer.etcu.features.ota.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import by.jadjer.etcu.core.resources.R
import by.jadjer.etcu.features.ota.domain.FirmwareRelease
import by.jadjer.etcu.features.ota.domain.FirmwareVersion
import by.jadjer.etcu.ui.component.AppList
import by.jadjer.etcu.ui.component.ScreenPadding
import by.jadjer.etcu.ui.component.SectionHeader
import by.jadjer.etcu.ui.component.TelemetryRowCard
import by.jadjer.etcu.ui.theme.ETCUTheme
import by.jadjer.etcu.ui.theme.LightDarkPreview

/**
 * Все доступные прошивки: заголовок с кнопкой обновления и список версий.
 *
 * Список берёт те же отступы и тот же ритм карточек, что и остальные экраны
 * ([AppList]), поэтому экран не выбивается из приложения.
 */
@Composable
internal fun OtaReleaseList(
    state: OTAState.BrowsingReleases,
    modifier: Modifier = Modifier,
    onRefresh: () -> Unit,
    onSelectRelease: (FirmwareRelease) -> Unit,
) {
    Column(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = ScreenPadding, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SectionHeader(
                text = stringResource(R.string.ota_releases_title),
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = onRefresh) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = stringResource(R.string.btn_retry),
                )
            }
        }

        AppList(modifier = Modifier.weight(1f)) {
            items(state.releases, key = { it.downloadUrl }) { release ->
                OtaReleaseCard(
                    release = release,
                    isCurrent = FirmwareVersion.isSame(release.version, state.currentVersion),
                    onClick = { onSelectRelease(release) },
                )
            }
        }
    }
}

/**
 * Версия в списке: номер, название релиза, размер и дата.
 *
 * Метка «текущая» ставится той версии, что уже стоит на устройстве, — так видно,
 * куда возвращаться при откате.
 */
@Composable
private fun OtaReleaseCard(
    release: FirmwareRelease,
    isCurrent: Boolean,
    onClick: () -> Unit,
) {
    TelemetryRowCard(onClick = onClick) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = release.version,
                    style = MaterialTheme.typography.titleMedium,
                )
                if (isCurrent) {
                    OtaBadge(
                        text = stringResource(R.string.ota_release_current),
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                if (release.isPrerelease) {
                    OtaBadge(
                        text = stringResource(R.string.ota_release_prerelease),
                        color = MaterialTheme.colorScheme.tertiary,
                    )
                }
            }

            if (release.name.isNotBlank() && (release.name != release.version)) {
                Text(
                    text = release.name,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = stringResource(R.string.ota_firmware_size, release.size / 1024f),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                release.publishedAt?.take(DATE_LENGTH)?.let { date ->
                    Text(
                        text = date,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun OtaBadge(text: String, color: Color) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = color,
        modifier = Modifier.padding(start = 8.dp),
    )
}

/** `2025-01-31T12:00:00Z` → `2025-01-31`: время публикации в списке не нужно. */
private const val DATE_LENGTH = 10

@LightDarkPreview
@Composable
private fun OtaReleaseListPreview() {
    ETCUTheme {
        OtaReleaseList(
            state = OTAState.BrowsingReleases(
                currentVersion = "1.2.9",
                releases = listOf(
                    FirmwareRelease(
                        version = "v1.3.1-beta",
                        name = "Beta with the new governor",
                        description = null,
                        downloadUrl = "https://example.com/etcu-1.3.1-beta.bin",
                        size = 513_000L,
                        publishedAt = "2025-03-01T10:00:00Z",
                        isPrerelease = true,
                    ),
                    FirmwareRelease(
                        version = "v1.3.0",
                        name = "Stable release",
                        description = null,
                        downloadUrl = "https://example.com/etcu-1.3.0.bin",
                        size = 512_000L,
                        publishedAt = "2025-02-14T10:00:00Z",
                    ),
                    FirmwareRelease(
                        version = "v1.2.9",
                        name = "Current firmware",
                        description = null,
                        downloadUrl = "https://example.com/etcu-1.2.9.bin",
                        size = 508_000L,
                        publishedAt = "2025-01-10T10:00:00Z",
                    ),
                ),
            ),
            onRefresh = {},
            onSelectRelease = {},
        )
    }
}
