package by.jadjer.etcu.domain.repository

import by.jadjer.etcu.domain.model.ota.FirmwareRelease
import by.jadjer.etcu.domain.util.Resource

interface OTARepository {
    suspend fun getLatestRelease(): Resource<FirmwareRelease>

    /**
     * Загружает прошивку и проверяет её целостность перед передачей в устройство.
     *
     * @param expectedSize ожидаемый размер в байтах, если известен (`-1` — не проверять).
     * @param expectedSha256 опубликованная контрольная сумма; пустая строка означает,
     * что проверить прошивку невозможно, и загрузка будет отклонена.
     */
    suspend fun downloadFirmware(
        url: String,
        expectedSize: Long = -1,
        expectedSha256: String = "",
        onProgress: (Float) -> Unit,
    ): Resource<ByteArray>
}
