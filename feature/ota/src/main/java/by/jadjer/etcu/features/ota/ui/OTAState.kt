package by.jadjer.etcu.features.ota.ui

import by.jadjer.etcu.domain.util.UiMessage
import by.jadjer.etcu.features.ota.domain.FirmwareRelease

/**
 * Состояния экрана обновления прошивки.
 *
 * Основной поток линейный: проверка → описание версии → загрузка → передача в устройство.
 * Список версий ([BrowsingReleases]) — боковая ветка: открывается и из [Idle],
 * и из [UpdateAvailable], и не сбрасывается при потере связи с устройством.
 */
sealed class OTAState {
    data object Idle : OTAState()

    /** Проверяется последний релиз на GitHub. */
    data object CheckingUpdates : OTAState()

    /** Загружается список всех доступных прошивок. */
    data object LoadingReleases : OTAState()

    /** Список доступных прошивок: любую можно выбрать и установить. */
    data class BrowsingReleases(
        val currentVersion: String,
        val releases: List<FirmwareRelease>,
    ) : OTAState()

    /** Выбранная версия с описанием: результат автопроверки или тап по элементу списка. */
    data class UpdateAvailable(
        val currentVersion: String,
        val latestVersion: String,
        val description: String?,
        val downloadUrl: String,
        val size: Long,
        val sha256: String,
    ) : OTAState()

    data object UpToDate : OTAState()
    data class Downloading(val progress: Float) : OTAState()
    data class Uploading(
        val progress: Float,
        val currentChunk: Int,
        val totalChunks: Int,
        val firmwareSize: Long,
        val estimatedTimeMs: Long,
    ) : OTAState()

    data object Success : OTAState()
    data class Error(val message: UiMessage) : OTAState()
}
