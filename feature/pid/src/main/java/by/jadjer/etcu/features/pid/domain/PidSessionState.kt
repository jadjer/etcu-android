package by.jadjer.etcu.features.pid.domain

import androidx.compose.runtime.Immutable
import by.jadjer.etcu.domain.model.control.OptimalPidSettings
import by.jadjer.etcu.domain.model.control.PID
import by.jadjer.etcu.domain.model.telemetry.HistoryRecord

/** Фазы цикла подбора: ровно шаги «отправил → дождался → собрал → пересчитал». */
enum class PidSessionPhase {
    IDLE,
    SENDING,
    AWAITING_ECHO,
    COLLECTING,
    TUNING,
    PAUSED,
    SAVING,
    CONVERGED,
}

/**
 * Всё, что экран показывает о подборе, одним неизменяемым снимком.
 *
 * Живые поля (`error`, `correction`, скорости) обновляются на каждом пакете телеметрии,
 * а `errorHistory` — реже, чтобы график не перерисовывался на каждый замер.
 */
@Immutable
data class PidSessionState(
    val phase: PidSessionPhase = PidSessionPhase.IDLE,
    val current: PID = PID(),
    val baseline: PID = PID(),
    val optimal: OptimalPidSettings? = null,
    val metrics: ResponseMetrics = ResponseMetrics(),
    val lastReason: AdaptationReason? = null,
    val iteration: Int = 0,
    val freezeReason: FreezeReason? = null,
    val targetSpeed: Int = 0,
    val currentSpeed: Int = 0,
    val error: Float = 0f,
    val correction: Float = 0f,
    val errorHistory: List<HistoryRecord<Float>> = emptyList(),
    val historyVersion: Long = 0L,
) {
    /** Идёт ли сейчас цикл: по этому признаку экран выбирает подпись кнопки. */
    val isRunning: Boolean
        get() = phase in RUNNING_PHASES

    private companion object {
        val RUNNING_PHASES = setOf(
            PidSessionPhase.SENDING,
            PidSessionPhase.AWAITING_ECHO,
            PidSessionPhase.COLLECTING,
            PidSessionPhase.TUNING,
            PidSessionPhase.PAUSED,
            PidSessionPhase.SAVING,
        )
    }
}
