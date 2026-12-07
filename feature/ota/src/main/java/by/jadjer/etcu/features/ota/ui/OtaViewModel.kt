package by.jadjer.etcu.features.ota.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import by.jadjer.etcu.core.resources.R
import by.jadjer.etcu.data.ble.BLEConstants
import by.jadjer.etcu.domain.model.ota.OTAChunk
import by.jadjer.etcu.domain.model.ota.OTAStatus
import by.jadjer.etcu.domain.repository.BLERepository
import by.jadjer.etcu.features.ota.domain.FirmwareRelease
import by.jadjer.etcu.features.ota.domain.FirmwareVersion
import by.jadjer.etcu.features.ota.domain.OTARepository
import by.jadjer.etcu.domain.util.Resource
import by.jadjer.etcu.domain.util.UiMessage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration.Companion.seconds

class OtaViewModel(
    private val _bleRepository: BLERepository,
    private val _otaRepository: OTARepository,
) : ViewModel() {

    private val _state = MutableStateFlow<OTAState>(OTAState.Idle)
    val state = _state.asStateFlow()

    private var _firmwareData: ByteArray? = null
    private var _totalChunks = 0
    private var _hasCheckedUpdates = false
    private var _uploadJob: Job? = null

    init {
        _bleRepository.connectionState
            .onEach { connState ->
                if (connState.isReady) return@onEach

                if (_uploadJob?.isActive == true) {
                    abortUpload(UiMessage(R.string.ota_error_connection_lost))
                } else if (_state.value is OTAState.Error) {
                    // Сообщение об ошибке остаётся на экране, пока пользователь его не увидит:
                    // сброс состояния при каждом изменении подключения его бы затирал.
                    return@onEach
                } else if (!connState.isBusy && !_state.value.isReleaseList) {
                    // Список прошивок не требует подключения к устройству — не закрываем его.
                    resetOtaState()
                }
            }
            .launchIn(viewModelScope)

        combine(_bleRepository.connectionState, _bleRepository.systemInfo) { connState, info ->
            if (
                connState.isReady &&
                info.firmwareVersion.isNotBlank() &&
                (info.firmwareVersion != UNKNOWN_VERSION) &&
                (_state.value == OTAState.Idle) &&
                !_hasCheckedUpdates
            ) {
                _hasCheckedUpdates = true
                checkForUpdates(info.firmwareVersion)
            }
        }.launchIn(viewModelScope)
    }

    private fun resetOtaState() {
        _state.value = OTAState.Idle
        _firmwareData = null
        _totalChunks = 0
        _hasCheckedUpdates = false
    }

    private fun abortUpload(message: UiMessage) {
        _uploadJob?.cancel()
        _uploadJob = null
        _firmwareData = null
        _totalChunks = 0
        _state.value = OTAState.Error(message)
    }

    fun checkForUpdates(currentVersion: String? = null) {
        viewModelScope.launch {
            _state.value = OTAState.CheckingUpdates
            val current = currentVersion ?: _bleRepository.systemInfo.value.firmwareVersion

            when (val result = _otaRepository.getLatestRelease()) {
                is Resource.Success -> {
                    val release = result.data
                    val currentVersion = current.ifEmpty { UNKNOWN_VERSION }

                    if (FirmwareVersion.isNewer(release.version, currentVersion)) {
                        _state.value = OTAState.UpdateAvailable(
                            currentVersion = current,
                            latestVersion = release.version,
                            description = release.description,
                            downloadUrl = release.downloadUrl,
                            size = release.size,
                            sha256 = release.sha256,
                        )
                    } else {
                        _state.value = OTAState.UpToDate
                    }
                }

                is Resource.Error -> _state.value = OTAState.Error(result.message)
            }
        }
    }

    /** Загружает все релизы с прошивками и показывает их списком. */
    fun loadReleases() {
        viewModelScope.launch {
            _state.value = OTAState.LoadingReleases

            when (val result = _otaRepository.getReleases()) {
                is Resource.Success -> _state.value = OTAState.BrowsingReleases(
                    currentVersion = _bleRepository.systemInfo.value.firmwareVersion,
                    releases = result.data,
                )

                is Resource.Error -> _state.value = OTAState.Error(result.message)
            }
        }
    }

    /** Показывает выбранную из списка версию с её описанием и кнопкой установки. */
    fun selectRelease(release: FirmwareRelease) {
        if (_uploadJob?.isActive == true) return

        _state.value = OTAState.UpdateAvailable(
            currentVersion = _bleRepository.systemInfo.value.firmwareVersion,
            latestVersion = release.version,
            description = release.description,
            downloadUrl = release.downloadUrl,
            size = release.size,
            sha256 = release.sha256,
        )
    }

    fun startUpdate(url: String, size: Long, sha256: String) {
        if (_uploadJob?.isActive == true) return

        _uploadJob = viewModelScope.launch {
            try {
                _state.value = OTAState.Downloading(0f)

                val result = _otaRepository.downloadFirmware(
                    url = url,
                    expectedSize = size,
                    expectedSha256 = sha256,
                ) { progress ->
                    if (_state.value is OTAState.Downloading) {
                        _state.value = OTAState.Downloading(progress)
                    }
                }

                when (result) {
                    is Resource.Success -> {
                        val data = result.data
                        if (data.isEmpty()) {
                            _state.value = OTAState.Error(UiMessage(R.string.ota_error_empty_file))
                            return@launch
                        }

                        _firmwareData = data
                        _totalChunks = ((data.size + BLEConstants.OTA_PAYLOAD_SIZE) - 1) /
                            BLEConstants.OTA_PAYLOAD_SIZE
                        uploadFirmware(data)
                    }

                    is Resource.Error -> _state.value = OTAState.Error(result.message)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.value = OTAState.Error(
                    UiMessage(R.string.ota_error_system, listOf(e.localizedMessage.orEmpty()))
                )
            } finally {
                _uploadJob = null
            }
        }
    }

    /**
     * Передаёт прошивку блоками, ожидая подтверждения на каждый блок.
     *
     * Раньше передача была «одноразовой цепочкой»: потерянное уведомление означало
     * вечное зависание на середине. Теперь на каждый блок отводится таймаут и
     * несколько повторных попыток, а любая неопределённость заканчивается ошибкой.
     */
    private suspend fun uploadFirmware(data: ByteArray) {
        var averageChunkMs = DEFAULT_CHUNK_ESTIMATE_MS

        for (index in 0 until _totalChunks) {
            var attempt = 0
            var acknowledged = false

            while ((attempt < MAX_CHUNK_ATTEMPTS) && !acknowledged) {
                val chunkStart = System.currentTimeMillis()
                if (!sendChunk(data, index, averageChunkMs)) return

                val ack = withTimeoutOrNull(ACK_TIMEOUT) { _bleRepository.otaFeedback.first() }

                when (ack) {
                    OTAStatus.READY_FOR_NEXT -> {
                        acknowledged = true
                        averageChunkMs =
                            (averageChunkMs + (System.currentTimeMillis() - chunkStart)) / 2
                    }

                    OTAStatus.COMPLETED -> {
                        // Устройство может подтвердить последний блок сразу завершением.
                        finish(OTAState.Success)
                        return
                    }

                    OTAStatus.ERROR -> {
                        finish(OTAState.Error(UiMessage(R.string.ota_error_device_firmware)))
                        return
                    }

                    else -> attempt++
                }
            }

            if (!acknowledged) {
                finish(OTAState.Error(UiMessage(R.string.ota_error_ack_timeout, listOf(index + 1))))
                return
            }
        }

        val finalStatus = withTimeoutOrNull(FINAL_TIMEOUT) { _bleRepository.otaFeedback.first() }
        finish(
            if (finalStatus == OTAStatus.COMPLETED) {
                OTAState.Success
            } else {
                OTAState.Error(UiMessage(R.string.ota_error_device_firmware))
            },
        )
    }

    private fun finish(state: OTAState) {
        _firmwareData = null
        _state.value = state
    }

    /** Отправляет блок и публикует прогресс. `false`, если отправка невозможна. */
    private fun sendChunk(data: ByteArray, index: Int, averageChunkMs: Long): Boolean {
        val start = index * BLEConstants.OTA_PAYLOAD_SIZE
        if (start >= data.size) return false

        val end = minOf(start + BLEConstants.OTA_PAYLOAD_SIZE, data.size)
        val payload = data.copyOfRange(start, end)

        _bleRepository.sendOtaChunk(
            OTAChunk(
                firmwareSize = data.size.toLong(),
                totalChunks = _totalChunks,
                chunkIndex = index,
                data = payload,
            ),
        )

        val sentChunks = index + 1
        _state.value = OTAState.Uploading(
            progress = sentChunks.toFloat() / _totalChunks,
            currentChunk = sentChunks,
            totalChunks = _totalChunks,
            firmwareSize = data.size.toLong(),
            estimatedTimeMs = (_totalChunks - sentChunks) * averageChunkMs,
        )

        return true
    }

    private val OTAState.isReleaseList: Boolean
        get() = (this is OTAState.BrowsingReleases) || (this is OTAState.LoadingReleases)

    private companion object {
        const val UNKNOWN_VERSION = "0.0.0"
        val ACK_TIMEOUT = 2.seconds
        // Устройству нужно время на запись и проверку последнего блока.
        val FINAL_TIMEOUT = 30.seconds
        const val MAX_CHUNK_ATTEMPTS = 3
        const val DEFAULT_CHUNK_ESTIMATE_MS = 100L
    }
}
