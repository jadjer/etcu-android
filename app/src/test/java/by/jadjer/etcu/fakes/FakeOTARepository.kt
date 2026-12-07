package by.jadjer.etcu.fakes

import by.jadjer.etcu.R
import by.jadjer.etcu.domain.model.ota.FirmwareRelease
import by.jadjer.etcu.domain.repository.OTARepository
import by.jadjer.etcu.domain.util.Resource
import by.jadjer.etcu.domain.util.UiMessage

/** Репозиторий OTA с заранее заданными ответами — без мок-библиотек. */
class FakeOTARepository : OTARepository {

    var release: Resource<FirmwareRelease> =
        Resource.Error(UiMessage(R.string.ota_error_no_release))

    var firmware: Resource<ByteArray> =
        Resource.Error(UiMessage(R.string.ota_error_no_release))

    var lastExpectedSha256: String? = null
    var lastExpectedSize: Long? = null
    var downloadCalls = 0

    override suspend fun getLatestRelease(): Resource<FirmwareRelease> = release

    override suspend fun downloadFirmware(
        url: String,
        expectedSize: Long,
        expectedSha256: String,
        onProgress: (Float) -> Unit,
    ): Resource<ByteArray> {
        downloadCalls++
        lastExpectedSize = expectedSize
        lastExpectedSha256 = expectedSha256
        onProgress(1f)
        return firmware
    }
}
