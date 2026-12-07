package by.jadjer.etcu.features.ota.data

import by.jadjer.etcu.core.resources.R
import by.jadjer.etcu.data.network.HttpGateway
import by.jadjer.etcu.data.network.NetworkConstants
import by.jadjer.etcu.domain.util.Resource
import by.jadjer.etcu.domain.util.UiMessage
import by.jadjer.etcu.features.ota.domain.FirmwareRelease
import by.jadjer.etcu.features.ota.domain.OTARepository
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.Json
import java.io.ByteArrayOutputStream
import java.security.MessageDigest

class OTARepositoryImpl(
    private val _http: HttpGateway,
    private val _json: Json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
    },
) : OTARepository {

    override suspend fun getLatestRelease(): Resource<FirmwareRelease> = request {
        val response = _http.get(NetworkConstants.latestReleaseUrl())
        response.errorOrNull()?.let { return@request it }

        val release = _json.decodeFromString<GitHubReleaseDTO>(response.body)
        release.toFirmwareRelease()
            ?.let { Resource.Success(it) }
            ?: Resource.Error(UiMessage(R.string.ota_error_no_release))
    }

    override suspend fun getReleases(): Resource<List<FirmwareRelease>> = request {
        val response = _http.get(NetworkConstants.releasesUrl())
        response.errorOrNull()?.let { return@request it }

        val releases = _json.decodeFromString<List<GitHubReleaseDTO>>(response.body)
            .mapNotNull { it.toFirmwareRelease() }

        if (releases.isEmpty()) {
            Resource.Error(UiMessage(R.string.ota_error_no_release))
        } else {
            Resource.Success(releases)
        }
    }

    override suspend fun downloadFirmware(
        url: String,
        expectedSize: Long,
        expectedSha256: String,
        onProgress: (Float) -> Unit,
    ): Resource<ByteArray> {
        if (expectedSha256.isBlank()) {
            // Прошивка без опубликованной контрольной суммы не может быть проверена,
            // а значит и записана в устройство: цена ошибки — «кирпич».
            return Resource.Error(UiMessage(R.string.ota_error_digest_missing))
        }

        try {
            val digest = MessageDigest.getInstance(SHA_256)
            val output = ByteArrayOutputStream(
                expectedSize.takeIf { it in 1..MAX_PREFETCHED_SIZE }?.toInt() ?: DEFAULT_CAPACITY
            )

            val download = _http.download(url) { buffer, length, contentLength ->
                output.write(buffer, 0, length)
                digest.update(buffer, 0, length)

                if (contentLength > 0L) {
                    onProgress((output.size().toFloat() / contentLength).coerceIn(0f, 1f))
                }
            }

            (download as? HttpGateway.Download.Failed)?.let { failed ->
                return Resource.Error(
                    UiMessage(
                        R.string.ota_error_download_generic,
                        listOf(failed.code, failed.errorBody),
                    ),
                )
            }

            val data = output.toByteArray()

            if (data.isEmpty()) {
                return Resource.Error(UiMessage(R.string.ota_error_empty_file))
            }

            if ((expectedSize > 0L) && (data.size.toLong() != expectedSize)) {
                return Resource.Error(
                    UiMessage(
                        R.string.ota_error_size_mismatch,
                        listOf(expectedSize, data.size.toLong())
                    )
                )
            }

            if (!digest.digest().toHex().equals(expectedSha256, ignoreCase = true)) {
                return Resource.Error(UiMessage(R.string.ota_error_digest_mismatch))
            }

            onProgress(1f)
            return Resource.Success(data)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            return Resource.Error(
                UiMessage(R.string.ota_error_network, listOf(e.message.orEmpty())),
                e
            )
        }
    }

    /** Отсекает общую обработку ошибок, чтобы оба метода GitHub-API оставались короткими. */
    private suspend fun <T> request(block: suspend () -> Resource<T>): Resource<T> =
        try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Resource.Error(UiMessage(R.string.ota_error_network, listOf(e.message.orEmpty())), e)
        }

    private fun HttpGateway.Response.errorOrNull(): Resource.Error? =
        if (code in (200..299)) {
            null
        } else {
            Resource.Error(
                if (code == 403 && rateLimitRemaining == "0") {
                    UiMessage(R.string.ota_error_github_rate_limit)
                } else {
                    UiMessage(R.string.ota_error_github_generic, listOf(code, body))
                }
            )
        }

    /**
     * Превращает релиз GitHub в прошивку. `null` — релиз не содержит файла прошивки
     * (или это черновик) и в списке доступных версий ему не место.
     */
    private fun GitHubReleaseDTO.toFirmwareRelease(): FirmwareRelease? {
        if (draft) return null

        val asset = assets.findFirmwareAsset() ?: return null
        return FirmwareRelease(
            version = tagName,
            name = name.ifBlank { tagName },
            description = body,
            downloadUrl = asset.downloadUrl,
            size = asset.size,
            sha256 = asset.sha256OrEmpty(),
            publishedAt = publishedAt,
            isPrerelease = prerelease,
        )
    }

    /**
     * Выбирает файл прошивки без догадок: сначала по имени `etcu*.bin`, затем —
     * если в релизе ровно один `.bin`. Любая неоднозначность считается ошибкой.
     */
    private fun List<GitHubAssetDTO>.findFirmwareAsset(): GitHubAssetDTO? {
        firstOrNull { FIRMWARE_NAME_PATTERN.matches(it.name) }?.let { return it }

        val binAssets = filter { it.name.endsWith(".bin", ignoreCase = true) }
        return binAssets.singleOrNull()
    }

    private fun GitHubAssetDTO.sha256OrEmpty(): String =
        digest.orEmpty().trim().removePrefix(SHA_256_PREFIX).removePrefix(SHA_256_PREFIX_UPPER)

    private fun ByteArray.toHex(): String = joinToString(separator = "") { "%02x".format(it) }

    private companion object {
        const val SHA_256 = "SHA-256"
        const val SHA_256_PREFIX = "sha256:"
        const val SHA_256_PREFIX_UPPER = "SHA256:"
        const val DEFAULT_CAPACITY = 64 * 1024
        const val MAX_PREFETCHED_SIZE = 8L * 1024 * 1024

        val FIRMWARE_NAME_PATTERN = Regex("""(?i)etcu.*\.bin""")
    }
}
