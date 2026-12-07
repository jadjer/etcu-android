package by.jadjer.etcu.data.local

import android.content.Context
import androidx.core.content.edit
import by.jadjer.etcu.domain.model.calibration.CalibrationRange
import by.jadjer.etcu.domain.model.control.OptimalPidSettings
import by.jadjer.etcu.domain.model.control.PID
import by.jadjer.etcu.domain.repository.CalibrationSafetyStore
import by.jadjer.etcu.domain.repository.PidSettingsStore

/**
 * Хранилище «страховок» и настроек, которые должны переживать смерть процесса.
 *
 * Главная задача — не оставить сервопривод с открытыми лимитами, если пользователь
 * вошёл в калибровку, а приложение было убито системой (в этом случае `onCleared()`
 * не вызывается и восстановить исходные лимиты из памяти уже некому).
 *
 * Здесь же лежат коэффициенты автоподбора PID: исходные (чтобы вернуться) и найденный
 * оптимум. Флага «подбор включён» нет намеренно — сессия подбора всегда начинается
 * кнопкой, а не сама при запуске приложения.
 */
class DevicePreferences(context: Context) : CalibrationSafetyStore, PidSettingsStore {

    private companion object {
        const val FILE_NAME = "device_prefs"
        const val KEY_SERVO_UNLOCKED = "servo_limits_unlocked"
        const val KEY_SERVO_MIN = "servo_min_before_calibration"
        const val KEY_SERVO_MAX = "servo_max_before_calibration"

        const val KEY_PID_BASELINE_P = "pid_baseline_p"
        const val KEY_PID_BASELINE_I = "pid_baseline_i"
        const val KEY_PID_BASELINE_D = "pid_baseline_d"

        const val KEY_PID_OPTIMAL_P = "pid_optimal_p"
        const val KEY_PID_OPTIMAL_I = "pid_optimal_i"
        const val KEY_PID_OPTIMAL_D = "pid_optimal_d"
        const val KEY_PID_OPTIMAL_SCORE = "pid_optimal_score"
        const val KEY_PID_OPTIMAL_SAVED_AT = "pid_optimal_saved_at"

        /** Маркер «оценки нет»: `NaN` в SharedPreferences читается обратно как `NaN`. */
        const val UNKNOWN_SCORE = Float.NaN

        /**
         * Верхняя граница осмысленного качества.
         *
         * Свёртка метрик не может дать больше нескольких единиц, поэтому всё, что выше, —
         * наследие прежних версий, где отсутствие данных означало `Float.MAX_VALUE`.
         */
        const val MAX_MEANINGFUL_SCORE = 10f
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

    // ------------------------------------------------------------------ настройки PID

    override fun saveBaseline(pid: PID) {
        _prefs.edit {
            putFloat(KEY_PID_BASELINE_P, pid.p)
            putFloat(KEY_PID_BASELINE_I, pid.i)
            putFloat(KEY_PID_BASELINE_D, pid.d)
        }
    }

    override fun loadBaseline(): PID? {
        if (!_prefs.contains(KEY_PID_BASELINE_P)) return null

        return PID(
            p = _prefs.getFloat(KEY_PID_BASELINE_P, 0f),
            i = _prefs.getFloat(KEY_PID_BASELINE_I, 0f),
            d = _prefs.getFloat(KEY_PID_BASELINE_D, 0f),
        )
    }

    override fun saveOptimal(settings: OptimalPidSettings) {
        _prefs.edit {
            putFloat(KEY_PID_OPTIMAL_P, settings.pid.p)
            putFloat(KEY_PID_OPTIMAL_I, settings.pid.i)
            putFloat(KEY_PID_OPTIMAL_D, settings.pid.d)
            putFloat(KEY_PID_OPTIMAL_SCORE, settings.score ?: UNKNOWN_SCORE)
            putLong(KEY_PID_OPTIMAL_SAVED_AT, settings.savedAtMs)
        }
    }

    override fun loadOptimal(): OptimalPidSettings? {
        if (!_prefs.contains(KEY_PID_OPTIMAL_P)) return null

        return OptimalPidSettings(
            pid = PID(
                p = _prefs.getFloat(KEY_PID_OPTIMAL_P, 0f),
                i = _prefs.getFloat(KEY_PID_OPTIMAL_I, 0f),
                d = _prefs.getFloat(KEY_PID_OPTIMAL_D, 0f),
            ),
            score = _prefs.getFloat(KEY_PID_OPTIMAL_SCORE, UNKNOWN_SCORE)
                .takeIf { it.isFinite() && it < MAX_MEANINGFUL_SCORE },
            savedAtMs = _prefs.getLong(KEY_PID_OPTIMAL_SAVED_AT, 0L),
        )
    }
}
