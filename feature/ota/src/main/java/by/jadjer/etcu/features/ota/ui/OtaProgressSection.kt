package by.jadjer.etcu.features.ota.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import by.jadjer.etcu.core.resources.R
import by.jadjer.etcu.ui.component.TelemetryRowCard
import by.jadjer.etcu.ui.theme.ETCUTheme
import by.jadjer.etcu.ui.theme.LightDarkPreview

/** Скачивание прошивки: проценты и полоса прогресса. */
@Composable
internal fun OtaDownloadProgress(progress: Float) {
    OtaProgress(
        label = stringResource(R.string.ota_downloading_progress, progress.percent()),
        progress = progress,
    )
}

/** Передача прошивки в устройство: полоса прогресса и счётчики блоков. */
@Composable
internal fun OtaUploadProgress(upload: OTAState.Uploading) {
    OtaProgress(
        label = stringResource(R.string.ota_uploading_progress, upload.progress.percent()),
        progress = upload.progress,
    )
    Spacer(modifier = Modifier.height(16.dp))
    OtaUploadStats(upload = upload)
}

@Composable
private fun OtaProgress(label: String, progress: Float) {
    Text(text = label, style = MaterialTheme.typography.bodyLarge)
    Spacer(modifier = Modifier.height(8.dp))
    LinearProgressIndicator(
        progress = { progress },
        modifier = Modifier.fillMaxWidth(),
    )
}

/**
 * Счётчики передачи в одной карточке: размер, блоки и оставшееся время.
 *
 * Пять отдельных карточек на мигающем экране передачи превращались в «стену»,
 * поэтому строки живут в общем контейнере [TelemetryRowCard].
 */
@Composable
private fun OtaUploadStats(upload: OTAState.Uploading) {
    TelemetryRowCard {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            OtaStatLine(stringResource(R.string.ota_firmware_size, upload.firmwareSize / 1024f))
            OtaStatLine(stringResource(R.string.ota_chunks_total, upload.totalChunks))
            OtaStatLine(stringResource(R.string.ota_chunks_transferred, upload.currentChunk))
            OtaStatLine(
                stringResource(R.string.ota_chunks_remaining, upload.totalChunks - upload.currentChunk),
            )
            OtaStatLine(
                stringResource(R.string.ota_time_remaining, upload.estimatedTimeMs.asClock()),
                isAccent = true,
            )
        }
    }
}

@Composable
private fun OtaStatLine(text: String, isAccent: Boolean = false) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = if (isAccent) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.onSurface
        },
    )
}

private fun Float.percent(): Int = (this * 100).toInt()

/** `65_000` → `01:05`: минуты и секунды без часов — прошивка не передаётся дольше часа. */
internal fun Long.asClock(): String {
    val seconds = (this / 1000) % 60
    val minutes = (this / (1000 * 60)) % 60
    return "%02d:%02d".format(minutes, seconds)
}

@LightDarkPreview
@Composable
private fun OtaUploadProgressPreview() {
    ETCUTheme {
        OtaUploadProgress(
            upload = OTAState.Uploading(
                progress = 0.5f,
                currentChunk = 50,
                totalChunks = 100,
                firmwareSize = 512_000L,
                estimatedTimeMs = 65_000L,
            ),
        )
    }
}
