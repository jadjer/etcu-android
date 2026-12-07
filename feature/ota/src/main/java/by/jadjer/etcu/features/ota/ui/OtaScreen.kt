package by.jadjer.etcu.features.ota.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import by.jadjer.etcu.core.resources.R
import by.jadjer.etcu.features.ota.domain.FirmwareRelease
import by.jadjer.etcu.ui.component.AppScreen
import by.jadjer.etcu.ui.component.ScreenPadding
import by.jadjer.etcu.ui.theme.ETCUTheme
import by.jadjer.etcu.ui.theme.LightDarkPreview

/** Экран обновления прошивки: точка входа для навигации. */
@Composable
fun OtaScreen(viewModel: OtaViewModel, onBack: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    OtaScreenContent(
        state = state,
        onBack = onBack,
        onCheckUpdates = { viewModel.checkForUpdates() },
        onShowAllReleases = { viewModel.loadReleases() },
        onSelectRelease = { viewModel.selectRelease(it) },
    ) { url, size, sha256 -> viewModel.startUpdate(url, size, sha256) }
}

/**
 * Содержимое экрана. Список версий занимает экран целиком и живёт в своём макете
 * ([OtaReleaseList]), остальные состояния — это одна колонка по центру ([OtaStatusContent]).
 */
@Composable
fun OtaScreenContent(
    state: OTAState,
    onBack: () -> Unit,
    onCheckUpdates: () -> Unit,
    onShowAllReleases: () -> Unit,
    onSelectRelease: (FirmwareRelease) -> Unit,
    onStartUpdate: (String, Long, String) -> Unit,
) {
    AppScreen(
        title = stringResource(R.string.ota_title),
        onBack = onBack,
    ) { padding ->
        val screenModifier = Modifier
            .fillMaxSize()
            .padding(padding)

        when (state) {
            is OTAState.BrowsingReleases -> OtaReleaseList(
                state = state,
                modifier = screenModifier,
                onRefresh = onShowAllReleases,
                onSelectRelease = onSelectRelease,
            )

            else -> OtaStatusContent(
                state = state,
                modifier = screenModifier.padding(horizontal = ScreenPadding, vertical = 8.dp),
                onCheckUpdates = onCheckUpdates,
                onShowAllReleases = onShowAllReleases,
                onStartUpdate = onStartUpdate,
            )
        }
    }
}

@LightDarkPreview
@Composable
private fun OtaScreenPreview() {
    ETCUTheme {
        OtaScreenContent(
            onBack = {},
            state = OTAState.UpdateAvailable(
                currentVersion = "1.2.9",
                latestVersion = "v1.3.0",
                description = "## What's Changed\n* Update firmware blobs\n\n" +
                    "**Full Changelog**: https://github.com/jadjer/etcu/compare/v1.2.9...v1.3.0",
                downloadUrl = "https://example.com/etcu-1.3.0.bin",
                size = 512_000L,
                sha256 = "0".repeat(64),
            ),
            onCheckUpdates = {},
            onShowAllReleases = {},
            onSelectRelease = {},
        ) { _, _, _ -> }
    }
}
