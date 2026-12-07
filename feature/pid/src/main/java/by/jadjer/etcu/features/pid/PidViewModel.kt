package by.jadjer.etcu.features.pid

import androidx.lifecycle.ViewModel
import by.jadjer.etcu.features.pid.domain.PidSessionState
import kotlinx.coroutines.flow.StateFlow

/**
 * Состояние экрана подбора.
 *
 * Вся логика живёт в [PidAutoTuner] и переживает экран, поэтому ViewModel остаётся
 * прокладкой между Compose и app-scoped циклом подбора.
 */
class PidViewModel(private val _tuner: PidAutoTuner) : ViewModel() {

    val uiState: StateFlow<PidSessionState> = _tuner.state

    fun start() = _tuner.start()

    fun stop() = _tuner.stop()

    fun saveCurrent() = _tuner.saveCurrent()

    fun applyOptimal() = _tuner.applyOptimal()

    fun applyBaseline() = _tuner.applyBaseline()
}
