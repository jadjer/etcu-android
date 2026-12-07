package by.jadjer.etcu.features.device.ui

import by.jadjer.etcu.domain.model.control.ControlConstants
import by.jadjer.etcu.domain.model.control.ControlData
import by.jadjer.etcu.domain.model.control.Cruise
import by.jadjer.etcu.domain.model.control.OperatingMode
import by.jadjer.etcu.domain.model.control.PID
import by.jadjer.etcu.domain.model.telemetry.SystemTelemetry
import by.jadjer.etcu.fakes.FakeBLERepository
import by.jadjer.etcu.features.device.DeviceViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import kotlin.time.Duration.Companion.milliseconds

@OptIn(ExperimentalCoroutinesApi::class)
class DeviceViewModelTest {

    private val _repository = FakeBLERepository()
    private lateinit var _viewModel: DeviceViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(StandardTestDispatcher())
        _viewModel = DeviceViewModel(_repository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `forgetDevice calls repository forgetDevice`() {
        _viewModel.forgetDevice()
        assertEquals(1, _repository.forgetCalls)
    }

    @Test
    fun `flows correctly reflect changes in repository`() = runTest {
        backgroundScope.launch { _viewModel.controlData.collect {} }
        backgroundScope.launch { _viewModel.operatingMode.collect {} }
        backgroundScope.launch { _viewModel.errorCount.collect {} }

        assertEquals(ControlData(), _viewModel.controlData.value)
        assertEquals(OperatingMode.CUSTOM, _viewModel.operatingMode.value)
        assertEquals(0, _viewModel.errorCount.value)

        val newControlData = ControlData(servoMax = 600) // 600 соответствует NORMAL
        _repository.controlData.value = newControlData
        _repository.telemetry.value = SystemTelemetry()

        advanceTimeBy(60.milliseconds)

        assertEquals(newControlData, _viewModel.controlData.value)
        assertEquals(OperatingMode.NORMAL, _viewModel.operatingMode.value)
        assertEquals(0, _viewModel.errorCount.value)
    }

    @Test
    fun `updateServoRange sends new ranges after debounce`() = runTest {
        _viewModel.updateServoRange(10, 100)

        advanceTimeBy((ControlConstants.UPDATE_DELAY_MS - 10).milliseconds)
        assertTrue("До истечения задержки запись не нужна", _repository.sentControlData.isEmpty())

        advanceTimeBy(20.milliseconds)
        assertEquals(
            listOf(ControlData(servoMin = 10, servoMax = 100)),
            _repository.sentControlData,
        )
    }

    @Test
    fun `updateOperatingMode sends the mode servo maximum`() = runTest {
        _viewModel.updateOperatingMode(OperatingMode.SPORT) // максимум SPORT — 900

        advanceTimeBy((ControlConstants.UPDATE_DELAY_MS + 10).milliseconds)
        assertEquals(listOf(ControlData(servoMax = 900)), _repository.sentControlData)
    }

    @Test
    fun `updateAccRange sends new ranges`() = runTest {
        _viewModel.updateAccRange(20, 200)

        advanceTimeBy((ControlConstants.UPDATE_DELAY_MS + 10).milliseconds)
        assertEquals(
            listOf(ControlData(acceleratorMin = 20, acceleratorMax = 200)),
            _repository.sentControlData
        )
    }

    @Test
    fun `updateCruisePID sends new coefficients`() = runTest {
        _viewModel.updateCruisePID(1f, 2f, 3f)

        advanceTimeBy((ControlConstants.UPDATE_DELAY_MS + 10).milliseconds)
        assertEquals(
            listOf(ControlData(cruise = Cruise(pid = PID(1f, 2f, 3f)))),
            _repository.sentControlData
        )
    }

    @Test
    fun `updateCruiseRPMRange sends new limits`() = runTest {
        _viewModel.updateCruiseRPMRange(1000, 4000)

        advanceTimeBy((ControlConstants.UPDATE_DELAY_MS + 10).milliseconds)
        assertEquals(
            listOf(ControlData(cruise = Cruise(rpmMin = 1000, rpmMax = 4000))),
            _repository.sentControlData
        )
    }

    @Test
    fun `updateCruiseSpeedRange sends new limits`() = runTest {
        _viewModel.updateCruiseSpeedRange(30, 130)

        advanceTimeBy((ControlConstants.UPDATE_DELAY_MS + 10).milliseconds)
        assertEquals(
            listOf(ControlData(cruise = Cruise(speedMin = 30, speedMax = 130))),
            _repository.sentControlData
        )
    }

    @Test
    fun `updateCruiseLimiterUp sends new value`() = runTest {
        _viewModel.updateCruiseLimiterUp(5)

        advanceTimeBy((ControlConstants.UPDATE_DELAY_MS + 10).milliseconds)
        assertEquals(
            listOf(ControlData(cruise = Cruise(limiterUp = 5))),
            _repository.sentControlData
        )
    }

    @Test
    fun `updateCruiseLimiterDown sends new value`() = runTest {
        _viewModel.updateCruiseLimiterDown(10)

        advanceTimeBy((ControlConstants.UPDATE_DELAY_MS + 10).milliseconds)
        assertEquals(
            listOf(ControlData(cruise = Cruise(limiterDown = 10))),
            _repository.sentControlData
        )
    }

    @Test
    fun `rapid changes collapse into a single write`() = runTest {
        _viewModel.updateServoRange(10, 100)
        _viewModel.updateServoRange(20, 200)
        _viewModel.updateServoRange(30, 300)

        advanceTimeBy((ControlConstants.UPDATE_DELAY_MS + 10).milliseconds)

        assertEquals(
            listOf(ControlData(servoMin = 30, servoMax = 300)),
            _repository.sentControlData
        )
    }
}
