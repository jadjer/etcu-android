package by.jadjer.etcu.domain.repository

import by.jadjer.etcu.domain.model.calibration.CalibrationRange

/**
 * «Страховка» лимитов сервопривода: если приложение умрёт во время калибровки,
 * лимиты должны быть восстановлены при следующем подключении к контроллеру.
 */
interface CalibrationSafetyStore {

    /**
     * Открыт ли экран калибровки прямо сейчас.
     * Не сохраняется между запусками: после смерти процесса сессии уже нет.
     */
    var isCalibrationSessionActive: Boolean

    /** Запоминает лимиты, которые были на устройстве до входа в калибровку. */
    fun unlockServo(previous: CalibrationRange)

    /** Помечает, что лимиты восстановлены. */
    fun lockServo()

    /** Возвращает сохранённые лимиты (если есть) и сбрасывает флаг. */
    fun consumeUnlockState(): CalibrationRange?
}
