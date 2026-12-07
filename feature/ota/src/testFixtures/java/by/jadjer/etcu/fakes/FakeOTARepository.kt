package by.jadjer.etcu.fakes

import by.jadjer.etcu.core.resources.R
import by.jadjer.etcu.features.ota.domain.FirmwareRelease
import by.jadjer.etcu.features.ota.domain.OTARepository
import by.jadjer.etcu.domain.util.Resource
import by.jadjer.etcu.domain.util.UiMessage

/** Репозиторий OTA с заранее заданными ответами — без мок-библиотек. */
class FakeOTARepository : OTARepository {

    var release: Resource<FirmwareRelease> =
        Resource.Error(UiMessage(R.string.ota_error_no_release))

    var releases: Resource<List<FirmwareRelease>> =
        Resource.Error(UiMessage(R.string.ota_error_no_release))

    var firmware: Resource<ByteArray> =
        Resource.Error(UiMessage(R.string.ota_error_no_release))

    var lastExpectedSha256: String? = null
    var lastExpectedSize: Long? = null
    var downloadCalls = 0
    var releasesCalls = 0

    override suspend fun getLatestRelease(): Resource<FirmwareRelease> = release

    override suspend fun getReleases(): Resource<List<FirmwareRelease>> {
        releasesCalls++
        return releases
    }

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
