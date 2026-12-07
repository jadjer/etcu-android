package by.jadjer.etcu.domain.repository

import by.jadjer.etcu.domain.model.control.OptimalPidSettings
import by.jadjer.etcu.domain.model.control.PID

/**
 * Хранилище настроек подбора PID, переживающих смерть процесса.
 *
 * Флага «подбор включён» здесь намеренно нет: сессия живёт только в памяти, поэтому
 * после перезапуска приложения подбор всегда в покое и запускается кнопкой.
 */
interface PidSettingsStore {

    /** Запоминает коэффициенты, от которых начался подбор: к ним можно вернуться. */
    fun saveBaseline(pid: PID)

    fun loadBaseline(): PID?

    /** Сохраняет найденный оптимум. Что он лучше предыдущего, решает вызывающий код. */
    fun saveOptimal(settings: OptimalPidSettings)

    fun loadOptimal(): OptimalPidSettings?
}
