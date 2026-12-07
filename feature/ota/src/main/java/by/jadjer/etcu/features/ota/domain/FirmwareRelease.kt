package by.jadjer.etcu.features.ota.domain

data class FirmwareRelease(
    val version: String,
    val name: String,
    val description: String?,
    val downloadUrl: String,
    val size: Long,
    /** SHA-256 прошивки в hex-виде (без префикса `sha256:`). Пустая строка — контрольная сумма не опубликована. */
    val sha256: String = "",
    /** Дата публикации релиза в формате ISO-8601 (`2025-01-31T12:00:00Z`), если GitHub её отдал. */
    val publishedAt: String? = null,
    /** Предрелиз: прошивка помечена как тестовая. */
    val isPrerelease: Boolean = false,
)
