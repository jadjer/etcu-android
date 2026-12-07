package by.jadjer.etcu.features.pid.ui

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import by.jadjer.etcu.core.resources.R
import by.jadjer.etcu.features.pid.PidViewModel
import by.jadjer.etcu.features.pid.domain.PidSessionState
import by.jadjer.etcu.ui.component.AppList
import by.jadjer.etcu.ui.component.AppScreen
import by.jadjer.etcu.ui.theme.ETCUTheme
import by.jadjer.etcu.ui.theme.LightDarkPreview

/** Действия экрана: собраны вместе, чтобы секции не знали о ViewModel. */
@Immutable
class PidCallbacks(
    val onStart: () -> Unit,
    val onStop: () -> Unit,
    val onSaveCurrent: () -> Unit,
    val onApplyOptimal: () -> Unit,
    val onApplyBaseline: () -> Unit,
)

/** Экран подбора: точка входа для навигации. */
@Composable
fun PidScreen(
    viewModel: PidViewModel,
    onBack: () -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    PidScreenContent(
        state = state,
        callbacks = rememberPidCallbacks(viewModel),
        onBack = onBack,
    )
}

@Composable
fun PidScreenContent(
    state: PidSessionState,
    callbacks: PidCallbacks,
    onBack: () -> Unit,
) {
    AppScreen(
        title = stringResource(R.string.pid_title),
        onBack = onBack,
    ) { padding ->
        AppList(
            modifier = Modifier.padding(padding),
            spacing = 16.dp,
        ) {
            item(key = "pid_status") { PidStatusSection(state) }
            item(key = "pid_live") { PidLiveSection(state) }
            item(key = "pid_gains") { PidGainsSection(state) }
            item(key = "pid_saved") { PidSavedSection(state, callbacks) }
            item(key = "pid_actions") { PidActionsSection(state, callbacks) }
            item(key = "pid_bottom") { Spacer(Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun rememberPidCallbacks(viewModel: PidViewModel): PidCallbacks = remember(viewModel) {
    PidCallbacks(
        onStart = viewModel::start,
        onStop = { viewModel.stop() },
        onSaveCurrent = viewModel::saveCurrent,
        onApplyOptimal = viewModel::applyOptimal,
        onApplyBaseline = viewModel::applyBaseline,
    )
}

@LightDarkPreview
@Composable
private fun PidScreenPreview() {
    ETCUTheme {
        PidScreenContent(
            state = PidPreviewData.STATE,
            callbacks = PidPreviewData.CALLBACKS,
            onBack = {},
        )
    }
}
