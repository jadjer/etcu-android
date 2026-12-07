package by.jadjer.etcu.data.local

import android.content.Context
import androidx.core.content.edit
import by.jadjer.etcu.domain.model.calibration.CalibrationRange
import by.jadjer.etcu.domain.repository.CalibrationSafetyStore

/**
 * Хранилище «страховок», которые должны переживать смерть процесса.
 *
 * Главная задача — не оставить сервопривод с открытыми лимитами, если пользователь
 * вошёл в калибровку, а приложение было убито системой (в этом случае `onCleared()`
 * не вызывается и восстановить исходные лимиты из памяти уже некому).
 */
class DevicePreferences(context: Context) : CalibrationSafetyStore {

    private companion object {
        const val FILE_NAME = "device_prefs"
        const val KEY_SERVO_UNLOCKED = "servo_limits_unlocked"
        const val KEY_SERVO_MIN = "servo_min_before_calibration"
        const val KEY_SERVO_MAX = "servo_max_before_calibration"
    }

    private val _prefs = context.applicationContext
        .getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)

    @Volatile
    override var isCalibrationSessionActive: Boolean = false

    private val isServoUnlocked: Boolean
        get() = _prefs.getBoolean(KEY_SERVO_UNLOCKED, false)

    override fun unlockServo(previous: CalibrationRange) {
        _prefs.edit {
            putInt(KEY_SERVO_MIN, previous.min)
            putInt(KEY_SERVO_MAX, previous.max)
            putBoolean(KEY_SERVO_UNLOCKED, true)
        }
    }

    override fun lockServo() {
        _prefs.edit {
            putBoolean(KEY_SERVO_UNLOCKED, false)
            remove(KEY_SERVO_MIN)
            remove(KEY_SERVO_MAX)
        }
    }

    override fun consumeUnlockState(): CalibrationRange? {
        if (!isServoUnlocked) return null

        val range = CalibrationRange(
            min = _prefs.getInt(KEY_SERVO_MIN, 0),
            max = _prefs.getInt(KEY_SERVO_MAX, 0),
        )

        lockServo()
        return range
    }
}
