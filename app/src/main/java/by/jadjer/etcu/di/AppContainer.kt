package by.jadjer.etcu.di

import android.app.Application
import by.jadjer.etcu.data.ble.BLEManager
import by.jadjer.etcu.data.demo.DemoBleRepository
import by.jadjer.etcu.data.local.DevicePreferences
import by.jadjer.etcu.data.network.HttpGateway
import by.jadjer.etcu.data.repository.SwitchableBLERepository
import by.jadjer.etcu.domain.repository.BLERepository
import by.jadjer.etcu.domain.repository.CalibrationSafetyStore
import by.jadjer.etcu.domain.repository.PidSettingsStore
import by.jadjer.etcu.features.notifications.TelemetryNotificationMonitor
import by.jadjer.etcu.features.ota.data.OTARepositoryImpl
import by.jadjer.etcu.features.ota.domain.OTARepository
import by.jadjer.etcu.features.pid.PidAutoTuner
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class AppContainer(private val _application: Application) {

    private val _scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val _preferences: DevicePreferences by lazy { DevicePreferences(_application) }

    val devicePreferences: CalibrationSafetyStore get() = _preferences

    /** Коэффициенты автоподбора PID: исходные и найденный оптимум. */
    val pidSettingsStore: PidSettingsStore get() = _preferences

    private val _notificationMonitor by lazy {
        TelemetryNotificationMonitor(_application, bleRepository)
    }

    private val _realBle: BLERepository by lazy {
        BLEManager(_application, devicePreferences)
    }

    /**
     * Наружу отдаётся переключаемый репозиторий: демо-режим включается на лету,
     * без пересоздания ViewModel и экранов.
     */
    val bleRepository: SwitchableBLERepository by lazy {
        SwitchableBLERepository(_realBle, ::DemoBleRepository, _scope)
    }

    val otaRepository: OTARepository by lazy {
        OTARepositoryImpl(HttpGateway())
    }

    /**
     * Подбор PID живёт на уровне приложения, как и монитор уведомлений: сессия подбора
     * не должна зависеть от того, открыт ли сейчас экран подбора.
     */
    val pidAutoTuner: PidAutoTuner by lazy {
        PidAutoTuner(bleRepository, pidSettingsStore, _scope)
    }

    fun startMonitoring() {
        _notificationMonitor
        // Создаём тюнер заранее, но сессию не начинаем: подбор стартует только с экрана.
        pidAutoTuner
    }
}
