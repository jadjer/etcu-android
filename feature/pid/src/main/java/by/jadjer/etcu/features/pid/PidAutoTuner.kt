package by.jadjer.etcu.features.pid

import by.jadjer.etcu.domain.model.control.ControlData
import by.jadjer.etcu.domain.model.control.OptimalPidSettings
import by.jadjer.etcu.domain.model.control.PID
import by.jadjer.etcu.domain.model.control.PidAdaptationConstants
import by.jadjer.etcu.domain.model.telemetry.HistoryRecord
import by.jadjer.etcu.domain.model.telemetry.SystemTelemetry
import by.jadjer.etcu.domain.repository.BLERepository
import by.jadjer.etcu.domain.repository.PidSettingsStore
import by.jadjer.etcu.features.pid.domain.CruiseResponseAnalyzer
import by.jadjer.etcu.features.pid.domain.FreezeReason
import by.jadjer.etcu.features.pid.domain.PidAdaptationStrategy
import by.jadjer.etcu.features.pid.domain.PidSafetyGovernor
import by.jadjer.etcu.features.pid.domain.PidSample
import by.jadjer.etcu.features.pid.domain.PidSessionPhase
import by.jadjer.etcu.features.pid.domain.PidSessionState
import by.jadjer.etcu.features.pid.domain.ResponseMetrics
import by.jadjer.etcu.features.pid.domain.matches
import by.jadjer.etcu.features.pid.domain.toSample
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.takeWhile
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration.Companion.milliseconds

/**
 * Цикл автоподбора PID: отправил → дождался подтверждения → собрал окно телеметрии →
 * пересчитал → отправил снова. По сходимости финальные значения фиксируются на устройстве.
 *
 * Почему последовательный цикл, а не подписка на поток: изменение коэффициентов должно
 * быть привязано к отклику системы на **предыдущую** запись. Иначе новая тройка считалась
 * бы по данным, которые ещё не успели на неё отреагировать, и подбор «дёргался» бы сам
 * по себе.
 *
 * Живёт на уровне приложения (см. `AppContainer`), поэтому подбор продолжается при закрытом
 * экране и останавливается только кнопкой, сходимостью, предохранителем или потерей связи.
 */
class PidAutoTuner(
    private val _repository: BLERepository,
    private val _store: PidSettingsStore,
    private val _scope: CoroutineScope,
    private val _clock: () -> Long = System::currentTimeMillis,
) {

    private val _state = MutableStateFlow(
        PidSessionState(
            current = _repository.controlData.value.cruise.pid,
            baseline = _store.loadBaseline() ?: _repository.controlData.value.cruise.pid,
            optimal = _store.loadOptimal(),
        ),
    )
    val state: StateFlow<PidSessionState> = _state.asStateFlow()

    private var _job: Job? = null

    /** Что именно мы отправили последним: по нему распознаётся ручная правка коэффициентов. */
    private var _sentPid: PID? = null
    private var _lastSentAt = 0L

    private val _errorHistory = ArrayDeque<HistoryRecord<Float>>()
    private var _lastHistoryAt = 0L
    private var _lastMetrics = ResponseMetrics()

    init {
        _repository.telemetry
            .onEach(::publishLive)
            .launchIn(_scope)

        _repository.controlData
            .onEach(::onControlData)
            .launchIn(_scope)
    }

    // ------------------------------------------------------------------ управление

    /** Запускает подбор от текущих коэффициентов устройства. */
    fun start() {
        if (_job?.isActive == true) return

        val startPid = _repository.controlData.value.cruise.pid
        _store.saveBaseline(startPid)
        _sentPid = null
        _lastSentAt = 0L
        _errorHistory.clear()

        _state.update {
            it.copy(
                phase = PidSessionPhase.SENDING,
                current = startPid,
                baseline = startPid,
                metrics = ResponseMetrics(),
                lastReason = null,
                iteration = 0,
                freezeReason = null,
            )
        }

        _job = _scope.launch { runSession(startPid) }
    }

    /** Останавливает подбор. Оптимум при этом не сохраняется: объявлять его нечем. */
    fun stop(reason: FreezeReason? = null) {
        _job?.cancel()
        _job = null
        _state.update { it.copy(phase = PidSessionPhase.IDLE, freezeReason = reason) }
    }

    fun applyOptimal() {
        _state.value.optimal?.let { applyPid(it.pid) }
    }

    fun applyBaseline() {
        applyPid(_store.loadBaseline() ?: _state.value.baseline)
    }

    /** Фиксирует текущие коэффициенты на устройстве и как оптимум — ручное сохранение. */
    fun saveCurrent() {
        val pid = _state.value.current
        _scope.launch { save(pid, _lastMetrics.score) }
    }

    // ------------------------------------------------------------------ цикл подбора

    private suspend fun runSession(startPid: PID) {
        var pid = startPid
        var iteration = 0
        var settledWindows = 0
        var echoFailures = 0

        while (currentCoroutineContext().isActive) {
            if (iteration >= PidAdaptationConstants.MAX_ITERATIONS) break

            awaitGateOpen()

            // 1. Отправляем коэффициенты и ждём, что устройство их приняло.
            _state.update { it.copy(phase = PidSessionPhase.SENDING) }
            awaitSendInterval()
            send(pid)

            _state.update { it.copy(phase = PidSessionPhase.AWAITING_ECHO) }
            if (!awaitEcho(pid)) {
                echoFailures++
                _state.update {
                    it.copy(phase = PidSessionPhase.PAUSED, freezeReason = FreezeReason.NO_ECHO)
                }
                if (echoFailures >= MAX_ECHO_FAILURES) break
                delay(PidAdaptationConstants.ECHO_TIMEOUT_MS.milliseconds)
                continue
            }
            echoFailures = 0

            // 2. Собираем отклик на отправленное.
            _state.update { it.copy(phase = PidSessionPhase.COLLECTING) }
            val samples = collectWindow()
            val reason = gate(_repository.telemetry.value)
            if (reason != null) {
                _state.update { it.copy(phase = PidSessionPhase.PAUSED, freezeReason = reason) }
                continue
            }
            if (samples.size < CruiseResponseAnalyzer.MIN_SAMPLES) continue

            // 3. Считаем метрики и решаем, что делать с коэффициентами.
            _state.update { it.copy(phase = PidSessionPhase.TUNING) }
            val metrics = CruiseResponseAnalyzer.analyze(samples, correctionLimit())
            _lastMetrics = metrics
            _state.update { it.copy(metrics = metrics) }

            if (metrics.isSaturated) {
                _state.update {
                    it.copy(phase = PidSessionPhase.PAUSED, freezeReason = FreezeReason.SATURATED)
                }
                continue
            }

            val decision = PidAdaptationStrategy.decide(pid, metrics)
            if (decision == null) {
                settledWindows = if (metrics.isWithinTolerance) settledWindows + 1 else 0
                _state.update { it.copy(lastReason = null) }

                if (settledWindows >= PidAdaptationConstants.SETTLED_WINDOWS) {
                    save(pid, metrics.score)
                    return
                }
                continue
            }

            settledWindows = 0
            val proposed = PidSafetyGovernor.govern(pid, decision.pid, startPid)
            if (proposed.matches(pid)) continue

            pid = proposed
            iteration++
            _state.update {
                it.copy(current = pid, lastReason = decision.reason, iteration = iteration)
            }
        }

        _state.update { it.copy(phase = PidSessionPhase.IDLE) }
    }

    /** Ждёт, пока предохранители разрешат запись; в ожидании показывает причину. */
    private suspend fun awaitGateOpen() {
        val gate = _repository.connectionState.combine(_repository.telemetry) { state, telemetry ->
            PidSafetyGovernor.freezeReason(state, telemetry)
        }

        val blocked = gate.first()
        if (blocked != null) {
            _state.update { it.copy(phase = PidSessionPhase.PAUSED, freezeReason = blocked) }
            gate.first { it == null }
        }

        _state.update { it.copy(freezeReason = null) }
    }

    private fun gate(telemetry: SystemTelemetry): FreezeReason? =
        PidSafetyGovernor.freezeReason(_repository.connectionState.value, telemetry)

    private suspend fun awaitSendInterval() {
        if (_lastSentAt <= 0L) return

        val elapsed = _clock() - _lastSentAt
        val remaining = PidAdaptationConstants.MIN_SEND_INTERVAL_MS - elapsed
        if (remaining > 0L) delay(remaining.milliseconds)
    }

    /** Подтверждение записи: устройство возвращает записанное значение тем же путём. */
    private suspend fun awaitEcho(pid: PID): Boolean = withTimeoutOrNull(
        PidAdaptationConstants.ECHO_TIMEOUT_MS
    ) {
        _repository.controlData.first { it.cruise.pid.matches(pid) }
        true
    } ?: false

    /** Окно отклика: копим замеры, пока предохранители открыты и не истекло время окна. */
    private suspend fun collectWindow(): List<PidSample> {
        val samples = mutableListOf<PidSample>()

        withTimeoutOrNull(PidAdaptationConstants.WINDOW_MS) {
            _repository.telemetry
                .takeWhile { telemetry -> gate(telemetry) == null }
                .collect { telemetry -> samples += telemetry.cruise.toSample(_clock()) }
        }

        return samples
    }

    private fun send(pid: PID) {
        _sentPid = pid
        _lastSentAt = _clock()
        _repository.sendControlData(controlDataWith(pid))
        _state.update { it.copy(current = pid) }
    }

    /** Фиксация оптимума: запись в устройство + сохранение на диск, если стало лучше. */
    private suspend fun save(pid: PID, score: Float?) {
        _state.update { it.copy(phase = PidSessionPhase.SAVING) }

        _sentPid = pid
        _lastSentAt = _clock()
        // Отдельной команды сохранения в протоколе нет: запись контроллер запоминает сам.
        _repository.sendControlData(controlDataWith(pid))

        val confirmed = withTimeoutOrNull(PidAdaptationConstants.SAVE_TIMEOUT_MS) {
            _repository.controlData.first { it.cruise.pid.matches(pid) }
            true
        } ?: false

        if (!confirmed) {
            _state.update {
                it.copy(phase = PidSessionPhase.PAUSED, freezeReason = FreezeReason.NO_ECHO)
            }
            return
        }

        val previous = _store.loadOptimal()
        val previousScore = previous?.score

        // Без измеренного окна объявить настройки «оптимальными» нельзя: сохраняем их
        // только если до этого ничего не было, и без оценки качества.
        val better = when {
            score == null -> previous == null
            previousScore == null -> true
            else -> score <= previousScore
        }

        if (better) {
            _store.saveOptimal(
                OptimalPidSettings(pid = pid, score = score, savedAtMs = _clock())
            )
        }

        _state.update {
            it.copy(
                phase = PidSessionPhase.CONVERGED,
                current = pid,
                optimal = _store.loadOptimal(),
                freezeReason = null,
            )
        }
    }

    private fun applyPid(pid: PID) {
        if (_job?.isActive == true) stop()

        _repository.sendControlData(controlDataWith(pid))
        _state.update { it.copy(current = pid) }
    }

    // ------------------------------------------------------------------ живые данные

    private fun onControlData(data: ControlData) {
        val pid = data.cruise.pid
        val sent = _sentPid

        // Коэффициенты переписал кто-то кроме нас — подбор уступает пользователю.
        if (_job?.isActive == true && sent != null && !pid.matches(sent)) {
            stop(FreezeReason.MANUAL_OVERRIDE)
            return
        }

        _state.update { current -> if (current.isRunning) current else current.copy(current = pid) }
    }

    /**
     * Живые параметры обновляются на каждом пакете, а снимок истории для графика — не чаще
     * [HISTORY_PUBLISH_INTERVAL_MS]: Canvas не должен перерисовываться десять раз в секунду.
     */
    private fun publishLive(telemetry: SystemTelemetry) {
        val now = _clock()

        _errorHistory.addLast(HistoryRecord(telemetry.cruise.error, now))
        while (_errorHistory.isNotEmpty() &&
            _errorHistory.first().timestamp < now - HISTORY_WINDOW_MS
        ) {
            _errorHistory.removeFirst()
        }

        val publishHistory = now - _lastHistoryAt >= HISTORY_PUBLISH_INTERVAL_MS
        if (publishHistory) _lastHistoryAt = now

        _state.update { current ->
            current.copy(
                targetSpeed = telemetry.cruise.targetSpeed,
                currentSpeed = telemetry.cruise.currentSpeed,
                error = telemetry.cruise.error,
                correction = telemetry.cruise.correction,
                errorHistory = if (publishHistory) _errorHistory.toList() else current.errorHistory,
                historyVersion = if (publishHistory) now else current.historyVersion,
            )
        }
    }

    private fun controlDataWith(pid: PID): ControlData {
        val data = _repository.controlData.value
        return data.copy(cruise = data.cruise.copy(pid = pid))
    }

    private fun correctionLimit(): Float {
        val cruise = _repository.controlData.value.cruise
        return maxOf(cruise.limiterUp, cruise.limiterDown).toFloat()
    }

    private companion object {
        /** Сколько секунд ошибки держим для графика. */
        const val HISTORY_WINDOW_MS = 60_000L

        /** Как часто публикуем снимок истории: 4 Гц достаточно для плавной кривой. */
        const val HISTORY_PUBLISH_INTERVAL_MS = 250L

        /** Столько подряд неотвеченных записей — и подбор останавливается. */
        const val MAX_ECHO_FAILURES = 3
    }
}
