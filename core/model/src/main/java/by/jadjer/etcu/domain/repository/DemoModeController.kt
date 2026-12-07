package by.jadjer.etcu.domain.repository

import kotlinx.coroutines.flow.StateFlow

/**
 * Переключение источника данных на демонстрационный.
 *
 * Демо-режим позволяет пройти весь путь приложения (рукопожатие, экраны телеметрии,
 * настройки, калибровка, OTA) без контроллера: источник подменяется целиком,
 * а экраны и ViewModel об этом не знают.
 */
interface DemoModeController {
    val isDemoActive: StateFlow<Boolean>

    fun enterDemoMode()

    fun exitDemoMode()
}
