package by.jadjer.etcu.features.pid.ui

import by.jadjer.etcu.domain.model.control.OptimalPidSettings
import by.jadjer.etcu.domain.model.control.PID
import by.jadjer.etcu.domain.model.telemetry.HistoryRecord
import by.jadjer.etcu.features.pid.domain.AdaptationReason
import by.jadjer.etcu.features.pid.domain.PidSessionPhase
import by.jadjer.etcu.features.pid.domain.PidSessionState
import by.jadjer.etcu.features.pid.domain.ResponseMetrics

/** Данные для превью: состояние «подбор идёт, оптимум уже сохранён». */
internal object PidPreviewData {

    private const val STARTED_AT = 1_770_000_000_000L

    private val history = List(40) { index ->
        HistoryRecord(
            data = (6.0f * kotlin.math.exp(-index / 8f) - 1.5f) * if (index % 2 == 0) 1f else 0.8f,
            timestamp = STARTED_AT + index * 250L,
        )
    }

    val STATE = PidSessionState(
        phase = PidSessionPhase.COLLECTING,
        current = PID(p = 1.40f, i = 0.35f, d = 0.08f),
        baseline = PID(p = 1.20f, i = 0.30f, d = 0.05f),
        optimal = OptimalPidSettings(
            pid = PID(p = 1.35f, i = 0.42f, d = 0.09f),
            score = 0.11f,
            savedAtMs = STARTED_AT,
        ),
        metrics = ResponseMetrics(
            steadyStateError = 0.4f,
            overshootPercent = 6f,
            oscillationAmplitude = 1.2f,
            zeroCrossings = 2,
            saturationRate = 0f,
            targetSpeed = 80f,
            hasData = true,
        ),
        lastReason = AdaptationReason.INTEGRAL,
        iteration = 3,
        targetSpeed = 80,
        currentSpeed = 79,
        error = 1.4f,
        correction = 2.3f,
        errorHistory = history,
        historyVersion = STARTED_AT + history.size * 250L,
    )

    val CALLBACKS = PidCallbacks({}, {}, {}, {}, {})
}
