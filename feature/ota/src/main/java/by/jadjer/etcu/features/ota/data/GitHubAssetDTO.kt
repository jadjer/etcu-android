package by.jadjer.etcu.features.ota.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class GitHubAssetDTO(
    @SerialName("name") val name: String,
    @SerialName("browser_download_url") val downloadUrl: String,
    @SerialName("size") val size: Long,
    /** GitHub отдаёт контрольную сумму в формате `sha256:<hex>`. Может отсутствовать у старых релизов. */
    @SerialName("digest") val digest: String? = null,
)
