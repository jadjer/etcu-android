package by.jadjer.etcu.di

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.CreationExtras
import by.jadjer.etcu.ETCUApplication
import by.jadjer.etcu.features.calibration.CalibrationViewModel
import by.jadjer.etcu.features.device.DeviceViewModel
import by.jadjer.etcu.features.ota.ui.OtaViewModel
import by.jadjer.etcu.features.pid.PidViewModel
import by.jadjer.etcu.features.scan.ScanViewModel
import by.jadjer.etcu.ui.shell.MainViewModel

object ViewModelFactory : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T {
        val application =
            checkNotNull(extras[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY]) as ETCUApplication
        val container = application.container

        return when (modelClass) {
            MainViewModel::class.java -> MainViewModel(
                container.bleRepository,
                container.bleRepository,
            )
            DeviceViewModel::class.java -> DeviceViewModel(container.bleRepository)
            ScanViewModel::class.java -> ScanViewModel(container.bleRepository)
            OtaViewModel::class.java -> OtaViewModel(
                container.bleRepository,
                container.otaRepository,
            )

            CalibrationViewModel::class.java -> CalibrationViewModel(
                container.bleRepository,
                container.devicePreferences,
            )

            PidViewModel::class.java -> PidViewModel(container.pidAutoTuner)

            else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        } as T
    }
}
