package by.jadjer.etcu.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** Границы уровней RSSI в dBm: значение ниже границы означает «сигнал хуже». */
private const val RSSI_STRONG = -60
private const val RSSI_GOOD = -70
private const val RSSI_WEAK = -80

/**
 * Цвет индикатора силы BLE-сигнала по уровню RSSI.
 *
 * Уровни были захардкожены в экране сканирования зелёным, салатовым, жёлтым и красным
 * (`Color(0xFF4CAF50)` и компании). Такие цвета не переключались в тёмной теме и жили
 * отдельно от палитры, поэтому «хороший» сигнал выглядел ярче акцентных элементов
 * приложения. Теперь шкала собрана из семантических токенов схемы: насыщенный акцент —
 * отличный сигнал, приглушённые тона — слабее, ошибка — почти нет связи.
 */
@Composable
fun signalColor(rssi: Int): Color = when {
    rssi > RSSI_STRONG -> MaterialTheme.colorScheme.primary
    rssi > RSSI_GOOD -> MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
    rssi > RSSI_WEAK -> MaterialTheme.colorScheme.secondary
    else -> MaterialTheme.colorScheme.error
}
