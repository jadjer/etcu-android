package by.jadjer.etcu.features.pid

import by.jadjer.etcu.domain.model.ble.ConnectionState
import by.jadjer.etcu.domain.model.control.ControlData
import by.jadjer.etcu.domain.model.control.Cruise
import by.jadjer.etcu.domain.model.control.OptimalPidSettings
import by.jadjer.etcu.domain.model.control.PID
import by.jadjer.etcu.domain.model.telemetry.CruiseTelemetry
import by.jadjer.etcu.domain.model.telemetry.SystemStatusTelemetry
import by.jadjer.etcu.domain.model.telemetry.SystemTelemetry
import by.jadjer.etcu.domain.repository.PidSettingsStore
import by.jadjer.etcu.fakes.FakeBLERepository
import by.jadjer.etcu.features.pid.domain.FreezeReason
import by.jadjer.etcu.features.pid.domain.PidSessionPhase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/**
 * Цикл подбора на фейковом репозитории с виртуальным временем.
 *
 * Фейк возвращает записанное значение в `controlData`, как это делает устройство,
 * поэтому проверяется именно последовательность «отправка → подтверждение → окно → правка».
 */
@OptIn(ExperimentalCoroutinesApi::class)
class PidAutoTunerTest {

    private val startPid = PID(p = 1.2f, i = 0.3f, d = 0.05f)

    @Test
    fun `does nothing until started`() = runTest {
        val repository = readyRepository()
        val tuner = createTuner(repository)

        repository.telemetry.value = telemetry(error = 5f, tick = 1)
        advanceTimeBy(10.seconds)

        assertTrue(repository.sentControlData.isEmpty())
        assertEquals(PidSessionPhase.IDLE, tuner.state.value.phase)
    }

    @Test
    fun `tuning sends coefficients and waits for confirmation`() = runTest {
        val repository = readyRepository()
        val store = FakePidSettingsStore()
        val tuner = createTuner(repository, store)

        tuner.start()
        startEmitting(repository, error = 5f)
        advanceTimeBy(8.seconds)

        assertEquals(startPid, repository.sentControlData.first().cruise.pid)
        assertTrue("ожидалась хотя бы одна коррекция", repository.sentControlData.size >= 2)
        assertNull("оптимум не должен сохраняться до сходимости", store.optimal)
        // Остальные поля настроек подбор не затирает.
        assertEquals(120, repository.sentControlData.last().cruise.speedMax)
    }

    @Test
    fun `converged tuning saves optimal settings`() = runTest {
        val repository = readyRepository()
        val store = FakePidSettingsStore()
        val tuner = createTuner(repository, store)

        tuner.start()
        startEmitting(repository, error = 0f)
        advanceTimeBy(45.seconds)

        assertEquals(PidSessionPhase.CONVERGED, tuner.state.value.phase)
        assertEquals(startPid, store.optimal?.pid)
        // Финальная фиксация идёт тем же путём, что и обычная запись: отдельной
        // команды сохранения в протоколе нет.
        assertEquals(startPid, repository.sentControlData.last().cruise.pid)
    }

    @Test
    fun `guard blocks writes and reports the pause`() = runTest {
        val repository = readyRepository()
        val tuner = createTuner(repository)

        repository.telemetry.value = telemetry(error = 5f, guardActive = true, tick = 1)
        tuner.start()
        advanceTimeBy(5.seconds)

        assertTrue(repository.sentControlData.isEmpty())
        assertEquals(PidSessionPhase.PAUSED, tuner.state.value.phase)
        assertEquals(FreezeReason.GUARD_ACTIVE, tuner.state.value.freezeReason)
    }

    @Test
    fun `manual coefficient change stops tuning`() = runTest {
        val repository = readyRepository()
        val tuner = createTuner(repository)

        tuner.start()
        startEmitting(repository, error = 5f)
        advanceTimeBy(1.seconds)

        repository.controlData.value = ControlData(cruise = Cruise(pid = PID(9f, 9f, 9f)))
        runCurrent()

        assertEquals(PidSessionPhase.IDLE, tuner.state.value.phase)
        assertEquals(FreezeReason.MANUAL_OVERRIDE, tuner.state.value.freezeReason)
    }

    private fun TestScope.createTuner(
        repository: FakeBLERepository,
        store: PidSettingsStore = FakePidSettingsStore(),
    ) = PidAutoTuner(
        _repository = repository,
        _store = store,
        _scope = backgroundScope,
        _clock = { testScheduler.currentTime },
    )

    private fun readyRepository() = FakeBLERepository().apply {
        connectionState.value = ConnectionState.Ready
        controlData.value = ControlData(
            cruise = Cruise(
                pid = startPid,
                rpmMin = 1_800,
                rpmMax = 6_000,
                speedMin = 40,
                speedMax = 120,
                limiterUp = 5,
                limiterDown = 10,
            ),
        )
        telemetry.value = telemetry(error = 0f)
    }

    private fun TestScope.startEmitting(repository: FakeBLERepository, error: Float) {
        backgroundScope.launch {
            var tick = 0
            while (isActive) {
                repository.telemetry.value = telemetry(error = error, tick = tick++)
                delay(100.milliseconds)
            }
        }
    }

    private fun telemetry(
        error: Float,
        guardActive: Boolean = false,
        tick: Int = 0,
    ) = SystemTelemetry(
        status = SystemStatusTelemetry(isGuardActive = guardActive),
        cruise = CruiseTelemetry(
            isEnabled = true,
            isActivated = true,
            error = error,
            correction = 1f,
            targetSpeed = 80,
            // Значение меняется от тика к тику: иначе StateFlow не выпустит новое событие.
            currentSpeed = 79 - (tick % 2),
        ),
    )

    private class FakePidSettingsStore : PidSettingsStore {

        var baseline: PID? = null
        var optimal: OptimalPidSettings? = null

        override fun saveBaseline(pid: PID) {
            baseline = pid
        }

        override fun loadBaseline(): PID? = baseline

        override fun saveOptimal(settings: OptimalPidSettings) {
            optimal = settings
        }

        override fun loadOptimal(): OptimalPidSettings? = optimal
    }
}
