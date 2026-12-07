package by.jadjer.etcu.ui.features.main

import by.jadjer.etcu.domain.model.ble.ConnectionState
import by.jadjer.etcu.fakes.FakeBLERepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModelTest {

    private val _repository = FakeBLERepository()
    private lateinit var _viewModel: MainViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(StandardTestDispatcher())
        _viewModel = MainViewModel(_repository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `retryConnection calls repository autoConnect`() {
        _viewModel.retryConnection()
        assertEquals(1, _repository.autoConnectCalls)
    }

    @Test
    fun `forgetDevice calls repository forgetDevice`() {
        _viewModel.forgetDevice()
        assertEquals(1, _repository.forgetCalls)
    }

    @Test
    fun `isBonded is true when repository reports bonded device`() = runTest {
        _repository.isBondedValue = true
        _repository.isManualForget.value = false

        val viewModel = MainViewModel(_repository)
        advanceUntilIdle()

        assertTrue(viewModel.isBonded.value)
    }

    @Test
    fun `isBonded is false after manual forget`() = runTest {
        _repository.isBondedValue = true
        _repository.isManualForget.value = true

        val viewModel = MainViewModel(_repository)
        advanceUntilIdle()

        assertFalse(viewModel.isBonded.value)
    }

    @Test
    fun `isBonded is false when repository has no bonded device`() = runTest {
        _repository.isBondedValue = false
        _repository.isManualForget.value = false

        val viewModel = MainViewModel(_repository)
        advanceUntilIdle()

        assertFalse(viewModel.isBonded.value)
    }

    @Test
    fun `connectionState flow properly emits values from repository`() = runTest {
        assertEquals(ConnectionState.Disconnected, _viewModel.connectionState.value)

        _repository.connectionState.value = ConnectionState.Ready
        assertEquals(ConnectionState.Ready, _viewModel.connectionState.value)
    }
}
