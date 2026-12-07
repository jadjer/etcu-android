package by.jadjer.etcu.features.pid.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import by.jadjer.etcu.core.resources.R
import by.jadjer.etcu.features.pid.domain.PidSessionState
import by.jadjer.etcu.ui.component.DangerButton
import by.jadjer.etcu.ui.component.PrimaryButton
import by.jadjer.etcu.ui.component.SecondaryButton

/**
 * Главное действие — запуск подбора, и он же превращается в «Остановить».
 *
 * Отдельной кнопки «Сохранить» рядом с запуском нет: оптимум сохраняется сам по
 * сходимости, а ручное сохранение — второстепенное действие для случая «нравится,
 * как едет сейчас».
 */
@Composable
internal fun PidActionsSection(state: PidSessionState, callbacks: PidCallbacks) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (state.isRunning) {
            DangerButton(
                text = stringResource(R.string.pid_btn_stop),
                onClick = callbacks.onStop,
            )
        } else {
            PrimaryButton(
                text = stringResource(R.string.pid_btn_start),
                onClick = callbacks.onStart,
            )
        }

        SecondaryButton(
            text = stringResource(R.string.pid_btn_save_current),
            onClick = callbacks.onSaveCurrent,
        )
    }
}
