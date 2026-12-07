package by.jadjer.etcu.features.calibration.ui

import by.jadjer.etcu.domain.model.calibration.CalibrationRange
import by.jadjer.etcu.domain.model.control.ControlData
import by.jadjer.etcu.domain.model.telemetry.AcceleratorTelemetry
import by.jadjer.etcu.domain.model.telemetry.SystemTelemetry
import by.jadjer.etcu.fakes.FakeBLERepository
import by.jadjer.etcu.fakes.FakeCalibrationSafetyStore
import by.jadjer.etcu.features.calibration.CalibrationViewModel
import by.jadjer.etcu.features.calibration.HALL_MAX
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CalibrationViewModelTest {

    private val _repository = FakeBLERepository()
    private val _safety = FakeCalibrationSafetyStore()

    @Before
    fun setUp() {
        Dispatchers.setMain(StandardTestDispatcher())
        _repository.controlData.value = ControlData(servoMin = 100, servoMax = 600)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `entering calibration stores previous limits and unlocks servo`() {
        CalibrationViewModel(_repository, _safety)

        assertEquals(1, _safety.unlockCalls)
        assertEquals(CalibrationRange(min = 100, max = 600), _safety.savedRange)
        assertTrue(_safety.isCalibrationSessionActive)
        assertEquals(
            listOf(ControlData(servoMin = 0, servoMax = 1000)),
            _repository.sentControlData,
        )
    }

    @Test
    fun `detected hall range tracks minimum and maximum`() = runTest {
        val viewModel = CalibrationViewModel(_repository, _safety)
        backgroundScope.launch { viewModel.uiState.collect {} }

        _repository.telemetry.value = telemetry(hallA = 250, hallB = 400)
        advanceUntilIdle()

        _repository.telemetry.value = telemetry(hallA = 800, hallB = 200)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(CalibrationRange(min = 250, max = 800), state.detectedHallA)
        assertEquals(CalibrationRange(min = 200, max = 400), state.detectedHallB)
    }

    @Test
    fun `applyDetected keeps a safety margin from measured edges`() = runTest {
        val viewModel = CalibrationViewModel(_repository, _safety)
        backgroundScope.launch { viewModel.uiState.collect {} }

        _repository.telemetry.value = telemetry(hallA = 250, hallB = 400)
        advanceUntilIdle()
        _repository.telemetry.value = telemetry(hallA = 800, hallB = 200)
        advanceUntilIdle()

        viewModel.applyDetected()
        advanceUntilIdle()

        val editing = viewModel.uiState.value.editingCalibration
        assertEquals(CalibrationRange(min = 300, max = 750), editing.hallA)
        assertEquals(CalibrationRange(min = 250, max = 350), editing.hallB)
    }

    @Test
    fun `resetDetection clears measured ranges`() = runTest {
        val viewModel = CalibrationViewModel(_repository, _safety)
        backgroundScope.launch { viewModel.uiState.collect {} }

        _repository.telemetry.value = telemetry(hallA = 250, hallB = 400)
        advanceUntilIdle()

        viewModel.resetDetection()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(CalibrationRange(min = HALL_MAX, max = 0), state.detectedHallA)
        assertEquals(CalibrationRange(min = HALL_MAX, max = 0), state.detectedHallB)
    }

    @Test
    fun `saveCalibration sends edited calibration data`() = runTest {
        val viewModel = CalibrationViewModel(_repository, _safety)

        viewModel.updateHallA(300, 750)
        viewModel.saveCalibration()

        assertEquals(1, _repository.sentCalibrationData.size)
        assertEquals(
            CalibrationRange(min = 300, max = 750),
            _repository.sentCalibrationData.single().hallA
        )
    }

    private fun telemetry(hallA: Int, hallB: Int) = SystemTelemetry(
        accelerator = AcceleratorTelemetry(hallA = hallA, hallB = hallB, position = 0)
    )
}
