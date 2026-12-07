package by.jadjer.etcu.util

import android.util.Log
import by.jadjer.etcu.core.data.BuildConfig

/**
 * Логгер с ленивым сообщением, чтобы не аллоцировать строки, когда лог не нужен.
 *
 * Отладочные уровни пишутся только в debug-сборке, а ошибки — всегда: иначе в production
 * не остаётся ни одного следа отказов BLE/OTA, и диагностика на устройстве невозможна.
 */
object AppLogger {
    const val DEFAULT_TAG = "ETCU"

    @JvmStatic
    inline fun d(tag: String = DEFAULT_TAG, message: () -> String) {
        if (BuildConfig.DEBUG) {
            Log.d(tag, message())
        }
    }

    @JvmStatic
    inline fun i(tag: String = DEFAULT_TAG, message: () -> String) {
        if (BuildConfig.DEBUG) {
            Log.i(tag, message())
        }
    }

    @JvmStatic
    inline fun w(tag: String = DEFAULT_TAG, message: () -> String, throwable: Throwable? = null) {
        Log.w(tag, message(), throwable)
    }

    @JvmStatic
    inline fun e(tag: String = DEFAULT_TAG, message: () -> String, throwable: Throwable? = null) {
        Log.e(tag, message(), throwable)
    }
}
