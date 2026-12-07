package by.jadjer.etcu.features.ota.ui

import by.jadjer.etcu.core.resources.R
import by.jadjer.etcu.data.ble.BLEConstants
import by.jadjer.etcu.domain.model.ble.ConnectionState
import by.jadjer.etcu.features.ota.domain.FirmwareRelease
import by.jadjer.etcu.domain.model.ota.OTAStatus
import by.jadjer.etcu.domain.model.system.SystemInfo
import by.jadjer.etcu.domain.util.Resource
import by.jadjer.etcu.domain.util.UiMessage
import by.jadjer.etcu.fakes.FakeBLERepository
import by.jadjer.etcu.fakes.FakeOTARepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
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
class OtaViewModelTest {

    private val _ble = FakeBLERepository()
    private val _ota = FakeOTARepository()

    @Before
    fun setUp() {
        Dispatchers.setMain(StandardTestDispatcher())
        _ble.connectionState.value = ConnectionState.Ready
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `checkForUpdates reports newer release`() = runTest {
        _ota.release = Resource.Success(release("v1.2.10"))
        val viewModel = createViewModel()

        viewModel.checkForUpdates("1.2.9")
        advanceUntilIdle()

        val state = viewModel.state.value
        assertTrue("Ожидалось UpdateAvailable, получено $state", state is OTAState.UpdateAvailable)
        assertEquals("v1.2.10", (state as OTAState.UpdateAvailable).latestVersion)
    }

    @Test
    fun `checkForUpdates reports up to date for same version`() = runTest {
        _ota.release = Resource.Success(release("v1.2.9"))
        val viewModel = createViewModel()

        viewModel.checkForUpdates("1.2.9")
        advanceUntilIdle()

        assertEquals(OTAState.UpToDate, viewModel.state.value)
    }

    @Test
    fun `upload finishes when every chunk is acknowledged`() = runTest {
        val firmware = ByteArray(BLEConstants.OTA_PAYLOAD_SIZE * 3)
        _ota.firmware = Resource.Success(firmware)

        val viewModel = createViewModel()
        viewModel.startUpdate(URL, firmware.size.toLong(), SHA)

        repeat(3) { _ble.ack(OTAStatus.READY_FOR_NEXT) }
        _ble.ack(OTAStatus.COMPLETED)
        advanceUntilIdle()

        assertEquals(OTAState.Success, viewModel.state.value)
        assertEquals(3, _ble.sentChunks.size)
        assertEquals(SHA, _ota.lastExpectedSha256)
    }

    @Test
    fun `upload fails with timeout error when device stops acknowledging`() = runTest {
        val firmware = ByteArray(BLEConstants.OTA_PAYLOAD_SIZE * 3)
        _ota.firmware = Resource.Success(firmware)

        val viewModel = createViewModel()
        viewModel.startUpdate(URL, firmware.size.toLong(), SHA)

        // Подтверждение только на первый блок — дальше устройство «молчит».
        _ble.ack(OTAStatus.READY_FOR_NEXT)
        advanceUntilIdle()

        val state = viewModel.state.value
        assertTrue("Ожидалась ошибка, получено $state", state is OTAState.Error)
        assertEquals(R.string.ota_error_ack_timeout, (state as OTAState.Error).message.resId)
    }

    @Test
    fun `upload is not started when firmware cannot be verified`() = runTest {
        _ota.firmware = Resource.Error(UiMessage(R.string.ota_error_digest_mismatch))

        val viewModel = createViewModel()
        viewModel.startUpdate(URL, 1_000L, SHA)
        advanceUntilIdle()

        val state = viewModel.state.value
        assertTrue("Ожидалась ошибка, получено $state", state is OTAState.Error)
        assertEquals(R.string.ota_error_digest_mismatch, (state as OTAState.Error).message.resId)
        assertTrue("Ни один блок не должен уйти в устройство", _ble.sentChunks.isEmpty())
    }

    @Test
    fun `upload is aborted when connection is lost`() = runTest {
        val firmware = ByteArray(BLEConstants.OTA_PAYLOAD_SIZE * 3)
        _ota.firmware = Resource.Success(firmware)

        val viewModel = createViewModel()
        viewModel.startUpdate(URL, firmware.size.toLong(), SHA)
        advanceTimeBy(100.milliseconds)

        _ble.connectionState.value = ConnectionState.Disconnected
        advanceUntilIdle()

        val state = viewModel.state.value
        assertTrue("Ожидалась ошибка, получено $state", state is OTAState.Error)
        assertEquals(R.string.ota_error_connection_lost, (state as OTAState.Error).message.resId)
    }

    @Test
    fun `loadReleases shows every available firmware`() = runTest {
        // Без подключения к устройству: список версий не должен зависеть от связи.
        _ble.connectionState.value = ConnectionState.Disconnected
        _ble.systemInfo.value = SystemInfo(firmwareVersion = "1.2.9")
        _ota.releases = Resource.Success(listOf(release("v1.3.0"), release("v1.2.9")))

        val viewModel = createViewModel()
        viewModel.loadReleases()
        advanceUntilIdle()

        val state = viewModel.state.value
        assertTrue("Ожидался список прошивок, получено $state", state is OTAState.BrowsingReleases)
        state as OTAState.BrowsingReleases
        assertEquals("1.2.9", state.currentVersion)
        assertEquals(listOf("v1.3.0", "v1.2.9"), state.releases.map { it.version })
    }

    @Test
    fun `loadReleases reports error when list is unavailable`() = runTest {
        _ble.connectionState.value = ConnectionState.Disconnected
        _ota.releases = Resource.Error(UiMessage(R.string.ota_error_github_rate_limit))

        val viewModel = createViewModel()
        viewModel.loadReleases()
        advanceUntilIdle()

        val state = viewModel.state.value
        assertTrue("Ожидалась ошибка, получено $state", state is OTAState.Error)
        assertEquals(R.string.ota_error_github_rate_limit, (state as OTAState.Error).message.resId)
    }

    @Test
    fun `selectRelease opens details of chosen version`() = runTest {
        _ble.connectionState.value = ConnectionState.Disconnected
        _ble.systemInfo.value = SystemInfo(firmwareVersion = "1.2.9")

        val viewModel = createViewModel()
        viewModel.selectRelease(release("v1.1.0"))

        val state = viewModel.state.value
        assertTrue("Ожидалось описание версии, получено $state", state is OTAState.UpdateAvailable)
        state as OTAState.UpdateAvailable
        assertEquals("v1.1.0", state.latestVersion)
        assertEquals("1.2.9", state.currentVersion)
        assertEquals(1_000L, state.size)
        assertEquals(SHA, state.sha256)
    }

    @Test
    fun `release list survives connection changes`() = runTest {
        _ble.connectionState.value = ConnectionState.Disconnected
        _ota.releases = Resource.Success(listOf(release("v1.3.0")))

        val viewModel = createViewModel()
        viewModel.loadReleases()
        advanceUntilIdle()

        _ble.connectionState.value = ConnectionState.Ready
        advanceUntilIdle()
        _ble.connectionState.value = ConnectionState.Disconnected
        advanceUntilIdle()

        assertTrue(
            "Список прошивок не должен сбрасываться при потере связи",
            viewModel.state.value is OTAState.BrowsingReleases,
        )
    }

    private fun createViewModel() = OtaViewModel(_ble, _ota)

    private fun release(version: String) = FirmwareRelease(
        version = version,
        name = "Release $version",
        description = null,
        downloadUrl = URL,
        size = 1_000L,
        sha256 = SHA,
    )

    private companion object {
        const val URL = "https://example.com/firmware.bin"
        const val SHA = "0000000000000000000000000000000000000000000000000000000000000000"
    }
}
